package in.mehfil.music;
import java.io.*;import java.net.*;import java.util.*;import java.util.regex.*;
/** Resumes only with a server validator and an exact Content-Range; never joins unverified bytes. */
public final class ResumableTransfer {
 private final OfflineFileTransfer.Connections connections;
 public ResumableTransfer(){this(u->(HttpURLConnection)new URL(u).openConnection());}public ResumableTransfer(OfflineFileTransfer.Connections c){connections=c;}
 public long fetch(String url,File part,AudioCache.Cancel cancel,AudioCache.Progress progress)throws Exception{
  return fetch(url,part,cancel,progress,OfflineFileTransfer.MAX_FILE);
 }
 public long fetch(String url,File part,AudioCache.Cancel cancel,AudioCache.Progress progress,long budget)throws Exception{
  File validator=new File(part.getPath()+".validator");String prior="";if(validator.isFile())try(DataInputStream in=new DataInputStream(new FileInputStream(validator))){prior=in.readUTF();}catch(Exception ignored){}
  long offset=part.isFile()?part.length():0;if(offset>OfflineFileTransfer.MAX_FILE||prior.isEmpty()){part.delete();offset=0;}HttpURLConnection c=null;boolean discard=false;long started=System.nanoTime();
  try{for(int redirects=0;;redirects++){if(cancel.cancelled())throw new IOException("Download paused.");if(!OfflineFileTransfer.allowed(url)){discard=true;throw new IOException("Unsupported download server.");}c=connections.open(url);c.setConnectTimeout(10000);c.setReadTimeout(15000);c.setInstanceFollowRedirects(false);c.setRequestProperty("Accept-Encoding","identity");if(offset>0){c.setRequestProperty("Range","bytes="+offset+"-");c.setRequestProperty("If-Range",prior);}int code=c.getResponseCode();if(code>=300&&code<400){String next=c.getHeaderField("Location");c.disconnect();if(next==null||redirects>=4){discard=true;throw new IOException("Download redirect failed.");}url=new URL(new URL(url),next).toString();continue;}break;}
   int code=c.getResponseCode();if(code!=200&&code!=206){if(code==416)discard=true;throw new IOException("Download HTTP "+code);}
   String type=c.getContentType();if(type==null||!(type.toLowerCase(Locale.ROOT).startsWith("audio/")||type.toLowerCase(Locale.ROOT).startsWith("application/octet-stream")||type.toLowerCase(Locale.ROOT).startsWith("video/mp4"))){discard=true;throw new IOException("Source did not return audio.");}
   String etag=c.getHeaderField("ETag"),modified=c.getHeaderField("Last-Modified"),current=etag!=null&&!etag.startsWith("W/")?etag:modified==null?"":modified;long total=c.getContentLengthLong(),expected=total;
   if(code==206){String range=c.getHeaderField("Content-Range");Matcher m=Pattern.compile("bytes (\\d+)-(\\d+)/(\\d+)").matcher(range==null?"":range);if(offset<=0||prior.isEmpty()||!prior.equals(current)||!m.matches()){discard=true;throw new IOException("Unsafe resume response.");}long first=Long.parseLong(m.group(1)),last=Long.parseLong(m.group(2));total=Long.parseLong(m.group(3));if(first!=offset||last<first||last!=total-1||expected>=0&&expected!=last-first+1){discard=true;throw new IOException("Invalid resumed audio length.");}}
   else offset=0;
   if(total>budget){discard=true;throw new IOException("Phone storage is full. Delete downloaded songs or free space, then tap Retry.");}if(total>OfflineFileTransfer.MAX_FILE){discard=true;throw new IOException("Song exceeds 80 MB.");}if(current.isEmpty())validator.delete();else try(DataOutputStream out=new DataOutputStream(new FileOutputStream(validator))){out.writeUTF(current);}
   long received=offset,lastProgress=0;try(InputStream in=c.getInputStream();FileOutputStream out=new FileOutputStream(part,offset>0)){byte[] buf=new byte[32768];int n;while((n=in.read(buf))!=-1){if(cancel.cancelled())throw new IOException("Download paused.");if(System.nanoTime()-started>180000000000L)throw new IOException("Download timed out.");received+=n;if(received>budget){discard=true;throw new IOException("Phone storage is full. Delete downloaded songs or free space, then tap Retry.");}if(received>OfflineFileTransfer.MAX_FILE||total>0&&received>total){discard=true;throw new IOException("Invalid audio size.");}out.write(buf,0,n);if(System.currentTimeMillis()-lastProgress>=250){progress.update(received,total);lastProgress=System.currentTimeMillis();}}out.getFD().sync();}
   if(cancel.cancelled())throw new IOException("Download paused.");if(received<=1024||total>0&&received!=total)throw new IOException("Download incomplete.");validator.delete();progress.update(received,received);return received;
  }finally{if(c!=null)c.disconnect();if(discard){part.delete();validator.delete();}}
 }
}
