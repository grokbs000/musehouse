package tw.muse30;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.view.*;

// 30 channels in a 10 x 3 grid. Tap toggles one channel, a horizontal swipe paints a selection.
final class Matrix extends View {
    interface Source {
        int fill(int id);
        int ink(int id);
        int edge(int id);
        boolean pulse(int id);
    }
    interface Pick { boolean isOn(int id); void set(int id,boolean on); }
    static final int COLUMNS=10;
    java.util.function.IntConsumer tapped; // Opens a channel when there is nothing to select.
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF cell=new RectF();
    private final Source source;
    private final Pick pick;
    private final float density;
    private float downX,downY;
    private int downId;
    private boolean sweeping,sweepOn;

    Matrix(Context c,Source source,Pick pick){
        super(c);
        this.source=source;this.pick=pick;
        density=getResources().getDisplayMetrics().density;
        paint.setTypeface(Typeface.create(Typeface.MONOSPACE,Typeface.BOLD));
        paint.setTextAlign(Paint.Align.CENTER);
        // The account list and the run list expose the same information to screen readers.
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }
    static int at(float x,float y,int width,int height){
        if(width<=0 || height<=0 || x<0 || y<0 || x>=width || y>=height)return 0;
        int rows=Batch.SIZE/COLUMNS;
        return (int)(y*rows/height)*COLUMNS+(int)(x*COLUMNS/width)+1;
    }
    @Override protected void onMeasure(int w,int h){
        setMeasuredDimension(MeasureSpec.getSize(w),Math.round(114*density));
    }
    @Override protected void onDraw(Canvas canvas){
        float cw=getWidth()/(float)COLUMNS,ch=getHeight()/3f,inset=2.5f*density,round=7*density;
        paint.setTextSize(12*density);
        float base=(paint.descent()+paint.ascent())/2;
        boolean moving=false;
        for(int id=1;id<=Batch.SIZE;id++){
            int col=(id-1)%COLUMNS,row=(id-1)/COLUMNS;
            cell.set(col*cw+inset,row*ch+inset,(col+1)*cw-inset,(row+1)*ch-inset);
            int fill=source.fill(id);
            if(source.pulse(id) && ValueAnimator.areAnimatorsEnabled()){
                moving=true;
                double t=(System.currentTimeMillis()%1400)/1400.0;
                int alpha=(int)(215+40*Math.cos(t*2*Math.PI));
                fill=(fill&0xffffff)|(alpha<<24);
            }
            paint.setStyle(Paint.Style.FILL);paint.setColor(fill);
            canvas.drawRoundRect(cell,round,round,paint);
            int edge=source.edge(id);
            if(edge!=0){
                paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(1.5f*density);paint.setColor(edge);
                canvas.drawRoundRect(cell,round,round,paint);
                paint.setStyle(Paint.Style.FILL);
            }
            paint.setColor(source.ink(id));
            canvas.drawText(id<10?"0"+id:""+id,cell.centerX(),cell.centerY()-base,paint);
        }
        if(moving)postInvalidateDelayed(50);
    }
    @Override public boolean onTouchEvent(MotionEvent e){
        if(!isEnabled())return false;
        int id=at(e.getX(),e.getY(),getWidth(),getHeight());
        if(pick==null){
            if(tapped==null)return false;
            if(e.getActionMasked()==MotionEvent.ACTION_DOWN)downId=id;
            else if(e.getActionMasked()==MotionEvent.ACTION_UP && id!=0 && id==downId){performClick();tapped.accept(id);}
            return true;
        }
        switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN:
                downX=e.getX();downY=e.getY();downId=id;sweeping=false;
                return id!=0;
            case MotionEvent.ACTION_MOVE:
                float dx=Math.abs(e.getX()-downX),dy=Math.abs(e.getY()-downY);
                if(!sweeping && dx>ViewConfiguration.get(getContext()).getScaledTouchSlop() && dx>dy){
                    sweeping=true;sweepOn=!pick.isOn(downId);
                    getParent().requestDisallowInterceptTouchEvent(true);
                    pick.set(downId,sweepOn);
                }
                if(sweeping && id!=0)pick.set(id,sweepOn);
                return true;
            case MotionEvent.ACTION_UP:
                if(!sweeping && id!=0 && id==downId){pick.set(id,!pick.isOn(id));performClick();}
                sweeping=false;return true;
            case MotionEvent.ACTION_CANCEL:
                sweeping=false;return true;
        }
        return false;
    }
    @Override public boolean performClick(){return super.performClick();}
}
