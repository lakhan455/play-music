package in.mehfil.music;
import android.app.job.*;import android.os.*;
public final class DownloadJobService extends JobService {
 private final Handler main=new Handler(Looper.getMainLooper());private JobParameters active;
 @Override public boolean onStartJob(JobParameters p){active=p;OfflineDownloads.get(this).job(()->main.post(()->{if(active==p){active=null;jobFinished(p,OfflineDownloads.get(this).schedulable());}}));return true;}
 @Override public boolean onStopJob(JobParameters p){if(active==p){active=null;OfflineDownloads.get(this).suspend();}return OfflineDownloads.get(this).schedulable();}
}
