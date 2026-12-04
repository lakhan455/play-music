package in.mehfil.music;
import android.app.*;
import android.content.*;
import android.os.*;
import android.webkit.WebView;
import android.view.*;
import org.json.*;
import java.io.*;
import java.util.concurrent.*;

/** Device smoke test without a network catalog or test-library dependency. */
public final class PlayMusicInstrumentation extends Instrumentation {
    private Activity activity;
    @Override public void onCreate(Bundle args){super.onCreate(args);start();}
    private void check(boolean condition,String message){if(!condition)throw new AssertionError(message);}
    private JSONObject state(){return PlaybackService.state(getTargetContext());}
    private void awaitPlaying()throws Exception{long until=System.currentTimeMillis()+15000;while(System.currentTimeMillis()<until){if(state().optBoolean("playing"))return;Thread.sleep(200);}throw new AssertionError("Native playback did not start: "+state());}
    private void waitPaused()throws Exception{long until=System.currentTimeMillis()+5000;while(System.currentTimeMillis()<until){if(!state().optBoolean("playing"))return;Thread.sleep(100);}throw new AssertionError("Pause action did not stop audio");}
    private void wav(File f)throws Exception{try(DataOutputStream out=new DataOutputStream(new FileOutputStream(f))){int bytes=8000*2*75;out.writeBytes("RIFF");le(out,36+bytes);out.writeBytes("WAVEfmt ");le(out,16);out.writeShort(Short.reverseBytes((short)1));out.writeShort(Short.reverseBytes((short)1));le(out,8000);le(out,16000);out.writeShort(Short.reverseBytes((short)2));out.writeShort(Short.reverseBytes((short)16));out.writeBytes("data");le(out,bytes);byte[] block=new byte[8000];while(bytes>0){int n=Math.min(bytes,block.length);out.write(block,0,n);bytes-=n;}}}
    private void le(DataOutputStream out,int value)throws Exception{out.writeInt(Integer.reverseBytes(value));}
    private WebView web(View v){if(v instanceof WebView)return (WebView)v;if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){WebView found=web(g.getChildAt(i));if(found!=null)return found;}}return null;}
    private String js(WebView w,String script)throws Exception{CountDownLatch done=new CountDownLatch(1);String[] value={null};runOnMainSync(()->w.evaluateJavascript(script,result->{value[0]=result;done.countDown();}));if(!done.await(10,TimeUnit.SECONDS))throw new AssertionError("Player UI script timed out");return value[0];}
    private void awaitUI(WebView w,String condition)throws Exception{long until=System.currentTimeMillis()+15000;while(System.currentTimeMillis()<until){if("true".equals(js(w,condition)))return;Thread.sleep(250);}throw new AssertionError("Player UI did not reach: "+condition+"; browser="+js(w,"navigator.userAgent")+"; visible="+js(w,"document.body.innerText.slice(0,1600)")+"; favourites="+js(w,"localStorage.getItem('mehfil-favourites')"));}
    private void reloadUI(WebView w)throws Exception{
        String marker="load"+System.nanoTime();js(w,"document.body.dataset.uiSmoke="+JSONObject.quote(marker)+";true");runOnMainSync(()->w.reload());
        awaitUI(w,"!!document.body && document.body.dataset.uiSmoke!=="+JSONObject.quote(marker)+" && !!document.querySelector('[data-view=favourites]') && document.querySelector('[data-view=favourites]').onclick!==null");
    }
    private void playlistUI(JSONObject track)throws Exception{
        WebView w=web(activity.findViewById(android.R.id.content));check(w!=null,"No player WebView");
        awaitUI(w,"!!document.querySelector('#nowLike') && !document.querySelector('#nowLike').disabled && document.querySelector('[data-view=favourites]').onclick!==null");
        js(w,"if(document.querySelector('#nowLike').textContent!=='♥')document.querySelector('#nowLike').click();true");
        awaitUI(w,"JSON.parse(localStorage.getItem('mehfil-favourites')||'[]').some(t=>t.id==='instrumentation-tone')");
        reloadUI(w);
        js(w,"document.querySelector('[data-view=favourites]').click();true");
        awaitUI(w,"!!document.querySelector('#tracks button[aria-label=\"Play Background playback test\"]')");
        js(w,"document.querySelector('#tracks button[aria-label=\"Play Background playback test\"]').click();true");
        awaitUI(w,"document.querySelector('#playerDialog').open && document.querySelector('#expandedTitle').textContent==='Background playback test'");
        js(w,"document.querySelector('#expandedAddPlaylist').click();true");awaitUI(w,"document.querySelector('#addPlaylistDialog').open");
        js(w,"document.querySelector('#createForSong').click();true");awaitUI(w,"document.querySelector('#playlistDialog').open");
        js(w,"document.querySelector('#playlistName').value='Device test playlist';document.querySelector('#playlistForm').requestSubmit();true");
        awaitUI(w,"!document.querySelector('#playlistDialog').open && JSON.parse(localStorage.getItem('mehfil-playlists')).some(p=>p.name==='Device test playlist'&&p.tracks.some(t=>t.id==='instrumentation-tone'))");
        reloadUI(w);
        js(w,"document.querySelector('[data-view=playlists]').click();true");awaitUI(w,"document.querySelector('#playlistCards').textContent.includes('Device test playlist')");
        check("true".equals(js(w,"!!document.querySelector('#expandedShuffle') && !!document.querySelector('#expandedRepeat') && !!document.querySelector('#expandedVolume')")),"Expanded player controls missing");
        PlaybackService.command("pause",new JSONObject());
    }
    @Override public void onStart(){Bundle result=new Bundle();try{
        Context context=getTargetContext();Intent launch=new Intent(context,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);activity=startActivitySync(launch);waitForIdleSync();
        File dir=new File(context.getFilesDir(),"music");dir.mkdirs();wav(new File(dir,"instrumentation-tone.audio"));
        JSONObject track=new JSONObject().put("source","local").put("id","instrumentation-tone").put("title","Background playback test").put("artist","Play Music device check").put("duration",75);
        JSONObject data=new JSONObject().put("track",track).put("list",new JSONArray().put(track)).put("queue",new JSONArray()).put("position",5000);
        runOnMainSync(()->PlaybackService.play(context,data));awaitPlaying();Thread.sleep(1500);
        NotificationManager manager=context.getSystemService(NotificationManager.class);check(manager.getActiveNotifications().length>0,"No media notification");
        PlaybackService.command("seek",new JSONObject().put("position",35000));long seekUntil=System.currentTimeMillis()+15000;while(state().optLong("position")<35000&&System.currentTimeMillis()<seekUntil)Thread.sleep(200);check(state().optLong("position")>=35000,"Could not play beyond 30 seconds: "+state());
        check(manager.getActiveNotifications()[0].getNotification().extras.getParcelable(Notification.EXTRA_MEDIA_SESSION)!=null,"Notification has no media session");
        long before=state().optLong("position");getUiAutomation().executeShellCommand("input keyevent 223").close();Thread.sleep(2500);check(state().optBoolean("playing"),"Screen off paused playback");check(state().optLong("position")>before+1000,"Position did not advance with screen off");
        runOnMainSync(()->activity.finish());Thread.sleep(1500);check(state().optBoolean("playing"),"Destroying Activity stopped playback");
        android.service.notification.StatusBarNotification n=manager.getActiveNotifications()[0];check(n.getNotification().actions.length>=3,"Missing playback controls");n.getNotification().actions[1].actionIntent.send();waitPaused();
        long saved=state().optLong("position");check(saved>=35000,"Resume position not retained");
        PlaybackService.command("stop",new JSONObject());long until=System.currentTimeMillis()+5000;while(PlaybackService.instance!=null&&System.currentTimeMillis()<until)Thread.sleep(100);
        check(!state().optBoolean("active"),"Stopped service still active");check("instrumentation-tone".equals(state().getJSONObject("track").getString("id")),"Last song was forgotten");check(Math.abs(state().optLong("position")-saved)<1500,"Saved position changed after service stop");
        getUiAutomation().executeShellCommand("input keyevent 224").close();activity=startActivitySync(launch);waitForIdleSync();Thread.sleep(1500);
        // The service/preferences checks do not depend on Chromium renderer timing.
        check("instrumentation-tone".equals(state().getJSONObject("track").getString("id")),"Reopening app lost the last track");check(!state().optBoolean("playing"),"Reopening silently autoplayed");
        playlistUI(track);
        result.putString("stream","PLAY_MUSIC_SMOKE_OK: automatic player opening, custom playlist save/reload, playback beyond 30 seconds, media session, lock-screen progress, notification pause, Activity close and persisted resume verified.\n");finish(Activity.RESULT_OK,result);
    }catch(Throwable e){result.putString("stream","PLAY_MUSIC_SMOKE_FAILED: "+e.toString()+"\n");finish(Activity.RESULT_CANCELED,result);}}
}
