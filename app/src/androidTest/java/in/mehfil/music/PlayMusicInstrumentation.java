package in.mehfil.music;
import android.app.*;
import android.content.*;
import android.os.*;
import android.graphics.Bitmap;
import android.webkit.WebView;
import android.view.*;
import org.json.*;
import java.io.*;
import java.util.concurrent.*;

/** Device smoke test: complete real Google sign-in and singer onboarding before running. */
public final class PlayMusicInstrumentation extends Instrumentation {
    private Activity activity;private boolean nativeOnly;
    @Override public void onCreate(Bundle args){super.onCreate(args);nativeOnly=args!=null&&"true".equals(args.getString("nativeOnly"));start();}
    private void check(boolean condition,String message){if(!condition)throw new AssertionError(message);}
    private JSONObject state(){return PlaybackService.state(getTargetContext());}
    private void awaitPlaying()throws Exception{long until=System.currentTimeMillis()+15000;while(System.currentTimeMillis()<until){if(state().optBoolean("playing"))return;Thread.sleep(200);}throw new AssertionError("Native playback did not start: "+state());}
    private void waitPaused()throws Exception{long until=System.currentTimeMillis()+5000;while(System.currentTimeMillis()<until){if(!state().optBoolean("playing"))return;Thread.sleep(100);}throw new AssertionError("Pause action did not stop audio");}
    private android.service.notification.StatusBarNotification mediaNotification(NotificationManager manager)throws Exception{
        long until=System.currentTimeMillis()+15000;while(System.currentTimeMillis()<until){for(android.service.notification.StatusBarNotification n:manager.getActiveNotifications()){Notification value=n.getNotification();if(value.actions!=null&&value.actions.length>=3&&value.extras.getParcelable(Notification.EXTRA_MEDIA_SESSION)!=null)return n;}Thread.sleep(200);}throw new AssertionError("Media notification did not become visible: "+state());
    }
    private void wav(File f)throws Exception{try(DataOutputStream out=new DataOutputStream(new FileOutputStream(f))){int bytes=8000*2*75;out.writeBytes("RIFF");le(out,36+bytes);out.writeBytes("WAVEfmt ");le(out,16);out.writeShort(Short.reverseBytes((short)1));out.writeShort(Short.reverseBytes((short)1));le(out,8000);le(out,16000);out.writeShort(Short.reverseBytes((short)2));out.writeShort(Short.reverseBytes((short)16));out.writeBytes("data");le(out,bytes);byte[] block=new byte[8000];while(bytes>0){int n=Math.min(bytes,block.length);out.write(block,0,n);bytes-=n;}}}
    private void rangePlayback(File fixture)throws Exception{
        byte[] header=java.nio.file.Files.readAllBytes(fixture.toPath());byte[] bytes=new byte[16000*1200+44];System.arraycopy(header,0,bytes,0,44);java.nio.ByteBuffer.wrap(bytes).order(java.nio.ByteOrder.LITTLE_ENDIAN).putInt(4,bytes.length-8).putInt(40,bytes.length-44);
        RangeReader reader=new RangeReader("https://aac.saavncdn.com/silent-fixture",u->new java.net.HttpURLConnection(u){
            int first,last;
            public int getResponseCode(){String[] r=getRequestProperty("Range").substring(6).split("-");first=Integer.parseInt(r[0]);last=(int)Math.min(Long.parseLong(r[1]),bytes.length-1);return 206;}
            public String getHeaderField(String key){return "Content-Range".equals(key)?"bytes "+first+"-"+last+"/"+bytes.length:"ETag".equals(key)?"silent-fixture":null;}
            public InputStream getInputStream(){return new ByteArrayInputStream(bytes,first,last-first+1);}
            public void connect(){}public void disconnect(){}public boolean usingProxy(){return false;}
        });
        reader.open();android.media.MediaPlayer mp=new android.media.MediaPlayer();RangeAudioSource source=new RangeAudioSource(reader);
        try{mp.setDataSource(source);mp.prepare();check(mp.getDuration()>1199000,"Range source duration incorrect");mp.start();Thread.sleep(250);check(mp.isPlaying(),"Range source did not start");mp.seekTo(600000,android.media.MediaPlayer.SEEK_CLOSEST);Thread.sleep(500);check(mp.getCurrentPosition()>=599000,"Range source seek failed");check(reader.received()<bytes.length,"Range source fetched whole fixture");System.out.println("RANGE_MEDIA_SOURCE_OK: silent WAV start and seek; bytes="+reader.received()+"/"+bytes.length);}finally{source.close();mp.release();}
    }
    private void le(DataOutputStream out,int value)throws Exception{out.writeInt(Integer.reverseBytes(value));}
    private WebView web(View v){if(v instanceof WebView)return (WebView)v;if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){WebView found=web(g.getChildAt(i));if(found!=null)return found;}}return null;}
    private String js(WebView w,String script)throws Exception{CountDownLatch done=new CountDownLatch(1);String[] value={null};runOnMainSync(()->w.evaluateJavascript(script,result->{value[0]=result;done.countDown();}));if(!done.await(10,TimeUnit.SECONDS))throw new AssertionError("Player UI script timed out");return value[0];}
    private void awaitUI(WebView w,String condition)throws Exception{long until=System.currentTimeMillis()+15000;while(System.currentTimeMillis()<until){if("true".equals(js(w,condition)))return;Thread.sleep(250);}throw new AssertionError("Player UI did not reach: "+condition+"; browser="+js(w,"navigator.userAgent")+"; visible="+js(w,"document.body.innerText.slice(0,1600)"));}
    private void reloadUI(WebView w)throws Exception{
        String marker="load"+System.nanoTime();js(w,"document.body.dataset.uiSmoke="+JSONObject.quote(marker)+";true");runOnMainSync(()->w.reload());
        awaitUI(w,"!!document.body && document.body.dataset.uiSmoke!=="+JSONObject.quote(marker)+" && !!document.querySelector('[data-view=favourites]') && document.querySelector('[data-view=favourites]').onclick!==null");
    }
    private void shell(String command)throws Exception{try(android.os.ParcelFileDescriptor fd=getUiAutomation().executeShellCommand(command);InputStream in=new android.os.ParcelFileDescriptor.AutoCloseInputStream(fd)){byte[] b=new byte[1024];while(in.read(b)!=-1){}}}
    private void launchLogo(Context context)throws Exception{
        String scale=android.provider.Settings.Global.getString(context.getContentResolver(),"animator_duration_scale");
        try{
            shell("settings put global animator_duration_scale 1");
            long until=System.currentTimeMillis()+5000;while(!android.animation.ValueAnimator.areAnimatorsEnabled()&&System.currentTimeMillis()<until)Thread.sleep(50);
            check(android.animation.ValueAnimator.areAnimatorsEnabled(),"Animation fixture could not enable motion");
            LaunchLogoView[] logo=new LaunchLogoView[1];android.graphics.Bitmap[] frames=new android.graphics.Bitmap[2];
            runOnMainSync(()->{logo[0]=new LaunchLogoView(context);android.widget.FrameLayout root=(android.widget.FrameLayout)((android.view.ViewGroup)activity.findViewById(android.R.id.content)).getChildAt(0);root.addView(logo[0],new android.widget.FrameLayout.LayoutParams(-1,-1));logo[0].layout(0,0,root.getWidth(),root.getHeight());frames[0]=android.graphics.Bitmap.createBitmap(root.getWidth(),root.getHeight(),android.graphics.Bitmap.Config.ARGB_8888);logo[0].draw(new android.graphics.Canvas(frames[0]));});
            Thread.sleep(180);
            runOnMainSync(()->{frames[1]=android.graphics.Bitmap.createBitmap(logo[0].getWidth(),logo[0].getHeight(),android.graphics.Bitmap.Config.ARGB_8888);logo[0].draw(new android.graphics.Canvas(frames[1]));});
            check(!frames[0].sameAs(frames[1]),"Native logo did not animate between drawn frames");
            Thread.sleep(850);runOnMainSync(()->check(logo[0].getParent()==null,"Native logo did not dismiss"));
            frames[0].recycle();frames[1].recycle();
        }finally{shell("settings put global animator_duration_scale "+(scale==null?"1":scale));}
    }
    private void offlineColdLaunch(Context context,Intent launch)throws Exception{
        try{
            shell("cmd connectivity airplane-mode enable");shell("svc wifi disable");shell("svc data disable");
            android.net.ConnectivityManager cm=(android.net.ConnectivityManager)context.getSystemService(Context.CONNECTIVITY_SERVICE);
            long deadline=System.currentTimeMillis()+10000;while(cm.getActiveNetwork()!=null&&System.currentTimeMillis()<deadline)Thread.sleep(100);
            check(cm.getActiveNetwork()==null,"Airplane-mode fixture still has a network");
            JSONObject user=new JSONObject().put("id","session-restore-fixture").put("email","restore@example.test").put("name","Offline fixture");
            TokenVault.put(activity,"supabase_session",new JSONObject().put("access_token","fixture-only").put("refresh_token","fixture-only").put("expiresAt",0).put("user",user).toString());
            WebView old=web(activity.findViewById(android.R.id.content));js(old,"localStorage.removeItem('play-music-onboarded-session-restore-fixture');true");
            runOnMainSync(()->activity.finish());activity=startActivitySync(launch);waitForIdleSync();WebView offline=web(activity.findViewById(android.R.id.content));
            awaitUI(offline,"navigator.onLine===false && !document.querySelector('#welcomeScreen').open && !document.querySelector('#artistDialog').open && document.querySelector('#sessionLoading').hidden && document.body.classList.contains('downloads-view') && document.querySelectorAll('#tracks .row-play').length===1");
            check("true".equals(js(offline,"!document.querySelector('#studioIntro')")),"Removed banner still present");
            js(offline,"document.querySelector('#tracks .row-play').click();true");awaitPlaying();
            check("offline".equals(state().optString("audioPath")),"Airplane-mode playback did not use the saved file");
            PlaybackService.command("stop",new JSONObject());closeDialogs(offline);
        }finally{shell("cmd connectivity airplane-mode disable");shell("svc wifi enable");shell("svc data enable");TokenVault.remove(activity,"supabase_session");}
    }
    private void playlistUI(JSONObject track)throws Exception{
        WebView w=web(activity.findViewById(android.R.id.content));check(w!=null,"No player WebView");
        awaitUI(w,"!!document.querySelector('#nowLike') && !document.querySelector('#nowLike').disabled && document.querySelector('[data-view=favourites]').onclick!==null");
        js(w,"document.querySelector('[data-tab=collection]').click();true");awaitUI(w,"!document.querySelector('#libraryTools').hidden");
        js(w,"if(document.querySelector('#nowLike').getAttribute('aria-pressed')!=='true')document.querySelector('#nowLike').click();true");
        awaitUI(w,"JSON.parse(localStorage.getItem('play-music-account:'+encodeURIComponent("+JSONObject.quote(GoogleLogin.status(activity).getJSONObject("user").getString("id"))+")+':mehfil-favourites')||'[]').some(t=>t.id==='instrumentation-tone')");
        reloadUI(w);
        awaitUI(w,"document.querySelector('#nowLike').getAttribute('aria-pressed')==='true'");
        js(w,"document.querySelector('[data-view=favourites]').click();true");
        awaitUI(w,"!!document.querySelector('#tracks button[aria-label=\"Play Background playback test\"]')");
        js(w,"document.querySelector('#tracks button[aria-label=\"Play Background playback test\"]').click();true");
        awaitUI(w,"document.querySelector('#playerDialog').open && document.querySelector('#expandedTitle').textContent==='Background playback test'");
        js(w,"document.querySelector('#expandedAddPlaylist').click();true");awaitUI(w,"document.querySelector('#addPlaylistDialog').open");
        js(w,"document.querySelector('#createForSong').click();true");awaitUI(w,"document.querySelector('#playlistDialog').open");
        js(w,"document.querySelector('#playlistName').value='Device test playlist';document.querySelector('#playlistForm').requestSubmit();true");
        awaitUI(w,"!document.querySelector('#playlistDialog').open && JSON.parse(localStorage.getItem('play-music-account:'+encodeURIComponent("+JSONObject.quote(GoogleLogin.status(activity).getJSONObject("user").getString("id"))+")+':mehfil-playlists')).some(p=>p.name==='Device test playlist'&&p.tracks.some(t=>t.id==='instrumentation-tone'))");
        reloadUI(w);
        js(w,"document.querySelector('[data-view=playlists]').click();true");awaitUI(w,"document.querySelector('#playlistCards').textContent.includes('Device test playlist')");
        check("true".equals(js(w,"!!document.querySelector('#expandedShuffle') && !!document.querySelector('#expandedRepeat') && !!document.querySelector('#expandedVolume')")),"Expanded player controls missing");
        PlaybackService.command("pause",new JSONObject());
    }
    private void capture(String name)throws Exception{
        waitForIdleSync();WebView w=web(activity.findViewById(android.R.id.content));CountDownLatch drawn=new CountDownLatch(1);
        runOnMainSync(()->w.postVisualStateCallback(System.nanoTime(),new WebView.VisualStateCallback(){@Override public void onComplete(long id){drawn.countDown();}}));
        check(drawn.await(15,TimeUnit.SECONDS),"Renderer did not finish screen: "+name);runOnMainSync(()->w.invalidate());Thread.sleep(800);
        Bitmap image=getUiAutomation().takeScreenshot();check(image!=null,"Screenshot unavailable: "+name);
        File dir=new File(getTargetContext().getFilesDir(),"previews");dir.mkdirs();try(FileOutputStream out=new FileOutputStream(new File(dir,name+".png"))){check(image.compress(Bitmap.CompressFormat.PNG,100,out),"Screenshot save failed");}finally{image.recycle();}
    }
    private void closeDialogs(WebView w)throws Exception{js(w,"document.querySelectorAll('dialog[open]').forEach(d=>d.close());window.scrollTo(0,0);true");}
    private JSONObject jsonPlay(JSONObject track,JSONArray songs){try{return new JSONObject().put("track",track).put("list",songs).put("queue",songs).put("position",15000);}catch(Exception e){throw new IllegalStateException(e);}}
    @Override public void onStart(){Bundle result=new Bundle();try{
        check(AccountServices.newer("1.25.0","1.24.0")&&!AccountServices.newer("1.9.0","1.24.0")&&!AccountServices.newer("bad","1.24.0"),"Update version comparison failed");Context context=getTargetContext();Intent launch=new Intent(context,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);activity=startActivitySync(launch);waitForIdleSync();
        JSONObject hinted=PlaybackService.validTrack(new JSONObject().put("source","saavn").put("id","quality-fixture").put("streamUrl","https://aac.saavncdn.com/fixture-320.mp4").put("streamExpiresAt",System.currentTimeMillis()+30000).put("streamOptions",new JSONArray().put(new JSONObject().put("quality","96kbps").put("url","https://aac.saavncdn.com/fixture-96.mp4")).put(new JSONObject().put("quality","320kbps").put("url","https://aac.saavncdn.com/fixture-320.mp4")).put(new JSONObject().put("quality",999).put("url","https://invalid.example/fixture"))));
        check(hinted.getJSONArray("streamOptions").length()==2,"Native queue lost or accepted unsafe stream variants");
        AudioSettings.set("saver");check(MainActivity.resolveAudio(hinted).endsWith("fixture-96.mp4"),"Saver requested metadata or selected the wrong bitrate");
        AudioSettings.set("high");check(MainActivity.resolveAudio(hinted).endsWith("fixture-320.mp4"),"High requested metadata or lowered quality");
        if(!nativeOnly)check(GoogleLogin.status(activity).optBoolean("signedIn"),"Sign in with Google and complete singer onboarding before running device smoke tests.");else{WebView login=web(activity.findViewById(android.R.id.content));check(login!=null,"Missing login WebView");awaitUI(login,"document.querySelector('#welcomeScreen')?.open && !!document.querySelector('#loginTitle') && !!document.querySelector('#welcomeGoogle')");check("true".equals(js(login,"!document.querySelector('#welcomeScreen').querySelector('input[type=password]')")),"App must not collect Google passwords");awaitUI(login,"!document.querySelector('#welcomeGoogle').disabled || /unavailable|Could not/.test(document.querySelector('#welcomeStatus').textContent)");capture("login-native");}
        launchLogo(context);
        File dir=new File(context.getFilesDir(),"music");dir.mkdirs();wav(new File(dir,"instrumentation-tone.audio"));rangePlayback(new File(dir,"instrumentation-tone.audio"));
        JSONObject track=new JSONObject().put("source","local").put("id","instrumentation-tone").put("title","Background playback test").put("artist","Play Music device check").put("duration",75);
        JSONObject data=new JSONObject().put("track",track).put("list",new JSONArray().put(track)).put("queue",new JSONArray()).put("position",5000);
        runOnMainSync(()->PlaybackService.play(context,data));awaitPlaying();check("offline".equals(state().optString("audioPath"))&&state().optLong("startMs")>0&&state().optLong("readyMs")>0,"Native startup timing missing");Thread.sleep(1500);
        NotificationManager manager=context.getSystemService(NotificationManager.class);mediaNotification(manager);
        PlaybackService.command("seek",new JSONObject().put("position",35000));long seekUntil=System.currentTimeMillis()+15000;while(state().optLong("position")<35000&&System.currentTimeMillis()<seekUntil)Thread.sleep(200);check(state().optLong("position")>=35000,"Could not play beyond 30 seconds: "+state());
        check(mediaNotification(manager).getNotification().extras.getParcelable(Notification.EXTRA_MEDIA_SESSION)!=null,"Notification has no media session");
        long before=state().optLong("position");getUiAutomation().executeShellCommand("input keyevent 223").close();Thread.sleep(2500);check(state().optBoolean("playing"),"Screen off paused playback");check(state().optLong("position")>before+1000,"Position did not advance with screen off");
        runOnMainSync(()->activity.finish());Thread.sleep(1500);check(state().optBoolean("playing"),"Destroying Activity stopped playback");
        // A service-owned timer must pause even while the Activity is destroyed.
        PlaybackService.command("sleep",new JSONObject().put("mode","timer").put("durationMs",1200));Thread.sleep(2500);waitPaused();check("off".equals(state().optString("sleepMode")),"Sleep timer did not clear after expiry");
        PlaybackService.command("resume",new JSONObject());awaitPlaying();
        // Completion timer must beat Repeat and prevent automatic queue advance.
        PlaybackService.command("settings",new JSONObject().put("repeat",true));PlaybackService.command("sleep",new JSONObject().put("mode","end"));PlaybackService.command("seek",new JSONObject().put("position",74000));Thread.sleep(2500);waitPaused();check("off".equals(state().optString("sleepMode")),"End-of-song timer did not clear");
        PlaybackService.command("settings",new JSONObject().put("repeat",false));PlaybackService.command("seek",new JSONObject().put("position",40000));PlaybackService.command("resume",new JSONObject());awaitPlaying();
        android.service.notification.StatusBarNotification n=mediaNotification(manager);check(n.getNotification().actions.length>=3,"Missing playback controls");n.getNotification().actions[1].actionIntent.send();waitPaused();
        long saved=state().optLong("position");check(saved>=35000,"Resume position not retained");
        PlaybackService.command("stop",new JSONObject());long until=System.currentTimeMillis()+5000;while(PlaybackService.instance!=null&&System.currentTimeMillis()<until)Thread.sleep(100);
        check(!state().optBoolean("active"),"Stopped service still active");check("instrumentation-tone".equals(state().getJSONObject("track").getString("id")),"Last song was forgotten");check(Math.abs(state().optLong("position")-saved)<1500,"Saved position changed after service stop");
        getUiAutomation().executeShellCommand("input keyevent 224").close();activity=startActivitySync(launch);waitForIdleSync();Thread.sleep(1500);
        // The service/preferences checks do not depend on Chromium renderer timing.
        check("instrumentation-tone".equals(state().getJSONObject("track").getString("id")),"Reopening app lost the last track");check(!state().optBoolean("playing"),"Reopening silently autoplayed");
        if(!nativeOnly){
        WebView currentWeb=web(activity.findViewById(android.R.id.content));awaitUI(currentWeb,"!!document.querySelector('#accountDialog') && !!document.querySelector('#diagnosticsDialog')");closeDialogs(currentWeb);
        check("true".equals(js(currentWeb,"!document.querySelector('#hero') && !!document.querySelector('#homeTop')")),"Current Home layout missing");
        playlistUI(track);
        }
        File cacheDir=new File(context.getCacheDir(),"audio-cache");cacheDir.mkdirs();File cacheFile=new File(cacheDir,"instrumentation-cached.audio");wav(cacheFile);
        JSONObject cachedTrack=new JSONObject().put("source","saavn").put("id","instrumentation-cached").put("title","Cached playback device check").put("artist","Generated fixture").put("duration",75);
        JSONObject cachedData=new JSONObject().put("track",cachedTrack).put("list",new JSONArray().put(cachedTrack)).put("queue",new JSONArray());
        runOnMainSync(()->PlaybackService.play(context,cachedData));awaitPlaying();check("ready".equals(state().optString("stage")),"Cached audio did not become ready: "+state());check(state().optString("errorCode").isEmpty(),"Cached playback reported an error");
        PlaybackService.command("stop",new JSONObject());Thread.sleep(500);cacheFile.delete();
        // A previously verified saved session opens the library again without the Google screen.
        if(nativeOnly){
            JSONObject profile=new JSONObject().put("id","session-restore-fixture").put("email","restore@example.test").put("name","Saved session fixture");
            TokenVault.put(activity,"supabase_session",new JSONObject().put("access_token","fixture-only").put("refresh_token","fixture-only").put("expiresAt",System.currentTimeMillis()+3600000).put("user",profile).toString());
            WebView restored=web(activity.findViewById(android.R.id.content));
            js(restored,"localStorage.setItem('play-music-onboarded-session-restore-fixture','true');true");reloadUI(restored);
            awaitUI(restored,"document.querySelector('#accountEmail').textContent==='restore@example.test' && !document.querySelector('#welcomeScreen').open && document.querySelector('#sessionLoading').hidden");
            TokenVault.remove(activity,"supabase_session");
        }
        // Deleting a currently playing downloaded file stops playback and removes its registry entry.
        String savedId="dl_saavn_deviceDelete";File savedAudio=new File(dir,savedId+".audio");wav(savedAudio);
        JSONObject downloaded=new JSONObject().put("source","local").put("id",savedId).put("downloadSource","saavn").put("originalId","deviceDelete").put("title","Deletion fixture").put("duration",75);
        context.getSharedPreferences("offline_downloads",0).edit().putString(savedId,downloaded.toString()).commit();
        if(nativeOnly)offlineColdLaunch(context,launch);
        WebView downloadWeb=web(activity.findViewById(android.R.id.content));
        if(nativeOnly){
            js(downloadWeb,"document.querySelector('[data-view=offline]').click();true");
            awaitUI(downloadWeb,"document.body.classList.contains('downloads-view') && document.querySelectorAll('#tracks .track').length===1");
            check("true".equals(js(downloadWeb,"!document.querySelector('#downloadManager') && !document.querySelector('#pauseDownloads') && !document.querySelector('#wifiDownloads') && document.querySelectorAll('#tracks .track>button').length===2")),"Downloads contains queue controls or extra song buttons");capture("downloads-native");
        }
        // Saturating both network workers must not delay a saved original-provider track.
        java.lang.reflect.Field poolField=PlaybackService.class.getDeclaredField("network");poolField.setAccessible(true);
        // Start a player instance first, then hold its network workers while switching to saved audio.
        runOnMainSync(()->PlaybackService.play(context,jsonPlay(downloaded,new JSONArray().put(downloaded))));awaitPlaying();
        ExecutorService workers=(ExecutorService)poolField.get(PlaybackService.instance);CountDownLatch occupied=new CountDownLatch(2),releaseWorkers=new CountDownLatch(1);
        for(int i=0;i<2;i++)workers.execute(()->{occupied.countDown();try{releaseWorkers.await(30,TimeUnit.SECONDS);}catch(InterruptedException e){Thread.currentThread().interrupt();}});
        check(occupied.await(3,TimeUnit.SECONDS),"Could not hold network workers for offline test");
        JSONObject originalProvider=new JSONObject(downloaded.toString()).put("source","saavn").put("id","deviceDelete");
        try{runOnMainSync(()->PlaybackService.play(context,jsonPlay(originalProvider,new JSONArray().put(originalProvider))));
            long offlineDeadline=System.currentTimeMillis()+8000;boolean originalPlaying=false;
            while(System.currentTimeMillis()<offlineDeadline){JSONObject now=state(),chosen=now.optJSONObject("track");if(now.optBoolean("playing")&&chosen!=null&&"saavn".equals(chosen.optString("source"))&&"deviceDelete".equals(chosen.optString("id"))){originalPlaying=true;break;}Thread.sleep(100);}
            check(originalPlaying&&"offline".equals(state().optString("audioPath"))&&state().optLong("readyMs")<5000,"Saved playback waited for a network worker: "+state());result.putString("offlineReadyMs",String.valueOf(state().optLong("readyMs")));
        }finally{releaseWorkers.countDown();}

        java.util.concurrent.atomic.AtomicReference<Exception> deleteError=new java.util.concurrent.atomic.AtomicReference<>();
        runOnMainSync(()->{try{OfflineDownloads.get(context).remove(savedId);}catch(Exception e){deleteError.set(e);}});
        check(deleteError.get()==null&&!savedAudio.exists()&&!context.getSharedPreferences("offline_downloads",0).contains(savedId),"Downloaded audio/metadata deletion failed: "+deleteError.get());
        check(!state().optBoolean("playing")&&!state().has("track"),"Deleted download still selected or playing");
        if(nativeOnly){runOnMainSync(()->PlaybackService.resetAccount(context,"test-account-B"));Thread.sleep(400);check(!state().has("track"),"Account switch retained previous playback metadata");}
        result.putString("stream",nativeOnly?"PLAY_MUSIC_SMOKE_OK: native logo drawn-frame animation and dismissal, generated local audio, screen-off progress, Activity-close continuity, notification pause, persisted position, sleep timers, native cache, saved-session reopen, airplane-mode cold Activity/WebView launch with expired saved session and downloaded playback, clean Downloads, offline playback while both network workers are blocked and deletion of playing downloaded audio. Signed-out login captured; real Google OAuth and online songs are not tested.\n":"PLAY_MUSIC_SMOKE_OK: native logo drawn-frame animation and dismissal, generated local audio, native media controls, screen-off progress, persisted resume, sleep timers, current Home/account/diagnostics DOM, playlist persistence and cached-file playback verified. This is not a live catalog test.\n");finish(Activity.RESULT_OK,result);
    }catch(Throwable e){StringWriter detail=new StringWriter();e.printStackTrace(new PrintWriter(detail));result.putString("stream","PLAY_MUSIC_SMOKE_FAILED: "+detail.toString()+"\n");finish(Activity.RESULT_CANCELED,result);}}
}
