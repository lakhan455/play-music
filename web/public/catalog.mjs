import {streamHints,freshHint,safeStream} from './streams.mjs';
import {cleanTrack} from './collection.mjs';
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

const PAGE_FRESH_MS=5*60*1000,PAGE_SAVED_MS=24*60*60*1000,PAGE_CACHE_KEY='row-music-collection-pages-v1';
function safePage(data,now){
 if(!data||!Array.isArray(data.tracks)||data.tracks.length>100)throw Error('Invalid saved collection');
 const tracks=data.tracks.map(t=>{const clean=cleanTrack(t);if(clean.source!=='saavn')throw Error('Invalid collection source');const hint=freshHint(t,now);if(hint){clean.streamUrl=hint;clean.streamExpiresAt=t.streamExpiresAt;clean.streamOptions=(t.streamOptions||[]).filter(v=>safeStream(v.url)&&Number(v.quality)>0&&Number(v.quality)<=512).slice(0,10);}return clean;});
 return {tracks,total:Math.max(0,Math.min(10000000,Number(data.total)||0)),more:!!data.more};
}
async function awaitPage(promise,signal){if(!signal)return promise;if(signal.aborted)throw new DOMException('Cancelled','AbortError');let abort;const cancelled=new Promise((_,reject)=>{abort=()=>reject(new DOMException('Cancelled','AbortError'));signal.addEventListener('abort',abort,{once:true});});try{return await Promise.race([promise,cancelled]);}finally{signal.removeEventListener('abort',abort);}}
// Shared public metadata work survives a cancelled Home render, but never an account switch.
export class CollectionPages{
 constructor({storage=null,fetcher=(...a)=>fetch(...a),clock=()=>Date.now()}={}){this.storage=storage;this.fetcher=fetcher;this.clock=clock;this.pages=new Map();this.pending=new Map();this.epoch=0;this.reload();}
 reload(){++this.epoch;for(const p of this.pending.values())p.controller.abort();this.pending.clear();this.pages.clear();const now=this.clock();try{const text=this.storage?.getItem(PAGE_CACHE_KEY);if(!text||text.length>512000)return;for(const [url,e] of JSON.parse(text).slice(-16)){const u=new URL(url,'https://cache.invalid'),kind=u.searchParams.get('kind'),id=u.searchParams.get('id'),page=Number(u.searchParams.get('page')),sort=u.searchParams.get('sort')||'popularity';if(!['artist','playlist'].includes(kind)||!/^\d{1,20}$/.test(id||'')||!Number.isInteger(page)||page<0||page>10000||!['latest','popularity','alphabetical'].includes(sort)||catalogPath(kind,{id,page,sort})!==url||!(e.at<=now&&e.at>now-PAGE_SAVED_MS))continue;this.pages.set(url,{at:e.at,until:Math.min(Number(e.until)||0,e.at+PAGE_FRESH_MS),data:safePage(e.data,now)});}}catch{this.pages.clear();}}
 key(item,page){return catalogPath(item.kind,{id:item.id,page,sort:item.sort||'popularity'});}
 peek(item,page=0,allowStale=false){const url=this.key(item,page),e=this.pages.get(url),now=this.clock();if(!e||e.at<=now-PAGE_SAVED_MS){this.pages.delete(url);return null;}if(!allowStale&&e.until<=now)return null;return {...e.data,stale:e.until<=now};}
 delete(url){const e=this.pages.get(url);if(e)e.until=0;}
 save(url,data){const at=this.clock();this.pages.delete(url);this.pages.set(url,{at,until:at+PAGE_FRESH_MS,data});while(this.pages.size>16)this.pages.delete(this.pages.keys().next().value);let text=JSON.stringify([...this.pages]);while(text.length>512000&&this.pages.size){this.pages.delete(this.pages.keys().next().value);text=JSON.stringify([...this.pages]);}try{this.storage?.setItem(PAGE_CACHE_KEY,text);}catch{}}
 async load(item,page=0,signal){
  if(signal?.aborted)throw new DOMException('Cancelled','AbortError');const saved=this.peek(item,page);if(saved)return saved;
  const url=this.key(item,page);let task=this.pending.get(url);
  if(!task){const controller=new AbortController(),epoch=this.epoch;const promise=boundedJson(url,{signal:controller.signal,fetcher:this.fetcher}).then(raw=>{if(epoch!==this.epoch)throw new DOMException('Cancelled','AbortError');const d=raw.data;if(!d||!Array.isArray(d.songs))throw Error('The source did not return a song list.');const tracks=d.songs.map(s=>({...mapSong(s),...streamHints(s,this.clock())})),total=Number(d.total||d.songCount)||0;const data=safePage({tracks,total,more:tracks.length>0&&(total?page*(item.kind==='artist'?10:30)+tracks.length<total:tracks.length>=(item.kind==='artist'?10:30))},this.clock());this.save(url,data);return {...data,stale:false};}).finally(()=>{if(this.pending.get(url)?.promise===promise)this.pending.delete(url);});task={controller,promise};this.pending.set(url,task);}
  try{return await awaitPage(task.promise,signal);}catch(e){if(e.name==='AbortError')throw e;const fallback=this.peek(item,page,true);if(fallback)return {...fallback,stale:true};throw e;}
 }
}
