package in.mehfil.music;

import android.app.Activity;
import android.content.Intent;
import android.content.ActivityNotFoundException;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.*;
import android.widget.FrameLayout;
import android.widget.Toast;
import org.json.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Self-contained player: trusted APK assets at an HTTPS origin, no JavaScript bridge. */
public final class MainActivity extends Activity {
    private static final String HOST = "appassets.androidplatform.net";
    private static final String ORIGIN = "https://" + HOST;
    private static final int PICK_AUDIO = 31, SAVE_BACKUP = 32;
    private WebView web;
    private NativeTransport transport;
    private ValueCallback<Uri[]> fileCallback;
    private String backupText;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.rgb(16,20,18));
        root.setOnApplyWindowInsetsListener((view,insets)->{
            view.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());
            return insets.consumeSystemWindowInsets();
        });
        web = new WebView(this);
        web.setBackgroundColor(Color.rgb(16,20,18));
        root.addView(web,new FrameLayout.LayoutParams(-1,-1));
        setContentView(root);
        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(true); // Only file-picker URIs granted by Android.
        settings.setAllowFileAccessFromFileURLs(false);
        settings.setAllowUniversalAccessFromFileURLs(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setSupportMultipleWindows(false);
        android.webkit.CookieManager.getInstance().setAcceptThirdPartyCookies(web,false);
        transport=new NativeTransport(this,web);
        web.setWebViewClient(new WebViewClient(){
            @Override public void onPageFinished(WebView v,String url){if(url.startsWith(ORIGIN+"/"))transport.connect();}
            @Override public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest request){
                Uri uri=request.getUrl();
                if(!HOST.equals(uri.getHost())||!"https".equals(uri.getScheme())) return null;
                try{
                    if(!"GET".equals(request.getMethod()))return reply(405,"{\"error\":\"Method not allowed\"}");
                    if("/api/search".equals(uri.getPath()))return search(uri.getQueryParameter("q"));
                    if("/api/stream".equals(uri.getPath()))return stream(uri.getQueryParameter("id"));
                    String path=uri.getPath(); if("/".equals(path))path="/index.html";
                    if(!path.matches("/[a-zA-Z0-9_.-]+"))return reply(404,"{\"error\":\"Not found\"}");
                    String mime=path.endsWith(".html")?"text/html":path.endsWith(".css")?"text/css":path.endsWith(".js")||path.endsWith(".mjs")?"text/javascript":path.endsWith(".svg")?"image/svg+xml":path.endsWith(".png")?"image/png":"application/json";
                    return new WebResourceResponse(mime,"UTF-8",200,"OK",Collections.singletonMap("Cache-Control","no-cache"),getAssets().open("www"+path));
                }catch(Exception e){return reply(503,"{\"error\":\"The music source is unavailable. Try again or import audio.\"}");}
            }
            @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){
                if(!r.isForMainFrame())return false;
                Uri uri=r.getUrl();
                if(HOST.equals(uri.getHost())&&"https".equals(uri.getScheme())){
                    if("/export-backup".equals(uri.getPath())){prepareSave();return true;}
                    return !"/".equals(uri.getPath())&&!"/index.html".equals(uri.getPath());
                }
                if("https".equals(uri.getScheme()))openExternal(uri);
                return true;
            }
            @Override public void onReceivedSslError(WebView view,android.webkit.SslErrorHandler handler,android.net.http.SslError error){handler.cancel();}
        });
        web.setWebChromeClient(new WebChromeClient(){
            @Override public boolean onShowFileChooser(WebView v,ValueCallback<Uri[]> callback,FileChooserParams params){
                if(fileCallback!=null)fileCallback.onReceiveValue(null);
                fileCallback=callback;
                try{startActivityForResult(params.createIntent(),PICK_AUDIO);}catch(ActivityNotFoundException e){fileCallback.onReceiveValue(null);fileCallback=null;toast("No file picker found on this phone.");}
                return true;
            }
        });
        web.loadUrl(ORIGIN+"/");
    }
    private void openExternal(Uri uri){try{startActivity(new Intent(Intent.ACTION_VIEW,uri));}catch(ActivityNotFoundException e){toast("No browser available.");}}
    private void prepareSave(){
        if(!web.getUrl().startsWith(ORIGIN+"/"))return;
        web.evaluateJavascript("window.__mehfilBackupText || ''",value->{try{
            String text=new JSONArray("["+value+"]").getString(0);
            if(text.length()>4*1024*1024||!"mehfil".equals(new JSONObject(text).optString("app")))throw new Exception();
            backupText=text;
            Intent save=new Intent(Intent.ACTION_CREATE_DOCUMENT);save.addCategory(Intent.CATEGORY_OPENABLE);save.setType("application/json");save.putExtra(Intent.EXTRA_TITLE,"mehfil-collection.json");startActivityForResult(save,SAVE_BACKUP);
        }catch(Exception e){toast("Prepare the backup again before saving.");}});
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request==PICK_AUDIO&&fileCallback!=null){fileCallback.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(result,data));fileCallback=null;}
        if(request==SAVE_BACKUP){if(result==RESULT_OK&&data!=null&&data.getData()!=null&&backupText!=null){try(OutputStream out=getContentResolver().openOutputStream(data.getData())){if(out==null)throw new IOException();out.write(backupText.getBytes(StandardCharsets.UTF_8));toast("Collection backup saved.");}catch(Exception e){toast("Could not save the backup. Please try again.");}}backupText=null;}
    }
    private void toast(String text){Toast.makeText(this,text,Toast.LENGTH_LONG).show();}
    @Override public void onBackPressed(){web.evaluateJavascript("(()=>{const d=document.querySelector('dialog[open]');if(d){d.close();return true;}return false;})()",closed->{if(!"true".equals(closed)){if(web.canGoBack())web.goBack();else super.onBackPressed();}});}
    @Override protected void onStop(){PlaybackService.command("save",new JSONObject());super.onStop();}
    @Override protected void onDestroy(){if(transport!=null)transport.close();if(fileCallback!=null)fileCallback.onReceiveValue(null);web.destroy();super.onDestroy();}
    private static WebResourceResponse reply(int status,String body){Map<String,String> headers=new HashMap<>();headers.put("Cache-Control","no-store");headers.put("X-Content-Type-Options","nosniff");return new WebResourceResponse("application/json","UTF-8",status,status==200?"OK":"Request unavailable",headers,new ByteArrayInputStream(body.getBytes(StandardCharsets.UTF_8)));}
    private static JSONObject getJson(String endpoint)throws Exception{
        URL url=new URL(endpoint);String host=url.getHost();
        if(!"https".equals(url.getProtocol())||!(host.equals("saavn.sumit.co")||host.equals("itunes.apple.com")))throw new IOException("Invalid provider");
        HttpURLConnection c=(HttpURLConnection)url.openConnection();c.setConnectTimeout(12000);c.setReadTimeout(12000);c.setInstanceFollowRedirects(false);c.setRequestProperty("Accept","application/json");c.setRequestProperty("User-Agent","Mehfil/1.0");
        try{if(c.getResponseCode()!=200)throw new IOException("Provider unavailable");try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[8192];int n,total=0;while((n=in.read(b))!=-1){total+=n;if(total>6*1024*1024)throw new IOException("Response too large");out.write(b,0,n);}return new JSONObject(new String(out.toByteArray(),StandardCharsets.UTF_8));}}finally{c.disconnect();}
    }
    private static String safeUrl(String value){try{URI u=new URI(value);return "https".equals(u.getScheme())?value:"";}catch(Exception e){return "";}}
    private static WebResourceResponse search(String q)throws Exception{
        if(q==null||q.trim().length()<2||q.length()>120)return reply(400,"{\"error\":\"Search using 2–120 characters.\"}");
        String encoded=URLEncoder.encode(q.trim(),"UTF-8");JSONArray songs=new JSONArray();JSONObject result=new JSONObject();
        try{
            JSONObject response=getJson("https://saavn.sumit.co/api/search/songs?limit=24&query="+encoded);if(!response.optBoolean("success"))throw new IOException();JSONArray list=response.getJSONObject("data").getJSONArray("results");
            for(int i=0;i<list.length();i++){JSONObject s=list.getJSONObject(i);JSONObject t=new JSONObject();t.put("id",s.getString("id"));t.put("title",s.optString("name","Unknown song"));t.put("duration",s.optInt("duration"));t.put("source","saavn");t.put("album",s.optJSONObject("album")==null?"":s.getJSONObject("album").optString("name"));StringBuilder artist=new StringBuilder();JSONObject artists=s.optJSONObject("artists");JSONArray people=artists==null?null:artists.optJSONArray("primary");if(people!=null)for(int j=0;j<people.length();j++){if(j>0)artist.append(", ");artist.append(people.getJSONObject(j).optString("name"));}t.put("artist",artist.length()>0?artist.toString():"Unknown artist");JSONArray images=s.optJSONArray("image");if(images!=null&&images.length()>0)t.put("image",safeUrl(images.getJSONObject(images.length()-1).optString("url")));songs.put(t);}
            result.put("source","JioSaavn · unofficial connection");result.put("fallback",false);
        }catch(Exception e){
            JSONObject response=getJson("https://itunes.apple.com/search?entity=song&country=IN&limit=24&term="+encoded);JSONArray list=response.getJSONArray("results");for(int i=0;i<list.length();i++){JSONObject s=list.getJSONObject(i);String preview=safeUrl(s.optString("previewUrl"));if(preview.isEmpty())continue;JSONObject t=new JSONObject();t.put("id",s.optString("trackId"));t.put("title",s.optString("trackName"));t.put("artist",s.optString("artistName"));t.put("album",s.optString("collectionName"));t.put("source","preview");t.put("preview",preview);t.put("duration",30);t.put("image",safeUrl(s.optString("artworkUrl100")));songs.put(t);}result.put("source","Apple previews · approximately 30 seconds, not full tracks");result.put("fallback",true);
        }
        result.put("tracks",songs);return reply(200,result.toString());
    }
    public static String resolveAudio(JSONObject track)throws Exception{
        if("preview".equals(track.optString("source"))){String u=safeUrl(track.optString("preview"));String host=new URI(u).getHost();if(host==null||!(host.equals("itunes.apple.com")||host.endsWith(".itunes.apple.com")||host.endsWith(".mzstatic.com")))throw new IOException("Invalid preview host");return u;}
        String id=track.optString("id");if(!id.matches("[\\w-]{1,50}"))throw new IOException("Invalid catalog song ID");
        JSONObject response=getJson("https://saavn.sumit.co/api/songs/"+id);JSONArray streams=response.getJSONArray("data").getJSONObject(0).getJSONArray("downloadUrl");String selected="";int best=-1;for(int i=0;i<streams.length();i++){JSONObject entry=streams.getJSONObject(i);String u=safeUrl(entry.optString("url"));String host;try{host=new URI(u).getHost();}catch(Exception ignored){continue;}if(host==null||!(host.equals("saavncdn.com")||host.endsWith(".saavncdn.com")))continue;int score=0;try{score=Integer.parseInt(entry.optString("quality").replaceAll("[^0-9]",""));}catch(Exception ignored){}if(score>best){best=score;selected=u;}}if(selected.isEmpty())throw new IOException("This song is currently unavailable. Try another song.");return selected;
    }
    private static WebResourceResponse stream(String id)throws Exception{
        if(id==null||!id.matches("[\\w-]{1,50}"))return reply(400,"{\"error\":\"Invalid song ID.\"}");
        try{JSONObject response=getJson("https://saavn.sumit.co/api/songs/"+id);JSONArray streams=response.getJSONArray("data").getJSONObject(0).getJSONArray("downloadUrl");String selected="",quality="";int best=-1;for(int i=0;i<streams.length();i++){JSONObject item=streams.getJSONObject(i);String u=safeUrl(item.optString("url"));int score=0;try{score=Integer.parseInt(item.optString("quality").replaceAll("[^0-9]",""));}catch(Exception ignored){}if(!u.isEmpty()&&score>best){best=score;selected=u;quality=item.optString("quality");}}if(selected.isEmpty())throw new IOException();return reply(200,new JSONObject().put("url",selected).put("quality",quality).toString());}catch(Exception e){return reply(503,"{\"error\":\"This song cannot be streamed right now. Try again or open YouTube.\"}");}
    }
}
