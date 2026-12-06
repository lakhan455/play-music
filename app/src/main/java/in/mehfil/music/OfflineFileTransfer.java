package in.mehfil.music;
import java.io.*;import java.net.*;import java.util.*;
/** Bounded downloads from an provider-resolved audio URL. */
public final class OfflineFileTransfer {
 public interface Connections{HttpURLConnection open(String url)throws Exception;}
 public static final long MAX_FILE=80L*1024*1024;
 private final Connections connections;public OfflineFileTransfer(){this(u->(HttpURLConnection)new URL(u).openConnection());}public OfflineFileTransfer(Connections c){connections=c;}
 public static boolean allowed(String value){if(StreamPolicy.allowed(value))return true;try{URI u=new URI(value);String host=u.getHost();if(!"https".equals(u.getScheme())||host==null||u.getUserInfo()!=null||u.getPort()!=-1&&u.getPort()!=443)return false;for(String h:new String[]{"audius.co","monophonic.digital","theblueprint.xyz","figment.io","staked.cloud","open-audio-validator.com"})if(host.equals(h)||host.endsWith("."+h))return true;return false;}catch(Exception e){return false;}}
 public long fetch(String url,File temp,AudioCache.Cancel cancel,AudioCache.Progress progress)throws Exception {
  HttpURLConnection c=null;long start=System.nanoTime();boolean completed=false;
  try{for(int redirects=0;;redirects++){if(cancel.cancelled())throw new IOException("Download cancelled.");if(!allowed(url))throw new IOException("Unsupported download server.");c=connections.open(url);c.setConnectTimeout(10000);c.setReadTimeout(15000);c.setInstanceFollowRedirects(false);c.setRequestProperty("Accept-Encoding","identity");int status=c.getResponseCode();if(status>=300&&status<400){String next=c.getHeaderField("Location");c.disconnect();if(redirects>=4||next==null)throw new IOException("Download redirect failed.");url=new URL(new URL(url),next).toString();continue;}if(status!=200)throw new IOException("Download unavailable (HTTP "+status+").");break;}
   String type=c.getContentType();if(type!=null&&!(type.toLowerCase(Locale.ROOT).startsWith("audio/")||type.toLowerCase(Locale.ROOT).startsWith("application/octet-stream")||type.toLowerCase(Locale.ROOT).startsWith("video/mp4")))throw new IOException("The source did not return an audio file.");
   long total=c.getContentLengthLong(),received=0,last=0;if(total>MAX_FILE)throw new IOException("Song exceeds the 80 MB download limit.");
   try(InputStream in=c.getInputStream();FileOutputStream out=new FileOutputStream(temp)){byte[] bytes=new byte[32768];int n;while((n=in.read(bytes))!=-1){if(cancel.cancelled())throw new IOException("Download cancelled.");if(System.nanoTime()-start>180000000000L)throw new IOException("Download timed out. Try again.");received+=n;if(received>MAX_FILE)throw new IOException("Song exceeds the 80 MB download limit.");out.write(bytes,0,n);long now=System.currentTimeMillis();if(now-last>=250){progress.update(received,total);last=now;}}out.getFD().sync();}
   if(cancel.cancelled())throw new IOException("Download cancelled.");if(received<=1024||total>0&&received!=total)throw new IOException("Download incomplete. Try again.");progress.update(received,received);completed=true;return received;
  }finally{if(c!=null)c.disconnect();if(!completed)temp.delete();}
 }
}
