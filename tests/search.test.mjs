import {test} from 'node:test';
import assert from 'node:assert/strict';
import {SearchClient,localMatches,mergeTracks} from '../web/public/search.mjs';
const song=(id,title='Night Drive')=>({id,title,artist:'My Artist',album:'Evening',source:'local'});
const response=(tracks=[song('1')])=>Response.json({tracks,total:tracks.length,hasMore:false,source:'Fixture'});
test('repeat searches use persistent cache without another network request; pages and expiry stay distinct',async()=>{
 let now=1000,calls=0;const values=new Map(),storage={getItem:k=>values.get(k),setItem:(k,v)=>values.set(k,v)};
 const fetcher=async()=>{calls++;return response();};const client=new SearchClient({fetcher,storage,clock:()=>now});
 await client.load('Night   Drive');assert.equal((await client.load(' night drive ')).cached,true);assert.equal(calls,1);
 const reopened=new SearchClient({fetcher,storage,clock:()=>now});assert.equal((await reopened.load('NIGHT DRIVE')).cached,true);assert.equal(calls,1);
 await reopened.load('Night Drive',2);assert.equal(calls,2);now+=300001;await reopened.load('Night Drive');assert.equal(calls,3);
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
