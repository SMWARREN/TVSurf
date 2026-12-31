package app.tvsurf.browser;

import android.graphics.*;
import android.graphics.drawable.GradientDrawable;

final class WaveTile extends GradientDrawable {
    private final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path contour=new Path();
    private final Path edge=new Path();
    private final int radius;
    WaveTile(int[] colors,int r){
        super(Orientation.TL_BR,colors);
        radius=r;
        ink.setStyle(Paint.Style.STROKE);
    }
    private Bitmap art;
    private final Rect source=new Rect();
    private final RectF dest=new RectF();
    void setImage(Bitmap image){
        art=image;
        int w=image.getWidth(),h=image.getHeight();
        // Crop baked-in round icon corners. Leave wide social artwork intact.
        int inset=0;
        if(image.hasAlpha() && Math.abs(w-h)<w/5 && w>=32){
            int limit=Math.min(w,h)/8;
            while(inset<limit && (Color.alpha(image.getPixel(inset,inset))<248 ||
                    Color.alpha(image.getPixel(w-inset-1,h-inset-1))<248 ||
                    Color.alpha(image.getPixel(w-inset-1,inset))<248 ||
                    Color.alpha(image.getPixel(inset,h-inset-1))<248))inset++;
            if(inset>0)inset=Math.min(limit,inset+Math.max(2,w/35));
        }
        source.set(inset,inset,w-inset,h-inset);
        invalidateSelf();
    }
    private long start;
    void flow(boolean focus){start=focus?android.os.SystemClock.uptimeMillis():0;}
    @Override public void draw(Canvas canvas){
        if(art==null)super.draw(canvas);
        float w=getBounds().width(), h=getBounds().height();
        edge.reset();edge.addRoundRect(0,0,w,h,radius,radius,Path.Direction.CW);
        canvas.save();canvas.clipPath(edge);
        if(art!=null){
            ink.setAlpha(255);ink.setFilterBitmap(true);
            canvas.drawColor(0xff10161f);
            dest.set(-1,-1,w+1,h+1);
            canvas.drawBitmap(art,source,dest,ink);
            canvas.restore();return;
        }
        ink.setStrokeWidth(h*.008f);
        float now=(android.os.SystemClock.uptimeMillis()-start)/1600f;
        float pulse=0;
        if(start!=0 && now<1 && SurfMotion.enabled()){
            pulse=(float)(Math.sin(2*Math.PI*now)*Math.sin(Math.PI*now));
            invalidateSelf();
        }
        for(int i=0;i<16;i++){
            float t=i/15f;
            ink.setColor(Color.argb(90-i*4,170,246,255));
            contour.reset();contour.moveTo(0,h*(.69f+t*.4f));
            contour.cubicTo(w*.38f,h*(1.3f-t*.7f+pulse*.55f),w*.74f,h*(.41f+t*.73f-pulse*.62f),w,h*(.86f-t*.55f));
            canvas.drawPath(contour,ink);
        }
        canvas.restore();
    }
}
