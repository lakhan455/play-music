import {test} from 'node:test';
import assert from 'node:assert/strict';
import worker from '../web/worker.mjs';
test('catalog outage never silently substitutes a 30-second preview',async()=>{
 const original=globalThis.fetch,calls=[];
 try{globalThis.fetch=async url=>{calls.push(String(url));return new Response('Rate limited',{status:429});};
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
