const HOST='https://play-music-catalog-lakhan455.onrender.com/api';
const headers={'Content-Type':'application/json','Cache-Control':'no-store'};
function json(data,status=200){return Response.json(data,{status,headers});}
function safeUrl(value){try{const u=new URL(value);return u.protocol==='https:'?u.href:null;}catch{return null;}}
function track(s){return{id:String(s.id),title:String(s.name||'Unknown song'),artist:(s.artists?.primary||[]).map(a=>a.name).join(', ')||'Unknown artist',album:String(s.album?.name||''),duration:Number(s.duration)||0,image:safeUrl(s.image?.at(-1)?.url),source:'saavn'};}
const searchCache=new Map();let backoffUntil=0;
async function upstream(url,timeout=12000){const response=await fetch(url,{headers:{'User-Agent':'PlayMusic/1.6','Accept':'application/json'},signal:AbortSignal.timeout(timeout),redirect:'manual'});if(!response.ok){const error=Error('Provider unavailable');error.status=response.status;throw error;}return response.json();}
export default {async fetch(request){const url=new URL(request.url);try{
 if(url.pathname==='/api/search'){
  if(request.method!=='GET')return json({error:'Method not allowed'},405);
  const query=(url.searchParams.get('q')||'').trim();if(query.length<3||query.length>120)return json({error:'Search using 3–120 characters.'},400);
  const page=Number(url.searchParams.get('page')||1);if(!Number.isInteger(page)||page<1||page>1000)return json({error:'Invalid page.'},400);
  const key=query.toLocaleLowerCase().replace(/\s+/g,' ')+'|'+page,cached=searchCache.get(key);if(cached&&cached.expires>Date.now())return json(cached.data);
  if(backoffUntil>Date.now())return json({error:'Music source is busy. Please try again shortly.',retryAfter:Math.ceil((backoffUntil-Date.now())/1000)},429);
  try{const d=await upstream(HOST+'/search/songs?query='+encodeURIComponent(query)+'&limit=30&page='+page,70000);if(!d.success||!Array.isArray(d.data?.results))throw Error();const tracks=d.data.results.map(track),total=Number(d.data.total)||0,data={tracks,total,page,hasMore:total>0?page*30<total:tracks.length===30,source:'JioSaavn',fallback:false};searchCache.set(key,{expires:Date.now()+1200000,data});while(searchCache.size>32)searchCache.delete(searchCache.keys().next().value);return json(data);}
  catch(e){if(e.status===429){backoffUntil=Date.now()+30000;return json({error:'Music source is busy. Try again in 30 seconds. No 30-second previews have been substituted.',retryAfter:30},429);}return json({error:'Full-song search is temporarily unavailable. No 30-second previews have been substituted. Your saved songs remain available.'},503);}

 }
 if(url.pathname==='/api/stream'){
  const id=url.searchParams.get('id')||'';if(!/^[\w-]{1,50}$/.test(id))return json({error:'Invalid song ID.'},400);
  try{const d=await upstream(HOST+'/songs/'+encodeURIComponent(id));const s=d.data?.[0];const streams=(s?.downloadUrl||[]).filter(x=>{try{const u=new URL(x.url);return u.protocol==='https:'&&(u.hostname==='saavncdn.com'||u.hostname.endsWith('.saavncdn.com'));}catch{return false;}}).sort((a,b)=>(parseInt(b.quality)||0)-(parseInt(a.quality)||0));if(!streams.length)throw Error();return json({url:streams[0].url,quality:streams[0].quality});}catch{return json({error:'This song cannot be streamed right now. Try again later or import your audio.'},503);}
 }
 if(url.pathname.startsWith('/api/'))return json({error:'Not found'},404);
 if(!['GET','HEAD'].includes(request.method))return new Response('Method not allowed',{status:405});const file=SITE_ASSETS[url.pathname==='/'?'/index.html':url.pathname];if(!file)return new Response('Not found',{status:404});return new Response(request.method==='HEAD'?null:Uint8Array.from(atob(file.data),c=>c.charCodeAt(0)),{headers:{'Content-Type':file.type,'Cache-Control':'no-cache','X-Content-Type-Options':'nosniff','Referrer-Policy':'no-referrer'}});
 }catch{return json({error:'The request could not be completed. Please try again.'},500);}}};
export {track,safeUrl};
