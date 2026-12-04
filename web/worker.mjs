const HOST='https://saavn.sumit.co/api';
const headers={'Content-Type':'application/json','Cache-Control':'no-store'};
function json(data,status=200){return Response.json(data,{status,headers});}
function safeUrl(value){try{const u=new URL(value);return u.protocol==='https:'?u.href:null;}catch{return null;}}
function track(s){return{id:String(s.id),title:String(s.name||'Unknown song'),artist:(s.artists?.primary||[]).map(a=>a.name).join(', ')||'Unknown artist',album:String(s.album?.name||''),duration:Number(s.duration)||0,image:safeUrl(s.image?.at(-1)?.url),source:'saavn'};}
async function upstream(url){const response=await fetch(url,{headers:{'User-Agent':'Mehfil/1.0','Accept':'application/json'},signal:AbortSignal.timeout(12000),redirect:'manual'});if(!response.ok)throw Error('Provider unavailable');return response.json();}
export default {async fetch(request){const url=new URL(request.url);try{
 if(url.pathname==='/api/search'){
  if(request.method!=='GET')return json({error:'Method not allowed'},405);
  const query=(url.searchParams.get('q')||'').trim();if(query.length<2||query.length>120)return json({error:'Search using 2–120 characters.'},400);
  try{const d=await upstream(HOST+'/search/songs?query='+encodeURIComponent(query)+'&limit=24');if(!d.success||!Array.isArray(d.data?.results))throw Error();return json({tracks:d.data.results.map(track),source:'JioSaavn · unofficial connection',fallback:false});}
  catch{try{const d=await upstream('https://itunes.apple.com/search?entity=song&country=IN&limit=24&term='+encodeURIComponent(query));return json({tracks:(d.results||[]).filter(s=>safeUrl(s.previewUrl)).map(s=>({id:String(s.trackId),title:s.trackName,artist:s.artistName,album:s.collectionName,duration:30,image:safeUrl(s.artworkUrl100),preview:safeUrl(s.previewUrl),source:'preview'})),source:'Apple previews · approximately 30 seconds, not full tracks',fallback:true});}catch{return json({error:'Music search is unavailable right now. Try again later, open a YouTube link, or import your own audio.'},503);}}
 }
 if(url.pathname==='/api/stream'){
  const id=url.searchParams.get('id')||'';if(!/^[\w-]{1,50}$/.test(id))return json({error:'Invalid song ID.'},400);
  try{const d=await upstream(HOST+'/songs/'+encodeURIComponent(id));const s=d.data?.[0];const streams=(s?.downloadUrl||[]).filter(x=>safeUrl(x.url)).sort((a,b)=>(parseInt(b.quality)||0)-(parseInt(a.quality)||0));if(!streams.length)throw Error();return json({url:streams[0].url,quality:streams[0].quality});}catch{return json({error:'This song cannot be streamed right now. Try again or use its YouTube link.'},503);}
 }
 if(url.pathname.startsWith('/api/'))return json({error:'Not found'},404);
 if(!['GET','HEAD'].includes(request.method))return new Response('Method not allowed',{status:405});const file=SITE_ASSETS[url.pathname==='/'?'/index.html':url.pathname];if(!file)return new Response('Not found',{status:404});return new Response(request.method==='HEAD'?null:Uint8Array.from(atob(file.data),c=>c.charCodeAt(0)),{headers:{'Content-Type':file.type,'Cache-Control':'no-cache','X-Content-Type-Options':'nosniff','Referrer-Policy':'no-referrer'}});
 }catch{return json({error:'The request could not be completed. Please try again.'},500);}}};
export {track,safeUrl};
