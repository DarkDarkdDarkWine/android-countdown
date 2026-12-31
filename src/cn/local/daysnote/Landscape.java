package cn.local.daysnote;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.view.View;

/** A little ink landscape, drawn in the available space on each screen. */
final class Landscape extends Drawable {
    private final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path p=new Path();
    private void fill(Canvas c,int color){
        pen.setStyle(Paint.Style.FILL);
        pen.setColor(color); c.drawPath(p,pen); p.reset();
    }
    @Override public void draw(Canvas canvas) {
        Rect b=getBounds();
        if(b.isEmpty()) return;
        int n=canvas.save();
        canvas.translate(b.left,b.top);
        float scale=b.width()/360f;
        float h=b.height()/scale;
        canvas.scale(scale,scale);
        p.addRoundRect(0,0,360,h,24,24,Path.Direction.CW);
        canvas.clipPath(p); p.reset();
        canvas.drawColor(0xff104f48);
        canvas.translate(0,h);
        pen.setStyle(Paint.Style.FILL);
        pen.setColor(0xfff6a882);
        canvas.drawCircle(290,-43,21,pen);
        pen.setStyle(Paint.Style.STROKE);
        pen.setStrokeWidth(.66f);
        pen.setColor(0x36f7d6ae);
        canvas.drawCircle(290,-43,29,pen);
        canvas.drawCircle(290,-43,37,pen);
        p.moveTo(80,0);p.cubicTo(143,-10,153,-42,190,-32);
        p.cubicTo(245,-17,255,-62,303,-40);
        p.cubicTo(327,-28,335,-55,360,-55);p.lineTo(360,0);p.close();
        fill(canvas,0xff337367);
        p.moveTo(100,0);p.cubicTo(158,-37,187,-5,228,-21);
        p.cubicTo(266,-36,290,-28,317,-39);
        p.cubicTo(337,-47,345,-42,360,-41);p.lineTo(360,0);p.close();
        fill(canvas,0xff226255);
        p.moveTo(132,0);p.cubicTo(212,-23,248,-3,296,-22);
        p.cubicTo(328,-34,347,-28,360,-34);p.lineTo(360,0);p.close();
        fill(canvas,0xff0b433d);
        pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(1.2f);
        pen.setStrokeCap(Paint.Cap.ROUND);pen.setColor(0xffe8d9b5);
        for(int i=0;i<2;i++){
            float x=230+15*i,y=-59-10*i,s=6-i*2;
            p.moveTo(x-s,y-2);p.quadTo(x-1,y-2,x,y+1);p.quadTo(x+1,y-2,x+s,y-3);
        }
        canvas.drawPath(p,pen);p.reset();canvas.restoreToCount(n);
    }
    @Override public void setAlpha(int a){}
    @Override public void setColorFilter(ColorFilter f){}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
