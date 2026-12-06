import {test} from 'node:test';
import assert from 'node:assert/strict';
import {SearchClient,createSearchScheduler,localMatches,mergeTracks} from '../web/public/search.mjs';
const song=(id,title='Night Drive')=>({id,title,artist:'My Artist',album:'Evening',source:'local'});
const response=(tracks=[song('1')])=>Response.json({tracks,total:tracks.length,hasMore:false,source:'Fixture'});
test('repeat searches use persistent cache without another network request; pages and expiry stay distinct',async()=>{
 let now=1000,calls=0;const values=new Map(),storage={getItem:k=>values.get(k),setItem:(k,v)=>values.set(k,v)};
 const fetcher=async()=>{calls++;return response();};const client=new SearchClient({fetcher,storage,clock:()=>now});
 await client.load('Night   Drive');assert.equal((await client.load(' night drive ')).cached,true);assert.equal(calls,1);
 const reopened=new SearchClient({fetcher,storage,clock:()=>now});assert.equal((await reopened.load('NIGHT DRIVE')).cached,true);assert.equal(calls,1);
 await reopened.load('Night Drive',2);assert.equal(calls,2);now+=19*60*1000;await reopened.load('Night Drive');assert.equal(calls,2);now+=60001;await reopened.load('Night Drive');assert.equal(calls,3);
});
test('a newer query aborts the older request instead of letting stale results win',async()=>{
 const fetcher=(url,{signal})=>url.includes('first')?new Promise((resolve,reject)=>signal.addEventListener('abort',()=>reject(new DOMException('Aborted','AbortError')),{once:true})):Promise.resolve(response([song('second')]));
 const client=new SearchClient({fetcher});const cancelled=assert.rejects(client.load('first'),{name:'AbortError'});const result=await client.load('second');await cancelled;assert.equal(result.tracks[0].id,'second');assert.equal(client.peek('first'),null);
});
test('busy source honors cooldown without hammering it with every typed query',async()=>{
 let now=0,calls=0;const client=new SearchClient({clock:()=>now,fetcher:async()=>{calls++;return calls===1?Response.json({error:'Busy',retryAfter:30},{status:429}):response();}});
 await assert.rejects(client.load('first'),/Busy/);await assert.rejects(client.load('second'),/30 seconds/);assert.equal(calls,1);now=30001;await client.load('second');assert.equal(calls,2);
});
test('a stalled request stops at the UI deadline',async()=>{
 const client=new SearchClient({timeout:15,fetcher:(url,{signal})=>new Promise((resolve,reject)=>signal.addEventListener('abort',()=>reject(new DOMException('Aborted','AbortError'))))});
 await assert.rejects(client.load('stalled'),/Search took too long/);
});
test('local matching is instant, deduplicated and excludes old previews; loaded pages merge without duplicates',()=>{
 const a=song('1'),b=song('2','Day Drive'),preview={...song('3'),source:'preview'};
 assert.deepEqual(localMatches('NIGHT my artist',[[a,b],[a,preview]]),[a]);assert.deepEqual(mergeTracks([a],[a,b]),[a,b]);
});

test('typing a song sends one request after 600ms; fewer than 3 characters sends none',async()=>{
 let now=0,seq=0,calls=0;const timers=new Map();const client=new SearchClient({fetcher:async()=>{calls++;return response();}});
 const schedule=createSearchScheduler(q=>client.load(q),{setTimer:(fn,delay)=>{timers.set(++seq,{fn,at:now+delay});return seq;},clearTimer:id=>timers.delete(id)});
 const tick=ms=>{now+=ms;for(const[id,t]of timers)if(t.at<=now){timers.delete(id);t.fn();}};
 schedule('A');schedule('Ar');tick(1000);assert.equal(timers.size,0);assert.equal(calls,0);
 for(const q of ['Ari','Arij','Ariji','Arijit']){schedule(q);tick(100);}
 tick(499);assert.equal(calls,0);tick(1);assert.equal(calls,1);await new Promise(r=>setImmediate(r));
 schedule('another');schedule.cancel();tick(600);assert.equal(calls,1);
 await assert.rejects(client.load('ab'),/three characters/);assert.equal(calls,1);
});

test('deadline also settles requests that ignore AbortSignal',async()=>{
 const client=new SearchClient({timeout:15,fetcher:()=>new Promise(()=>{})});
 await assert.rejects(client.load('hanging'),/Search took too long/);
});

test('YouTube results appear while music is slow; a failed provider does not erase them',async()=>{
 const {UnifiedSearch}=await import('../web/public/search.mjs');const updates=[];
 const client=new UnifiedSearch({timeout:20,fetcher:async url=>url.includes('/youtube/')?Response.json({tracks:[{id:'abcdefghijk',source:'youtube',title:'Only on YouTube',artist:'Singer'}]}):new Promise(()=>{})});
 const result=await client.load('song',1,state=>updates.push(state));
 assert.equal(updates[0].tracks[0].source,'youtube');assert.equal(updates[0].providers.catalog,'loading');
 assert.equal(result.providers.catalog,'unavailable');assert.equal(result.tracks.length,1);
});

test('provider caches stay separate and pagination does not repeat YouTube requests',async()=>{
 const {UnifiedSearch}=await import('../web/public/search.mjs');const urls=[];const storage=new Map();
 const client=new UnifiedSearch({storage:{getItem:k=>storage.get(k),setItem:(k,v)=>storage.set(k,v)},fetcher:async url=>{urls.push(url);return Response.json({tracks:[{id:url.includes('/youtube/')?'abcdefghijk':'1',source:url.includes('/youtube/')?'youtube':'saavn'}],hasMore:true});}});
 const first=await client.load('song');assert.equal(first.tracks.length,2);await client.load('song',2);assert.equal(urls.filter(u=>u.includes('/youtube/')).length,1);
 assert.equal(storage.size,3);
});
