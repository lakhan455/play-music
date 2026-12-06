import {test} from 'node:test';
import assert from 'node:assert/strict';
import {boundedJson,catalogPath,cleanArtists} from '../web/public/catalog.mjs';
import {parseBackup,makeBackup} from '../web/public/collection.mjs';
test('collections have a hard deadline even when the request does not abort',async()=>{await assert.rejects(boundedJson('/api/catalog',{timeout:15,fetcher:()=>new Promise(()=>{})}),/too long/);});
test('artist preferences retain valid catalog identities',()=>{assert.equal(cleanArtists([{id:'459320',name:'Arijit Singh'},{id:'bad',name:'Bad'}]).length,1);assert.equal(new URL(catalogPath('artist',{id:'459320',page:1}),'https://app.test').searchParams.get('page'),'1');});
test('YouTube metadata round trips through existing backup format',()=>{const song={id:'abcdefghijk',source:'youtube',title:'Song',artist:'Singer',image:'https://i.ytimg.com/vi/abcdefghijk/hqdefault.jpg'};const backup=parseBackup(makeBackup({favourites:[song],queue:[],history:[],playlists:[]}));assert.equal(backup.favourites[0].source,'youtube');assert.equal(backup.favourites[0].image,song.image);assert.throws(()=>parseBackup(makeBackup({favourites:[{...song,id:'bad'}],queue:[],history:[],playlists:[]})),/Invalid YouTube/);});
