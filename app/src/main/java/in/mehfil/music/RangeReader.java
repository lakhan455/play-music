package in.mehfil.music;
import java.io.*;import java.net.*;import java.util.*;import java.util.regex.*;
/** Bounded random-access HTTPS reads. No credentials, TLS overrides or full-file startup copy. */
public final class RangeReader implements Closeable {
 public interface Connections {HttpURLConnection open(URL url)throws IOException;}
 // Keep startup and tail probes small on slow links; never fetch a full song before prepare.
 public static final int PREFIX=16384,BLOCK=65536;
 private static final long MAX_SIZE=128L*1024*1024;
 private static final Pattern RANGE=Pattern.compile("bytes (\\d+)-(\\d+)/(\\d+)");
 private final Connections connections;private String url;private volatile boolean closed;
 private volatile HttpURLConnection active;private volatile long length=-1,bytesRead;private String validator="",validatorHeader="";
 private byte[] prefix;
 private final Map<Long,byte[]> blocks=new LinkedHashMap<Long,byte[]>(4,.75f,true){protected boolean removeEldestEntry(Map.Entry<Long,byte[]> e){return size()>4;}};
 public RangeReader(String url)throws IOException{this(url,u->(HttpURLConnection)u.openConnection());}
 RangeReader(String url,Connections connections)throws IOException{if(!StreamPolicy.allowed(url))throw new IOException("AUDIO_UNSAFE_STREAM");this.url=url;this.connections=connections;}
 public synchronized void open()throws IOException{if(prefix==null)prefix=fetch(0,PREFIX);}
 public long size(){return length;}
 public long received(){return bytesRead;}
 public synchronized int read(long position,byte[] buffer,int offset,int size)throws IOException{
  if(position<0||offset<0||size<0||offset>buffer.length-size)throw new IndexOutOfBoundsException();
  if(closed)throw new IOException("AUDIO_STREAM_CLOSED");if(size==0)return 0;if(prefix==null)throw new IOException("AUDIO_STREAM_NOT_OPEN");if(position>=length)return -1;
  byte[] data;long start;
  if(position<prefix.length){data=prefix;start=0;}else{start=Math.max(prefix.length,(position/BLOCK)*BLOCK);data=blocks.get(start);if(data==null){data=fetch(start,(int)Math.min(BLOCK-start%BLOCK,length-start));blocks.put(start,data);}}
  int index=(int)(position-start),count=Math.min(size,data.length-index);if(count<=0)throw new EOFException("AUDIO_RANGE_GAP");System.arraycopy(data,index,buffer,offset,count);return count;
 }
 private byte[] fetch(long start,int count)throws IOException{
  long end=start+count-1;String location=url;
  for(int redirect=0;redirect<4;redirect++){
   if(closed)throw new IOException("AUDIO_STREAM_CLOSED");
   HttpURLConnection c=connections.open(new URL(location));active=c;long deadline=System.nanoTime()+8000000000L;
   try{
    if(closed)throw new IOException("AUDIO_STREAM_CLOSED");c.setConnectTimeout(3500);c.setReadTimeout(5000);c.setInstanceFollowRedirects(false);c.setRequestProperty("Range","bytes="+start+"-"+end);c.setRequestProperty("Accept-Encoding","identity");
    if(!validator.isEmpty())c.setRequestProperty("If-Range",validator);
    int status=c.getResponseCode();
    if(status>=300&&status<400){String next=c.getHeaderField("Location");if(next==null)throw new IOException("AUDIO_BAD_REDIRECT");location=new URL(new URL(location),next).toString();if(!StreamPolicy.allowed(location))throw new IOException("AUDIO_UNSAFE_REDIRECT");continue;}
    if(status!=206)throw new IOException(status==200?"AUDIO_RANGE_UNSUPPORTED":"AUDIO_HTTP_"+status);
    String encoding=c.getHeaderField("Content-Encoding");if(encoding!=null&&!encoding.equalsIgnoreCase("identity"))throw new IOException("AUDIO_RANGE_ENCODING");
    Matcher m=RANGE.matcher(String.valueOf(c.getHeaderField("Content-Range")));if(!m.matches())throw new IOException("AUDIO_BAD_RANGE");
    long first=number(m.group(1)),last=number(m.group(2)),total=number(m.group(3));
    if(first!=start||last<first||last>end||last!=Math.min(end,total-1)||total<=0||total>MAX_SIZE||length>=0&&total!=length)throw new IOException("AUDIO_BAD_RANGE");
    String etag=c.getHeaderField("ETag"),modified=c.getHeaderField("Last-Modified");
    if(length<0){length=total;if(etag!=null&&!etag.startsWith("W/")){validator=etag;validatorHeader="ETag";}else if(modified!=null){validator=modified;validatorHeader="Last-Modified";}}
    else if(!validator.isEmpty()&&!validator.equals(c.getHeaderField(validatorHeader)))throw new IOException("AUDIO_STREAM_CHANGED");
    int expected=(int)(last-first+1);byte[] data=new byte[expected];
    try(InputStream in=c.getInputStream()){int n,at=0;while(at<expected&&(n=in.read(data,at,expected-at))!=-1){if(closed)throw new IOException("AUDIO_STREAM_CLOSED");if(System.nanoTime()>deadline)throw new IOException("AUDIO_RANGE_DEADLINE");at+=n;bytesRead+=n;}if(at!=expected)throw new EOFException("AUDIO_RANGE_TRUNCATED");}
    if(closed)throw new IOException("AUDIO_STREAM_CLOSED");url=location;return data;
   }finally{if(active==c)active=null;c.disconnect();}
  }
  throw new IOException("AUDIO_TOO_MANY_REDIRECTS");
 }
 private static long number(String value)throws IOException{try{return Long.parseLong(value);}catch(NumberFormatException e){throw new IOException("AUDIO_BAD_RANGE");}}
 @Override public void close(){closed=true;HttpURLConnection c=active;if(c!=null)c.disconnect();}
}
