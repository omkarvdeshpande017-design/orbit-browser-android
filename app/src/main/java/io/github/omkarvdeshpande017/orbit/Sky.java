package io.github.omkarvdeshpande017.orbit;

import android.content.Context;
import android.graphics.*;
import android.widget.FrameLayout;
import java.util.Random;

// The new tab illustration is drawn locally. Scale mountain ridges independently
// from the sun so the disc stays round on phones, tablets and rotated screens.
final class Sky extends FrameLayout {
    static final String[] THEMES = {"Sunrise", "Lagoon", "Midnight"};
    private static final String[][] PALETTE = {
        {"becffd","eef0ff","ffd1b7","827fca","ba9edc","a394cf","7772b0","545496","2a3168","fff4d8"},
        {"a2dcef","e0f6f0","fce4b4","70aeae","79bdc0","74b8b0","4b9999","2c737c","174559","fff4d8"},
        {"121b45","333970","b079a1","4d5184","4f4b8d","494782","313868","222852","111633","ffdfc6"}
    };
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int[] colors = new int[10];
    Sky(Context context,int theme) {
        super(context);
        for (int i=0;i<colors.length;i++) colors[i]=Color.parseColor("#"+PALETTE[theme][i]);
        setWillNotDraw(false);
    }

    private void shape(Canvas c,int color,float... xy) {
        Path p=new Path();
        p.moveTo(xy[0],xy[1]);
        for(int i=2;i<xy.length;i+=2) p.lineTo(xy[i],xy[i+1]);
        p.close();
        paint.setColor(color);
        c.drawPath(p,paint);
    }

    @Override protected void onDraw(Canvas c) {
        float w=getWidth(),h=getHeight(),r=Math.min(w*.086f,h*.055f);
        int[] a=colors;
        paint.setShader(new LinearGradient(0,0,w*.06f,h,new int[]{a[0],a[1],a[2],a[3]},
                new float[]{0,.46f,.79f,1},Shader.TileMode.CLAMP));
        c.drawPaint(paint);
        paint.setShader(new RadialGradient(.74f*w,.68f*h,2.7f*r,0x99ffdaac,0x00ffddaf,Shader.TileMode.CLAMP));
        c.drawPaint(paint);
        paint.setShader(null);
        paint.setColor(a[9]);
        c.drawCircle(.74f*w,.68f*h,r,paint);
        Random random=new Random(31);
        paint.setColor(0x88ffffff);
        for(int i=0;i<48;i++) c.drawCircle(random.nextFloat()*w,random.nextFloat()*h*.61f,random.nextFloat()*w*.0021f,paint);
        c.save();
        c.scale(w/400,h/700);
        shape(c,a[4],0,424,42,458,55,452,107,499,122,495,196,547,226,529,242,534,289,501,310,506,364,452,381,461,400,437,400,579,0,579);
        shape(c,a[5],0,460,23,480,42,486,96,529,137,535,192,562,213,558,252,531,266,535,319,515,343,514,400,476,400,578,0,578);
        paint.setShader(new LinearGradient(0,562,0,700,a[2],a[3],Shader.TileMode.CLAMP));
        c.drawRect(0,562,400,700,paint);
        paint.setShader(null);
        for(int i=0;i<13;i++) {
            float x=286+random.nextFloat()*38-19-i*2, y=565+i*6, l=random.nextFloat()*24+6;
            shape(c,0xaafff4d8,x-l,y,x+l,y,x,y+2);
        }
        shape(c,a[6],0,504,65,550,123,565,188,577,0,583);
        shape(c,a[6],400,511,353,552,324,557,306,569,400,575);
        shape(c,a[7],0,555,63,584,120,601,0,605);
        shape(c,a[7],400,553,365,577,301,599,400,611);
        for(int side=0;side<2;side++){
            if(side==1) { c.translate(400,0); c.scale(-1,1); c.translate(0,-14); }
            for(int x=0;x<125;x+=4) {
                float y=620+x*.54f, t=(1-x/127f)*(random.nextFloat()*65+20);
                for(int j=0;j<3;j++){
                    float off=j*.22f*t,b=(.08f+j*.024f)*t;
                    shape(c,a[8],x,y-t+off,x-b,y-t*.35f+off,x+b,y-t*.35f+off);
                }
            }
            shape(c,a[8],0,606,74,650,123,674,190,714,0,714);
        }
        c.restore();
    }
}
