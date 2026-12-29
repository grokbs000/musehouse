package tw.muse30;

import android.content.Context;
import android.graphics.*;
import android.view.View;

// One segment per account, grouped by state.
final class Gauge extends View {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private int[] colors=new int[0];
    Gauge(Context c){super(c);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
    void set(int[] next){
        if(java.util.Arrays.equals(colors,next))return;
        colors=next;invalidate();
    }
    @Override protected void onDraw(Canvas c){
        if(colors.length==0)return;
        float d=getResources().getDisplayMetrics().density,gap=3*d,h=getHeight();
        float w=(getWidth()-gap*(colors.length-1))/colors.length;
        for(int i=0;i<colors.length;i++){
            float x=i*(w+gap);
            paint.setColor(colors[i]);c.drawRoundRect(x,0,x+w,h,h/2,h/2,paint);
        }
    }
}
