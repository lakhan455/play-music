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

/** Device smoke test without a network catalog or test-library dependency. */
public final class PlayMusicInstrumentation extends Instrumentation {
    private Activity activity;
    @Override public void onCreate(Bundle args){super.onCreate(args);start();}
    private void check(boolean condition,String message){if(!condition)throw new AssertionError(message);}
    private JSONObject state(){return PlaybackService.state(getTargetContext());}
    private void awaitPlaying()throws Exception{long until=System.currentTimeMillis()+15000;while(System.currentTimeMillis()<until){if(state().optBoolean("playing"))return;Thread.sleep(200);}throw new AssertionError("Native playback did not start: "+state());}
    private void waitPaused()throws Exception{long until=System.currentTimeMillis()+5000;while(System.currentTimeMillis()<until){if(!state().optBoolean("playing"))return;Thread.sleep(100);}throw new AssertionError("Pause action did not stop audio");}
    private android.service.notification.StatusBarNotification mediaNotification(NotificationManager manager)throws Exception{
        long until=System.currentTimeMillis()+15000;while(System.currentTimeMillis()<until){for(android.service.notification.StatusBarNotification n:manager.getActiveNotifications()){Notification value=n.getNotification();if(value.actions!=null&&value.actions.length>=3&&value.extras.getParcelable(Notification.EXTRA_MEDIA_SESSION)!=null)return n;}Thread.sleep(200);}throw new AssertionError("Media notification did not become visible: "+state());
    }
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
        js(w,"document.querySelector('[data-tab=collection]').click();true");awaitUI(w,"!document.querySelector('#libraryTools').hidden");
        js(w,"if(document.querySelector('#nowLike').getAttribute('aria-pressed')!=='true')document.querySelector('#nowLike').click();true");
        awaitUI(w,"JSON.parse(localStorage.getItem('mehfil-favourites')||'[]').some(t=>t.id==='instrumentation-tone')");
        reloadUI(w);
        awaitUI(w,"document.querySelector('#nowLike').getAttribute('aria-pressed')==='true'");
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
    private void capture(String name)throws Exception{
        waitForIdleSync();WebView w=web(activity.findViewById(android.R.id.content));CountDownLatch drawn=new CountDownLatch(1);
        runOnMainSync(()->w.postVisualStateCallback(System.nanoTime(),new WebView.VisualStateCallback(){@Override public void onComplete(long id){drawn.countDown();}}));
        check(drawn.await(15,TimeUnit.SECONDS),"Renderer did not finish screen: "+name);runOnMainSync(()->w.invalidate());Thread.sleep(800);
        Bitmap image=getUiAutomation().takeScreenshot();check(image!=null,"Screenshot unavailable: "+name);
        File dir=new File(getTargetContext().getFilesDir(),"previews");dir.mkdirs();try(FileOutputStream out=new FileOutputStream(new File(dir,name+".png"))){check(image.compress(Bitmap.CompressFormat.PNG,100,out),"Screenshot save failed");}finally{image.recycle();}
    }
    private void closeDialogs(WebView w)throws Exception{js(w,"document.querySelectorAll('dialog[open]').forEach(d=>d.close());window.scrollTo(0,0);true");}
    private void screenPreviews(JSONObject original)throws Exception{
        getUiAutomation().executeShellCommand("wm dismiss-keyguard").close();
        WebView w=web(activity.findViewById(android.R.id.content));awaitUI(w,"!!document.querySelector('#searchBack') && document.querySelector('[data-view=favourites]').onclick!==null");
        check("true".equals(js(w,"!document.querySelector('#youtubeOpen') && !document.querySelector('#youtubeDialog')")),"YouTube controls were not removed");
        JSONObject first=new JSONObject(original.toString()).put("title","Midnight Drive").put("artist","My personal collection").put("album","After Hours");
        JSONObject second=new JSONObject(first.toString()).put("id","morning-tone").put("title","Morning Light").put("artist","Weekend sessions");wav(new File(new File(getTargetContext().getFilesDir(),"music"),"morning-tone.audio"));
        JSONArray songs=new JSONArray().put(first).put(second);JSONArray lists=new JSONArray().put(new JSONObject().put("id","night-drive").put("name","Night Drive").put("tracks",songs)).put(new JSONObject().put("id","slow-sunday").put("name","Slow Sunday").put("tracks",new JSONArray().put(second)));
        js(w,"localStorage.setItem('mehfil-favourites',"+JSONObject.quote(songs.toString())+");localStorage.setItem('mehfil-playlists',"+JSONObject.quote(lists.toString())+");localStorage.setItem('mehfil-history',"+JSONObject.quote(songs.toString())+");localStorage.setItem('play-music-recent-searches','[\"Skyline\",\"Late night\",\"Acoustic\"]');true");
        reloadUI(w);PlaybackService.command("queue",new JSONObject().put("queue",songs));
        runOnMainSync(()->PlaybackService.play(getTargetContext(),jsonPlay(first,songs)));awaitPlaying();PlaybackService.command("pause",new JSONObject());waitPaused();Thread.sleep(1200);
        // Store real local files in the vault for the Offline screen. Demo labels are disclosed with the images.
        js(w,"window.__previewVaultReady=false;(()=>{const r=indexedDB.open('mehfil-vault',1);r.onsuccess=()=>{const tx=r.result.transaction('songs','readwrite');for(const t of "+songs.toString()+")tx.objectStore('songs').put({...t,blob:new Blob([new Uint8Array(44)],{type:'audio/wav'})});tx.oncomplete=()=>{r.result.close();window.__previewVaultReady=true;};};})();true");awaitUI(w,"window.__previewVaultReady===true");reloadUI(w);
        check("true".equals(js(w,"document.querySelectorAll('nav [data-tab]').length===3 && getComputedStyle(document.body).backgroundColor==='rgb(0, 0, 0)'")),"Black theme or three-tab navigation missing");
        capture("01-home");js(w,"document.querySelector('[data-tab=collection]').click();true");awaitUI(w,"!document.querySelector('#libraryTools').hidden && document.querySelector('[data-tab=collection]').getAttribute('aria-current')==='page'");capture("18-your-library");
        js(w,"[...document.querySelectorAll('#playlistCards button')].find(b=>b.textContent.includes('Night Drive')).click();true");awaitUI(w,"document.querySelector('#sectionTitle').textContent==='Night Drive' && document.querySelectorAll('#tracks .track').length===2");
        js(w,"document.querySelector('#editSongs').click();true");awaitUI(w,"document.querySelectorAll('.order-controls').length===2");
        js(w,"document.querySelector('.order-controls button[aria-label=\"Move song down\"]').click();true");awaitUI(w,"document.querySelector('#tracks .track-title').textContent==='Morning Light'");js(w,"document.querySelector('#listTools').scrollIntoView({block:'start'});true");capture("19-playlist-edit");
        js(w,"document.querySelectorAll('.order-controls input')[1].click();document.querySelector('#removeSelected').click();true");awaitUI(w,"document.querySelectorAll('#tracks .track').length===1 && JSON.parse(localStorage.getItem('mehfil-playlists'))[0].tracks[0].title==='Morning Light'");
        reloadUI(w);js(w,"document.querySelector('[data-view=playlists]').click();true");awaitUI(w,"document.querySelector('#playlistCards').textContent.includes('Night Drive')");js(w,"[...document.querySelectorAll('#playlistCards button')].find(b=>b.textContent.includes('Night Drive')).click();true");awaitUI(w,"document.querySelectorAll('#tracks .track').length===1");
        // Restore the two-song fixture so screenshots remain comparable.
        js(w,"localStorage.setItem('mehfil-playlists',"+JSONObject.quote(lists.toString())+");true");reloadUI(w);
        js(w,"document.querySelector('[data-tab=discover]').click();true");js(w,"document.querySelector('#query').click();document.querySelector('#query').focus();true");awaitUI(w,"document.body.classList.contains('searching') && document.querySelector('#hero').hidden && document.querySelector('#homeTiles').hidden && document.querySelector('#musicSection').hidden");capture("02-search-focus");
        // A deterministic, explicitly labelled catalog fixture tests paging without third-party availability.
        js(w,"window.__searchCalls=0;window.__realFetch=window.fetch;window.fetch=async(url,options)=>{if(String(url).startsWith('/api/search')){window.__searchCalls++;const u=new URL(url,location.href),q=u.searchParams.get('q'),page=Number(u.searchParams.get('page'));if(q==='Unavailable')return new Response(JSON.stringify({error:'Music source is busy. Your saved songs remain available.'}),{status:503});if(q==='No matching title')return new Response(JSON.stringify({tracks:[],total:0,hasMore:false,source:'Demo catalog'}));const all=['Skyline Drive','Skyline Sunset','Skyline Nights','Skyline Acoustic'].map((title,i)=>({id:'demo'+i,source:'saavn',title,artist:['Evening sessions','The acoustic room','Night sessions','Sunday collection'][i],album:'Screen preview',duration:180+i*15,image:'https://appassets.androidplatform.net/cover-'+['midnight','dawn','ocean','violet'][i]+'.svg'}));return new Response(JSON.stringify({tracks:all.slice((page-1)*2,page*2),total:4,hasMore:page<2,source:'Demo catalog'}));}return window.__realFetch(url,options);};document.querySelector('#query').value='Skyline';document.querySelector('#searchForm').requestSubmit();true");
        awaitUI(w,"document.querySelectorAll('#tracks .track').length===2 && !document.querySelector('#loadMore').hidden && document.querySelector('#loadMore').textContent==='Load more songs'");js(w,"document.querySelector('#loadMore').click();true");awaitUI(w,"document.querySelectorAll('#tracks .track').length===4 && document.querySelector('#loadMore').hidden");check("2".equals(js(w,"window.__searchCalls")),"Pagination made unexpected requests");capture("03-search-results");
        js(w,"document.querySelector('#searchForm').requestSubmit();true");awaitUI(w,"document.querySelectorAll('#tracks .track').length===2 && document.querySelector('#searchProgress').hidden");check("2".equals(js(w,"window.__searchCalls")),"Repeat search ignored cache");
        js(w,"document.querySelector('#query').value='No matching title';document.querySelector('#searchForm').requestSubmit();true");awaitUI(w,"document.querySelectorAll('#tracks .track').length===0 && !document.querySelector('#empty').hidden");capture("16-search-empty");
        js(w,"document.querySelector('#query').value='Unavailable';document.querySelector('#searchForm').requestSubmit();true");awaitUI(w,"!document.querySelector('#notice').hidden && document.querySelector('#notice').textContent.includes('source is busy')");capture("17-search-unavailable");
        js(w,"document.querySelector('#searchBack').click();document.querySelector('[data-view=favourites]').click();true");awaitUI(w,"document.querySelector('#sectionTitle').textContent==='Your favourites'");capture("04-liked-songs");
        js(w,"document.querySelector('[data-view=playlists]').click();true");capture("05-playlists");js(w,"[...document.querySelectorAll('#playlistCards button')].find(b=>b.textContent.includes('Night Drive')).click();true");capture("06-playlist-detail");
        js(w,"document.querySelector('#renamePlaylist').click();true");capture("15-rename-playlist");closeDialogs(w);
        js(w,"document.querySelector('#newPlaylist').click();true");capture("07-create-playlist");closeDialogs(w);
        js(w,"document.querySelector('#openPlayer').click();true");awaitUI(w,"document.querySelector('#playerDialog').open");check("false".equals(js(w,"document.querySelector('#playerStatus').classList.contains('error')")),"Old search error leaked into player");capture("09-now-playing");js(w,"document.querySelector('#expandedAddPlaylist').click();true");capture("08-save-to-playlist");closeDialogs(w);
        js(w,"document.querySelector('[data-view=history]').click();true");capture("10-recently-played");
        js(w,"document.querySelector('[data-view=library]').click();true");awaitUI(w,"document.querySelectorAll('#tracks .track').length===2");capture("11-offline-library");
        js(w,"document.querySelector('[data-view=queue]').click();true");awaitUI(w,"document.querySelectorAll('#tracks .track').length===2");capture("12-queue");
        js(w,"document.querySelector('#editSongs').click();true");awaitUI(w,"document.querySelectorAll('.order-controls').length===2");js(w,"document.querySelector('.order-controls button[aria-label=\"Move song down\"]').click();true");awaitUI(w,"document.querySelector('#tracks .track-title').textContent==='Morning Light'");js(w,"document.querySelector('#listTools').scrollIntoView({block:'start'});true");capture("20-queue-edit");js(w,"document.querySelector('#editSongs').click();true");
        js(w,"document.querySelector('#openPlayer').click();document.querySelector('#sleepOpen').click();document.querySelector('[data-sleep=\"15\"]').click();true");awaitUI(w,"document.querySelector('#sleepBadge').textContent!=='Sleep timer'");check("timer".equals(state().optString("sleepMode")),"Sleep UI did not set service timer");js(w,"document.querySelector('#sleepOpen').click();true");capture("21-sleep-timer");js(w,"document.querySelector('[data-sleep=off]').click();true");closeDialogs(w);
        js(w,"document.querySelector('#collectionOpen').click();true");capture("13-backup-restore");closeDialogs(w);js(w,"document.querySelector('#helpOpen').click();true");capture("14-help");closeDialogs(w);
    }
    private JSONObject jsonPlay(JSONObject track,JSONArray songs){try{return new JSONObject().put("track",track).put("list",songs).put("queue",songs).put("position",15000);}catch(Exception e){throw new IllegalStateException(e);}}
    @Override public void onStart(){Bundle result=new Bundle();try{
        Context context=getTargetContext();Intent launch=new Intent(context,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);activity=startActivitySync(launch);waitForIdleSync();
        File dir=new File(context.getFilesDir(),"music");dir.mkdirs();wav(new File(dir,"instrumentation-tone.audio"));
        JSONObject track=new JSONObject().put("source","local").put("id","instrumentation-tone").put("title","Background playback test").put("artist","Play Music device check").put("duration",75);
        JSONObject data=new JSONObject().put("track",track).put("list",new JSONArray().put(track)).put("queue",new JSONArray()).put("position",5000);
        runOnMainSync(()->PlaybackService.play(context,data));awaitPlaying();Thread.sleep(1500);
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
        playlistUI(track);
        screenPreviews(track);
        result.putString("stream","PLAY_MUSIC_SMOKE_OK: black theme, three primary tabs, Library routing, focused search, pagination, persistent cache, removed YouTube, 21 screen captures, automatic player opening, custom playlist save/reload, playback beyond 30 seconds, media session, lock-screen progress, notification pause, Activity close, persisted resume, timer expiry with Activity closed, end-of-song timer over repeat, playlist bulk edit persistence, queue reorder and timer UI verified.\n");finish(Activity.RESULT_OK,result);
    }catch(Throwable e){StringWriter detail=new StringWriter();e.printStackTrace(new PrintWriter(detail));result.putString("stream","PLAY_MUSIC_SMOKE_FAILED: "+detail.toString()+"\n");finish(Activity.RESULT_CANCELED,result);}}
}
