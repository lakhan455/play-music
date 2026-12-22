package in.mehfil.music;
import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.util.Base64;
import org.json.JSONObject;
import java.net.*;
import java.io.*;
import java.security.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
/** Supabase hosted Google OAuth with PKCE; no Google secret in the APK. */
public final class GoogleLogin {
 private static final String BASE="https://ayvqrupjydvgmglfcqrl.supabase.co/auth/v1";
 private static final String KEY="sb_publishable_2nQpe8yW9kBlu9OR_Ef2Vw__X_QpU8J";
 private static final String REDIRECT="in.mehfil.music://oauth";
 private static final String SESSION="supabase_session",PENDING="supabase_pending";
 private static final ExecutorService io=Executors.newSingleThreadExecutor();
 private static final Object lock=new Object();
 private static String random(){byte[] b=new byte[32];new SecureRandom().nextBytes(b);return Base64.encodeToString(b,Base64.URL_SAFE|Base64.NO_PADDING|Base64.NO_WRAP);}
 private static String challenge(String v)throws Exception{return Base64.encodeToString(MessageDigest.getInstance("SHA-256").digest(v.getBytes("US-ASCII")),Base64.URL_SAFE|Base64.NO_PADDING|Base64.NO_WRAP);}
 private static final class AuthError extends IOException {final int status;AuthError(int s){super(s==429?"Too many sign-in attempts. Try again later.":"Sign-in request failed (HTTP "+s+"). Try again.");status=s;}}
 private static JSONObject request(String path,JSONObject body,String bearer)throws Exception {
  HttpURLConnection c=(HttpURLConnection)new URL(BASE+path).openConnection();c.setConnectTimeout(8000);c.setReadTimeout(10000);c.setInstanceFollowRedirects(false);c.setRequestProperty("Accept","application/json");c.setRequestProperty("apikey",KEY);if(bearer!=null)c.setRequestProperty("Authorization","Bearer "+bearer);
  try{if(body!=null){c.setRequestMethod("POST");c.setDoOutput(true);c.setRequestProperty("Content-Type","application/json");try(OutputStream out=c.getOutputStream()){out.write(body.toString().getBytes("UTF-8"));}}
   int status=c.getResponseCode();if(status<200||status>=300)throw new AuthError(status);if(status==204)return new JSONObject();
   try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1){if(out.size()+n>262144)throw new IOException("Invalid sign-in response");out.write(b,0,n);}return new JSONObject(new String(out.toByteArray(),"UTF-8"));}
  }finally{c.disconnect();}
 }
 private static JSONObject save(Activity a,JSONObject data)throws Exception {
  String access=data.getString("access_token"),refresh=data.getString("refresh_token");
  JSONObject user=request("/user",null,access),meta=user.optJSONObject("user_metadata");
  if(user.optString("id").isEmpty()||user.optString("email").isEmpty())throw new IOException("Invalid account response");
  JSONObject profile=new JSONObject().put("id",user.getString("id")).put("email",user.getString("email")).put("name",meta==null?"":meta.optString("full_name",meta.optString("name",""))).put("picture",meta==null?"":meta.optString("avatar_url",""));
  JSONObject session=new JSONObject().put("access_token",access).put("refresh_token",refresh).put("expiresAt",System.currentTimeMillis()+Math.max(0,data.getLong("expires_in"))*1000L).put("user",profile);
  TokenVault.put(a,SESSION,session.toString());return session;
 }
 /** Restore only the previously verified local profile; protected cloud operations still refresh auth. */
 public static JSONObject restore(Activity a)throws Exception {synchronized(lock){
  String raw=TokenVault.get(a,SESSION);if(raw==null)return new JSONObject().put("signedIn",false).put("configured",true);
  JSONObject session=new JSONObject(raw),user=session.getJSONObject("user");
  if(user.optString("id").isEmpty()||session.optString("refresh_token").isEmpty())return new JSONObject().put("signedIn",false).put("configured",true);
  return new JSONObject().put("signedIn",true).put("configured",true).put("cached",true).put("offline",session.optLong("expiresAt")<=System.currentTimeMillis()+60000).put("user",user);
 }}
 private static JSONObject refresh(Activity a,JSONObject previous)throws Exception{
  JSONObject data=request("/token?grant_type=refresh_token",new JSONObject().put("refresh_token",previous.getString("refresh_token")),null);
  // Persist rotated credentials before the separate profile request can time out.
  JSONObject rotated=new JSONObject(previous.toString()).put("access_token",data.getString("access_token")).put("refresh_token",data.getString("refresh_token")).put("expiresAt",System.currentTimeMillis()+Math.max(0,data.getLong("expires_in"))*1000L);
  TokenVault.put(a,SESSION,rotated.toString());
  return save(a,data);
 }
 public static JSONObject status(Activity a)throws Exception {synchronized(lock){
  JSONObject result=new JSONObject().put("signedIn",false).put("configured",true);String raw=TokenVault.get(a,SESSION);
  if(raw!=null){JSONObject session=new JSONObject(raw);
   if(session.optLong("expiresAt")<=System.currentTimeMillis()+60000){try{session=refresh(a,session);}catch(AuthError e){if(e.status==400||e.status==401||e.status==403){TokenVault.remove(a,SESSION);return result;}if(e.status>=500||e.status==429)return result.put("signedIn",true).put("offline",true).put("user",session.getJSONObject("user"));throw e;}catch(IOException e){return result.put("signedIn",true).put("offline",true).put("user",session.getJSONObject("user"));}}
   return result.put("signedIn",true).put("user",session.getJSONObject("user"));
  }return result;
 }}
 static JSONObject cloudSession(Activity a,String owner)throws Exception {synchronized(lock){JSONObject status=status(a);if(!status.optBoolean("signedIn")||status.optBoolean("offline"))throw new IOException("Connect and sign in before syncing.");JSONObject session=new JSONObject(TokenVault.get(a,SESSION));if(!session.getJSONObject("user").getString("id").equals(owner))throw new IOException("Account changed. Reopen your account before syncing.");return session;}}
 public static JSONObject start(Activity a)throws Exception {synchronized(lock){
  String verifier=random();TokenVault.put(a,PENDING,new JSONObject().put("verifier",verifier).put("time",System.currentTimeMillis()).toString());
  Uri url=Uri.parse(BASE+"/authorize").buildUpon().appendQueryParameter("provider","google").appendQueryParameter("redirect_to",REDIRECT).appendQueryParameter("code_challenge",challenge(verifier)).appendQueryParameter("code_challenge_method","s256").appendQueryParameter("prompt","select_account").build();
  a.runOnUiThread(()->{try{a.startActivity(new Intent(Intent.ACTION_VIEW,url));}catch(Exception e){TokenVault.remove(a,PENDING);android.widget.Toast.makeText(a,"No browser is available for Google sign-in.",android.widget.Toast.LENGTH_LONG).show();}});return new JSONObject().put("started",true);
 }}
 public interface Result{void done(boolean success,String message);}
 public static void consume(Activity a,Uri uri,Result result){if(uri==null||!"in.mehfil.music".equals(uri.getScheme())||!"oauth".equals(uri.getHost())||uri.getUserInfo()!=null||uri.getPort()!=-1||!(uri.getPath()==null||uri.getPath().isEmpty()))return;
  io.execute(()->{synchronized(lock){try{
   String raw=TokenVault.get(a,PENDING);if(raw==null)return;JSONObject p=new JSONObject(raw);long age=System.currentTimeMillis()-p.getLong("time");if(age<0||age>600000){TokenVault.remove(a,PENDING);throw new IOException("Sign-in expired. Try again.");}
   if(uri.getQueryParameter("error")!=null){TokenVault.remove(a,PENDING);throw new IOException("Google sign-in was cancelled or denied.");}
   String code=uri.getQueryParameter("code");if(code==null||code.length()>2048||code.isEmpty())throw new IOException("Invalid sign-in response. Try again.");
   save(a,request("/token?grant_type=pkce",new JSONObject().put("auth_code",code).put("code_verifier",p.getString("verifier")),null));TokenVault.remove(a,PENDING);a.runOnUiThread(()->result.done(true,"Signed in with Google."));
  }catch(Exception e){String message=e instanceof IOException?e.getMessage():"Google sign-in could not finish. Try again.";a.runOnUiThread(()->result.done(false,message));}}});
 }
 public static JSONObject logout(Activity a)throws Exception {synchronized(lock){String raw=TokenVault.get(a,SESSION);TokenVault.remove(a,SESSION);TokenVault.remove(a,PENDING);TokenVault.remove(a,"session");TokenVault.remove(a,"pending");if(raw!=null){try{request("/logout?scope=local",new JSONObject(),new JSONObject(raw).getString("access_token"));}catch(Exception ignored){}}return new JSONObject().put("signedIn",false).put("configured",true);}}
}
