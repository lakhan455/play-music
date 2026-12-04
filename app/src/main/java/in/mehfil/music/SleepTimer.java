package in.mehfil.music;
/** Service-owned monotonic deadline: independent of Activity and wall-clock changes. */
public final class SleepTimer {
    private long deadline;
    private boolean endOfSong;
    public void clear(){deadline=0;endOfSong=false;}
    public void set(String mode,long duration,long now){clear();if("end".equals(mode))endOfSong=true;else if("timer".equals(mode)&&duration>=1000&&duration<=3600000)deadline=now+duration;}
    public boolean due(long now){if(deadline>0&&now>=deadline){clear();return true;}return false;}
    public boolean completeSong(){boolean stop=endOfSong;if(stop)clear();return stop;}
    public String mode(){return endOfSong?"end":deadline>0?"timer":"off";}
    public long remaining(long now){return Math.max(0,deadline-now);}
    public void trackChanged(){if(endOfSong)clear();}
}
