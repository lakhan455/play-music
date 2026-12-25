import {test} from 'node:test';import assert from 'node:assert/strict';import {OpenAPIHono} from '@hono/zod-openapi';import {registerJamendo} from '../dist/jamendo.js';
test('non-commercial Jamendo routes validate IDs, resolve metadata only and never expose client credentials',async()=>{
 const real=globalThis.fetch,old={...process.env};let calls=[];
 process.env.JAMENDO_ENABLED='true';process.env.JAMENDO_USAGE='non-commercial';process.env.JAMENDO_CLIENT_ID='fixture1';
 globalThis.fetch=async u=>{calls.push(u);return Response.json({headers:{status:'success',code:0},results:[{id:'123',name:'Fixture',artist_name:'Test artist',duration:60,audio:'https://prod-1.storage.jamendo.com/?trackid=123',license_ccurl:'https://creativecommons.org/licenses/by/4.0/',audiodownload_allowed:true}]});};
 try{const app=new OpenAPIHono();registerJamendo(app);let r=await app.request('/api/jamendo/search?q=fixture');assert.equal(r.status,200);let d=await r.json();assert.equal(d.tracks[0].downloadAllowed,false);assert.equal(d.tracks[0].source,'jamendo');assert(!JSON.stringify(d).includes('fixture1'));
  r=await app.request('/api/jamendo/stream?id=123');assert.equal(r.status,200);assert.equal((await r.json()).downloadAllowed,false);assert(calls.every(u=>new URL(u).hostname==='api.jamendo.com'));
  const n=calls.length;r=await app.request('/api/jamendo/stream?id=bad');assert.equal(r.status,400);assert.equal(calls.length,n);
  process.env.JAMENDO_USAGE='commercial';const blocked=new OpenAPIHono();registerJamendo(blocked);r=await blocked.request('/api/jamendo/search?q=fixture');assert.equal(r.status,503);assert.equal(calls.length,n);
 }finally{globalThis.fetch=real;for(const k of ['JAMENDO_ENABLED','JAMENDO_USAGE','JAMENDO_CLIENT_ID'])if(old[k]===undefined)delete process.env[k];else process.env[k]=old[k];}
});
