import test from 'node:test';import assert from 'node:assert/strict';
import {mapAudius,audiusResults,audiusStream} from '../web/public/audius.mjs';
import {makeBackup,parseBackup} from '../web/public/collection.mjs';
import {UnifiedSearch} from '../web/public/search.mjs';
const raw={id:'Ab12',title:'A track',duration:90,user:{name:'Artist'},is_streamable:true,is_available:true};
test('Audius includes public streams and excludes gated, opted-out and deleted tracks',()=>{
 assert.equal(mapAudius(raw).source,'audius');
 for(const fields of [{is_stream_gated:true},{access_authorities:['wallet']},{allowed_api_keys:['other-app']},{is_streamable:false},{is_available:false},{is_delete:true},{is_unlisted:true},{id:'../../bad'}])assert.equal(mapAudius({...raw,...fields}),null);
 assert.equal(audiusResults({data:Array(20).fill({...raw,is_stream_gated:true})},2).hasMore,true);
 assert.throws(()=>audiusStream('../bad'));assert.match(audiusStream(raw.id),/^https:\/\/discoveryprovider.audius.co\/v1\/tracks\/Ab12\/stream/);
});
test('Audius favourites and playlists survive backup without persisting a signed stream',()=>{
 const t=mapAudius(raw);const saved=parseBackup(makeBackup({favourites:[t],queue:[t],history:[t],playlists:[{id:'p',name:'Mix',tracks:[t]}]}));assert.equal(saved.playlists[0].tracks[0].source,'audius');assert.equal(saved.favourites[0].streamUrl,undefined);
});
test('third provider returns independently and contributes pagination when catalog fails',async()=>{
 const updates=[];const c=new UnifiedSearch({timeout:20,fetcher:async url=>url.includes('/audius/')?Response.json({tracks:[mapAudius(raw)],hasMore:true}):url.includes('/youtube/')?Response.json({tracks:[]}):new Promise(()=>{})});
 const result=await c.load('query',1,s=>updates.push(s));assert.equal(updates[0].providers.catalog,'loading');assert.equal(result.providers.audius,'ready');assert.equal(result.providers.catalog,'unavailable');assert.equal(result.hasMore,true);assert.equal(result.tracks[0].source,'audius');
});
test('Audius streaming resolves only a fresh provider-returned public audio node',async()=>{
 const {audiusAudio}=await import('../web/public/audius.mjs');const valid={...raw,stream:{url:'https://v.monophonic.digital/tracks/cidstream/Qm123?signature=test'}};
 assert.equal(audiusAudio({data:valid}),valid.stream.url);
 for(const url of ['https://127.0.0.1/tracks/cidstream/Qm123','https://audius.co.evil.test/tracks/cidstream/Qm123','http://creatornode.audius.co/tracks/cidstream/Qm123','https://creatornode.audius.co/other','https://u:p@creatornode.audius.co/tracks/cidstream/Qm123'])assert.throws(()=>audiusAudio({data:{...valid,stream:{url}}}));
 assert.throws(()=>audiusAudio({data:{...valid,is_stream_gated:true}}));
});
