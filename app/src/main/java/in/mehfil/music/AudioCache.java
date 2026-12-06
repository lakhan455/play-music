package in.mehfil.music;
import java.io.*;
import java.net.*;
import java.util.*;
/** Only complete downloads enter cache; observers can expose available prefixes safely. */
public final class AudioCache {
 public interface Cancel {boolean cancelled();}
 public interface Progress {void update(long received,long total);}
 public interface Observer {void bytes(File file,long received,long total)throws Exception;}
 public interface Connections {HttpURLConnection open(String url)throws Exception;}
 public static final long MAX_FILE=40L*1024*1024,MAX_CACHE=96L*1024*1024;
 private final File root;private final Connections connections;
 public AudioCache(File root){this(root,u->(HttpURLConnection)new URL(u).openConnection());}
 public AudioCache(File root,Connections connections){this.root=root;this.connections=connections;root.mkdirs();}
 private File file(String id)throws IOException{if(!id.matches("[A-Za-z0-9_-]{1,100}"))throw new IOException("Invalid audio ID");return new File(root,id+".audio");}
 public synchronized File cached(String id)throws IOException{File f=file(id);if(f.isFile()&&f.length()>1024){f.setLastModified(System.currentTimeMillis());return f;}return null;}
 public synchronized void invalidate(String id){try{file(id).delete();}catch(Exception ignored){}}
 public File fetch(String id,String url,Cancel cancel,Progress progress)throws Exception{
  return fetch(id,url,cancel,progress,(f,r,t)->{});
 }
 public File fetch(String id,String url,Cancel cancel,Progress progress,Observer observer)throws Exception{
  File hit=cached(id);if(hit!=null)return hit;if(!StreamPolicy.allowed(url))throw new IOException("AUDIO_INVALID_URL");
  File target=file(id),temp=new File(root,id+"-"+UUID.randomUUID()+".part");HttpURLConnection connection=null;long start=System.currentTimeMillis();
  try{
   for(int redirects=0;;redirects++){
    if(cancel.cancelled())throw new IOException("AUDIO_CANCELLED");
    connection=connections.open(url);connection.setConnectTimeout(8000);connection.setReadTimeout(10000);connection.setInstanceFollowRedirects(false);connection.setRequestProperty("User-Agent","PlayMusic/1.12");connection.setRequestProperty("Accept","audio/*,application/octet-stream");connection.setRequestProperty("Accept-Encoding","identity");
    int status=connection.getResponseCode();if(status>=300&&status<400){String next=connection.getHeaderField("Location");connection.disconnect();if(redirects>=2||next==null)throw new IOException("AUDIO_REDIRECT");url=new URL(new URL(url),next).toString();if(!StreamPolicy.allowed(url))throw new IOException("AUDIO_UNSAFE_REDIRECT");continue;}
    if(status!=200)throw new IOException("AUDIO_HTTP_"+status);break;
   }
   String type=connection.getContentType();if(type!=null&&!(type.toLowerCase(Locale.ROOT).startsWith("audio/")||type.toLowerCase(Locale.ROOT).startsWith("application/octet-stream")||type.toLowerCase(Locale.ROOT).startsWith("video/mp4")))throw new IOException("AUDIO_BAD_CONTENT_TYPE");
   long total=connection.getContentLengthLong();if(total>MAX_FILE)throw new IOException("AUDIO_TOO_LARGE");long received=0,lastProgress=0;
   try(InputStream in=connection.getInputStream();FileOutputStream out=new FileOutputStream(temp)){
    byte[] block=new byte[32768];int n;while((n=in.read(block))!=-1){if(cancel.cancelled())throw new IOException("AUDIO_CANCELLED");if(System.currentTimeMillis()-start>45000)throw new IOException("AUDIO_DOWNLOAD_DEADLINE");received+=n;if(received>MAX_FILE)throw new IOException("AUDIO_TOO_LARGE");out.write(block,0,n);observer.bytes(temp,received,total);long now=System.currentTimeMillis();if(now-lastProgress>=250){progress.update(received,total);lastProgress=now;}}
    out.getFD().sync();
   }
   if(cancel.cancelled())throw new IOException("AUDIO_CANCELLED");if(received<=1024||total>0&&received!=total)throw new IOException("AUDIO_INCOMPLETE");
   synchronized(this){if(!temp.renameTo(target))throw new IOException("AUDIO_CACHE_WRITE");trim(target);}
   progress.update(received,received);return target;
  }finally{if(connection!=null)connection.disconnect();temp.delete();}
 }
 public synchronized long[] usage(){long bytes=0,count=0;File[] files=root.listFiles(f->f.getName().endsWith(".audio"));if(files!=null)for(File f:files){bytes+=f.length();count++;}return new long[]{bytes,count};}
 public synchronized long clear(String keepId){long removed=0;File[] files=root.listFiles(f->f.getName().endsWith(".audio"));if(files!=null)for(File f:files)if(!f.getName().equals(keepId+".audio")){long bytes=f.length();if(f.delete())removed+=bytes;}return removed;}
 private void trim(File keep){File[] files=root.listFiles(f->f.getName().endsWith(".audio"));if(files==null)return;Arrays.sort(files,Comparator.comparingLong(File::lastModified));long total=0;for(File f:files)total+=f.length();for(File f:files){if(total<=MAX_CACHE)break;if(!f.equals(keep)){long bytes=f.length();if(f.delete())total-=bytes;}}}
}
