package in.nazarcheck.app;

import android.content.Context;
import android.view.View;
import android.graphics.*;
import android.graphics.drawable.Drawable;

final class Art extends View{
    final int type,ink;
    final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    Art(Context c,int t,int color){super(c);type=t;ink=color;}
    @Override protected void onDraw(Canvas c){
        super.onDraw(c);
        float w=getWidth(),h=getHeight(),scale=Math.min(w,h)/24f;
        c.translate(w/2,h/2);c.scale(scale,scale);
        p.setColor(ink);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.8f);
        p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
        if(type==0){
            c.drawCircle(0,0,8.6f,p);c.drawCircle(0,0,4.6f,p);
            c.drawLine(0,0,7,-7,p);c.drawCircle(0,0,1,p);
        }else if(type==1){
            for(int x=-9;x<=2;x+=11)for(int y=-9;y<=2;y+=11)c.drawRoundRect(x,y,x+7,y+7,1.7f,1.7f,p);
        }else if(type==2){
            shield(c);c.drawLine(-3,0,-1,2,p);c.drawLine(-1,2,3,-2,p);
        }else if(type==3){
            c.drawLine(-8,0,8,0,p);c.drawLine(-8,0,-2,-6,p);c.drawLine(-8,0,-2,6,p);
        }else if(type==4){
            p.setStrokeWidth(.16f);p.setColor(0x6652e4ba);
            for(int i=4;i<=11;i+=3)c.drawCircle(0,0,i,p);
            for(int i=0;i<36;i++){c.rotate(10);c.drawLine(0,-10.6f,0,-11,p);}
            p.setStyle(Paint.Style.FILL);
            p.setShader(new SweepGradient(0,0,new int[]{0x0052e4ba,0x0052e4ba,0x9952e4ba},new float[]{0,.72f,1}));
            c.rotate(-42);c.drawCircle(0,0,10,p);p.setShader(null);
            p.setColor(0xff76ffcd);c.drawLine(0,0,10,0,p);c.rotate(42);
            for(int[] pt:new int[][]{{6,-5},{-7,2},{4,6}}){
                p.setColor(0x4052e4ba);c.drawCircle(pt[0],pt[1],1.1f,p);p.setColor(0xff77ffcf);c.drawCircle(pt[0],pt[1],.48f,p);
            }
            c.scale(.46f,.46f);p.setColor(0xff64e7bf);shield(c);p.setColor(0xff10293d);c.drawCircle(0,-1,4,p);
            p.setColor(0xffffffff);c.drawCircle(0,-1,1.7f,p);
        }else{
            c.drawLine(-3,-6,3,0,p);c.drawLine(3,0,-3,6,p);
        }
    }
    void shield(Canvas c){
        Path path=new Path();path.moveTo(0,-10);path.lineTo(8,-7);path.lineTo(8,-1);
        path.quadTo(8,6,0,10);path.quadTo(-8,6,-8,-1);path.lineTo(-8,-7);path.close();c.drawPath(path,p);
    }
}
