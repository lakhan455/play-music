import { execFile } from 'node:child_process'
import { fileURLToPath } from 'node:url'
import type { OpenAPIHono } from '@hono/zod-openapi'
const python = fileURLToPath(new URL('../.youtube-venv/bin/python', import.meta.url))
const TTL=20*60*1000, cache=new Map<string,{expires:number;tracks:unknown[]}>()
let active=false, blockedUntil=0
export const youtubeStatus={state:'untested',checkedAt:null as string|null,message:'Live playback has not been verified.'}
export function videoId(value:string){return /^[A-Za-z0-9_-]{11}$/.test(value)}
export function audioURL(value:unknown){try{const u=new URL(String(value));return u.protocol==='https:'&&u.hostname.endsWith('.googlevideo.com')&&!u.username&&!u.password&&(!u.port||u.port==='443')?u.href:null}catch{return null}}
export function mapVideos(data:{entries?:Record<string,unknown>[]}){
 return(data.entries||[]).filter(x=>videoId(String(x.id))&&x.live_status!=='is_live'&&Number(x.duration)>30&&Number(x.duration)<7200).map(x=>({id:String(x.id),source:'youtube',title:String(x.title||'YouTube song').slice(0,500),artist:String(x.uploader||x.channel||'YouTube').slice(0,500),album:'YouTube',duration:Number(x.duration),image:'https://i.ytimg.com/vi/'+x.id+'/hqdefault.jpg'}))
}
function extract(target:string,flat:boolean):Promise<Record<string,unknown>>{
 if(active)return Promise.reject(Error('busy'))
 if(blockedUntil>Date.now())return Promise.reject(Error('cooldown'))
 active=true
 const args=['-m','yt_dlp','--ignore-config','--compat-options','no-certifi','--no-cache-dir','--skip-download','--dump-single-json','--socket-timeout','7','--retries','0','--extractor-retries','0','--js-runtimes','node',...(flat?['--flat-playlist']:['--no-playlist','-f','bestaudio[ext=m4a]/bestaudio']),'--',target]
 return new Promise((resolve,reject)=>execFile(python,args,{timeout:22000,maxBuffer:3*1024*1024,killSignal:'SIGKILL'},(error,stdout,stderr)=>{
  active=false;youtubeStatus.checkedAt=new Date().toISOString()
  if(error){youtubeStatus.state='unavailable';youtubeStatus.message=error.code==='ENOENT'?'Extractor is not installed.':/bot|sign in|403|429|confirm/i.test(stderr)?'YouTube refused automated access from this server.':'YouTube extraction failed or timed out.';blockedUntil=Date.now()+60000;reject(Error(youtubeStatus.message));return}
  try{resolve(JSON.parse(stdout))}catch{reject(Error('Invalid extractor response.'))}
 }))
}
export function registerYoutube(app:OpenAPIHono){
 app.get('/api/youtube/status',c=>c.json({...youtubeStatus,streamingVerified:false}))
 app.get('/api/youtube/search',async c=>{
  const q=(c.req.query('q')||'').trim();if(q.length<3||q.length>120)return c.json({error:'Search using 3–120 characters.'},400)
  const key=q.toLocaleLowerCase().replace(/\s+/g,' '),saved=cache.get(key)
  if(saved&&saved.expires>Date.now())return c.json({tracks:saved.tracks,source:'YouTube',cached:true})
  try{const data=await extract('ytsearch8:'+q,true),tracks=mapVideos(data);if(tracks.length){cache.set(key,{expires:Date.now()+TTL,tracks});while(cache.size>32)cache.delete(cache.keys().next().value!)}youtubeStatus.state='search_available';youtubeStatus.message='Search is available; this does not verify audio playback.';return c.json({tracks,source:'YouTube',cached:false})}
  catch(e){return c.json({error:(e as Error).message,source:'YouTube',retryAfter:60},503)}
 })
 app.get('/api/youtube/stream',async c=>{
  const id=c.req.query('id')||'';if(!videoId(id))return c.json({error:'Invalid YouTube video ID.'},400)
  try{const data=await extract('https://www.youtube.com/watch?v='+id,false),url=audioURL(data.url);if(!url)throw Error('No supported direct audio stream was returned.');const probe=await fetch(url,{headers:{Range:'bytes=0-1023'},redirect:'error',signal:AbortSignal.timeout(8000)});await probe.body?.cancel();if(!probe.ok){youtubeStatus.state='audio_unavailable';youtubeStatus.message='YouTube audio CDN returned HTTP '+probe.status;throw Error(youtubeStatus.message)}youtubeStatus.state='stream_resolved';youtubeStatus.message='Audio is reachable from the server; the client network still needs verification.';return c.json({url,duration:Number(data.duration)||0,source:'YouTube',mime:data.ext==='m4a'?'audio/mp4':'audio/webm'})}
  catch(e){return c.json({error:(e as Error).message,source:'YouTube',retryAfter:60},503)}
 })
}
