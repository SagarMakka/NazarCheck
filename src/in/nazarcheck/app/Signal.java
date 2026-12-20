package in.nazarcheck.app;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.View;
import java.util.Random;

/** Digital fingerprint illustration. No biometric input. */
final class Signal extends View {
    final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    final boolean active;
    final Path[] arcs=new Path[12];
    final Random rand=new Random(673);
    final long start=SystemClock.uptimeMillis();
    final float[] points=new float[720];
    Shader glow,light,ink;
    int progress;
    Signal(Context ctx,boolean running){
        super(ctx);active=running;
        for(int i=0;i<points.length;i++)points[i]=rand.nextFloat();
        for(int i=0;i<arcs.length;i++){
            float r=6+5.9f*i;
            Path f=arcs[i]=new Path();
            f.moveTo(-r-5,4+i*1.24f);
            f.cubicTo(-r-1,0,-r-6,-r*.72f,-r*.35f,-r*.98f);
            f.cubicTo(r*.32f,-r*1.26f,r*.98f,-r*.7f,r,-3);
            f.cubicTo(r+1,12,r-3,27+i*1.6f,r-17,42+i*1.15f);
        }
    }
    void update(int percent){progress=percent;invalidate();}
    @Override protected void onSizeChanged(int w,int h,int ow,int oh){
        glow=new RadialGradient(0,0,121,new int[]{0x3cacff85,0x204f70eb,0x002d2b49},null,Shader.TileMode.CLAMP);
        ink=new LinearGradient(-45,-63,52,75,new int[]{0xffd9ff91,0xff83efb3,0xff8990ff},null,Shader.TileMode.CLAMP);
        light=new LinearGradient(-115,0,115,0,new int[]{0x00adff70,0xffaeff8c,0xffffffff,0xffaeff8c,0x00adff70},null,Shader.TileMode.CLAMP);
    }
    @Override protected void onDraw(Canvas c){
        float w=getWidth(),h=getHeight(),s=Math.min(w/238f,h/190f);
        if(s<=0)return;
        boolean live=active&&ValueAnimator.areAnimatorsEnabled();
        float t=live?(SystemClock.uptimeMillis()-start)/1000f:0;
        float y=live?(float)(70*Math.sin(t*3.7)):12;
        c.translate(w/2,h/2);c.scale(s,s);
        p.setStyle(Paint.Style.FILL);p.setShader(glow);p.setAlpha(255);c.drawCircle(0,0,124,p);p.setShader(null);
        for(int i=0;i<240;i++){
            float x=(points[i*3]-.5f)*w/s;
            float row=((points[i*3+1]*190+(live?t*(8+points[i*3+2]*24):0))%190)-95;
            if(Math.abs(x)<76&&Math.abs(row)<80)continue;
            float px=points[i*3+2];
            int a=(int)((.22f+.46f*px)*Math.min(1,(95-Math.abs(row))/26)*255);
            p.setColor(px<.75f?0xff828bdd:0xffc5fb74);p.setAlpha(a);
            float edge=px*1.1f+.3f;c.drawRect(x-edge,row-edge,x+edge,row+edge,p);
        }
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.6f);p.setColor(0xff838db8);
        for(int i=0;i<4;i++){
            c.save();c.scale((i&1)==0?1:-1,(i&2)==0?1:-1);
            c.drawLine(70,79,86,79,p);c.drawLine(86,79,86,63,p);c.restore();
        }
        c.save();c.rotate(14);c.translate(2,2);
        p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeWidth(3.0f);p.setShader(ink);
        for(int i=0;i<arcs.length;i++){
            p.setAlpha(255-i*6);
            PathMeasure pm=new PathMeasure(arcs[i],false);float len=pm.getLength();
            float first=0,last=1;
            if(i>=8)last-=.035f*(i-7);
            if(i>8)first=.04f*(i-8);
            if(i%3==0||i%4==0){
                float cut=i%3==0?.29f:.61f;
                Path line=new Path();pm.getSegment(first*len,(cut-.035f)*len,line,true);
                pm.getSegment((cut+.015f)*len,last*len,line,true);c.drawPath(line,p);
            }else c.drawPath(arcs[i],p);
            if(i<7){
                float x=-11-5.9f*i;
                Path f=new Path();f.moveTo(x,12+i);f.quadTo(x-2,23+i,x-12+i*.5f,32+i);
                c.drawPath(f,p);
            }
        }
        c.restore();p.setAlpha(255);p.setShader(null);p.setStrokeCap(Paint.Cap.BUTT);
        p.setStyle(Paint.Style.FILL);
        for(int i=0;i<14;i++){
            p.setColor(0x08bcff89);c.drawRect(-82,y-2*i,82,y,p);
        }
        p.setShader(light);c.drawRect(-115,y-.8f,115,y+.8f,p);p.setShader(null);
        if(active){
            for(int i=0;i<54;i++){
                p.setColor((i+1)*100<=progress*54?0xffc4fa63:0xff35405a);
                c.drawRect(-107+i*4,88,-104.5f+i*4,94,p);
            }
        }
        if(live&&isShown())postInvalidateDelayed(34);
    }
}
