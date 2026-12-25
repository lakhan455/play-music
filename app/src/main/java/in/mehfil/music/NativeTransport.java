package in.mehfil.music;
import android.app.Activity;
import android.Manifest;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.webkit.*;
import org.json.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

/** A message port handed only to our own HTTPS main document; no global JS interface. */
public final class NativeTransport {
    private static final String ORIGIN="https://appassets.androidplatform.net";
    private final Activity activity;private final WebView web;private final OfflineDownloads downloads;
    private final ExecutorService io=Executors.newSingleThreadExecutor();
    private final ExecutorService authIo=Executors.newSingleThreadExecutor();
    private final ThreadPoolExecutor warmIo=new ThreadPoolExecutor(1,1,0L,TimeUnit.MILLISECONDS,new ArrayBlockingQueue<Runnable>(1),new ThreadPoolExecutor.DiscardOldestPolicy());
    private final java.util.concurrent.atomic.AtomicInteger warmGeneration=new java.util.concurrent.atomic.AtomicInteger();
    private final Map<String,FileOutputStream> imports=new HashMap<>();
    private final Map<String,Long> lengths=new HashMap<>();
    private WebMessagePort port;private boolean closed;
    public NativeTransport(Activity activity,WebView web){this.activity=activity;this.web=web;this.downloads=OfflineDownloads.get(activity);this.downloads.attach();}
    public void connect(){if(closed||web.getUrl()==null||!web.getUrl().startsWith(ORIGIN+"/"))return;
        if(port!=null)port.close();WebMessagePort[] pair=web.createWebMessageChannel();port=pair[0];
        port.setWebMessageCallback(new WebMessagePort.WebMessageCallback(){@Override public void onMessage(WebMessagePort source,WebMessage message){try{String raw=message.getData();if(raw==null||raw.length()>2*1024*1024)throw new Exception();JSONObject request=new JSONObject(raw);String id=request.getString("id"),op=request.getString("op");JSONObject data=request.optJSONObject("data");if(data==null)data=new JSONObject();if(!id.matches("[0-9]{1,12}"))return;handle(source,id,op,data);}catch(Exception ignored){}}});
        web.postWebMessage(new WebMessage("play-music-native-v1",new WebMessagePort[]{pair[1]}),Uri.parse(ORIGIN));
    }
    private void handle(WebMessagePort source,String id,String op,JSONObject data){try{
        if(op.startsWith("cloud.")||"updates.check".equals(op)){final JSONObject input=data;io.execute(()->{try{reply(source,id,op.startsWith("cloud.")?AccountServices.cloud(activity,op,input):AccountServices.update(activity),null);}catch(Exception e){reply(source,id,null,e instanceof IOException?e.getMessage():"Could not read service response. Try again.");}});return;}
        if("updates.open".equals(op)){AccountServices.openUpdate(activity);reply(source,id,new JSONObject(),null);return;}
        if("account.activate".equals(op)){String owner=data.optString("owner");android.content.SharedPreferences prefs=activity.getSharedPreferences("play_music",0);String prior=prefs.getString("owner","");if(!prior.equals(owner)){PlaybackService.resetAccount(activity,owner);}reply(source,id,new JSONObject(),null);return;}
        if("audio.settings".equals(op)){if(data.has("quality"))AudioSettings.set(data.getString("quality"));reply(source,id,new JSONObject().put("quality",AudioSettings.mode()).put("target",AudioSettings.target()),null);return;}
        if(op.startsWith("download.")){JSONObject result=new JSONObject();switch(op){case "download.batch":result=downloads.batch(data.getJSONArray("tracks"));break;case "download.start":downloads.start(data.optString("source"),data.optString("id"));result.put("accepted",true);break;case "download.status":result=downloads.status();break;case "download.list":result=downloads.list();break;case "download.pause":downloads.pause();break;case "download.resume":downloads.resume();break;case "download.retry":if(data.has("id"))downloads.retry(data.optString("source"),data.optString("id"));else downloads.retry();break;case "download.settings":downloads.wifi(data.optBoolean("wifiOnly"));break;case "download.cancel":if(data.has("id"))downloads.cancel(data.optString("source"),data.optString("id"));else downloads.cancel();result.put("cancelled",true);break;case "download.remove":downloads.remove(data.optString("id"));break;default:throw new IOException("Unknown download action");}reply(source,id,result,null);return;}
        if("cache.stats".equals(op)||"cache.clear".equals(op)){io.execute(()->{try{AudioCache cache=new AudioCache(new File(activity.getCacheDir(),"audio-cache"));if("cache.clear".equals(op)){JSONObject track=PlaybackService.state(activity).optJSONObject("track");cache.clear(track!=null&&"saavn".equals(track.optString("source"))?track.optString("id"):"");}long[] usage=cache.usage();reply(source,id,new JSONObject().put("bytes",usage[0]).put("count",usage[1]).put("limit",AudioCache.MAX_CACHE),null);}catch(Exception e){reply(source,id,null,"Could not update audio cache");}});return;}
        if(op.startsWith("auth.")){if("auth.logout".equals(op))PlaybackService.resetAccount(activity,"");authIo.execute(()->{try{JSONObject r="auth.restore".equals(op)?GoogleLogin.restore(activity):"auth.status".equals(op)?GoogleLogin.status(activity):"auth.start".equals(op)?GoogleLogin.start(activity):"auth.logout".equals(op)?GoogleLogin.logout(activity):null;if(r==null)throw new IOException("Unknown account action");reply(source,id,r,null);}catch(Exception e){reply(source,id,null,e.getMessage());}});return;}
        if("share".equals(op)){String text=data.optString("text");if(text.isEmpty()||text.length()>2048)throw new IOException("Invalid share text");android.content.Intent send=new android.content.Intent(android.content.Intent.ACTION_SEND);send.setType("text/plain");send.putExtra(android.content.Intent.EXTRA_TEXT,text);activity.startActivity(android.content.Intent.createChooser(send,"Share song"));reply(source,id,new JSONObject().put("shared",true),null);return;}
        if("warm".equals(op)){JSONArray tracks=data.optJSONArray("tracks");final ArrayList<JSONObject> selected=new ArrayList<>();if(tracks!=null)for(int i=0;i<Math.min(2,tracks.length());i++){JSONObject t=PlaybackService.validTrack(tracks.getJSONObject(i));if("saavn".equals(t.optString("source")))selected.add(t);}final int ticket=warmGeneration.incrementAndGet();if(!selected.isEmpty())warmIo.execute(()->{for(JSONObject t:selected){if(closed||ticket!=warmGeneration.get())return;try{MainActivity.resolveAudio(t);}catch(Exception ignored){}}});reply(source,id,new JSONObject().put("accepted",true),null);return;}
        if("state".equals(op)){reply(source,id,PlaybackService.state(activity),null);return;}
        if("play".equals(op)){PlaybackService.validTrack(data.getJSONObject("track"));
            if(Build.VERSION.SDK_INT>=33&&activity.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED&&!activity.getPreferences(0).getBoolean("notificationAsked",false)){activity.getPreferences(0).edit().putBoolean("notificationAsked",true).apply();activity.requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},80);}
            PlaybackService.play(activity,data);reply(source,id,new JSONObject().put("accepted",true),null);return;
        }
        if("sleep".equals(op)&&PlaybackService.instance==null)throw new IOException("Start playback before setting a sleep timer.");
        if(Arrays.asList("pause","resume","toggle","next","previous","seek","stop","settings","queue","save","sleep").contains(op)){PlaybackService.command(op,data);reply(source,id,new JSONObject().put("accepted",true),null);return;}
        if(op.startsWith("file.")){final JSONObject input=data;io.execute(()->fileOperation(source,id,op,input));return;}
        throw new IOException("Unknown player command");
    }catch(Exception e){reply(source,id,null,e.getMessage()==null?"Player command failed":e.getMessage());}}
    private File directory(){File dir=new File(activity.getFilesDir(),"music");dir.mkdirs();return dir;}
    private void fileOperation(WebMessagePort source,String request,String op,JSONObject data){try{
        String id=data.optString("id");if(!id.matches("[A-Za-z0-9_-]{1,100}"))throw new IOException("Invalid local file ID");File file=new File(directory(),id+".audio"),temporary=new File(directory(),id+".tmp");JSONObject result=new JSONObject();
        switch(op){
            case "file.exists":result.put("exists",file.isFile());break;
            case "file.begin":if(imports.containsKey(id))imports.remove(id).close();imports.put(id,new FileOutputStream(temporary));lengths.put(id,0L);break;
            case "file.chunk":String chunk=data.optString("base64");if(chunk.length()>100000||!imports.containsKey(id))throw new IOException("Invalid audio transfer");byte[] bytes=android.util.Base64.decode(chunk,android.util.Base64.DEFAULT);long size=lengths.get(id)+bytes.length;if(size>100L*1024*1024)throw new IOException("Audio file exceeds 100 MB");imports.get(id).write(bytes);lengths.put(id,size);break;
            case "file.end":FileOutputStream out=imports.remove(id);if(out==null)throw new IOException("Audio transfer not started");out.close();long actual=lengths.remove(id);if(actual<=0||actual!=data.optLong("size")||!temporary.renameTo(file)){temporary.delete();throw new IOException("Audio copy incomplete. Please try again.");}break;
            case "file.abort":if(imports.containsKey(id))imports.remove(id).close();lengths.remove(id);temporary.delete();break;
            case "file.remove":if(file.exists()&&!file.delete())throw new IOException("Could not remove the native audio copy");break;
            default:throw new IOException("Unknown file operation");
        }
        reply(source,request,result,null);
    }catch(Exception e){reply(source,request,null,e.getMessage()==null?"Could not copy local audio":e.getMessage());}}
    private void reply(WebMessagePort source,String id,JSONObject result,String error){activity.runOnUiThread(()->{if(closed)return;try{JSONObject response=new JSONObject().put("id",id);if(error==null)response.put("result",result==null?new JSONObject():result);else response.put("error",error);source.postMessage(new WebMessage(response.toString()));}catch(Exception ignored){}});}
    public void close(){closed=true;if(port!=null)port.close();io.execute(()->{for(FileOutputStream out:imports.values())try{out.close();}catch(Exception ignored){}imports.clear();lengths.clear();});io.shutdown();authIo.shutdown();warmIo.shutdownNow();warmGeneration.incrementAndGet();}
}
