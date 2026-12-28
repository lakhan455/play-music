package in.mehfil.music;

import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.graphics.*;
import android.media.*;
import android.media.session.*;
import android.os.*;import android.net.*;
import org.json.*;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;

/** Audio lives in this service, independently of the WebView/Activity. */
public final class PlaybackService extends Service {
    public static volatile PlaybackService instance;
    private static volatile String pendingPlay;
    private static final String CHANNEL="play_music_playback";
    private static final int NOTIFICATION=42;
    private final Handler main=new Handler(Looper.getMainLooper());
    private final ExecutorService network=Executors.newFixedThreadPool(2);
    private final ExecutorService prefetchNetwork=Executors.newSingleThreadExecutor();
    private final ExecutorService artworkNetwork=Executors.newSingleThreadExecutor();
    private MediaPlayer player;
    private MediaSession session;
    private AudioManager audioManager;
    private AudioFocusRequest focus;
    private JSONObject track;
    private JSONArray order=new JSONArray(),queue=new JSONArray();
    private int cursor=-1;
    private volatile int generation=0;
    private long position=0,duration=0,lastSave=0;
    private final RecoveryBudget recovery=new RecoveryBudget();private boolean waitingNetwork=false,userIntent=false;private int recoveryGeneration=0;private ConnectivityManager connectivity;private ConnectivityManager.NetworkCallback connectivityCallback;
    private boolean seeking=false,prepared=false,loading=false,playing=false,shuffle=false,repeat=false,playlistRun=false,resumeOnGain=false;
    private float volume=.8f;
    private String error="";
    private Bitmap artwork;
    private String stage="idle",failureStage="",errorCode="";
    private long receivedBytes=0,totalBytes=0,attemptStarted=0,startupElapsedMs=0,resolveElapsedMs=0,openElapsedMs=0,startElapsedMs=0;private String audioPath="none";
    private AudioCache audioCache;
    private volatile RangeReader openingRange;private MediaDataSource streamData;private int prepareSequence;private boolean buffering=false;
    private volatile String snapshot="{}";
    private final SleepTimer sleepTimer=new SleepTimer();
    private final BroadcastReceiver noisy=new BroadcastReceiver(){@Override public void onReceive(Context c,Intent i){pause(true);}};
    private final Runnable tick=new Runnable(){@Override public void run(){if(sleepTimer.due(SystemClock.elapsedRealtime()))pause(true);updateSnapshot();if(SystemClock.elapsedRealtime()-lastSave>5000)persist();main.postDelayed(this,1000);}};

