import {audiusResults,audiusAudio,AUDIUS_BASE} from './public/audius.mjs';
import {streamHints} from './public/streams.mjs';
const HOST='https://play-music-catalog-lakhan455.onrender.com/api';
const headers={'Content-Type':'application/json','Cache-Control':'no-store'};
function json(data,status=200){return Response.json(data,{status,headers});}
function safeUrl(value){try{const u=new URL(value);return u.protocol==='https:'?u.href:null;}catch{return null;}}
function track(s){return{id:String(s.id),title:String(s.name||'Unknown song'),artist:(s.artists?.primary||[]).map(a=>a.name).join(', ')||'Unknown artist',album:String(s.album?.name||''),duration:Number(s.duration)||0,image:safeUrl(s.image?.at(-1)?.url),source:'saavn',...streamHints(s)};}
const streamCache=new Map();const searchCache=new Map();let backoffUntil=0;
async function upstream(url,timeout=12000){const response=await fetch(url,{headers:{'User-Agent':'PlayMusic/1.6','Accept':'application/json'},signal:AbortSignal.timeout(timeout),redirect:'manual'});if(!response.ok){const error=Error('Provider unavailable');error.status=response.status;throw error;}return response.json();}
export default {async fetch(request){const url=new URL(request.url);try{
 if(['/api/jamendo/search','/api/jamendo/stream'].includes(url.pathname)){
 if(request.method!=='GET')return json({error:'Method not allowed'},405);
 const isSearch=url.pathname.endsWith('/search'),q=(url.searchParams.get('q')||'').trim(),id=url.searchParams.get('id')||'',page=Number(url.searchParams.get('page')||1);
 if(isSearch?(q.length<3||q.length>120||!Number.isInteger(page)||page<1||page>1000):!/^\d{1,20}$/.test(id))return json({error:'Invalid Jamendo request.'},400);
 try{return json(await upstream(HOST+'/jamendo/'+(isSearch?'search?q='+encodeURIComponent(q)+'&page='+page:'stream?id='+id),10000));}catch{return json({error:'Jamendo is unavailable. Other sources can still respond.'},503);}
 }
 if(url.pathname==='/api/audius/stream'){
 const id=url.searchParams.get('id')||'';if(!/^[A-Za-z0-9_-]{1,100}$/.test(id))return json({error:'Invalid Audius ID.'},400);
 try{return json({url:audiusAudio(await upstream(AUDIUS_BASE+'/tracks/'+encodeURIComponent(id)+'?app_name=PlayMusic',12000))});}catch{return json({error:'This Audius track cannot be streamed right now. Try another version.'},503);}
 }
 if(url.pathname==='/api/audius/search'){
 const q=(url.searchParams.get('q')||'').trim(),page=Number(url.searchParams.get('page')||1);
 if(q.length<3||q.length>120||!Number.isInteger(page)||page<1||page>1000)return json({error:'Invalid search.'},400);
 try{return json(audiusResults(await upstream(AUDIUS_BASE+'/tracks/search?query='+encodeURIComponent(q)+'&limit=20&offset='+((page-1)*20)+'&app_name=PlayMusic',14000),page));}catch{return json({error:'Audius is unavailable. Other sources can still respond.'},503);}
 }
 if(url.pathname==='/api/youtube/search'){
 const q=(url.searchParams.get('q')||'').trim();if(q.length<3||q.length>120)return json({error:'Enter 3–120 characters.'},400);
 try{return json(await upstream(HOST+'/youtube/search?q='+encodeURIComponent(q),24000));}catch{return json({error:'YouTube search is unavailable. Try again shortly.'},503);}
 }
 if(url.pathname==='/api/catalog'){
 const p=url.searchParams,kind=p.get('kind'),q=(p.get('q')||'').trim(),id=p.get('id')||'',page=Number(p.get('page')||0);let path;
 const sort=p.get('sort')||'popularity';if(!['popularity','latest','alphabetical'].includes(sort))return json({error:'Invalid sort.'},400);
 if(!Number.isInteger(page)||page<0||page>10000)return json({error:'Invalid page.'},400);
 if(['artist-search','playlist-search'].includes(kind)){if(q.length<2||q.length>120)return json({error:'Enter 2–120 characters.'},400);path='/search/'+(kind==='artist-search'?'artists':'playlists')+'?query='+encodeURIComponent(q)+'&limit=30&page='+(page+1);}
 else if(['artist','playlist'].includes(kind)){if(!/^[0-9]{1,20}$/.test(id))return json({error:'Invalid catalog ID.'},400);path=kind==='artist'?'/artists/'+id+'/songs?page='+page+'&sortBy='+sort+'&sortOrder='+(sort==='alphabetical'?'asc':'desc'):'/playlists?id='+id+'&page='+page+'&limit=30';}
 else return json({error:'Invalid catalog request.'},400);
 try{return json(await upstream(HOST+path,15000));}catch{return json({error:'This collection is taking too long. Tap Retry.'},503);}
 }
 if(url.pathname==='/api/search'){
  if(request.method!=='GET')return json({error:'Method not allowed'},405);
  const query=(url.searchParams.get('q')||'').trim();if(query.length<3||query.length>120)return json({error:'Search using 3–120 characters.'},400);
  const page=Number(url.searchParams.get('page')||1);if(!Number.isInteger(page)||page<1||page>1000)return json({error:'Invalid page.'},400);
  const key=query.toLocaleLowerCase().replace(/\s+/g,' ')+'|'+page,cached=searchCache.get(key);if(cached&&cached.expires>Date.now())return json(cached.data);
  if(backoffUntil>Date.now())return json({error:'Music source is busy. Please try again shortly.',retryAfter:Math.ceil((backoffUntil-Date.now())/1000)},429);
  try{const d=await upstream(HOST+'/search/songs?query='+encodeURIComponent(query)+'&limit=30&page='+page,15000);if(!d.success||!Array.isArray(d.data?.results))throw Error();const tracks=d.data.results.map(track),total=Number(d.data.total)||0,data={tracks,total,page,hasMore:total>0?page*30<total:tracks.length===30,source:'JioSaavn',fallback:false};searchCache.set(key,{expires:Date.now()+1200000,data});while(searchCache.size>32)searchCache.delete(searchCache.keys().next().value);return json(data);}
  catch(e){if(e.status===429){backoffUntil=Date.now()+30000;return json({error:'Music source is busy. Try again in 30 seconds. No 30-second previews have been substituted.',retryAfter:30},429);}return json({error:'Full-song search is temporarily unavailable. No 30-second previews have been substituted. Your saved songs remain available.'},503);}

 }
 if(url.pathname==='/api/stream'){
  const id=url.searchParams.get('id')||'';if(!/^[\w-]{1,50}$/.test(id))return json({error:'Invalid song ID.'},400);
  const cached=streamCache.get(id);if(url.searchParams.get('refresh')!=='1'&&cached?.until>Date.now())return json({url:cached.url});
  try{const d=await upstream(HOST+'/songs/'+encodeURIComponent(id));const hint=streamHints(d.data?.[0]||{});if(!hint.streamUrl)throw Error();streamCache.set(id,{url:hint.streamUrl,until:hint.streamExpiresAt});while(streamCache.size>64)streamCache.delete(streamCache.keys().next().value);return json({url:hint.streamUrl});}catch{return json({error:'This song cannot be streamed right now. Tap Retry.'},503);}
 }
 if(url.pathname.startsWith('/api/'))return json({error:'Not found'},404);
 if(!['GET','HEAD'].includes(request.method))return new Response('Method not allowed',{status:405});const file=SITE_ASSETS[url.pathname==='/'?'/index.html':url.pathname];if(!file)return new Response('Not found',{status:404});return new Response(request.method==='HEAD'?null:Uint8Array.from(atob(file.data),c=>c.charCodeAt(0)),{headers:{'Content-Type':file.type,'Cache-Control':'no-cache','X-Content-Type-Options':'nosniff','Referrer-Policy':'no-referrer'}});
 }catch{return json({error:'The request could not be completed. Please try again.'},500);}}};
export {track,safeUrl};
