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
import java.util.concurrent.*;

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
        super.onCreate(state);AudioSettings.init(this);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);
        root.setOnApplyWindowInsetsListener((view,insets)->{
            view.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());
            return insets.consumeSystemWindowInsets();
        });
        web = new WebView(this);
        web.setBackgroundColor(Color.BLACK);
        web.setNetworkAvailable(connected());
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
                    if("/api/search".equals(uri.getPath()))return search(uri.getQueryParameter("q"),uri.getQueryParameter("page"));
                    if("/api/stream".equals(uri.getPath()))return stream(uri.getQueryParameter("id"),"1".equals(uri.getQueryParameter("refresh")));
                    if("/api/catalog".equals(uri.getPath()))return catalog(uri);
                    if("/api/audius/stream".equals(uri.getPath()))return reply(200,new JSONObject().put("url",resolveAudiusAudio(uri.getQueryParameter("id"))).toString());
                    if("/api/audius/search".equals(uri.getPath()))return audiusSearch(uri);
                    if("/api/jamendo/search".equals(uri.getPath()))return jamendoSearch(uri);
                    if("/api/jamendo/stream".equals(uri.getPath()))return reply(200,new JSONObject().put("url",resolveJamendoAudio(uri.getQueryParameter("id"))).toString());
                    if("/api/youtube/search".equals(uri.getPath()))return youtubeSearch(uri.getQueryParameter("q"));
                    String path=uri.getPath(); if("/".equals(path))path="/index.html";
                    if(!path.matches("/(portraits/)?[a-zA-Z0-9_.-]+"))return reply(404,"{\"error\":\"Not found\"}");
                    String mime=path.endsWith(".html")?"text/html":path.endsWith(".css")?"text/css":path.endsWith(".js")||path.endsWith(".mjs")?"text/javascript":path.endsWith(".svg")?"image/svg+xml":path.endsWith(".png")?"image/png":path.endsWith(".jpg")?"image/jpeg":"application/json";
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
        handleAuth(getIntent());
    }
    @Override protected void onNewIntent(Intent intent){super.onNewIntent(intent);setIntent(intent);handleAuth(intent);}
    private void handleAuth(Intent intent){if(intent==null)return;GoogleLogin.consume(this,intent.getData(),(success,message)->{toast(message);if(web!=null)web.evaluateJavascript("window.dispatchEvent(new Event('play-music-auth-changed'))",null);});}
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
    @Override public void onBackPressed(){web.evaluateJavascript("(()=>{const all=document.querySelectorAll('dialog[open]');const d=all[all.length-1];if(d){if(d.dataset.required==='true')return true;d.close();return true;}return window.playMusicBack?window.playMusicBack():false;})()",closed->{if(!"true".equals(closed)){if(web.canGoBack())web.goBack();else super.onBackPressed();}});}
    private boolean connected(){try{android.net.ConnectivityManager cm=(android.net.ConnectivityManager)getSystemService(CONNECTIVITY_SERVICE);return cm!=null&&cm.getActiveNetwork()!=null;}catch(Exception e){return false;}}
    @Override protected void onResume(){super.onResume();if(web!=null)web.setNetworkAvailable(connected());if(web!=null&&web.getUrl()!=null&&web.getUrl().startsWith(ORIGIN+"/"))web.evaluateJavascript("window.dispatchEvent(new Event('play-music-auth-changed'))",null);}
    @Override protected void onStop(){PlaybackService.command("save",new JSONObject());super.onStop();}
    @Override protected void onDestroy(){if(transport!=null)transport.close();if(fileCallback!=null)fileCallback.onReceiveValue(null);web.destroy();super.onDestroy();}
    private static WebResourceResponse reply(int status,String body){Map<String,String> headers=new HashMap<>();headers.put("Cache-Control","no-store");headers.put("X-Content-Type-Options","nosniff");return new WebResourceResponse("application/json","UTF-8",status,status==200?"OK":"Request unavailable",headers,new ByteArrayInputStream(body.getBytes(StandardCharsets.UTF_8)));}
    private static JSONObject getJson(String endpoint)throws Exception{return getJson(endpoint,12000);}
    private static JSONObject getJson(String endpoint,int timeout)throws Exception{
        URL url=new URL(endpoint);String host=url.getHost();
        if(!"https".equals(url.getProtocol())||!(host.equals("play-music-catalog-lakhan455.onrender.com")))throw new IOException("Invalid provider");
        HttpURLConnection c=(HttpURLConnection)url.openConnection();c.setConnectTimeout(Math.min(timeout,10000));c.setReadTimeout(timeout);c.setInstanceFollowRedirects(false);c.setRequestProperty("Accept","application/json");c.setRequestProperty("User-Agent","PlayMusic/1.6");
        try{if(c.getResponseCode()!=200)throw new ProviderException(c.getResponseCode());try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[8192];int n,total=0;while((n=in.read(b))!=-1){total+=n;if(total>6*1024*1024)throw new IOException("Response too large");out.write(b,0,n);}return new JSONObject(new String(out.toByteArray(),StandardCharsets.UTF_8));}}finally{c.disconnect();}
    }
    private static final class ProviderException extends IOException{final int status;ProviderException(int status){super("Provider unavailable");this.status=status;}}
    private static final Map<String,String> searchCache=Collections.synchronizedMap(new LinkedHashMap<String,String>(32,.75f,true){@Override protected boolean removeEldestEntry(Map.Entry<String,String> e){return size()>32;}});
    private static volatile long searchBackoffUntil=0;
    private static String safeUrl(String value){try{URI u=new URI(value);return "https".equals(u.getScheme())?value:"";}catch(Exception e){return "";}}
    private static WebResourceResponse search(String q,String pageValue)throws Exception{
        if(q==null||q.trim().length()<3||q.length()>120)return reply(400,"{\"error\":\"Search using 3–120 characters.\"}");
        int page=1;try{if(pageValue!=null)page=Integer.parseInt(pageValue);}catch(Exception e){return reply(400,"{\"error\":\"Invalid page.\"}");}if(page<1||page>1000)return reply(400,"{\"error\":\"Invalid page.\"}");
        String cacheKey=q.trim().replaceAll("\\s+"," ").toLowerCase(Locale.ROOT)+"|"+page;
        String saved=searchCache.get(cacheKey);if(saved!=null){JSONObject entry=new JSONObject(saved);if(entry.optLong("expires")>System.currentTimeMillis())return reply(200,entry.getString("body"));searchCache.remove(cacheKey);}
        if(searchBackoffUntil>System.currentTimeMillis())return reply(429,new JSONObject().put("error","Music source is busy. Please try again shortly; your saved songs remain available.").put("retryAfter",Math.max(1,(searchBackoffUntil-System.currentTimeMillis())/1000)).toString());
        String encoded=URLEncoder.encode(q.trim(),"UTF-8");JSONArray songs=new JSONArray();JSONObject result=new JSONObject();
        try{
            JSONObject response=getJson("https://play-music-catalog-lakhan455.onrender.com/api/search/songs?limit=30&page="+page+"&query="+encoded,15000);if(!response.optBoolean("success"))throw new IOException();JSONArray list=response.getJSONObject("data").getJSONArray("results");
            for(int i=0;i<list.length();i++){JSONObject s=list.getJSONObject(i);JSONObject t=new JSONObject();t.put("id",s.getString("id"));t.put("title",s.optString("name","Unknown song"));t.put("duration",s.optInt("duration"));t.put("source","saavn");String ready=bestStream(s.optJSONArray("downloadUrl"));if(!ready.isEmpty()){t.put("streamUrl",ready);t.put("streamOptions",s.optJSONArray("downloadUrl"));t.put("streamExpiresAt",System.currentTimeMillis()+StreamPolicy.TTL);}t.put("album",s.optJSONObject("album")==null?"":s.getJSONObject("album").optString("name"));StringBuilder artist=new StringBuilder();JSONObject artists=s.optJSONObject("artists");JSONArray people=artists==null?null:artists.optJSONArray("primary");if(people!=null)for(int j=0;j<people.length();j++){if(j>0)artist.append(", ");artist.append(people.getJSONObject(j).optString("name"));}t.put("artist",artist.length()>0?artist.toString():"Unknown artist");JSONArray images=s.optJSONArray("image");if(images!=null&&images.length()>0)t.put("image",safeUrl(images.getJSONObject(images.length()-1).optString("url")));songs.put(t);}
            int total=response.getJSONObject("data").optInt("total");result.put("source","JioSaavn").put("fallback",false).put("page",page).put("total",total).put("hasMore",total>0?page*30<total:songs.length()==30);
        }catch(Exception e){
            if(e instanceof ProviderException&&((ProviderException)e).status==429){searchBackoffUntil=System.currentTimeMillis()+30000;return reply(429,"{\"error\":\"Music source is busy. Try again in 30 seconds. Your saved songs remain available.\",\"retryAfter\":30}");}
            return reply(503,"{\"error\":\"Full-song search did not respond in time. Try again later or play your saved audio. No 30-second previews have been substituted.\"}");
        }
        result.put("tracks",songs);String body=result.toString();searchCache.put(cacheKey,new JSONObject().put("expires",System.currentTimeMillis()+1200000).put("body",body).toString());return reply(200,body);
    }
    private static WebResourceResponse catalog(Uri uri)throws Exception{
        String kind=uri.getQueryParameter("kind"),q=uri.getQueryParameter("q"),id=uri.getQueryParameter("id"),rawPage=uri.getQueryParameter("page");
        int page=0;try{if(rawPage!=null)page=Integer.parseInt(rawPage);}catch(Exception e){return reply(400,"{\"error\":\"Invalid page.\"}");}
        if(page<0||page>10000)return reply(400,"{\"error\":\"Invalid page.\"}");
        String sort=uri.getQueryParameter("sort");if(sort==null)sort="popularity";if(!Arrays.asList("popularity","latest","alphabetical").contains(sort))return reply(400,"{\"error\":\"Invalid sort.\"}");
        String path;
        if("artist-search".equals(kind)||"playlist-search".equals(kind)){
            if(q==null||q.trim().length()<2||q.length()>120)return reply(400,"{\"error\":\"Enter at least two characters.\"}");
            path="/search/"+("artist-search".equals(kind)?"artists":"playlists")+"?query="+URLEncoder.encode(q.trim(),"UTF-8")+"&limit=30&page="+(page+1);
        }else if("artist".equals(kind)||"playlist".equals(kind)){
            if(id==null||!id.matches("[0-9]{1,20}"))return reply(400,"{\"error\":\"Invalid catalog ID.\"}");
            path="artist".equals(kind)?"/artists/"+id+"/songs?page="+page+"&sortBy="+sort+"&sortOrder="+("alphabetical".equals(sort)?"asc":"desc"):"/playlists?id="+id+"&page="+page+"&limit=30";
        }else return reply(400,"{\"error\":\"Invalid catalog request.\"}");
        try{return reply(200,getJson("https://play-music-catalog-lakhan455.onrender.com/api"+path,15000).toString());}
        catch(Exception e){int code=e instanceof java.net.SocketTimeoutException?504:e instanceof ProviderException&&((ProviderException)e).status==429?429:503;String message=code==504?"Collection server did not respond. Saved song lists are still available.":code==429?"The music source is busy. Try again shortly.":"Collection source is unavailable. Saved song lists are still available.";return reply(code,new JSONObject().put("error",message).toString());}
    }
    public static JSONObject offlineMetadata(String source,String id)throws Exception{
        if("audius".equals(source)){JSONObject t=audiusDownloadMetadata(id);t.put("url","https://discoveryprovider.audius.co/v1/tracks/"+id+"/download?app_name=PlayMusic");return t;}
        if(!"saavn".equals(source)||id==null||!id.matches("[A-Za-z0-9_-]{1,50}"))throw new IOException("Unsupported download source.");
        JSONObject s=getJson("https://play-music-catalog-lakhan455.onrender.com/api/songs/"+id,45000).getJSONArray("data").getJSONObject(0);if(!id.equals(s.optString("id")))throw new IOException("Song response did not match the requested track.");String url=bestStream(s.optJSONArray("downloadUrl"),320);if(url.isEmpty())throw new IOException("This song has no available full audio file.");
        StringBuilder artist=new StringBuilder();JSONObject people=s.optJSONObject("artists");JSONArray primary=people==null?null:people.optJSONArray("primary");if(primary!=null)for(int i=0;i<primary.length();i++){if(i>0)artist.append(", ");artist.append(primary.getJSONObject(i).optString("name"));}
        JSONObject t=new JSONObject().put("url",url).put("title",s.optString("name","Downloaded song")).put("artist",artist.length()>0?artist.toString():"Unknown artist").put("duration",s.optInt("duration")).put("album",s.optJSONObject("album")==null?"":s.getJSONObject("album").optString("name"));JSONArray images=s.optJSONArray("image");if(images!=null&&images.length()>0)t.put("image",safeUrl(images.getJSONObject(images.length()-1).optString("url")));return t;
    }
    public static JSONObject audiusDownloadMetadata(String id)throws Exception{
        if(id==null||!id.matches("[A-Za-z0-9_-]{1,100}"))throw new IOException("Invalid Audius track");JSONObject t=getJson("https://discoveryprovider.audius.co/v1/tracks/"+id+"?app_name=PlayMusic",12000).getJSONObject("data");
        if(!t.optBoolean("is_downloadable")||t.optBoolean("is_download_gated")||!t.optBoolean("is_available",true)||t.optBoolean("is_delete")||t.optBoolean("is_stream_gated")||t.optJSONArray("access_authorities")!=null&&t.getJSONArray("access_authorities").length()>0||t.optJSONArray("allowed_api_keys")!=null&&t.getJSONArray("allowed_api_keys").length()>0)throw new IOException("This artist has not enabled public downloads for this song.");
        JSONObject result=new JSONObject().put("title",t.optString("title","Downloaded song")).put("artist",t.optJSONObject("user")==null?"Audius artist":t.getJSONObject("user").optString("name","Audius artist")).put("album","").put("duration",t.optInt("duration"));if(t.optJSONObject("artwork")!=null)result.put("image",safeUrl(t.getJSONObject("artwork").optString("480x480")));return result;
    }
    public static String resolveAudiusAudio(String id)throws Exception{
        if(id==null||!id.matches("[A-Za-z0-9_-]{1,100}"))throw new IOException("Invalid Audius track");
        JSONObject t=getJson("https://discoveryprovider.audius.co/v1/tracks/"+id+"?app_name=PlayMusic",12000).getJSONObject("data");
        if(!t.optBoolean("is_streamable")||!t.optBoolean("is_available",true)||t.optBoolean("is_delete")||t.optBoolean("is_unlisted")||t.optBoolean("is_stream_gated")||t.optJSONArray("access_authorities")!=null&&t.getJSONArray("access_authorities").length()>0||t.optJSONArray("allowed_api_keys")!=null&&t.getJSONArray("allowed_api_keys").length()>0)throw new IOException("Audius track is unavailable or restricted");
        String url=t.getJSONObject("stream").getString("url");URI u=new URI(url);String h=u.getHost();boolean node=false;if(h!=null)for(String domain:new String[]{"audius.co","monophonic.digital","theblueprint.xyz","figment.io","staked.cloud","open-audio-validator.com"})if(h.equals(domain)||h.endsWith("."+domain))node=true;
        if(!"https".equals(u.getScheme())||u.getUserInfo()!=null||u.getPort()!=-1&&u.getPort()!=443||!node||!u.getPath().matches("/tracks/cidstream/[A-Za-z0-9]+"))throw new IOException("Unsupported Audius audio node");return url;
    }
    public static String resolveJamendoAudio(String id)throws Exception{
        if(!JamendoPolicy.validId(id))throw new IOException("Invalid Jamendo track");
        String url=getJson("https://play-music-catalog-lakhan455.onrender.com/api/jamendo/stream?id="+id,10000).getString("url");
        if(!JamendoPolicy.allowed(url))throw new IOException("Jamendo returned an unsupported stream");return url;
    }
    private static WebResourceResponse jamendoSearch(Uri uri)throws Exception{
        String q=uri.getQueryParameter("q"),pageText=uri.getQueryParameter("page");int page=1;try{if(pageText!=null)page=Integer.parseInt(pageText);}catch(Exception e){return reply(400,"{\"error\":\"Invalid page\"}");}
        if(q==null||q.trim().length()<3||q.length()>120||page<1||page>1000)return reply(400,"{\"error\":\"Invalid search\"}");
        try{return reply(200,getJson("https://play-music-catalog-lakhan455.onrender.com/api/jamendo/search?q="+URLEncoder.encode(q.trim(),"UTF-8")+"&page="+page,10000).toString());}catch(Exception e){return reply(503,"{\"error\":\"Jamendo is unavailable. Other sources can still respond.\"}");}
    }
    private static WebResourceResponse audiusSearch(Uri uri)throws Exception{
        String q=uri.getQueryParameter("q");int page=1;try{String raw=uri.getQueryParameter("page");if(raw!=null)page=Integer.parseInt(raw);}catch(Exception e){return reply(400,"{\"error\":\"Invalid page\"}");}
        if(q==null||q.trim().length()<3||q.length()>120||page<1||page>1000)return reply(400,"{\"error\":\"Invalid search\"}");
        try{JSONArray raw=getJson("https://discoveryprovider.audius.co/v1/tracks/search?query="+URLEncoder.encode(q.trim(),"UTF-8")+"&limit=20&offset="+((page-1)*20)+"&app_name=PlayMusic",14000).getJSONArray("data"),tracks=new JSONArray();
        for(int i=0;i<raw.length();i++){JSONObject x=raw.getJSONObject(i);if(!x.optString("id").matches("[A-Za-z0-9_-]{1,100}")||!x.optBoolean("is_streamable")||!x.optBoolean("is_available",true)||x.optBoolean("is_delete")||x.optBoolean("is_unlisted")||x.optBoolean("is_stream_gated")||x.optJSONArray("access_authorities")!=null&&x.getJSONArray("access_authorities").length()>0||x.optJSONArray("allowed_api_keys")!=null&&x.getJSONArray("allowed_api_keys").length()>0)continue;
        JSONObject t=new JSONObject().put("source","audius").put("id",x.getString("id")).put("title",x.optString("title","Unknown song")).put("artist",x.optJSONObject("user")==null?"Audius artist":x.getJSONObject("user").optString("name","Audius artist")).put("duration",x.optInt("duration")).put("downloadAllowed",x.optBoolean("is_downloadable")&&!x.optBoolean("is_download_gated")).put("album","");JSONObject art=x.optJSONObject("artwork");if(art!=null)t.put("image",safeUrl(art.optString("480x480")));tracks.put(t);}
        return reply(200,new JSONObject().put("tracks",tracks).put("page",page).put("hasMore",raw.length()==20).put("source","Audius").toString());}catch(Exception e){return reply(503,"{\"error\":\"Audius is unavailable. Other sources can still respond.\"}");}
    }
    private static WebResourceResponse youtubeSearch(String q)throws Exception{
        if(q==null||q.trim().length()<3||q.length()>120)return reply(400,"{\"error\":\"Enter 3–120 characters.\"}");
        try{return reply(200,getJson("https://play-music-catalog-lakhan455.onrender.com/api/youtube/search?q="+URLEncoder.encode(q.trim(),"UTF-8"),24000).toString());}
        catch(Exception e){return reply(503,"{\"error\":\"YouTube search is unavailable. Try again shortly.\"}");}
    }
    private static final Map<String,String> streamCache=Collections.synchronizedMap(new LinkedHashMap<String,String>(64,.75f,true){@Override protected boolean removeEldestEntry(Map.Entry<String,String> e){return size()>64;}});
    private static final ConcurrentMap<String,FutureTask<String>> streamLoads=new ConcurrentHashMap<>();
    private static String bestStream(JSONArray streams){return bestStream(streams,AudioSettings.target());}
    private static String bestStream(JSONArray streams,int target){String selected="";int best=Integer.MIN_VALUE;if(streams==null)return selected;for(int i=0;i<streams.length();i++){JSONObject entry=streams.optJSONObject(i);if(entry==null)continue;String url=entry.optString("url");if(!StreamPolicy.allowed(url))continue;int quality=0;try{quality=Integer.parseInt(entry.optString("quality").replaceAll("[^0-9]",""));}catch(Exception ignored){}int score=AudioSettings.score(quality,target);if(score>best){best=score;selected=url;}}return selected;}
    public static String resolveAudio(JSONObject track)throws Exception{return resolveAudio(track,false);}
    public static String resolveAudio(JSONObject track,boolean refresh)throws Exception{
        if(!"saavn".equals(track.optString("source")))throw new IOException("This item does not contain a supported full-song stream.");
        String id=track.optString("id");if(!id.matches("[\\w-]{1,50}"))throw new IOException("Invalid catalog song ID");
        long now=System.currentTimeMillis();
        if(!refresh){String saved=streamCache.get(id+"_"+AudioSettings.target());if(saved!=null){JSONObject c=new JSONObject(saved);if(StreamPolicy.fresh(c.optString("url"),c.optLong("expires"),now))return c.getString("url");streamCache.remove(id+"_"+AudioSettings.target());}
            String ready=track.optString("streamUrl");long expires=track.optLong("streamExpiresAt");JSONArray options=track.optJSONArray("streamOptions");boolean hasPreferred=false;if(StreamPolicy.fresh(ready,expires,now)&&options!=null){String preferred=bestStream(options);if(!preferred.isEmpty()){ready=preferred;hasPreferred=true;}}if((hasPreferred||AudioSettings.target()>=320)&&StreamPolicy.fresh(ready,expires,now)){streamCache.put(id+"_"+AudioSettings.target(),new JSONObject().put("url",ready).put("expires",expires).toString());return ready;}}
        final int target=AudioSettings.target();final String cacheKey=id+"_"+target;
        FutureTask<String> candidate=new FutureTask<>(()->{JSONObject response=getJson("https://play-music-catalog-lakhan455.onrender.com/api/songs/"+id);String selected=bestStream(response.getJSONArray("data").getJSONObject(0).optJSONArray("downloadUrl"),target);if(selected.isEmpty())throw new IOException("This song is currently unavailable. Try another song.");streamCache.put(cacheKey,new JSONObject().put("url",selected).put("expires",System.currentTimeMillis()+StreamPolicy.TTL).toString());return selected;});
        FutureTask<String> task=streamLoads.putIfAbsent(cacheKey,candidate);boolean leader=task==null;if(leader){task=candidate;task.run();}
        try{return task.get();}catch(ExecutionException e){Throwable cause=e.getCause();if(cause instanceof Exception)throw (Exception)cause;throw new IOException("Could not resolve audio",cause);}finally{if(leader)streamLoads.remove(cacheKey,task);}

    }
    private static WebResourceResponse stream(String id,boolean refresh)throws Exception{
        if(id==null||!id.matches("[\\w-]{1,50}"))return reply(400,"{\"error\":\"Invalid song ID.\"}");
        try{return reply(200,new JSONObject().put("url",resolveAudio(new JSONObject().put("source","saavn").put("id",id),refresh)).toString());}catch(Exception e){return reply(503,"{\"error\":\"Full song unavailable. Tap Retry to reconnect.\"}");}
    }
}
