export const AUDIUS_BASE='https://discoveryprovider.audius.co/v1';
export function audiusStream(id){if(!/^[A-Za-z0-9_-]{1,100}$/.test(String(id)))throw Error('Invalid Audius track.');return AUDIUS_BASE+'/tracks/'+encodeURIComponent(id)+'/stream?app_name=PlayMusic';}
export function mapAudius(s){
 if(!s||!/^[A-Za-z0-9_-]{1,100}$/.test(s.id)||s.is_streamable!==true||s.is_available===false||s.is_delete||s.is_unlisted||s.is_stream_gated||s.access_authorities?.length||s.allowed_api_keys?.length)return null;
 return {id:s.id,title:String(s.title||'Unknown song'),artist:String(s.user?.name||'Audius artist'),album:'',duration:Number(s.duration)||0,image:s.artwork?.['480x480']?.startsWith('https://')?s.artwork['480x480']:null,source:'audius',downloadAllowed:s.is_downloadable===true&&s.is_download_gated!==true};
}
export function audiusResults(data,page){const raw=Array.isArray(data.data)?data.data:[];return {tracks:raw.map(mapAudius).filter(Boolean),page,hasMore:raw.length===20,source:'Audius'};}
const NODE_DOMAINS=['audius.co','monophonic.digital','theblueprint.xyz','figment.io','staked.cloud','open-audio-validator.com'];
export function audiusAudio(data){const t=data?.data;if(!mapAudius(t))throw Error('This Audius track is unavailable or restricted.');const u=new URL(t.stream?.url||'');if(u.protocol!=='https:'||u.username||u.password||(u.port&&u.port!=='443')||!NODE_DOMAINS.some(h=>u.hostname===h||u.hostname.endsWith('.'+h))||!/^\/tracks\/cidstream\/[A-Za-z0-9]+$/.test(u.pathname))throw Error('Audius did not return a supported audio node.');return u.href;}
