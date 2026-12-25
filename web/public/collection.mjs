import {cleanCover} from './personal.mjs';
export const trackKey=t=>`${t.source}:${t.id}`;
const bounded=(s,n)=>typeof s==='string'&&s.length<=n;
function url(value,hosts){if(!value)return null;try{const u=new URL(value);return u.protocol==='https:'&&hosts.some(h=>u.hostname===h||u.hostname.endsWith('.'+h))?u.href:null;}catch{return null;}}
export function cleanTrack(t){
 if(!t||!['saavn','preview','local','youtube','audius','jamendo'].includes(t.source)||!bounded(t.id,100)||!t.id||!bounded(t.title,500)||!bounded(t.artist,500))throw Error('The backup contains an invalid song.');
 if(t.source==='saavn'&&!/^[\w-]{1,50}$/.test(t.id))throw Error('Invalid catalog song ID.');
 if(t.source==='audius'&&!/^[A-Za-z0-9_-]{1,100}$/.test(t.id))throw Error('Invalid Audius track ID.');
 if(t.source==='jamendo'&&!/^\d{1,20}$/.test(t.id))throw Error('Invalid Jamendo track ID.');
 if(t.source==='youtube'&&!/^[A-Za-z0-9_-]{11}$/.test(t.id))throw Error('Invalid YouTube video ID.');
 const result={id:t.id,source:t.source,title:t.title,artist:t.artist,album:bounded(t.album,500)?t.album:'',duration:Number.isFinite(t.duration)&&t.duration>=0&&t.duration<86400?t.duration:0,image:url(t.image,['saavncdn.com','mzstatic.com','i.ytimg.com','jamendo.com','jamendo.net'])};
 if(t.source==='preview'){result.preview=url(t.preview,['itunes.apple.com','mzstatic.com']);if(!result.preview)throw Error('Unrecognised preview source in backup.');}
 return result;
}
export function uniqueTracks(tracks,max=1000){if(!Array.isArray(tracks)||tracks.length>max)throw Error('Too many songs in the backup.');const map=new Map();for(const t of tracks){const cleaned=cleanTrack(t);map.set(trackKey(cleaned),cleaned);}return [...map.values()];}
export function remember(history,t){return [t,...history.filter(x=>trackKey(x)!==trackKey(t))].slice(0,50);}
export function parseBackup(text){if(typeof text!=='string'||text.length>4*1024*1024)throw Error('Choose a Row Music backup smaller than 4 MB.');let data;try{data=JSON.parse(text);}catch{throw Error('This is not a valid JSON backup.');}if(data?.app!=='mehfil'||data.version!==1||!Array.isArray(data.playlists)||data.playlists.length>100)throw Error('Choose a supported Row Music backup.');
 const playlists=data.playlists.map(p=>{if(!p||!bounded(p.id,100)||!p.id||!bounded(p.name,80)||!p.name.trim())throw Error('Invalid playlist in backup.');return {id:p.id,name:p.name.trim(),cover:cleanCover(p.cover),tracks:uniqueTracks(p.tracks)};});if(new Set(playlists.map(p=>p.id)).size!==playlists.length)throw Error('Repeated playlist IDs in backup.');
 return {favourites:uniqueTracks(data.favourites),queue:uniqueTracks(data.queue),history:uniqueTracks(data.history,50),playlists};
}
export function mergeCollection(existing,incoming){const merge=(a,b,max=1000)=>{const map=new Map([...a,...b].map(t=>[trackKey(t),t]));if(map.size>max)throw Error('Merged collection exceeds the song limit.');return [...map.values()];};const playlists=existing.playlists.map(p=>({...p,tracks:[...p.tracks]}));for(const p of incoming.playlists){const found=playlists.find(x=>x.id===p.id);if(found){found.tracks=merge(found.tracks,p.tracks);if(!found.cover&&p.cover)found.cover=p.cover;}else playlists.push(p);}if(playlists.length>100)throw Error('At most 100 playlists are supported.');return{favourites:merge(existing.favourites,incoming.favourites),queue:merge(existing.queue,incoming.queue),history:merge(existing.history,incoming.history).slice(0,50),playlists};}
export function makeBackup(collection){return JSON.stringify({app:'mehfil',version:1,exportedAt:new Date().toISOString(),...collection},null,2);}
