package tw.muse30;
import android.app.AlertDialog;
import android.graphics.*;
import android.view.View;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import org.robolectric.shadows.ShadowAlertDialog;

// Writes screenshots of every screen to app/build. Sample data only, nothing is sent.
@RunWith(RobolectricTestRunner.class)
@Config(sdk=34,qualifiers="zh-rTW-w390dp-h844dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class PreviewTest {
    @Test public void light() throws Exception { render(false); }
    @Test public void night() throws Exception { render(true); }
    void save(View v,int w,int h,String name) throws Exception {
        int height=h==0?View.MeasureSpec.makeMeasureSpec(3000,View.MeasureSpec.AT_MOST):View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.EXACTLY);
        for(int pass=0;pass<2;pass++){
            v.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),height);
            v.layout(0,0,w,v.getMeasuredHeight());
        }
        Bitmap b=Bitmap.createBitmap(w,v.getMeasuredHeight(),Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(b));
        try(java.io.FileOutputStream f=new java.io.FileOutputStream("build/muse-"+name+".png")){b.compress(Bitmap.CompressFormat.PNG,100,f);}
    }
    void render(boolean night) throws Exception {
        LoginLayoutTest.Screen s=Robolectric.buildActivity(LoginLayoutTest.Screen.class).setup().get();
        if(s.dark!=night){
            s.getPreferences(0).edit().putBoolean("dark",night).commit();
            s=Robolectric.buildActivity(LoginLayoutTest.Screen.class).setup().get();
        }
        org.junit.Assert.assertEquals(night,s.dark);
        String mode=night?"dark":"light";
        int w=s.dp(390),h=s.dp(844);
        String[] sample={"Luna","Nova","Iris","Alice","Stella","Hazel","Jade","Ruby","Ivy","Mia"};
        for(int i=1;i<=10;i++){s.profiles.edit(i,sample[i-1]);s.render(i);}
        for(int id:new int[]{1,2,3,4,7,12,13,14})s.checks[id].setChecked(true);
        java.util.List<org.json.JSONObject> g=new java.util.ArrayList<>();
        g.add(s.group("早班"));g.add(s.json("name","測試機","ids",new org.json.JSONArray("[1,2]")));g.add(s.json("name","週報","ids",new org.json.JSONArray("[5,6,8,9,10]")));
        s.store.put("groups",g);s.buildGroups();
        for(int i:new int[]{12,13,14}){s.profiles.edit(i,"備用 "+i);s.render(i);}
        save(s.base,w,h,mode);
        s.show(MainActivity.PROMPT);
        s.shared.setText("{名字}，請整理今天的客戶來信，擬好回覆後寄信給對方。");
        save(s.base,w,h,"prompt-"+mode);
        s.confirm();
        AlertDialog d=ShadowAlertDialog.getLatestAlertDialog();
        org.junit.Assert.assertNotNull(d);
        save(d.getWindow().getDecorView(),w,0,"confirm-"+mode);
        d.dismiss();
        s.store.put("templates",java.util.Arrays.asList(s.json("name","每日重點","text","{名字}，請用三句話整理今天的重點，並列出一件明天要先做的事。"),
            s.json("name","週報","text","請依「完成、進行中、風險」三段整理本週進度。"),s.json("name","連線測試","text","請回覆：{編號} 收到")));
        s.templates();
        save(ShadowAlertDialog.getLatestAlertDialog().getWindow().getDecorView(),w,0,"templates-"+mode);
        ShadowAlertDialog.getLatestAlertDialog().dismiss();
        // The state of a batch part-way through, without starting any page.
        s.batch=new Batch(s.selected,3);
        String[] state={RunState.CAPTURED,RunState.CAPTURED,"未辨識回覆，請勿重送",RunState.SENT,RunState.LOADING,RunState.SENT,RunState.WAITING,RunState.WAITING};
        int n=0;
        for(int id:s.selected){s.targets.put(id,MuseUrl.HOME);s.status[id]=state[n++];}
        s.replies.put(1,"今天完成了介面改版的主要畫面，並確認深色與淺色配色。明天先檢查實機上的登入流程，再處理剩下的文字。");
        s.replies.put(2,"重點有三項：整理資料、回覆訊息、安排會議。明天先處理資料。");
        s.runAt=1798400000000L;s.runKind="共用 Prompt";s.startedAt=System.currentTimeMillis()-84000;
        s.total=8;s.completed=3;s.show(MainActivity.MONITOR);
        save(s.base,w,h,"run-"+mode);
        s.batch=null;for(int id:s.selected)s.bases.put(id,"");
        s.status[4]=RunState.APPROVAL;s.replies.put(4,"信件草稿已完成，要寄給 3 位客戶嗎？");s.status[7]=RunState.STILL;
        for(int id:new int[]{12,13,14}){s.status[id]=RunState.CAPTURED;s.replies.put(id,"已整理完成。");}
        s.completed=8;s.endedAt=s.startedAt+171000;s.update();
        save(s.base,w,h,"done-"+mode);
        s.targets.clear();s.bases.clear();s.show(MainActivity.ACCOUNTS);
        for(int i=1;i<=10;i++)if(i!=8){s.profiles.email(i,sample[i-1].toLowerCase()+".demo@gmail.com");s.render(i);}
        int[] states={1,1,3,2,1,5,2,0,4,1};String[] said={"今天完成了介面改版的主要畫面。","重點有三項：整理資料、回覆訊息、安排會議。","信件草稿已完成，要寄給 3 位客戶嗎？","正在比較四家供應商的報價","","","整理第二季報表中","","",""};
        for(int i=1;i<=10;i++)if(states[i-1]!=0)s.note(i,states[i-1],said[i-1]);
        s.lastPoll=1798400000000L;s.lead(5);
        s.show(MainActivity.ACCOUNTS);save(s.base,w,h,"accounts-"+mode);
        s.show(MainActivity.COMMAND);save(s.base,w,h,"command-"+mode);
        s.goal="每天整理台股盤勢。01 負責新聞，02 負責籌碼，04 負責撰稿。";
        s.pilot=true;s.rounds=2;s.log("第 2 輪：派出 3 件，完成 2、待處理 1");s.nextCycle=System.currentTimeMillis()+23*60000L;
        s.keep(s.held,"held",7,"付款給供應商 A");s.show(MainActivity.COMMAND);save(s.base,w,h,"pilot-"+mode);
        s.pilotSetup();
        save(ShadowAlertDialog.getLatestAlertDialog().getWindow().getDecorView(),w,0,"setup-"+mode);
        ShadowAlertDialog.getLatestAlertDialog().dismiss();s.pilot=false;
        s.reportToCommander();
        save(ShadowAlertDialog.getLatestAlertDialog().getWindow().getDecorView(),w,0,"report-"+mode);
        ShadowAlertDialog.getLatestAlertDialog().dismiss();
        s.open(2);save(s.base,w,h,"login-"+mode);s.close();
    }
}
