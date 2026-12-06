package in.mehfil.music;
import android.media.MediaDataSource;
import java.io.IOException;
public final class ProgressiveSource extends MediaDataSource {
 private final GrowingAudio audio;
 public ProgressiveSource(GrowingAudio audio){this.audio=audio;}
 @Override public int readAt(long position,byte[] buffer,int offset,int size)throws IOException{return audio.read(position,buffer,offset,size);}
 @Override public long getSize(){return audio.size();}
 @Override public void close()throws IOException{audio.close();}
}