    public static void play(Context c,JSONObject data){
        pendingPlay=data.toString();
        c.startForegroundService(new Intent(c,PlaybackService.class).setAction("play"));
    }
    public static JSONObject state(Context c){
        try{if(instance!=null)return new JSONObject(instance.snapshot);
            JSONObject saved=new JSONObject(c.getSharedPreferences("play_music",0).getString("session","{}"));
            saved.put("active",false).put("playing",false).put("loading",false).put("restored",true).put("sleepMode","off").put("sleepDeadline",0).put("error","");return saved;
        }catch(Exception e){return new JSONObject();}
    }
    public static void resetAccount(Context c,String owner){PlaybackService s=instance;if(s!=null){s.stopPlayback();s.track=null;s.queue=new JSONArray();s.order=new JSONArray();s.snapshot="{}";}pendingPlay=null;c.getSharedPreferences("play_music",0).edit().remove("session").putString("owner",owner).commit();}
    /** Called on the main thread before deleting a selected offline file. */
    public static void forgetDownload(Context c,String id){
        PlaybackService s=instance;
        if(s!=null&&s.track!=null&&id.equals(DeviceAudio.fileId(s.track.optString("source"),s.track.optString("id")))){s.stopPlayback();s.track=null;s.snapshot="{}";}
        try{if(pendingPlay!=null&&id.equals(DeviceAudio.fileId(new JSONObject(pendingPlay).getJSONObject("track").optString("source"),new JSONObject(pendingPlay).getJSONObject("track").optString("id"))))pendingPlay=null;}catch(Exception ignored){}
        try{JSONObject saved=new JSONObject(c.getSharedPreferences("play_music",0).getString("session","{}"));if(saved.optJSONObject("track")!=null&&id.equals(DeviceAudio.fileId(saved.getJSONObject("track").optString("source"),saved.getJSONObject("track").optString("id"))))c.getSharedPreferences("play_music",0).edit().remove("session").commit();}catch(Exception ignored){}
    }
    public static void command(String action,JSONObject data){PlaybackService s=instance;if(s!=null)s.main.post(()->s.dispatch(action,data));}
    @Override public void onCreate(){super.onCreate();AudioSettings.init(this);instance=this;audioCache=new AudioCache(new File(getCacheDir(),"audio-cache"));
        NotificationChannel channel=new NotificationChannel(CHANNEL,"Music playback",NotificationManager.IMPORTANCE_LOW);channel.setSound(null,null);channel.setShowBadge(false);channel.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);getSystemService(NotificationManager.class).createNotificationChannel(channel);
        audioManager=(AudioManager)getSystemService(AUDIO_SERVICE);
        AudioAttributes attrs=new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build();
        focus=new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN).setAudioAttributes(attrs).setOnAudioFocusChangeListener(change->{
            if(change==AudioManager.AUDIOFOCUS_LOSS){resumeOnGain=false;pause(true);}
            else if(change==AudioManager.AUDIOFOCUS_LOSS_TRANSIENT){resumeOnGain=playing;pause(false);}
            else if(change==AudioManager.AUDIOFOCUS_GAIN){applyVolume(1);if(resumeOnGain){resumeOnGain=false;resume();}}
            else if(change==AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK)applyVolume(.2f);
        },main).build();
        session=new MediaSession(this,"Row Music");session.setFlags(MediaSession.FLAG_HANDLES_MEDIA_BUTTONS|MediaSession.FLAG_HANDLES_TRANSPORT_CONTROLS);
        session.setCallback(new MediaSession.Callback(){@Override public void onPlay(){resume();}@Override public void onPause(){pause(true);}@Override public void onSkipToNext(){next(false);}@Override public void onSkipToPrevious(){previous();}@Override public void onSeekTo(long p){seek(p);}@Override public void onStop(){stopPlayback();}},main);
        session.setActive(true);
        if(Build.VERSION.SDK_INT>=33)registerReceiver(noisy,new IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY),Context.RECEIVER_NOT_EXPORTED);else registerReceiver(noisy,new IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY));
        connectivity=(ConnectivityManager)getSystemService(CONNECTIVITY_SERVICE);connectivityCallback=new ConnectivityManager.NetworkCallback(){@Override public void onAvailable(Network n){main.post(()->networkReturned());}@Override public void onCapabilitiesChanged(Network n,NetworkCapabilities caps){if(caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED))main.post(()->networkReturned());}};try{connectivity.registerDefaultNetworkCallback(connectivityCallback);}catch(Exception ignored){}main.post(tick);
    }
    @Override public int onStartCommand(Intent intent,int flags,int id){
        if(intent==null){stopSelf();return START_NOT_STICKY;}
        String action=intent.getAction();
        if("play".equals(action)){
            String data=pendingPlay;pendingPlay=null;userIntent=true;waitingNetwork=false;++recoveryGeneration;recovery.reset();
            startForegroundNow();
            try{if(data==null)throw new Exception();JSONObject d=new JSONObject(data);JSONObject requested=validTrack(d.getJSONObject("track"));if(track!=null&&!track.optString("id").equals(requested.optString("id")))sleepTimer.trackChanged();track=requested;order=validList(d.optJSONArray("list"));queue=validList(d.optJSONArray("queue"));cursor=indexOf(order,track);shuffle=d.optBoolean("shuffle");repeat=d.optBoolean("repeat");playlistRun=d.optBoolean("playlistRun");volume=(float)Math.max(0,Math.min(1,d.optDouble("volume",.8)));startTrack(track,Math.max(0,d.optLong("position")),true,d.optBoolean("refreshStream"));}
            catch(Exception e){fail("The selected song could not be opened.");}
        }else dispatch(action,new JSONObject());
        return START_NOT_STICKY;
    }
    private void startForegroundNow(){Notification n=notification();if(Build.VERSION.SDK_INT>=29)startForeground(NOTIFICATION,n,ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);else startForeground(NOTIFICATION,n);}
    private void dispatch(String action,JSONObject d){if(action==null)return;
        switch(action){case "pause":pause(true);break;case "resume":resume();break;case "toggle":if(playing||loading)pause(true);else resume();break;case "next":next(false);break;case "previous":previous();break;case "seek":seek(d.optLong("position"));break;case "stop":stopPlayback();break;
        case "settings":shuffle=d.optBoolean("shuffle",shuffle);repeat=d.optBoolean("repeat",repeat);volume=(float)Math.max(0,Math.min(1,d.optDouble("volume",volume)));applyVolume(1);persist();break;
        case "queue":try{queue=validList(d.optJSONArray("queue"));playlistRun=d.optBoolean("playlistRun",playlistRun);persist();}catch(Exception ignored){}break;
        case "sleep":if(track!=null){sleepTimer.set(d.optString("mode"),d.optLong("durationMs",d.optLong("minutes")*60000),SystemClock.elapsedRealtime());persist();}break;
        case "save":persist();break;default:break;}
    }
    private void startTrack(JSONObject selected,long seek,boolean autoplay){startTrack(selected,seek,autoplay,false);}
    private void startTrack(JSONObject selected,long seek,boolean autoplay,boolean refresh){if(track==null||!track.optString("id").equals(selected.optString("id"))||!track.optString("source").equals(selected.optString("source")))recovery.reset();waitingNetwork=false;++recoveryGeneration;userIntent=autoplay;
        if(track!=null&&!track.optString("id").equals(selected.optString("id")))sleepTimer.trackChanged();track=selected;position=seek;duration=Math.max(0,selected.optLong("duration")*1000);error="";errorCode="";failureStage="";buffering=false;stage="resolving";receivedBytes=0;totalBytes=0;attemptStarted=SystemClock.elapsedRealtime();startupElapsedMs=0;resolveElapsedMs=0;openElapsedMs=0;startElapsedMs=0;audioPath="resolving";loading=true;playing=false;prepared=false;seeking=false;int token=++generation;
        main.postDelayed(()->{if(token==generation&&loading){errorCode="AUDIO_START_DEADLINE";fail("Audio did not become ready. Open playback details for the failure stage.");}},60000);
        releasePlayer();artwork=BitmapFactory.decodeResource(getResources(),R.drawable.ic_launcher);loadArtwork(selected,token);updateSession();updateSnapshot();persist();notifyPlayer();
        // Local files and complete cache hits must not wait behind a stalled provider request.
        try{
            File saved=DeviceAudio.find(new File(getFilesDir(),"music"),selected.optString("source"),selected.optString("id"));
            if(saved!=null){audioPath="offline";prepareTrack(selected,seek,autoplay,refresh,token,saved.getAbsolutePath(),null);return;}
            if("local".equals(selected.optString("source"))){errorCode="LOCAL_FILE_MISSING";fail("This audio file was removed. Download or import it again.");return;}
            if("saavn".equals(selected.optString("source"))){File hit=audioCache.cached(selected.getString("id"));if(hit!=null){audioPath="cache-hit";prepareTrack(selected,seek,autoplay,refresh,token,hit.getAbsolutePath(),null);return;}}
        }catch(Exception e){errorCode="LOCAL_FILE_ERROR";fail("Could not open saved audio. Try downloading it again.");return;}
        network.execute(()->{if(token!=generation)return;try{
            String source=selected.optString("source");
            String remote="jamendo".equals(source)?MainActivity.resolveJamendoAudio(selected.getString("id")):"audius".equals(source)?MainActivity.resolveAudiusAudio(selected.getString("id")):MainActivity.resolveAudio(selected,refresh);
            if(token!=generation)return;resolveElapsedMs=SystemClock.elapsedRealtime()-attemptStarted;
            main.post(()->{if(token==generation){stage="opening";updateSnapshot();}});
            long openStarted=SystemClock.elapsedRealtime();MediaDataSource supplied=null;
            if("saavn".equals(source)){RangeReader reader=null;try{reader=new RangeReader(remote);openingRange=reader;if(token!=generation){reader.close();if(openingRange==reader)openingRange=null;return;}reader.open();if(openingRange==reader)openingRange=null;if(token!=generation){reader.close();return;}supplied=new RangeAudioSource(reader);audioPath="range-stream";receivedBytes=reader.received();totalBytes=reader.size();}catch(Exception e){if(reader!=null)reader.close();if(openingRange==reader)openingRange=null;audioPath="direct-fallback";}}
            else audioPath="direct-stream";
            if(token!=generation){if(supplied!=null)supplied.close();return;}
            openElapsedMs=SystemClock.elapsedRealtime()-openStarted;prepareTrack(selected,seek,autoplay,refresh,token,remote,supplied);
        }catch(Exception e){main.post(()->{if(token==generation){errorCode=e instanceof java.net.SocketTimeoutException?"AUDIO_NETWORK_TIMEOUT":e.getMessage()!=null&&e.getMessage().startsWith("AUDIO_")?e.getMessage():"AUDIO_NETWORK_ERROR";fail("Audio connection failed ("+errorCode+"). Tap Retry.");}});}});
    }
    private void prepareTrack(JSONObject selected,long seek,boolean autoplay,boolean refresh,int token,String url,MediaDataSource supplied){
        main.post(()->{if(token!=generation){if(supplied!=null)try{supplied.close();}catch(Exception ignored){}return;}final int preparation=++prepareSequence;stage="preparing";updateSnapshot();String source=selected.optString("source");try{
                player=new MediaPlayer();player.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());player.setWakeMode(getApplicationContext(),PowerManager.PARTIAL_WAKE_LOCK);
                MediaPlayer.OnPreparedListener readyHandler=mp->{if(token!=generation||mp!=player)return;prepared=true;loading=false;stage="ready";startupElapsedMs=SystemClock.elapsedRealtime()-attemptStarted;duration=mp.getDuration();if("saavn".equals(selected.optString("source"))&&selected.optDouble("duration")>60&&duration<45000){fail("The source returned a short preview instead of the full song. Try another song or import your own audio.");return;}if(position>0){seeking=true;mp.seekTo(Math.min(position,Math.max(0,duration-100)),MediaPlayer.SEEK_CLOSEST);}if(autoplay)resume();else{updateSession();persist();notifyPlayer();}main.postDelayed(()->prefetchNext(token),700);};player.setOnPreparedListener(readyHandler);
                player.setOnSeekCompleteListener(mp->{if(token!=generation||mp!=player)return;seeking=false;position=mp.getCurrentPosition();updateSession();persist();});
                player.setOnCompletionListener(mp->{if(token!=generation||mp!=player)return;position=duration;playing=false;if(sleepTimer.completeSong()){pause(true);return;}if(repeat){position=0;mp.seekTo(0);resume();}else next(true);});
                player.setOnErrorListener((mp,what,extra)->{if(token==generation&&mp==player){if(supplied!=null){useDirectFallback(selected,autoplay,refresh,token,url);return true;}errorCode="MEDIA_"+what+"_"+extra;if("saavn".equals(selected.optString("source")))audioCache.invalidate(selected.optString("id"));fail("Audio playback failed ("+errorCode+"). Try another version.");}return true;});
                player.setOnInfoListener((mp,what,extra)->{if(token!=generation||mp!=player)return false;if(what==MediaPlayer.MEDIA_INFO_BUFFERING_START){buffering=true;main.postDelayed(()->{if(token==generation&&buffering&&userIntent){errorCode="AUDIO_NETWORK_STALL";fail("Audio stopped buffering. Reconnecting from your saved position.");}},25000);}else if(what==MediaPlayer.MEDIA_INFO_BUFFERING_END)buffering=false;updateSnapshot();return false;});
                applyVolume(1);if(supplied!=null){streamData=supplied;player.setDataSource(supplied);}else player.setDataSource(url);player.prepareAsync();main.postDelayed(()->{if(token==generation&&preparation==prepareSequence&&loading&&"preparing".equals(stage)){if(supplied!=null){useDirectFallback(selected,autoplay,refresh,token,url);return;}errorCode="local".equals(source)?"AUDIO_LOCAL_PREPARE_TIMEOUT":"AUDIO_STREAM_PREPARE_TIMEOUT";if("saavn".equals(selected.optString("source")))audioCache.invalidate(selected.optString("id"));fail("Audio could not be prepared. Tap Retry or find another version.");}},"local".equals(source)?5000:12000);

            }catch(Exception e){if(supplied!=null){useDirectFallback(selected,autoplay,refresh,token,url);return;}errorCode="AUDIO_PREPARE_EXCEPTION";fail("Audio could not be opened. Tap Retry or find another version.");}});
    }
    private void useDirectFallback(JSONObject selected,boolean autoplay,boolean refresh,int token,String url){if(token!=generation)return;if(player!=null&&prepared)try{position=player.getCurrentPosition();}catch(Exception ignored){}releasePlayer();prepared=false;loading=true;playing=false;audioPath="direct-fallback";prepareTrack(selected,position,autoplay,refresh,token,url,null);}
    private void resume(){if(track==null)return;userIntent=true;if(waitingNetwork){waitingNetwork=false;++recoveryGeneration;recovery.reset();}if(loading)return;if(!prepared||player==null){startTrack(track,position,true);return;}
        if(audioManager.requestAudioFocus(focus)!=AudioManager.AUDIOFOCUS_REQUEST_GRANTED){error="Another app is using audio. Tap play to retry.";updateSnapshot();notifyPlayer();return;}
        try{player.start();if(startElapsedMs==0)startElapsedMs=SystemClock.elapsedRealtime()-attemptStarted;playing=true;error="";updateSession();persist();notifyPlayer();}catch(Exception e){fail("Tap play to reopen this song.");}
    }
    private void pause(boolean abandon){if(waitingNetwork){error="";stage="paused";}userIntent=false;waitingNetwork=false;++recoveryGeneration;resumeOnGain=abandon?false:resumeOnGain;
        if(loading){++generation;loading=false;releasePlayer();prepared=false;}
        if(player!=null&&prepared){try{if(!seeking)position=player.getCurrentPosition();player.pause();}catch(Exception ignored){}}
        playing=false;if(abandon)audioManager.abandonAudioFocusRequest(focus);updateSession();persist();notifyPlayer();
    }
    private void seek(long value){position=Math.max(0,Math.min(value,duration>0?duration:value));if(prepared&&player!=null)try{seeking=true;player.seekTo(position,MediaPlayer.SEEK_CLOSEST);}catch(Exception ignored){}updateSession();persist();}
    private void next(boolean automatic){
        if(!playlistRun&&queue.length()>0){try{JSONObject t=queue.getJSONObject(0);JSONArray rest=new JSONArray();for(int i=1;i<queue.length();i++)rest.put(queue.get(i));queue=rest;startTrack(t,0,true);return;}catch(Exception ignored){}}
        int next=PlaybackOrder.next(order.length(),cursor,shuffle,new Random());
        if(next<0){pause(true);if(automatic)position=duration;persist();return;}
        cursor=next;try{startTrack(order.getJSONObject(cursor),0,true);}catch(Exception e){fail("The next song could not be loaded.");}
    }
    private void prefetchNext(int token){
        if(token!=generation||shuffle||repeat||!online())return;
        JSONObject next=!playlistRun&&queue.length()>0?queue.optJSONObject(0):order.optJSONObject(cursor+1);
        if(next==null||!"saavn".equals(next.optString("source"))||track!=null&&next.optString("id").equals(track.optString("id")))return;
        // Warm metadata only: do not download an entire next song in the background.
        prefetchNetwork.execute(()->{try{if(token!=generation||!online()||DeviceAudio.find(new File(getFilesDir(),"music"),next.optString("source"),next.optString("id"))!=null)return;MainActivity.resolveAudio(next);}catch(Exception ignored){}});
    }
    private boolean online(){try{NetworkCapabilities caps=connectivity.getNetworkCapabilities(connectivity.getActiveNetwork());return caps!=null&&caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)&&caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);}catch(Exception e){return false;}}
    private void networkReturned(){if(waitingNetwork&&userIntent&&online()&&"waiting_network".equals(stage))scheduleRecovery();}
    private void scheduleRecovery(){if(!waitingNetwork||!userIntent)return;if(!online()){stage="waiting_network";error="Connection lost. Waiting for internet; your position is saved.";updateSnapshot();return;}long delay=recovery.nextDelay();if(delay<0){waitingNetwork=false;stage="error";error="Automatic retries stopped. Tap Retry to reconnect.";updateSnapshot();return;}int ticket=++recoveryGeneration;stage="retry_wait";error="Reconnecting in "+(delay/1000)+" seconds · attempt "+recovery.attempts()+" of 3";main.postDelayed(()->{if(ticket!=recoveryGeneration||!userIntent||!waitingNetwork)return;if(!online()){stage="waiting_network";updateSnapshot();return;}waitingNetwork=false;startTrack(track,position,true,true);},delay);}
    private void previous(){if(position>3000){seek(0);return;}if(cursor>0){cursor--;try{startTrack(order.getJSONObject(cursor),0,true);}catch(Exception ignored){}}else seek(0);}
    private void stopPlayback(){sleepTimer.clear();pause(true);++generation;releasePlayer();session.setActive(false);stopForeground(STOP_FOREGROUND_REMOVE);stopSelf();}
    private void fail(String message){if(player!=null&&prepared)try{position=player.getCurrentPosition();}catch(Exception ignored){}startupElapsedMs=attemptStarted>0?SystemClock.elapsedRealtime()-attemptStarted:0;failureStage=stage;stage="error";++generation;loading=false;playing=false;prepared=false;error=message;releasePlayer();audioManager.abandonAudioFocusRequest(focus);if(userIntent&&track!=null&&!"local".equals(track.optString("source"))&&(errorCode.contains("NETWORK")||errorCode.contains("TIMEOUT")||errorCode.endsWith("DEADLINE")||errorCode.startsWith("MEDIA_"))){waitingNetwork=true;scheduleRecovery();}updateSession();persist();notifyPlayer();}
    private void releasePlayer(){buffering=false;RangeReader opening=openingRange;openingRange=null;if(opening!=null)opening.close();if(streamData!=null){try{streamData.close();}catch(Exception ignored){}streamData=null;}if(player!=null){try{player.reset();player.release();}catch(Exception ignored){}player=null;}}
    private void applyVolume(float factor){if(player!=null)try{player.setVolume(volume*factor,volume*factor);}catch(Exception ignored){}}
    /** Bound artwork work so an oversized image cannot exhaust service memory. */
    private void loadArtwork(JSONObject selected,int token){artworkNetwork.execute(()->{
        try{byte[] bytes=null;
            if("local".equals(selected.optString("source"))){
                MediaMetadataRetriever retriever=new MediaMetadataRetriever();
                try{File file=new File(new File(getFilesDir(),"music"),selected.getString("id")+".audio");retriever.setDataSource(file.getAbsolutePath());bytes=retriever.getEmbeddedPicture();}finally{retriever.release();}
            }else{
                String image=selected.optString("image");if(image.isEmpty())return;
                URL u=new URL(image);String host=u.getHost().toLowerCase(Locale.ROOT);
                if(!"https".equals(u.getProtocol())||!(host.equals("saavncdn.com")||host.endsWith(".saavncdn.com")||host.endsWith(".mzstatic.com")))return;
                HttpURLConnection c=(HttpURLConnection)u.openConnection();c.setConnectTimeout(8000);c.setReadTimeout(8000);c.setInstanceFollowRedirects(false);
                try{if(c.getResponseCode()!=200)return;try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] block=new byte[8192];int n;while((n=in.read(block))!=-1){if(out.size()+n>2*1024*1024)return;out.write(block,0,n);}bytes=out.toByteArray();}}finally{c.disconnect();}
            }
            if(bytes==null||bytes.length>2*1024*1024)return;
            BitmapFactory.Options opts=new BitmapFactory.Options();opts.inJustDecodeBounds=true;BitmapFactory.decodeByteArray(bytes,0,bytes.length,opts);
            if(opts.outWidth<1||opts.outHeight<1)return;opts.inSampleSize=1;while(opts.outWidth/opts.inSampleSize>512||opts.outHeight/opts.inSampleSize>512)opts.inSampleSize*=2;
            opts.inJustDecodeBounds=false;Bitmap bitmap=BitmapFactory.decodeByteArray(bytes,0,bytes.length,opts);if(bitmap==null)return;
            main.post(()->{if(token!=generation){bitmap.recycle();return;}artwork=bitmap;updateSession();notifyPlayer();});
        }catch(Exception ignored){/* The branded cover remains available when artwork is absent. */}
    });}
    private void updateSession(){
        if(session==null)return;long actions=PlaybackState.ACTION_PLAY|PlaybackState.ACTION_PAUSE|PlaybackState.ACTION_PLAY_PAUSE|PlaybackState.ACTION_SKIP_TO_NEXT|PlaybackState.ACTION_SKIP_TO_PREVIOUS|PlaybackState.ACTION_SEEK_TO|PlaybackState.ACTION_STOP;
        session.setPlaybackState(new PlaybackState.Builder().setActions(actions).setState(loading||buffering?PlaybackState.STATE_BUFFERING:playing?PlaybackState.STATE_PLAYING:PlaybackState.STATE_PAUSED,position,playing?1:0,SystemClock.elapsedRealtime()).build());
        MediaMetadata.Builder m=new MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_TITLE,track==null?"Row Music":track.optString("title")).putString(MediaMetadata.METADATA_KEY_ARTIST,track==null?"":track.optString("artist")).putString(MediaMetadata.METADATA_KEY_ALBUM,track==null?"":track.optString("album")).putLong(MediaMetadata.METADATA_KEY_DURATION,duration);
        if(artwork==null)artwork=BitmapFactory.decodeResource(getResources(),R.drawable.ic_launcher);if(artwork!=null)m.putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART,artwork).putBitmap(MediaMetadata.METADATA_KEY_ART,artwork);session.setMetadata(m.build());
    }
    private PendingIntent action(String name,int request){return PendingIntent.getService(this,request,new Intent(this,PlaybackService.class).setAction(name),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);}
    private Notification notification(){
        PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP|Intent.FLAG_ACTIVITY_CLEAR_TOP),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b=new Notification.Builder(this,CHANNEL).setSmallIcon(R.drawable.ic_notification).setContentTitle(track==null?"Row Music":track.optString("title")).setContentText(loading?"Loading your song…":track==null?"Your music, anywhere":track.optString("artist")).setContentIntent(open).setDeleteIntent(action("stop",4)).setVisibility(Notification.VISIBILITY_PUBLIC).setCategory(Notification.CATEGORY_TRANSPORT).setOnlyAlertOnce(true).setOngoing(playing||loading).setShowWhen(false).setColor(0xff121212).setColorized(true)
            .addAction(new Notification.Action.Builder(android.R.drawable.ic_media_previous,"Previous",action("previous",1)).build())
            .addAction(new Notification.Action.Builder(loading?android.R.drawable.ic_menu_close_clear_cancel:playing?android.R.drawable.ic_media_pause:android.R.drawable.ic_media_play,loading?"Cancel loading":playing?"Pause":"Play",action("toggle",2)).build())
            .addAction(new Notification.Action.Builder(android.R.drawable.ic_media_next,"Next",action("next",3)).build());
        if(session!=null)b.setStyle(new Notification.MediaStyle().setMediaSession(session.getSessionToken()).setShowActionsInCompactView(0,1,2));if(artwork!=null)b.setLargeIcon(artwork);return b.build();
    }
    private void notifyPlayer(){getSystemService(NotificationManager.class).notify(NOTIFICATION,notification());}
    private void updateSnapshot(){try{if(streamData instanceof RangeAudioSource)receivedBytes=((RangeAudioSource)streamData).received();if(player!=null&&prepared&&!seeking){position=player.getCurrentPosition();duration=player.getDuration();}JSONObject d=new JSONObject().put("active",true).put("playing",playing).put("loading",loading).put("buffering",buffering).put("position",position).put("duration",duration).put("queue",queue).put("list",order).put("shuffle",shuffle).put("repeat",repeat).put("playlistRun",playlistRun).put("volume",volume).put("sleepMode",sleepTimer.mode()).put("sleepDeadline",sleepTimer.mode().equals("timer")?System.currentTimeMillis()+sleepTimer.remaining(SystemClock.elapsedRealtime()):0).put("error",error).put("stage",stage).put("recoveryAttempts",recovery.attempts()).put("waitingNetwork",waitingNetwork).put("failureStage",failureStage).put("errorCode",errorCode).put("receivedBytes",receivedBytes).put("totalBytes",totalBytes).put("resolveMs",resolveElapsedMs).put("openMs",openElapsedMs).put("startMs",startElapsedMs).put("audioPath",audioPath).put("readyMs",startupElapsedMs).put("attemptMs",loading&&attemptStarted>0?SystemClock.elapsedRealtime()-attemptStarted:startupElapsedMs);if(track!=null)d.put("track",track);snapshot=d.toString();}catch(Exception ignored){}}
    private void persist(){updateSnapshot();if(track!=null)getSharedPreferences("play_music",0).edit().putString("session",snapshot).apply();lastSave=SystemClock.elapsedRealtime();}
    @Override public void onTaskRemoved(Intent root){persist();super.onTaskRemoved(root);}
    @Override public void onDestroy(){persist();if(connectivity!=null&&connectivityCallback!=null)try{connectivity.unregisterNetworkCallback(connectivityCallback);}catch(Exception ignored){}main.removeCallbacksAndMessages(null);++generation;releasePlayer();network.shutdownNow();prefetchNetwork.shutdownNow();artworkNetwork.shutdownNow();if(audioManager!=null)audioManager.abandonAudioFocusRequest(focus);if(session!=null)session.release();try{unregisterReceiver(noisy);}catch(Exception ignored){}instance=null;super.onDestroy();}
    @Override public IBinder onBind(Intent intent){return null;}
    private static int indexOf(JSONArray list,JSONObject t){for(int i=0;i<list.length();i++){JSONObject x=list.optJSONObject(i);if(x!=null&&x.optString("source").equals(t.optString("source"))&&x.optString("id").equals(t.optString("id")))return i;}return -1;}
    private static JSONArray validList(JSONArray input)throws Exception{JSONArray result=new JSONArray();if(input==null)return result;if(input.length()>1000)throw new IOException("Playback list too large");for(int i=0;i<input.length();i++)result.put(validTrack(input.getJSONObject(i)));return result;}
    public static JSONObject validTrack(JSONObject input)throws Exception{String id=input.optString("id"),source=input.optString("source");if(!id.matches("[A-Za-z0-9_-]{1,100}")||!Arrays.asList("local","saavn","preview","audius","jamendo").contains(source))throw new IOException("Invalid track");if("jamendo".equals(source)&&!JamendoPolicy.validId(id))throw new IOException("Invalid Jamendo track");JSONObject t=new JSONObject();for(String k:new String[]{"id","source","title","artist","album","image","preview","streamUrl"}){String value=input.optString(k,"");if(value.length()>2000)throw new IOException("Track value too long");t.put(k,value);}JSONArray variants=new JSONArray(),supplied=input.optJSONArray("streamOptions");if(supplied!=null)for(int i=0;i<Math.min(10,supplied.length());i++){JSONObject v=supplied.optJSONObject(i);if(v==null)continue;String url=v.optString("url");int quality=0;try{quality=Integer.parseInt(v.optString("quality").replaceAll("[^0-9]",""));}catch(Exception ignored){}if(url.length()<=2000&&StreamPolicy.allowed(url)&&quality>0&&quality<=512)variants.put(new JSONObject().put("url",url).put("quality",quality));}if(variants.length()>0)t.put("streamOptions",variants);t.put("streamExpiresAt",Math.min(input.optLong("streamExpiresAt"),System.currentTimeMillis()+StreamPolicy.TTL));double seconds=input.optDouble("duration",0);t.put("duration",Double.isNaN(seconds)||Double.isInfinite(seconds)?0:Math.max(0,seconds));return t;}
}
