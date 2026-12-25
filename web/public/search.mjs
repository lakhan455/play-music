import {matchesWords,queryVariants} from './matching.mjs';
import {rankTracks} from './ranking.mjs';
export const MIN_SEARCH_LENGTH=3, SEARCH_DEBOUNCE_MS=600, SEARCH_CACHE_TTL_MS=20*60*1000;
export function createSearchScheduler(run,{setTimer=setTimeout,clearTimer=clearTimeout}={}){let timer;const cancel=()=>{clearTimer(timer);timer=undefined;};const schedule=q=>{cancel();if(q.trim().length>=MIN_SEARCH_LENGTH)timer=setTimer(()=>{timer=undefined;run(q.trim());},SEARCH_DEBOUNCE_MS);};schedule.cancel=cancel;return schedule;}
export const normalizeQuery=q=>String(q||'').trim().replace(/\s+/g,' ').toLocaleLowerCase();
export function localMatches(query,lists){if(!String(query||'').trim())return[];const found=new Map();for(const list of lists)for(const t of list||[]){if(t.source==='preview')continue;if(matchesWords(query,[t.title,t.artist,t.album].join(' ')))found.set(t.source+':'+t.id,t);}return[...found.values()];}
export function mergeTracks(a,b){const map=new Map(a.map(t=>[t.source+':'+t.id,t]));for(const t of b)map.set(t.source+':'+t.id,t);return[...map.values()];}
export class SearchClient{
 constructor({fetcher=(...args)=>globalThis.fetch(...args),storage=null,clock=()=>Date.now(),timeout=18000,path='/api/search',cacheKey='play-music-search-cache-v3'}={}){this.path=path;this.cacheKey=cacheKey;this.fetcher=fetcher;this.storage=storage;this.clock=clock;this.timeout=timeout;this.controller=null;this.cooldown=0;this.cache=new Map();try{for(const [k,v]of JSON.parse(storage?.getItem(cacheKey)||'[]'))if(v.expires>clock())this.cache.set(k,v);}catch{}}
 key(q,page){return normalizeQuery(q)+'|'+page;}
 peek(q,page=1){const k=this.key(q,page),v=this.cache.get(k);if(!v||v.expires<=this.clock()){this.cache.delete(k);return null;}return {...v.data,cached:true};}
 cancel(){this.controller?.abort();this.controller=null;}
 async load(q,page=1){if(q.trim().length<MIN_SEARCH_LENGTH)throw Error('Enter at least three characters.');const cached=this.peek(q,page);if(cached)return cached;this.cancel();if(this.cooldown>this.clock())throw Error('Music source is busy. Try again in '+Math.ceil((this.cooldown-this.clock())/1000)+' seconds.');const controller=new AbortController();this.controller=controller;let timedOut=false;let rejectDeadline;const deadline=new Promise((_,reject)=>{rejectDeadline=reject;});const timer=setTimeout(()=>{timedOut=true;controller.abort();rejectDeadline(Error('Search took too long. Tap Retry.'));},this.timeout);const cancelled=new Promise((_,reject)=>controller.signal.addEventListener('abort',()=>reject(new DOMException('Cancelled','AbortError')),{once:true}));
 try{const data=await Promise.race([(async()=>{const response=await this.fetcher(this.path+'?q='+encodeURIComponent(q.trim())+'&page='+page,{signal:controller.signal});const data=await response.json();if(!response.ok){if(data.retryAfter)this.cooldown=this.clock()+Math.min(120,Math.max(1,data.retryAfter))*1000;throw Error(data.error||'Music source unavailable.');}return data;})(),deadline,cancelled]);if(controller.signal.aborted)throw new DOMException('Cancelled','AbortError');if(!Array.isArray(data.tracks))throw Error('Invalid search response.');this.cache.delete(this.key(q,page));this.cache.set(this.key(q,page),{expires:this.clock()+SEARCH_CACHE_TTL_MS,data});while(this.cache.size>16)this.cache.delete(this.cache.keys().next().value);try{this.storage?.setItem(this.cacheKey,JSON.stringify([...this.cache]));}catch{}return data;
 }catch(e){if(timedOut)throw Error('Search took too long. Try again; your saved songs are available below.');throw e;}finally{clearTimeout(timer);if(this.controller===controller)this.controller=null;}}
}

// Providers finish independently: one slow service cannot hide another's results.
export class UnifiedSearch {
 constructor(options={}){
  this.catalog=new SearchClient(options);
  this.audius=new SearchClient({...options,path:'/api/audius/search',cacheKey:'play-music-audius-search-v1',timeout:options.timeout||18000});
  this.jamendo=options.jamendo?new SearchClient({...options,path:'/api/jamendo/search',cacheKey:'row-music-jamendo-search-v1',timeout:8000}):null;
  this.youtube=new SearchClient({...options,path:'/api/youtube/search',cacheKey:'play-music-youtube-search-v1',timeout:28000});
 }
 cancel(){this.run=(this.run||0)+1;this.catalog.cancel();this.youtube.cancel();this.audius.cancel();this.jamendo?.cancel();}
 async load(q,page=1,onUpdate=()=>{}){
  this.cancel();const run=this.run;const variants=queryVariants(q);const state={aliases:variants.slice(1),tracks:[],total:0,hasMore:false,providers:{catalog:'loading',audius:'loading',...(this.jamendo?{jamendo:'loading'}:{}),youtube:page===1?'loading':'skipped'},errors:{}};
  const jobs=[['catalog',this.catalog],['audius',this.audius],...(this.jamendo?[['jamendo',this.jamendo]]:[]),...(page===1?[['youtube',this.youtube]]:[])];
  await Promise.all(jobs.map(async([name,client])=>{try{const data=await client.load(q,page);if(run!==this.run)throw new DOMException('Cancelled','AbortError');state.tracks=rankTracks(mergeTracks(state.tracks,data.tracks),q);state.providers[name]='ready';if(name==='catalog'){state.total=Number(data.total)||0;}if(name!=='youtube'){state.hasMore=state.hasMore||!!data.hasMore;}onUpdate({...state,tracks:[...state.tracks],providers:{...state.providers},errors:{...state.errors}});if(variants.length>1&&data.tracks.length<5){try{const extra=await client.load(variants[1],page);if(run!==this.run)throw new DOMException('Cancelled','AbortError');state.tracks=rankTracks(mergeTracks(state.tracks,extra.tracks),q);if(name==='catalog')state.total=Math.max(state.total,Number(extra.total)||0);if(name!=='youtube')state.hasMore=state.hasMore||!!extra.hasMore;}catch(e){if(e.name==='AbortError')throw e;state.errors[name+'Alias']=e.message;}}}catch(e){if(e.name==='AbortError')throw e;state.providers[name]='unavailable';state.errors[name]=e.message;}onUpdate({...state,tracks:[...state.tracks],providers:{...state.providers},errors:{...state.errors}});}));
  return state;
 }
}
