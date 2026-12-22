package in.mehfil.music;
import java.io.File;
/** Resolve complete on-device audio without queuing any network work. */
public final class DeviceAudio {
 public static String fileId(String source,String id){
  if(id==null||!id.matches("[A-Za-z0-9_-]{1,120}"))return null;
  return "local".equals(source)?id:("saavn".equals(source)||"audius".equals(source))?"dl_"+source+"_"+id:null;
  }
 public static File find(File directory,String source,String id){
  String name=fileId(source,id);if(name==null)return null;File file=new File(directory,name+".audio");
  return file.isFile()&&file.length()>1024?file:null;
 }
}
