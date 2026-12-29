package tw.muse30;

import android.view.View;
import android.webkit.WebView;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=34)
public class LoginLayoutTest {
    // Only layout is under test. No real profile or network access.
    public static class Screen extends MainActivity {
        @Override boolean supportsProfiles(){return true;}
        @Override WebView create(int id){return new WebView(this);}
        @Override void flush(WebView w){}
    }
    @Test public void openCloseAndSwitchProfiles(){
        Screen screen=Robolectric.buildActivity(Screen.class).setup().get();
        for(int id:new int[]{1,30}){
            screen.open(id);
            for(int[] size:new int[][]{{360,720},{720,360}}){
                int w=screen.dp(size[0]),h=screen.dp(size[1]);
                screen.base.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.EXACTLY));
                screen.base.layout(0,0,w,h);
                assertEquals(View.GONE,screen.stack.getVisibility());
                assertTrue(screen.viewport.getHeight()>h/3);
                assertTrue(screen.loginPanel.getTop()+screen.viewport.getBottom()<=h);
                assertEquals(screen.viewport.getHeight(),screen.single.getMeasuredHeight());
                assertEquals(screen.viewport.getWidth(),screen.single.getMeasuredWidth());
                assertEquals(View.VISIBLE,screen.single.getVisibility());
                assertEquals(MuseUrl.HOME,screen.single.getUrl());
                View dock=screen.loginPanel.getChildAt(screen.loginPanel.getChildCount()-1);
                assertTrue(dock.getTop()>=screen.viewport.getBottom());
                assertTrue(dock.getBottom()<=h);
                assertTrue(screen.webBack.getHeight()>=screen.dp(48));
            }
            org.robolectric.shadows.ShadowWebView web=org.robolectric.Shadows.shadowOf(screen.single);
            web.setCanGoBack(true);
            screen.webBack.performClick();
            assertNotNull(screen.single);
            assertEquals(1,web.getGoBackInvocations());
            web.setCanGoBack(false);
            screen.webBack.performClick();
            assertNull(screen.single);
            assertEquals(View.VISIBLE,screen.stack.getVisibility());
            assertEquals(1,screen.base.getChildCount());
        }
    }
    @Test public void profileEditsAndTheme(){
        org.robolectric.android.controller.ActivityController<Screen> controller=Robolectric.buildActivity(Screen.class).setup();
        Screen screen=controller.get();
        assertNotNull(screen.profileScript);
        assertTrue(screen.profiles.record(1,"{name:'小星',status:'忙碌'}"));
        screen.profiles.edit(1,"測試");
        screen.profiles.record(1,"{name:'小月',status:'休息'}");
        screen.render(1);
        assertEquals("測試",screen.names[1].getText().toString());
        assertEquals("未命名",screen.profiles.name(2));
        screen.shared.setText("test");screen.checks[1].setChecked(true);
        screen.getPreferences(0).edit().putBoolean("dark",true).apply();
        controller.recreate();
        screen=controller.get();
        assertTrue(screen.dark);
        assertEquals(0xffe6edf5,screen.names[1].getCurrentTextColor());
        assertTrue(screen.checks[1].isChecked());
        assertEquals("test",screen.shared.getText().toString());
        assertEquals("測試",screen.profiles.name(1));
        screen.profiles.edit(1,"");
        screen.render(1);
        assertEquals("小月",screen.names[1].getText().toString());
    }
    @Test public void dashboard(){
        Screen s=Robolectric.buildActivity(Screen.class).setup().get();
        assertEquals(View.GONE,s.drawer.getVisibility());
        s.profiles.edit(1,"Luna");s.render(1);
        s.profiles.edit(2,"這是一個非常長的名字 Long Muse Name #02");s.render(2);
        for(int width:new int[]{320,360,412}){
            int w=s.dp(width),h=s.dp(640);
            s.base.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.EXACTLY));
            s.base.layout(0,0,w,h);
            assertTrue(s.list.getHeight()>=s.dp(300));
            assertTrue("name width "+s.names[1].getWidth(),s.names[1].getWidth()>=s.dp(60));
            assertTrue(s.cards[1].getChildAt(4).getRight()<=s.cards[1].getWidth());
            assertTrue(s.toggle.getWidth()<=s.dp(82));
            assertTrue(s.toggle.getWidth()>=s.dp(48));
            assertTrue(s.toggle.getHeight()>=s.dp(48));
            assertEquals("Prompt",s.toggle.getText().toString());
            assertTrue(s.names[2].getRight()<=s.cards[2].getChildAt(3).getLeft());
            assertTrue(s.names[2].getLineCount()<=2);
            assertTrue(s.cards[2].getChildAt(3).getHeight()>=s.dp(48));
        }
        s.search.setText("luna");
        assertEquals(View.GONE,s.cards[2].getVisibility());
        s.all.performClick();
        assertEquals(1,s.selected.size());
        assertTrue(s.selected.contains(1));
        s.toggle.performClick();
        assertEquals(View.VISIBLE,s.drawer.getVisibility());
        assertEquals(2,s.personal.getChildCount());
        ((android.widget.EditText)s.personal.getChildAt(1)).setText("Luna only");
        s.homeTab.performClick();
        assertEquals(View.GONE,s.drawer.getVisibility());
        s.toggle.performClick();
        assertEquals("Luna only",((android.widget.EditText)s.personal.getChildAt(1)).getText().toString());
        s.onBackPressed();
        assertEquals(View.GONE,s.drawer.getVisibility());
        s.cards[1].getChildAt(3).performClick();
        assertNotNull(s.single);
        s.close();
    }
    static void touch(View v,int action,float x,float y){
        android.view.MotionEvent e=android.view.MotionEvent.obtain(0,0,action,x,y,0);
        v.dispatchTouchEvent(e);e.recycle();
    }
    @Test public void matrixAndQuickSelect(){
        Screen s=Robolectric.buildActivity(Screen.class).setup().get();
        int w=s.dp(300),h=s.dp(114);
        s.picker.layout(0,0,w,h);
        float cw=w/10f,ch=h/3f;
        touch(s.picker,0,cw/2,ch/2);touch(s.picker,1,cw/2,ch/2);
        assertEquals("[1]",s.selected.toString());
        touch(s.picker,0,cw/2,ch*1.5f);
        for(int i=1;i<5;i++)touch(s.picker,2,cw*(i+.5f),ch*1.5f);
        touch(s.picker,1,cw*4.5f,ch*1.5f);
        assertEquals("[1, 11, 12, 13, 14, 15]",s.selected.toString());
        s.range(11,20);assertEquals(11,s.selected.size());
        s.range(11,20);assertEquals("[1]",s.selected.toString());
        s.none.performClick();assertTrue(s.selected.isEmpty());
        assertEquals(View.GONE,s.action.getVisibility());
        assertEquals(0,Matrix.at(-1,0,w,h));assertEquals(30,Matrix.at(w-1,h-1,w,h));
    }
    @Test public void runMonitor(){
        Screen s=Robolectric.buildActivity(Screen.class).setup().get();
        s.runTab.performClick();
        assertEquals(View.VISIBLE,s.runEmpty.getVisibility());
        s.range(1,3);
        s.targets.put(1,MuseUrl.HOME);s.targets.put(2,MuseUrl.HOME);s.targets.put(3,MuseUrl.HOME);
        s.batch=new Batch(s.selected,3);s.selectable(false);s.total=3;
        s.status[1]=RunState.CAPTURED;s.status[2]="HTTP 500";s.status[3]=RunState.SENT;
        s.replies.put(1,"ok");s.completed=2;s.update();
        assertEquals("2/3",s.runTitle.getText().toString());
        assertEquals(View.VISIBLE,s.stop.getVisibility());
        s.range(4,6);s.picker.layout(0,0,300,90);
        touch(s.picker,0,299,1);touch(s.picker,1,299,1);
        assertEquals(3,s.selected.size());
        assertEquals("ok",s.lines.get(1).reply.getText().toString());
        assertTrue(s.lines.get(2).reply.getText().toString().contains("HTTP 500"));
        s.batch.next();s.stop.performClick();
        assertNull(s.batch);
        assertEquals(View.GONE,s.stop.getVisibility());
        assertTrue(s.report().contains("ok"));
        s.status[3]=RunState.CAPTURED;s.status[1]=RunState.CAPTURED;s.status[2]="HTTP 500";s.update();
        s.review.performClick();
        assertEquals("[2]",s.selected.toString());
        assertEquals(View.VISIBLE,s.accounts.getVisibility());
        for(String ok:new String[]{RunState.CAPTURED,RunState.LOADED,RunState.CLICKED})assertEquals(RunState.DONE,RunState.of(ok));
        assertEquals(RunState.QUEUED,RunState.of("12/28 09:00 "+RunState.WAITING));
        assertEquals(RunState.CHECK,RunState.of("可能不完整"));
        assertEquals(RunState.IDLE,RunState.of(""));
    }
}
