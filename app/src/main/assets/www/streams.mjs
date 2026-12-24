export const STREAM_TTL=10*60*1000;
export function safeStream(value){try{const u=new URL(value);return u.protocol==='https:'&&!u.username&&!u.password&&(!u.port||u.port==='443')&&(u.hostname==='saavncdn.com'||u.hostname.endsWith('.saavncdn.com'))?u.href:null;}catch{return null;}}
export function streamHints(song,now=Date.now()){
 const best=(song.downloadUrl||[]).filter(s=>safeStream(s.url)).sort((a,b)=>(parseInt(b.quality)||0)-(parseInt(a.quality)||0))[0];
 return best?{streamUrl:safeStream(best.url),streamExpiresAt:now+STREAM_TTL,streamOptions:(song.downloadUrl||[]).filter(s=>safeStream(s.url)).map(s=>({quality:parseInt(s.quality)||0,url:safeStream(s.url)}))}:{};
}
export function freshHint(track,now=Date.now()){return track?.source==='saavn'&&track.streamExpiresAt>now&&track.streamExpiresAt<=now+STREAM_TTL? safeStream(track.streamUrl):null;}
export class StreamResolver{
 constructor(load,{clock=()=>Date.now()}={}){this.load=load;this.clock=clock;this.cache=new Map();this.pending=new Map();this.active=new Map();}
 async resolve(track,force=false){
  const id=String(track.id),now=this.clock(),cached=this.cache.get(id);if(!force){if(this.pending.has(id))return this.pending.get(id);if(cached?.until>now)return cached.url;const hint=freshHint(track,now);if(hint){this.cache.set(id,{url:hint,until:track.streamExpiresAt});return hint;}if(this.pending.has(id))return this.pending.get(id);}
  const token={};this.active.set(id,token);if(force)this.cache.delete(id);
  const task=(async()=>{const data=await this.load(id,force);const url=safeStream(data.url);if(!url)throw Error('Invalid audio stream.');if(this.active.get(id)===token)this.cache.set(id,{url,until:this.clock()+STREAM_TTL});while(this.cache.size>64)this.cache.delete(this.cache.keys().next().value);return url;})();
  this.pending.set(id,task);try{return await task;}finally{if(this.pending.get(id)===task)this.pending.delete(id);if(this.active.get(id)===token)this.active.delete(id);}
 }
}
