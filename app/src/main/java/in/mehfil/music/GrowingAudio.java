package in.mehfil.music;
import java.io.*;
/** Sequential writer, random-access decoder reader; readers never see unwritten bytes. */
public final class GrowingAudio implements Closeable {
 private final RandomAccessFile reader;private final long total;private final AudioCache.Cancel cancel;
 private long available;private boolean closed,complete;private IOException error;
 public GrowingAudio(File file,long total,long available,AudioCache.Cancel cancel)throws IOException{if(total<=0||total>AudioCache.MAX_FILE||available<0||available>total)throw new IOException("AUDIO_INVALID_SIZE");this.reader=new RandomAccessFile(file,"r");this.total=total;this.available=available;this.cancel=cancel;}
 public synchronized void update(long n){available=Math.max(available,Math.min(n,total));notifyAll();}
 public synchronized void finish(){complete=true;available=total;notifyAll();}
 public synchronized void failed(Exception e){error=new IOException("AUDIO_STREAM_DOWNLOAD_FAILED",e);notifyAll();}
 public long size(){return total;}
 public synchronized int read(long position,byte[] buffer,int offset,int size)throws IOException{
  if(position<0||offset<0||size<0||offset>buffer.length-size)throw new IOException("AUDIO_INVALID_READ");if(size==0)return 0;
  long deadline=System.nanoTime()+15000000000L;
  while(true){if(closed||cancel.cancelled())throw new IOException("AUDIO_CANCELLED");if(error!=null)throw error;if(position>=total)return -1;if(position<available)break;if(complete)return -1;if(System.nanoTime()>deadline)throw new IOException("AUDIO_BUFFER_TIMEOUT");try{wait(100);}catch(InterruptedException e){Thread.currentThread().interrupt();throw new IOException("AUDIO_CANCELLED",e);}}
  int count=(int)Math.min(size,available-position);reader.seek(position);int n=reader.read(buffer,offset,count);if(n<0)throw new IOException("AUDIO_INCOMPLETE");return n;
 }
 public synchronized void close()throws IOException{closed=true;notifyAll();reader.close();}
}
