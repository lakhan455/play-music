import in.mehfil.music.DeviceAudio;import java.io.*;import java.nio.file.*;
public class DeviceAudioCheck{
 static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
 public static void main(String[] args)throws Exception{
  File directory=Files.createTempDirectory("device-audio").toFile();File saved=new File(directory,"dl_saavn_fixture.audio");try(RandomAccessFile f=new RandomAccessFile(saved,"rw")){f.setLength(4096);}
  check(saved.equals(DeviceAudio.find(directory,"saavn","fixture")),"Saved online song did not resolve offline");
  check(saved.equals(DeviceAudio.find(directory,"local","dl_saavn_fixture")),"Downloaded local ID did not resolve");
  check(DeviceAudio.find(directory,"saavn","missing")==null,"Missing online file should continue to source");
  check(DeviceAudio.find(directory,"youtube","fixture")==null,"Video was treated as downloaded audio");
  check(DeviceAudio.find(directory,"local","../outside")==null&&DeviceAudio.find(directory,"local","/tmp/outside")==null,"Unsafe file ID accepted");
  saved.delete();check(DeviceAudio.find(directory,"local","dl_saavn_fixture")==null,"Deleted audio still resolves");
  try(FileOutputStream f=new FileOutputStream(saved)){f.write(new byte[100]);}check(DeviceAudio.find(directory,"saavn","fixture")==null,"Truncated file accepted");
  System.out.println("PASS device audio: original provider IDs resolve saved files; deleted, truncated, unsupported and unsafe IDs rejected");
 }
}
