package in.mehfil.music;
import android.media.MediaDataSource;import java.io.IOException;
/** Decoder pulls only requested ranges; the initial prefix is opened on a worker beforehand. */
public final class RangeAudioSource extends MediaDataSource {
 private final RangeReader reader;
 public RangeAudioSource(RangeReader reader){this.reader=reader;}
 @Override public int readAt(long position,byte[] buffer,int offset,int size)throws IOException{return reader.read(position,buffer,offset,size);}
 @Override public long getSize(){return reader.size();}
 public long received(){return reader.received();}
 @Override public void close(){reader.close();}
}
