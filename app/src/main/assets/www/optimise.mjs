export function mixTracks(groups,limit=24){
 const result=[],seen=new Set();const max=Math.max(0,...groups.map(g=>g.length));
 for(let row=0;row<max&&result.length<limit;row++)for(const group of groups){const t=group[row];if(!t)continue;const key=t.source+':'+t.id;if(seen.has(key))continue;seen.add(key);result.push(t);if(result.length===limit)break;}
 return result;
}
export function artistSignature(artists){return artists.map(a=>String(a.id)).join('|');}
export async function loadArtistGroups(artists,load,{signal,concurrency=3,onUpdate=()=>{}}={}){
 const groups=artists.map(()=>[]),errors=[];let cursor=0,completed=0;
 async function work(){while(cursor<artists.length&&!signal?.aborted){const index=cursor++;try{const data=await load(artists[index],signal);if(signal?.aborted)return;groups[index]=data.tracks||[];}catch(e){if(signal?.aborted||e.name==='AbortError')return;errors.push({id:artists[index].id,message:e.message});}completed++;onUpdate({groups,errors:[...errors],completed,total:artists.length});}}
 await Promise.all(Array.from({length:Math.min(concurrency,artists.length)},work));return {groups,errors,completed,total:artists.length};
}
export function filterTracks(tracks,query){const q=String(query||'').trim().toLocaleLowerCase();return q?tracks.filter(t=>[t.title,t.artist,t.album].join(' ').toLocaleLowerCase().includes(q)):tracks;}
