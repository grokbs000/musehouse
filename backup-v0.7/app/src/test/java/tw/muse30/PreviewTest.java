package tw.muse30;
import android.graphics.*;
import android.view.View;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
@RunWith(RobolectricTestRunner.class)
@Config(sdk=34,qualifiers="zh-rTW-w390dp-h844dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class PreviewTest {
 @Test public void home() throws Exception { render(false); }
 @Test public void night() throws Exception { render(true); }
 void render(boolean night) throws Exception {
   LoginLayoutTest.Screen s=Robolectric.buildActivity(LoginLayoutTest.Screen.class).setup().get();
   if(s.dark!=night){
     s.getPreferences(0).edit().putBoolean("dark",night).commit();
     s=Robolectric.buildActivity(LoginLayoutTest.Screen.class).setup().get();
   }
   org.junit.Assert.assertEquals(night,s.dark);
   String[] sample={"Luna","Nova","Iris","Alice","Stella","Hazel","Jade","Ruby","Ivy","Mia"};
   for(int i=1;i<=10;i++){s.profiles.edit(i,sample[i-1]);s.render(i);}
   s.checks[2].setChecked(true);
   int w=s.dp(390),h=s.dp(844);
   s.base.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.EXACTLY));
   s.base.layout(0,0,w,h);
   Bitmap b=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
   s.base.draw(new Canvas(b));
   try(java.io.FileOutputStream f=new java.io.FileOutputStream("build/muse-"+(night?"dark":"light")+".png")){b.compress(Bitmap.CompressFormat.PNG,100,f);}
 }
}