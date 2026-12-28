import {parseBackup,makeBackup,mergeCollection} from './collection.mjs';
import {cleanPreferences} from './experience.mjs';
const personal=new Set(['mehfil-favourites','mehfil-queue','mehfil-history','mehfil-playlists','mehfil-last-session','play-music-artists','play-music-language','play-music-sort','play-music-layout','play-music-skipped','play-music-recent-searches','play-music-home-mix','play-music-latest-mix','play-music-onboarding','row-music-collection-pages-v1']);
// Audio files and provider caches remain device-wide. Never silently claim a legacy collection.
export class AccountStorage {
 constructor(storage){this.storage=storage;this.account=null;this.generation=0;}
 select(id){const next=id?String(id):null;if(next!==this.account){this.account=next;this.generation++;}}
 key(k){return personal.has(k)?'play-music-account:'+encodeURIComponent(this.account||'signed-out')+':'+k:k;}
 getItem(k){return this.storage.getItem(this.key(k));}
 setItem(k,v){this.storage.setItem(this.key(k),v);}
 removeItem(k){this.storage.removeItem(this.key(k));}
 legacy(){return [...personal].some(k=>this.storage.getItem(k)!==null);}
 importLegacy(){
  if(!this.account)throw Error('Sign in first.');const marker='play-music-legacy-owner',owner=this.storage.getItem(marker);
  if(owner&&owner!==this.account)throw Error('The old collection was already assigned to another account.');if(owner===this.account)throw Error('The old collection has already been imported.');
  const fields=['favourites','queue','history','playlists'];const collection=reader=>parseBackup(JSON.stringify({app:'mehfil',version:1,...Object.fromEntries(fields.map(k=>[k,JSON.parse(reader('mehfil-'+k)||'[]')]))}));
  const merged=mergeCollection(collection(k=>this.getItem(k)),collection(k=>this.storage.getItem(k)));
  const entries=fields.map(k=>['mehfil-'+k,JSON.stringify(merged[k])]);
  for(const k of personal)if(!k.startsWith('mehfil-')&&this.getItem(k)===null&&this.storage.getItem(k)!==null)entries.push([k,this.storage.getItem(k)]);
  const before=entries.map(([k])=>[k,this.getItem(k)]);try{for(const [k,v]of entries)this.setItem(k,v);this.storage.setItem(marker,this.account);}catch(e){for(const [k,v]of before){if(v===null)this.removeItem(k);else this.setItem(k,v);}throw e;}return entries.length;
 }

}
export function syncSnapshot(collection,preferences){const clean=parseBackup(makeBackup(collection));const remote={...clean,queue:[],history:[],favourites:clean.favourites.filter(t=>t.source!=='local'),playlists:clean.playlists.map(p=>({...p,cover:null,tracks:p.tracks.filter(t=>t.source!=='local')}))};return {app:'mehfil',version:1,...remote,preferences:cleanPreferences(preferences)};}
export function mergeSnapshot(local,remote){const incoming=parseBackup(JSON.stringify(remote));return {collection:mergeCollection(local,incoming),preferences:cleanPreferences(remote.preferences)};}
