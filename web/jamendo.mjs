// Server-side metadata adapter. No audio URLs are exposed or fetched.
const API='https://api.jamendo.com/v3.0/tracks/';
const LIMIT=20,MAX_BODY=1024*1024;
export class JamendoError extends Error {constructor(message,status=503,retryAfter=0){super(message);this.status=status;this.retryAfter=retryAfter;}}
const pageLink=id=>'https://www.jamendo.com/track/'+id;
const imageUrl=value=>{try{const u=new URL(value);return u.protocol==='https:'&&!u.username&&!u.password&&(!u.port||u.port==='443')&&['jamendo.com','jamendo.net'].some(h=>u.hostname===h||u.hostname.endsWith('.'+h))?u.href:null;}catch{return null;}};
export function jamendoTrack(row){
 if(!row||!/^\d{1,20}$/.test(String(row.id))||typeof row.name!=='string'||!row.name.trim()||typeof row.artist_name!=='string'||!row.artist_name.trim())return null;
 const id=String(row.id);return {id,source:'jamendo',title:row.name.trim().slice(0,300),artist:row.artist_name.trim().slice(0,300),album:String(row.album_name||'').slice(0,300),duration:Number.isFinite(Number(row.duration))?Math.max(0,Number(row.duration)):0,image:imageUrl(row.image),attribution:{provider:'Jamendo',artist:row.artist_name.trim().slice(0,300),trackUrl:pageLink(id)},playable:false,downloadAllowed:false};
}
export function jamendoRequest(clientId,query,page=1){
 if(!/^[a-zA-Z0-9_-]{6,100}$/.test(String(clientId||'')))throw new JamendoError('Jamendo is not configured.',503);
 const q=String(query||'').trim();if(q.length<3||q.length>120||!Number.isInteger(page)||page<1||page>1000)throw new JamendoError('Enter 3–120 characters and a valid page.',400);
 const u=new URL(API);for(const [key,value]of Object.entries({client_id:clientId,format:'json',search:q,type:'single albumtrack',order:'relevance',limit:LIMIT,offset:(page-1)*LIMIT}))u.searchParams.set(key,String(value));return u;
}
async function readJson(response){
 const length=Number(response.headers.get('content-length'));if(length>MAX_BODY)throw new JamendoError('Jamendo response was too large.');
 if(!response.body)throw new JamendoError('Jamendo returned an empty response.');
 const reader=response.body.getReader(),decoder=new TextDecoder();let bytes=0,text='';
 try{while(true){const {done,value}=await reader.read();if(done)break;bytes+=value.byteLength;if(bytes>MAX_BODY)throw new JamendoError('Jamendo response was too large.');text+=decoder.decode(value,{stream:true});}text+=decoder.decode();return JSON.parse(text);}finally{await reader.cancel().catch(()=>{});}
}
export function jamendoAudio(value){try{const u=new URL(value);return u.protocol==='https:'&&!u.username&&!u.password&&(!u.port||u.port==='443')&&(u.hostname==='storage.jamendo.com'||u.hostname.endsWith('.storage.jamendo.com'))?u.href:null;}catch{return null;}}
export function jamendoLicense(value){try{const u=new URL(value);if(!['https:','http:'].includes(u.protocol)||u.hostname!=='creativecommons.org'||u.username||u.password||u.port||!/^\/licenses\/(by|by-sa|by-nc|by-nc-sa|by-nd|by-nc-nd)\/[1-4]\.0\/?$/.test(u.pathname))return null;return 'https://creativecommons.org'+u.pathname;}catch{return null;}}
export function jamendoStreamingTrack(row){const track=jamendoTrack(row),licenseUrl=jamendoLicense(row?.license_ccurl);return track&&licenseUrl&&jamendoAudio(row.audio)?{...track,playable:true,licenseUrl,trackUrl:track.attribution.trackUrl}:null;}
export function createJamendoMetadata({enabled=false,streaming=false,clientId='',fetcher=globalThis.fetch,timeout=8000,clock=Date.now}={}){
 let cooldown=0;
 async function request(url,{signal}={}){
  // Explicit opt-in only after the owner has confirmed applicable API usage terms.
  if(enabled!==true)throw new JamendoError('Jamendo integration is not enabled.',503);
  if(signal?.aborted)throw new DOMException('Cancelled','AbortError');
  if(cooldown>clock())throw new JamendoError('Jamendo is busy. Try again shortly.',429,Math.ceil((cooldown-clock())/1000));
  const controller=new AbortController();const abort=()=>controller.abort();signal?.addEventListener('abort',abort,{once:true});let timer;
  try{
   const cancelled=new Promise((_,reject)=>controller.signal.addEventListener('abort',()=>reject(signal?.aborted?new DOMException('Cancelled','AbortError'):new JamendoError('Jamendo search took too long.')),{once:true}));
   const work=(async()=>{const response=await fetcher(url.href,{signal:controller.signal,redirect:'error',headers:{Accept:'application/json'}});
    if(response.status===429){const delay=Number(response.headers.get('retry-after'));const seconds=Number.isFinite(delay)&&delay>0?Math.min(120,Math.ceil(delay)):30;cooldown=clock()+seconds*1000;throw new JamendoError('Jamendo is busy. Try again shortly.',429,seconds);}
    if(!response.ok)throw new JamendoError('Jamendo search is unavailable.');
    const payload=await readJson(response);if(payload.headers?.status!=='success'||Number(payload.headers?.code)!==0||!Array.isArray(payload.results)||payload.results.length>LIMIT)throw new JamendoError('Jamendo returned an invalid search response.');
    return payload;})();
   const deadline=new Promise((_,reject)=>{timer=setTimeout(()=>{reject(new JamendoError('Jamendo search took too long.'));controller.abort();},timeout);});
   return await Promise.race([work,deadline,cancelled]);
  }catch(e){if(signal?.aborted)throw new DOMException('Cancelled','AbortError');if(e instanceof JamendoError)throw e;throw new JamendoError('Jamendo search is unavailable.');}
  finally{clearTimeout(timer);signal?.removeEventListener('abort',abort);}
 }
 return {async search(query,page=1,options={}){
  const payload=await request(jamendoRequest(clientId,query,page),options);
  const tracks=[...new Map(payload.results.map(streaming?jamendoStreamingTrack:jamendoTrack).filter(Boolean).map(t=>[t.id,t])).values()];return {tracks,page,hasMore:payload.results.length===LIMIT,source:'Jamendo',metadataOnly:!streaming};
 },async stream(id,options={}){
  if(!streaming)throw new JamendoError('Jamendo streaming is not enabled.',503);
  if(!/^\d{1,20}$/.test(String(id)))throw new JamendoError('Invalid Jamendo track.',400);
  const url=jamendoRequest(clientId,'track');url.searchParams.delete('search');url.searchParams.set('id',String(id));url.searchParams.set('audioformat','mp32');
  const payload=await request(url,options),row=payload.results.find(t=>String(t.id)===String(id)),track=jamendoStreamingTrack(row);
  if(!track)throw new JamendoError('This Jamendo track is unavailable or its license is unsupported.',404);
  return {url:jamendoAudio(row.audio),track,source:'Jamendo',downloadAllowed:false};
 }};
}
