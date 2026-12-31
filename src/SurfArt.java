package app.tvsurf.browser;

import android.graphics.*;
import android.graphics.drawable.Drawable;

final class SurfArt extends Drawable {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final String shape;
    private final int color;
    SurfArt(String kind,int ink,int size){
        shape=kind;color=ink;
        setBounds(0,0,size,size);
    }
    public void setAlpha(int a){p.setAlpha(a);}
    public void setColorFilter(ColorFilter f){p.setColorFilter(f);}
    public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    public void draw(Canvas c){
        c.save();
        c.translate(getBounds().left,getBounds().top);
        c.scale(getBounds().width()/24f,getBounds().height()/24f);
        p.setColor(color);p.setStrokeWidth(2);p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);p.setStyle(Paint.Style.STROKE);
        Path path=new Path();
        switch(shape){
            case "wave":
                p.setStyle(Paint.Style.FILL);
                path.moveTo(0,15);path.cubicTo(7,16,7,2,17,4);path.cubicTo(21,5,23,8,24,11);
                path.cubicTo(14,3,12,23,0,15);c.drawPath(path,p);
                path.reset();path.moveTo(4,18);path.cubicTo(13,20,16,7,23,13);
                path.cubicTo(16,12,15,24,4,18);c.drawPath(path,p);break;
            case "play":p.setStyle(Paint.Style.FILL);path.moveTo(5,3);path.lineTo(21,12);path.lineTo(5,21);path.close();c.drawPath(path,p);break;
            case "add":c.drawLine(4,12,20,12,p);c.drawLine(12,4,12,20,p);break;
            case "servers":
                for(int i:new int[]{4,14}){c.drawRoundRect(2,i,22,i+6,2,2,p);c.drawPoint(6,i+3,p);}break;
            case "edit":
                path.moveTo(3,21);path.lineTo(4,16);path.lineTo(17,3);path.lineTo(21,7);path.lineTo(8,20);path.close();c.drawPath(path,p);c.drawLine(14,6,18,10,p);break;
            case "history":
                c.drawArc(3,3,21,21,210,290,false,p);c.drawLine(3,3,3,9,p);c.drawLine(3,9,8,9,p);
                c.drawLine(12,7,12,12,p);c.drawLine(12,12,16,14,p);break;
            case "web":
                c.drawCircle(12,12,10,p);c.drawOval(7,2,17,22,p);c.drawLine(2,12,22,12,p);break;
        }
        c.restore();
    }
}
