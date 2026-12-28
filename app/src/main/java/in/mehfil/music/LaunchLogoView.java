package in.mehfil.music;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.*;

/** Short silent logo assembly, timed from the first native draw, not HTML parsing. */
final class LaunchLogoView extends View {
    static final long DURATION_MS=700;
    private final Bitmap logo;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private long firstDraw=-1;
    LaunchLogoView(Context context){super(context);logo=BitmapFactory.decodeResource(getResources(),R.drawable.ic_launcher);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);setClickable(false);setFocusable(false);}
    @Override protected void onDraw(Canvas canvas){
        if(!ValueAnimator.areAnimatorsEnabled()){dismiss();return;}
        long now=SystemClock.uptimeMillis();if(firstDraw<0)firstDraw=now;
        float progress=Math.min(1f,(now-firstDraw)/(float)DURATION_MS);
        if(progress>=1){dismiss();return;}
        float density=getResources().getDisplayMetrics().density,size=112*density;
        float fade=progress>.8f?(1-progress)/.2f:1;
        canvas.drawColor(Color.argb((int)(fade*255),21,21,30));
        float join=Math.min(1,progress/.65f);join=1-(1-join)*(1-join)*(1-join);
        float left=(getWidth()-size)/2,top=(getHeight()-size)/2-20*density;
        paint.setAlpha((int)(fade*255));
        if(logo!=null)for(int half=0;half<2;half++){
            int save=canvas.save();float direction=half==0?-1:1;
            canvas.translate(direction*(1-join)*32*density,direction*(1-join)*18*density);
            canvas.rotate(direction*(1-join)*20,getWidth()/2f,top+size/2);
            canvas.clipRect(left,top+half*size/2,left+size,top+(half+1)*size/2);
            canvas.drawBitmap(logo,null,new RectF(left,top,left+size,top+size),paint);canvas.restoreToCount(save);
        }
        paint.setColor(Color.rgb(231,200,172));paint.setTextSize(14*density);paint.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));paint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText("ROW MUSIC",getWidth()/2f,top+size+34*density,paint);
        postInvalidateOnAnimation();
    }
    private void dismiss(){post(()->{if(getParent() instanceof ViewGroup)((ViewGroup)getParent()).removeView(this);});}
}
