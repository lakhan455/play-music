package in.mehfil.music;
/** A bounded recovery policy; user actions cancel delayed retries through a separate generation token. */
public final class RecoveryBudget {private int attempts;public void reset(){attempts=0;}public long nextDelay(){return attempts>=3?-1:new long[]{2000,5000,15000}[attempts++];}public int attempts(){return attempts;}}
