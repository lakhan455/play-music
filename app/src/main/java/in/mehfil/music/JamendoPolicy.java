package in.mehfil.music;
import java.net.URI;
/** Streaming only; never added to OfflineDownloads' source allowlist. */
public final class JamendoPolicy {
 public static boolean validId(String id){return id!=null&&id.matches("[0-9]{1,20}");}
 public static boolean allowed(String value){try{URI u=new URI(value);String h=u.getHost();return "https".equals(u.getScheme())&&u.getUserInfo()==null&&(u.getPort()==-1||u.getPort()==443)&&h!=null&&(h.equals("storage.jamendo.com")||h.endsWith(".storage.jamendo.com"));}catch(Exception e){return false;}}
}
