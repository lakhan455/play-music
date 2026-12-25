import {mergeTracks} from './search.mjs';
export const playlistCategories=[
 {id:'for-you',name:'For you'},
 {id:'chill',name:'Chill',query:'chill'}, {id:'romantic',name:'Romantic',query:'romantic hindi'},
 {id:'party',name:'Party',query:'party'}, {id:'workout',name:'Workout',query:'workout'},
 {id:'focus',name:'Focus',query:'instrumental focus'}, {id:'sad',name:'Sad',query:'sad songs'},
 {id:'hindi',name:'Hindi',query:'hindi hits'}, {id:'punjabi',name:'Punjabi',query:'punjabi'},
 {id:'english',name:'English',query:'english hits'}, {id:'tamil',name:'Tamil',query:'tamil hits'},
 {id:'telugu',name:'Telugu',query:'telugu hits'}, {id:'phonk',name:'Phonk',query:'phonk'},
 {id:'funk',name:'Funk',query:'funk'}, {id:'lofi',name:'Lo-fi',query:'lofi'},
 {id:'hiphop',name:'Hip-hop',query:'hip hop'}, {id:'classics',name:'Classics',query:'old hindi songs'}
];
export function mapPlaylist(p){const id=String(p?.id||'');if(!/^\d{1,20}$/.test(id))return null;const name=String(p.name||p.title||'Playlist').slice(0,160);const image=Array.isArray(p.image)?p.image.at(-1)?.url:p.image;const count=Number(p.songCount??p.count??p.total)||0;return{id,name,image:typeof image==='string'&&(/^(https:\/\/|portraits\/)/.test(image))?image:null,count:Math.max(0,count)};}
export function personalMixes({favourites=[],history=[],home=[],downloads=[]}){
 const eligible=t=>t&&['saavn','audius','local'].includes(t.source);
 const unique=items=>mergeTracks([],items.filter(eligible)).slice(0,60);
 return [
  {id:'daily',name:'Your Daily Mix',subtitle:'From your artists and listening',tracks:unique([...home,...favourites,...history])},
  {id:'liked',name:'Your favourites',subtitle:'Songs you saved',tracks:unique(favourites)},
  {id:'recent',name:'Back in rotation',subtitle:'From your listening history',tracks:unique(history)},
  {id:'offline',name:'Offline favourites',subtitle:'Saved on this phone',tracks:unique(downloads.filter(t=>t.source==='local'))}
 ].filter(m=>m.tracks.length);
}
/** Save a complete metadata snapshot or fail; never silently save only the first page. */
export async function playlistSnapshot(item,load,{signal,maxTracks=500}={}){
 if(item.tracks)return mergeTracks([],item.tracks).slice(0,maxTracks);
 let all=[];
 for(let page=0;page<20;page++){
  if(signal?.aborted)throw new DOMException('Cancelled','AbortError');
  const data=await load(item,page,signal);const next=mergeTracks(all,data.tracks||[]);
  if(data.total>maxTracks||next.length>maxTracks)throw Error('This playlist is too large to copy. Open it and save individual songs instead.');
  if(data.more&&next.length===all.length)throw Error('The source repeated a page. Your saved playlists were not changed.');
  all=next;
  if(!data.more){if(!all.length)throw Error('No songs are available in this playlist.');if(data.total&&all.length<data.total)throw Error('Some playlist songs are unavailable. Retry before saving.');return all;}
 }
 throw Error('Could not finish this playlist. Your saved playlists were not changed.');
}
