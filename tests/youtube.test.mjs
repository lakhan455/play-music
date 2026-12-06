import test from 'node:test';
import assert from 'node:assert/strict';
import {youtubeId,youtubeWatch,youtubeSearch} from '../web/public/youtube.mjs';
test('accept supported YouTube video URL shapes',()=>{for(const u of ['https://youtu.be/abcdefghijk?t=3','https://www.youtube.com/watch?v=abcdefghijk','https://music.youtube.com/watch?v=abcdefghijk','https://youtube.com/shorts/abcdefghijk'])assert.equal(youtubeId(u),'abcdefghijk');});
test('reject lookalike domains, protocols and invalid videos',()=>{for(const u of ['https://youtube.com.evil.test/watch?v=abcdefghijk','javascript:alert(1)','https://youtube.com/playlist?list=abc','http://youtu.be/abcdefghijk','https://youtu.be/short'])assert.equal(youtubeId(u),null);assert.throws(()=>youtubeWatch('bad'));});
test('search encodes user text as query data',()=>{assert.equal(new URL(youtubeSearch('Hindi & Punjabi')).searchParams.get('search_query'),'Hindi & Punjabi');});
