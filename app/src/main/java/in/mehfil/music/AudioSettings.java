package in.mehfil.music;
import android.content.Context;import android.net.ConnectivityManager;
/** Playback preferences; no account credentials or media URLs are stored here. */
public final class AudioSettings {
 private static Context app;
 public static void init(Context c){app=c.getApplicationContext();}
 public static String mode(){return app==null?"auto":app.getSharedPreferences("audio_settings",0).getString("quality","auto");}
 public static void set(String mode){if(!mode.matches("auto|high|saver"))throw new IllegalArgumentException("Invalid audio quality");app.getSharedPreferences("audio_settings",0).edit().putString("quality",mode).apply();}
 public static boolean unmetered(){try{ConnectivityManager cm=(ConnectivityManager)app.getSystemService(Context.CONNECTIVITY_SERVICE);return cm.getActiveNetwork()!=null&&!cm.isActiveNetworkMetered();}catch(Exception e){return false;}}
 public static int target(){String m=mode();return "high".equals(m)?320:"saver".equals(m)?96:unmetered()?320:128;}
 public static int score(int bitrate,int target){return bitrate<=target?bitrate:-(bitrate-target);}
}
