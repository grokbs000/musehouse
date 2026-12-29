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
}
