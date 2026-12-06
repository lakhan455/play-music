import {streamHints} from './streams.mjs';
export function mapSong(s){return {id:String(s.id),title:String(s.name||s.title||'Unknown song'),artist:(s.artists?.primary||[]).map(a=>a.name).join(', ')||s.artist||'Unknown artist',album:String(s.album?.name||''),duration:Number(s.duration)||0,image:s.image?.at?.(-1)?.url||null,source:'saavn',...streamHints(s)};}
export function mapArtist(a){return {id:String(a.id),name:String(a.name),image:a.image?.at?.(-1)?.url||null};}
export function cleanArtists(value){if(!Array.isArray(value))return[];return value.filter(a=>a&&/^\d{1,20}$/.test(String(a.id))&&typeof a.name==='string').slice(0,60).map(a=>({...a,name:a.name.slice(0,120)}));}
export async function boundedJson(url,{timeout=18000,signal,fetcher=fetch}={}){
 const controller=new AbortController();let timer;
 const onAbort=()=>controller.abort();if(signal?.aborted)throw new DOMException('Cancelled','AbortError');signal?.addEventListener('abort',onAbort,{once:true});
 const cancelled=new Promise((_,reject)=>controller.signal.addEventListener('abort',()=>reject(new DOMException('Cancelled','AbortError')),{once:true}));
 try{return await Promise.race([(async()=>{const r=await fetcher(url,{signal:controller.signal});const d=await r.json();if(!r.ok||d.success===false)throw Error(d.error?.message||d.error||'Music source is unavailable. Tap Retry.');return d;})(),new Promise((_,reject)=>{timer=setTimeout(()=>{reject(Error('The music source took too long. Tap Retry.'));controller.abort();},timeout);}),cancelled]);}
 finally{clearTimeout(timer);signal?.removeEventListener('abort',onAbort);}
}
export function catalogPath(kind,{id,q,page=0,sort='popularity'}={}){const params=new URLSearchParams({kind,page:String(page)});if(kind==='artist')params.set('sort',sort);if(id)params.set('id',id);if(q)params.set('q',q);return '/api/catalog?'+params;}
