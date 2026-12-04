package in.mehfil.music;
import java.util.Random;
public final class PlaybackOrder {
    private PlaybackOrder(){}
    public static int next(int size,int current,boolean shuffle,Random random){
        if(size<=0)return -1;if(!shuffle)return current+1<size?current+1:-1;
        if(size==1)return current<0?0:-1;
        if(current<0||current>=size)return random.nextInt(size);
        int n=random.nextInt(size-1);return n>=current?n+1:n;
    }
}
