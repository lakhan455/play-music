import in.mehfil.music.AudioSettings;
public class AudioSettingsCheck {
 static int choose(int target){int selected=0,best=Integer.MIN_VALUE;for(int q:new int[]{12,48,96,160,320}){int score=AudioSettings.score(q,target);if(score>best){best=score;selected=q;}}return selected;}
 public static void main(String[] args){if(choose(320)!=320||choose(128)!=96||choose(96)!=96||choose(8)!=12)throw new AssertionError("Incorrect quality selection");if(AudioSettings.unmetered()||AudioSettings.target()!=128)throw new AssertionError("Unknown connectivity must preserve mobile data");System.out.println("Audio quality checks passed: highest eligible stream, lower-bandwidth selection, smallest fallback and conservative network default");}
}
