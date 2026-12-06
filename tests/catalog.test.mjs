import {test} from 'node:test';
import assert from 'node:assert/strict';
import worker from '../web/worker.mjs';
test('catalog outage never silently substitutes a 30-second preview',async()=>{
 const original=globalThis.fetch,calls=[];
 try{globalThis.fetch=async url=>{calls.push(String(url));return new Response('Unavailable',{status:503});};
 const result=await worker.fetch(new Request('https://music.test/api/search?q=Tum%20Hi%20Ho'));
 assert.equal(result.status,503);const body=await result.json();assert.match(body.error,/No 30-second previews/);assert.equal(body.tracks,undefined);assert.equal(calls.length,1);assert.ok(calls.every(u=>!u.includes('itunes')));
 }finally{globalThis.fetch=original;}
});
test('stream selection rejects arbitrary hosts and chooses highest quality allowed CDN',async()=>{
 const original=globalThis.fetch;
 try{globalThis.fetch=async()=>Response.json({data:[{downloadUrl:[{quality:'999kbps',url:'https://example.com/untrusted.mp3'},{quality:'96kbps',url:'https://aac.saavncdn.com/song96.mp4'},{quality:'320kbps',url:'https://aac.saavncdn.com/song320.mp4'}]}]});
 const result=await worker.fetch(new Request('https://music.test/api/stream?id=song_1'));assert.equal(result.status,200);assert.equal((await result.json()).url,'https://aac.saavncdn.com/song320.mp4');
 }finally{globalThis.fetch=original;}
});
test('catalog pagination includes total and does not stop at the first 30 songs',async()=>{
 const original=globalThis.fetch,calls=[];
 try{globalThis.fetch=async url=>{calls.push(String(url));const page=new URL(url).searchParams.get('page');const count=page==='2'?1:30;return Response.json({success:true,data:{total:31,results:Array.from({length:count},(_,i)=>({id:String((page==='2'?30:0)+i),name:'Song '+i,artists:{primary:[]}}))}});};
 const first=await(await worker.fetch(new Request('https://music.test/api/search?q=Pagination%20Fixture&page=1'))).json();assert.equal(first.tracks.length,30);assert.equal(first.total,31);assert.equal(first.hasMore,true);
 const second=await(await worker.fetch(new Request('https://music.test/api/search?q=Pagination%20Fixture&page=2'))).json();assert.equal(second.tracks.length,1);assert.equal(second.hasMore,false);assert.ok(calls[1].includes('page=2'));assert.ok(calls.every(u=>u.includes('limit=30')));
 await worker.fetch(new Request('https://music.test/api/search?q=pagination%20fixture&page=1'));assert.equal(calls.length,2);
 }finally{globalThis.fetch=original;}
});

test('discovery proxy only permits known collection routes and numeric IDs',async()=>{
 const original=globalThis.fetch;let called='';globalThis.fetch=async url=>{called=String(url);return Response.json({success:true,data:{songs:[],total:0}});};
 try{
  let r=await worker.fetch(new Request('https://app.test/api/catalog?kind=artist&id=459320&page=1'));assert.equal(r.status,200);assert.ok(called.endsWith('/artists/459320/songs?page=1&sortBy=popularity&sortOrder=desc'));
  called='';r=await worker.fetch(new Request('https://app.test/api/catalog?kind=artist&id=https://evil.test'));assert.equal(r.status,400);assert.equal(called,'');
  r=await worker.fetch(new Request('https://app.test/api/catalog?kind=anything&id=1'));assert.equal(r.status,400);
 }finally{globalThis.fetch=original;}
});

test('artist sorting is explicitly mapped and invalid sorting is rejected',async()=>{
 const original=globalThis.fetch;let called='';globalThis.fetch=async url=>{called=String(url);return Response.json({success:true,data:{songs:[],total:0}});};
 try{let r=await worker.fetch(new Request('https://app.test/api/catalog?kind=artist&id=459320&sort=latest'));assert.equal(r.status,200);assert.ok(called.endsWith('sortBy=latest&sortOrder=desc'));r=await worker.fetch(new Request('https://app.test/api/catalog?kind=artist&id=459320&sort=alphabetical'));assert.ok(called.endsWith('sortBy=alphabetical&sortOrder=asc'));r=await worker.fetch(new Request('https://app.test/api/catalog?kind=artist&id=459320&sort=invalid'));assert.equal(r.status,400);}finally{globalThis.fetch=original;}
});
