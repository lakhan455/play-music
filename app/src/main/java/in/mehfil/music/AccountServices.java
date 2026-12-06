package in.mehfil.music;
import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import org.json.*;
import java.net.*;
import java.io.*;
/** Fixed trusted endpoints; tokens remain native and are never returned to the WebView. */
public final class AccountServices {
 private static final String ROOT="https://ayvqrupjydvgmglfcqrl.supabase.co/rest/v1/";
 private static final String KEY="sb_publishable_2nQpe8yW9kBlu9OR_Ef2Vw__X_QpU8J";
 private static final String RELEASE="https://github.com/lakhan455/play-music/releases/latest";
 private static String request(String address,String token,JSONObject body)throws Exception {
  HttpURLConnection c=(HttpURLConnection)new URL(address).openConnection();c.setConnectTimeout(5000);c.setReadTimeout(7000);c.setInstanceFollowRedirects(false);c.setRequestProperty("Accept","application/json");c.setRequestProperty("User-Agent","Play-Music-Android");
  if(token!=null){c.setRequestProperty("apikey",KEY);c.setRequestProperty("Authorization","Bearer "+token);}
  try{if(body!=null){c.setRequestMethod("POST");c.setDoOutput(true);c.setRequestProperty("Content-Type","application/json");try(OutputStream out=c.getOutputStream()){out.write(body.toString().getBytes("UTF-8"));}}
   int code=c.getResponseCode();if(code<200||code>=300)throw new IOException(code==404?(token==null?"No stable release is available yet.":"Cloud table is not installed. Run supabase/library-sync.sql in your project's SQL Editor."):code==401||code==403?"Account permission denied. Sign in again or check owner-only database policies.":"Service unavailable (HTTP "+code+"). Try again later.");
   try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){if(out.size()+n>2300000)throw new IOException("Response is too large");out.write(b,0,n);}return new String(out.toByteArray(),"UTF-8");}
  }finally{c.disconnect();}
 }
 public static JSONObject cloud(Activity a,String op,JSONObject data)throws Exception {
  JSONObject session=GoogleLogin.cloudSession(a,data.optString("owner"));String owner=session.getJSONObject("user").getString("id"),token=session.getString("access_token");
  JSONArray rows;
  if("cloud.read".equals(op))rows=new JSONArray(request(ROOT+"music_collections?user_id=eq."+URLEncoder.encode(owner,"UTF-8")+"&select=revision,payload&limit=1",token,null));
  else if("cloud.write".equals(op)){JSONObject payload=data.getJSONObject("payload");if(payload.toString().getBytes("UTF-8").length>2000000)throw new IOException("Cloud collection exceeds 2 MB");rows=new JSONArray(request(ROOT+"rpc/save_music_collection",token,new JSONObject().put("expected_revision",data.getLong("revision")).put("new_payload",payload)));return new JSONObject().put("saved",rows.length()==1);}
  else throw new IOException("Unknown cloud action");
  if(rows.length()==0)return new JSONObject().put("revision",0);return rows.getJSONObject(0);
 }
 public static JSONObject update(Activity a)throws Exception {
  JSONObject release=new JSONObject(request("https://api.github.com/repos/lakhan455/play-music/releases/latest",null,null));String tag=release.getString("tag_name"),current=a.getPackageManager().getPackageInfo(a.getPackageName(),0).versionName;
  if(!tag.matches("v[0-9]{1,5}\\.[0-9]{1,5}\\.[0-9]{1,5}")||release.optBoolean("draft")||release.optBoolean("prerelease")||!RELEASE.replace("/latest","/tag/"+tag).equals(release.optString("html_url")))throw new IOException("Invalid stable release response");
  boolean apk=false;JSONArray assets=release.optJSONArray("assets");if(assets!=null)for(int i=0;i<assets.length();i++){JSONObject asset=assets.getJSONObject(i);if("Play-Music.apk".equals(asset.optString("name"))&&("https://github.com/lakhan455/play-music/releases/download/"+tag+"/Play-Music.apk").equals(asset.optString("browser_download_url")))apk=true;}
  if(!apk)throw new IOException("The stable APK is not ready yet. Try again later.");
  return new JSONObject().put("version",tag).put("current",current).put("newer",newer(tag.substring(1),current)).put("notes",release.optString("body").substring(0,Math.min(1600,release.optString("body").length())));
 }
 static boolean newer(String remote,String local){try{String[] r=remote.split("\\."),l=local.split("\\.");if(r.length!=3||l.length!=3)return false;for(int i=0;i<3;i++){int x=Integer.parseInt(r[i]),y=Integer.parseInt(l[i]);if(x!=y)return x>y;}return false;}catch(Exception e){return false;}}
 public static void openUpdate(Activity a){a.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(RELEASE)));}
}
