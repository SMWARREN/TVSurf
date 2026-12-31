package app.tvsurf.browser;

import android.animation.*;
import android.content.Context;
import android.graphics.*;
import android.os.Build;
import android.view.*;
import android.view.animation.*;
import android.widget.LinearLayout;
import java.util.Random;

final class SurfMotion {
    static boolean enabled(){
        return Build.VERSION.SDK_INT<26 || ValueAnimator.areAnimatorsEnabled();
    }
    static final android.view.animation.Interpolator OUT=new PathInterpolator(.18f,.85f,.18f,1f);
    static void reveal(View view,int delay,float dx,float dy){
        if(!enabled())return;
        AnimationSet set=new AnimationSet(true);
        set.addAnimation(new TranslateAnimation(dx,0,dy,0));
        set.addAnimation(new AlphaAnimation(0,1));
        set.setFillBefore(true);set.setDuration(430);
        set.setStartOffset(delay);set.setInterpolator(OUT);view.startAnimation(set);
    }
    static void stagger(ViewGroup group,int origin,int delay,float distance){
        for(int i=0;i<group.getChildCount();i++){
            int step=Math.min(6,Math.abs(i-origin));
            reveal(group.getChildAt(i),delay+step*62,0,distance);
        }
    }

    // One spring-driven halo follows the remote, even if direction changes during travel.
    static final class Rail extends LinearLayout {
        private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF current=new RectF(),from=new RectF(),to=new RectF();
        private final ValueAnimator travel=ValueAnimator.ofFloat(0,1);
        private final float density,radius;
        Rail(Context context,int corner){
            super(context);
            density=getResources().getDisplayMetrics().density;
            radius=corner*density;setClipChildren(false);setClipToPadding(false);
            setGravity(Gravity.CENTER_VERTICAL);
            paint.setStyle(Paint.Style.STROKE);
            travel.setDuration(330);travel.setInterpolator(new OvershootInterpolator(.65f));
            travel.addUpdateListener(a->{
                float t=(Float)a.getAnimatedValue();
                current.set(from.left+(to.left-from.left)*t,from.top+(to.top-from.top)*t,
                    from.right+(to.right-from.right)*t,from.bottom+(to.bottom-from.bottom)*t);
                invalidate();
            });
        }
        private void aim(View v){
            float pad=3*density;
            to.set(v.getLeft()-pad,v.getTop()-pad,v.getRight()+pad,v.getBottom()+pad);
            if(radius<20*density)to.offset(0,-4*density);
        }
        @Override public void requestChildFocus(View child,View focused){
            super.requestChildFocus(child,focused);
            if(child.getWidth()==0)return;
            travel.cancel();aim(child);
            if(current.isEmpty() || !enabled())current.set(to);
            else{from.set(current);travel.start();}
            invalidate();
        }
        @Override public void clearChildFocus(View child){super.clearChildFocus(child);invalidate();}
        @Override protected void dispatchDraw(Canvas c){
            super.dispatchDraw(c);
            View v=getFocusedChild();
            if(v==null || !v.isFocused())return;
            if(!travel.isRunning()){aim(v);current.set(to);}
            for(int i=3;i>=0;i--){
                paint.setColor(i==0?0xff70ffdc:0x1256efcf);
                paint.setStrokeWidth((1.4f+i*2.7f)*density);
                c.drawRoundRect(current,radius,radius,paint);
            }
        }
        @Override protected void onDetachedFromWindow(){travel.cancel();super.onDetachedFromWindow();}
    }

    // Wind carries spray from the crest. Render only this layer while the home window is active.
    static final class Spray extends View {
        private final Paint mist=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float[] seeds=new float[5*180];
        private final ValueAnimator breeze=ValueAnimator.ofFloat(0,1);
        private float phase;
        private long last;
        Spray(Context context){
            super(context);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            Random random=new Random(240);
            for(int i=0;i<seeds.length;i++)seeds[i]=random.nextFloat();
            breeze.setDuration(6200);breeze.setRepeatCount(ValueAnimator.INFINITE);
            breeze.setInterpolator(new LinearInterpolator());
            breeze.addUpdateListener(a->{long now=android.os.SystemClock.uptimeMillis();
                if(now-last>=32){last=now;phase=(Float)a.getAnimatedValue();invalidate();}});
        }
        private void sync(){
            boolean play=isAttachedToWindow() && isShown() && hasWindowFocus() && enabled();
            if(play && !breeze.isStarted())breeze.start();
            else if(!play)breeze.cancel();
        }
        @Override public void onWindowFocusChanged(boolean focused){super.onWindowFocusChanged(focused);sync();}
        @Override protected void onAttachedToWindow(){super.onAttachedToWindow();post(this::sync);}
        @Override protected void onDetachedFromWindow(){breeze.cancel();super.onDetachedFromWindow();}
        @Override protected void onDraw(Canvas c){
            float w=getWidth(),h=getHeight();
            mist.setColor(0xffd4ffff);
            for(int i=0;i<seeds.length;i+=5){
                float t=(phase*(seeds[i+1]>.5f?2:3)+seeds[i])%1f;
                float u=seeds[i+2],v=seeds[i+3];
                float x=.54f+.37f*u-(.03f+.11f*v)*t;
                float y=.025f+.33f*(1-u)*(1-u)-(.12f+.26f*v)*t+.23f*t*t;
                float r=(.00035f+.00125f*seeds[i+4])*w;
                mist.setAlpha((int)(155*Math.sin(Math.PI*t)));
                c.drawCircle(x*w,y*h,r,mist);
            }
        }
    }
}
