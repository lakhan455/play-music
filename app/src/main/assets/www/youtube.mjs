const ID=/^[A-Za-z0-9_-]{11}$/;
export function youtubeId(value){
 try{const u=new URL(value);if(u.protocol!=='https:')return null;let id;
 if(u.hostname==='youtu.be')id=u.pathname.slice(1).split('/')[0];
 else if(['youtube.com','www.youtube.com','m.youtube.com','music.youtube.com'].includes(u.hostname)){const parts=u.pathname.split('/');id=u.pathname==='/watch'?u.searchParams.get('v'):['shorts','embed','live'].includes(parts[1])?parts[2]:null;}
 return ID.test(id||'')?id:null;}catch{return null;}
}
export const youtubeWatch=id=>{if(!ID.test(id))throw Error('Invalid video');return 'https://www.youtube.com/watch?v='+id;};
export const youtubeSearch=query=>'https://www.youtube.com/results?search_query='+encodeURIComponent(query);
