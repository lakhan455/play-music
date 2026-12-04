import { test } from 'node:test';
import assert from 'node:assert/strict';
import { useFetch } from '../dist/common/helpers/fetch.helper.js';
const search = q => useFetch({ endpoint:'search.getResults', params:{q} });
test('search caches, coalesces, expires and rejects upstream failures', async () => {
 const realFetch=globalThis.fetch, realNow=Date.now; let now=0,calls=0;
 Date.now=()=>now;
 globalThis.fetch=async()=>{calls++;await Promise.resolve();return new Response(JSON.stringify({results:[]}));};
 try {
  await Promise.all([search('kesariya'),search('kesariya')]);assert.equal(calls,1);
  now=19*60*1000;await search('kesariya');assert.equal(calls,1);
  now=21*60*1000;await search('kesariya');assert.equal(calls,2);
  globalThis.fetch=async()=>new Response('Forbidden',{status:403});
  await assert.rejects(search('tora'),e=>e.status===503&&e.message.includes('403'));
  globalThis.fetch=async()=>new Response('{}');
  await assert.rejects(search('invalid'),e=>e.status===502);
  globalThis.fetch=async()=>new Response('Busy',{status:429,headers:{'Retry-After':'30'}});
  await assert.rejects(search('busy'),e=>e.status===429);
  await search('kesariya');
  await assert.rejects(search('another'),e=>e.status===429);
 } finally {globalThis.fetch=realFetch;Date.now=realNow;}
});
