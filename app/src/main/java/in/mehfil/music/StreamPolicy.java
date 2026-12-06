package in.mehfil.music;
import java.net.URI;
public final class StreamPolicy {
 public static final long TTL=600000L;
 public static boolean allowed(String value){try{URI u=new URI(value);String h=u.getHost();return "https".equals(u.getScheme())&&u.getUserInfo()==null&&(u.getPort()==-1||u.getPort()==443)&&h!=null&&(h.equals("saavncdn.com")||h.endsWith(".saavncdn.com"));}catch(Exception e){return false;}}
 public static boolean fresh(String url,long expires,long now){return expires>now&&expires<=now+TTL&&allowed(url);}
}
