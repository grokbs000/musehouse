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
                assertTrue("the page gets almost all of the height",screen.viewport.getHeight()>=h-screen.dp(90));
                screen.typing(true);
                assertEquals("nothing but the page while typing",View.GONE,screen.webBar.getVisibility());
                screen.typing(false);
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
    static android.app.AlertDialog top(){return org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();}
    static void press(int which){
        top().getButton(which).performClick();
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
    }
    @Test public void groupsTemplatesAndTokens(){
        Screen s=Robolectric.buildActivity(Screen.class).setup().get();
        s.range(1,3);
        s.store.put("groups",java.util.Collections.singletonList(s.group("早班")));s.buildGroups();
        assertTrue(s.groups.getChildAt(0).isSelected());
        s.none.performClick();assertFalse(s.groups.getChildAt(0).isSelected());
        s.checks[9].setChecked(true);
        s.groups.getChildAt(0).performClick();
        assertEquals("[1, 2, 3]",s.selected.toString());

        assertEquals("01 {編號}",PromptText.fill("{編號} {名字}","01","{編號}"));
        assertEquals("01:05",PromptText.clock(65000));assertEquals("1:00:00",PromptText.clock(3600000));
        s.show(MainActivity.PROMPT);
        s.shared.setText("嗨");s.shared.setSelection(1);s.insert(PromptText.NAME);
        assertEquals("嗨{名字}",s.shared.getText().toString());
        android.app.AlertDialog before=top();
        s.confirm();assertSame("unnamed accounts must block",before,top());
        for(int i=1;i<=3;i++)s.profiles.edit(i,"N"+i);
        s.batch=null;s.confirm();assertNotSame(before,top());
        press(-1);
        assertEquals("嗨N1",s.prompts.get(1));assertEquals("嗨N3",s.prompts.get(3));
        assertNotNull(s.batch);assertEquals(3,s.pages.size());
        assertEquals("嗨N1",s.store.latest().optJSONArray("items").optJSONObject(0).optString("prompt"));
        s.end(1,s.pages.get(1),RunState.CAPTURED);
        assertEquals(1,s.store.latest().optInt("completed"));
        s.stop.performClick();assertNull(s.batch);
        assertEquals("已停止，請查核結果",s.store.latest().optJSONArray("items").optJSONObject(1).optString("status"));

        s.choose(1);s.custom.put(1,"自己的");s.apply("範本");
        assertEquals("自己的",s.custom.get(1));assertEquals("範本",s.custom.get(2));
    }
    @Test public void draftAndHistorySurviveRestart() throws Exception {
        org.robolectric.android.controller.ActivityController<Screen> c=Robolectric.buildActivity(Screen.class).setup();
        Screen s=c.get();
        s.shared.setText("草稿");s.custom.put(4,"個別");s.lane(10);s.choose(1);
        s.targets.put(2,MuseUrl.HOME);s.targets.put(5,MuseUrl.HOME);s.runNames.put(2,"舊名");s.runNames.put(5,"五");
        s.status[2]=RunState.CAPTURED;s.status[5]=RunState.SENT;s.replies.put(2,"回覆");s.completed=1;
        s.runAt=1000;s.startedAt=2000;s.record();
        c.pause().stop().destroy();
        s=Robolectric.buildActivity(Screen.class).setup().get();
        assertEquals("草稿",s.shared.getText().toString());assertEquals("個別",s.custom.get(4));
        assertEquals(10,s.parallel);assertEquals(1,s.mode);
        assertTrue("nothing is preselected",s.selected.isEmpty());
        assertEquals("回覆",s.replies.get(2));assertEquals("舊名",s.shown(2));
        assertEquals("a sent prompt can still be collected",RunState.STILL,s.status[5]);
        assertNull(s.batch);
        java.io.File dir=new java.io.File(s.getFilesDir(),"runs");
        java.nio.file.Files.write(new java.io.File(dir,"9000.json").toPath(),new byte[]{'{'});
        assertEquals(1000,s.store.latest().optLong("at"));
        for(int i=1;i<=70;i++)assertTrue(s.store.save(new org.json.JSONObject().put("at",10000+i)));
        assertEquals(Store.KEEP,s.store.runs().size());
        assertEquals(10070,s.store.latest().optLong("at"));
        s.store.clearRuns();assertFalse(s.store.hasRuns());
        s.getSharedPreferences("library",0).edit().putString("groups","broken").putString("draft","x").commit();
        assertNotNull(Robolectric.buildActivity(Screen.class).setup().get());
    }
    static org.robolectric.shadows.ShadowLooper loop(){return org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper());}
    // Answers the page script the way a real page would, one step at a time.
    static void answer(Screen s,int id,String json,long wait){
        for(int i=0;i<20;i++){
            org.robolectric.shadows.ShadowWebView w=org.robolectric.Shadows.shadowOf(s.pages.get(id));
            String js=w.getLastEvaluatedJavascript();
            if(js!=null && js.startsWith("(function(stage")){
                android.webkit.ValueCallback<String> c=w.getLastEvaluatedJavascriptCallback();
                w.getClass();
                c.onReceiveValue(json);
                loop().idleFor(java.time.Duration.ofMillis(wait));
                return;
            }
            loop().idleFor(java.time.Duration.ofMillis(100));
        }
        fail("page script did not run");
    }
    static void loaded(Screen s,int id,String url){
        android.webkit.WebView w=s.pages.get(id);
        org.robolectric.Shadows.shadowOf(w).getWebViewClient().onPageFinished(w,url);
    }
    @Test public void approvalThenCollect(){
        Screen s=Robolectric.buildActivity(Screen.class).setup().get();
        s.profileScript=null; // Only the chat script talks to the page here.
        s.range(1,3);s.shared.setText("寄信給客戶");s.confirm();
        press(-3); // trial with the first account
        assertEquals("[1]",s.targets.keySet().toString());
        loaded(s,1,MuseUrl.HOME);
        answer(s,1,"{\"state\":\"drafted\"}",700);
        answer(s,1,"{\"state\":\"clicked\",\"count\":1,\"last\":\"old\"}",0);
        assertEquals(RunState.SENT,s.status[1]);
        assertEquals("saved as soon as it is sent",RunState.SENT,s.store.latest().optJSONArray("items").optJSONObject(0).optString("status"));
        loop().idleFor(java.time.Duration.ofMillis(1250));
        answer(s,1,"{\"state\":\"approval\",\"text\":\"要寄出嗎\"}",1250);
        assertEquals("one sighting is not enough",RunState.SENT,s.status[1]);
        answer(s,1,"{\"state\":\"approval\",\"text\":\"要寄出嗎\"}",50);
        assertEquals(RunState.APPROVAL,s.status[1]);
        assertNull(s.batch);assertTrue("not finished, so still selected",s.selected.contains(1));
        assertEquals(View.VISIBLE,s.collect.getVisibility());

        s.collect.performClick();assertTrue(s.collecting);
        assertEquals(RunState.COLLECTING,s.status[1]);
        loaded(s,1,MuseUrl.HOME);
        assertTrue(org.robolectric.Shadows.shadowOf(s.pages.get(1)).getLastEvaluatedJavascript().contains("(\"read\""));
        for(int i=0;i<8;i++)answer(s,1,"{\"state\":\"reply\",\"text\":\"已寄出\"}",1250);
        answer(s,1,"{\"state\":\"reply\",\"text\":\"已寄出\"}",50);
        assertEquals(RunState.CAPTURED,s.status[1]);assertEquals("已寄出",s.replies.get(1));
        assertFalse(s.collecting);assertEquals("[2, 3]",s.selected.toString());

        // Reading again and stopping keeps the finished reply.
        s.refreshAll.performClick();assertNotNull(s.batch);
        s.stop.performClick();
        assertEquals(RunState.CAPTURED,s.status[1]);assertEquals("已寄出",s.replies.get(1));
    }
    @Test public void leavingKeepsSentPrompts(){
        org.robolectric.android.controller.ActivityController<Screen> c=Robolectric.buildActivity(Screen.class).setup();
        Screen s=c.get();s.profileScript=null;
        s.range(1,2);s.shared.setText("hi");s.confirm();press(-1);
        loaded(s,1,MuseUrl.HOME);
        answer(s,1,"{\"state\":\"drafted\"}",700);
        answer(s,1,"{\"state\":\"clicked\",\"count\":0,\"last\":\"\"}",0);
        android.webkit.WebView dead=s.pages.get(2);
        assertTrue("a killed page must not close the app",org.robolectric.Shadows.shadowOf(dead).getWebViewClient().onRenderProcessGone(dead,null));
        assertTrue(s.status[2].contains("記憶體不足"));
        c.pause();
        assertEquals(RunState.STILL,s.status[1]);assertNull(s.batch);
        assertEquals(RunState.CHECK,RunState.of(s.status[2]));
    }
    @Test public void promptAdvice() throws Exception {
        assertTrue(PromptText.acts("幫我寄信給客戶"));assertTrue(PromptText.acts("Please buy milk"));
        assertFalse(PromptText.acts("用三句話整理重點"));assertFalse(PromptText.acts("summarize my calendar"));
        assertFalse("the reminder itself is not a request",PromptText.acts("整理重點\n"+PromptText.GUARD));
        Screen s=Robolectric.buildActivity(Screen.class).setup().get();
        assertNotNull(s.script);
        String ok=MainActivity.findings(new org.json.JSONObject("{\"fields\":1,\"send\":0,\"messages\":2,\"marks\":[\"data-role=assistant ×2\"]}"));
        assertTrue(ok.startsWith("可以辨識"));
        assertTrue(MainActivity.findings(new org.json.JSONObject("{\"login\":true}")).startsWith("看起來尚未登入"));
        assertTrue(MainActivity.findings(new org.json.JSONObject("{\"fields\":1}")).startsWith("有項目無法辨識"));
        assertEquals(s.getPackageManager().getPackageInfo("tw.muse30",0).versionName,MainActivity.VERSION);
    }
    static void status(Screen s,int id,String now,String text){
        for(int round=0;round<2;round++){
            org.robolectric.shadows.ShadowWebView w=org.robolectric.Shadows.shadowOf(s.probes.get(id));
            assertTrue("polling only reads",w.getLastEvaluatedJavascript().endsWith("('status','','',null)"));
            w.getLastEvaluatedJavascriptCallback().onReceiveValue("{\"state\":\"status\",\"now\":\""+now+"\",\"text\":\""+text+"\"}");
            if(round==0){assertNotNull("one reading is not enough",s.probes.get(id));loop().idleFor(java.time.Duration.ofMillis(1600));}
        }
        loop().idle();
    }
    static void opened(Screen s,int id,String url){
        android.webkit.WebView w=s.probes.get(id);
        org.robolectric.Shadows.shadowOf(w).getWebViewClient().onPageFinished(w,url);
    }
    @Test public void pollingAndCommander(){
        org.robolectric.android.controller.ActivityController<Screen> c=Robolectric.buildActivity(Screen.class).setup();
        Screen s=c.get();s.profileScript=null;
        s.commandTab.performClick();
        assertEquals("only the import button is offered",2,s.fleet.getChildCount());
        s.profiles.edit(1,"Luna");s.profiles.edit(2,"Nova");s.profiles.email(3,"c@gmail.com");s.lead(3);
        assertEquals("[1, 2, 3]",s.roster().toString());
        s.pollNow.performClick();assertEquals(3,s.probes.size());
        opened(s,1,MuseUrl.HOME);status(s,1,"approval","要寄出嗎");
        assertEquals(MuseState.APPROVAL,s.muse(1));
        opened(s,2,"https://accounts.google.com/");loop().idle();
        assertEquals(MuseState.LOGIN,s.muse(2));
        opened(s,3,MuseUrl.HOME);status(s,3,"idle","");
        assertNull(s.sweep);assertTrue(s.lastPoll>0);assertTrue(s.probes.isEmpty());
        assertEquals(3,s.fleet.getChildCount());

        s.poll(false);assertNotNull(s.sweep);
        s.reportToCommander();
        press(-1);
        assertNull("sending takes priority over polling",s.sweep);
        assertEquals("[3]",s.targets.keySet().toString());
        String sent=s.prompts.get(3);
        assertTrue(sent.contains("01 Luna｜等待批准"));assertTrue(sent.contains("要寄出嗎"));
        assertFalse("mailboxes stay on the phone",sent.contains("@"));
        assertEquals("指揮官匯報",s.runKind);
        s.poll(false);assertNull("no polling during a run",s.sweep);
        s.cancel();

        s.every(5);assertEquals(5,s.every);assertTrue(s.nextPoll>0);
        s.lastPoll=0;s.schedulePoll();loop().idleFor(java.time.Duration.ofMillis(3100));
        assertNotNull("automatic polling starts",s.sweep);
        c.pause();assertNull(s.sweep);assertEquals(0,s.nextPoll);
        c.stop().destroy();
        s=Robolectric.buildActivity(Screen.class).setup().get();
        assertEquals(MuseState.APPROVAL,s.muse(1));assertEquals(3,s.commander);assertEquals(5,s.every);
    }
    @Test public void listImportAndExport() throws Exception {
        Screen s=Robolectric.buildActivity(Screen.class).setup().get();
        org.robolectric.shadows.ShadowContentResolver files=org.robolectric.Shadows.shadowOf(s.getContentResolver());
        android.net.Uri in=android.net.Uri.parse("content://t/in"),out=android.net.Uri.parse("content://t/out");
        assertEquals("an empty app exports a template",30,s.sheet().size());
        s.profiles.edit(2,"舊名");s.profiles.email(2,"old@gmail.com");s.render(2);
        files.registerInputStream(in,new java.io.ByteArrayInputStream("編號,Muse 名字,登入信箱,密碼,指揮官\n1,Luna,luna@gmail.com,abc123,是\n2,新名,,x,\n".getBytes("UTF-8")));
        s.onActivityResult(MainActivity.IMPORT,android.app.Activity.RESULT_OK,new android.content.Intent().setData(in));
        assertEquals("nothing changes before confirming","舊名",s.profiles.name(2));
        press(-1);
        assertEquals("Luna",s.names[1].getText().toString());assertEquals("luna@gmail.com",s.mails[1].getText().toString());
        assertEquals("新名",s.profiles.name(2));assertEquals("blank cells keep the old value","old@gmail.com",s.profiles.get(2,"email"));
        assertEquals(1,s.commander);
        assertFalse(s.getPreferences(0).getAll().toString().contains("abc123"));
        java.io.ByteArrayOutputStream saved=new java.io.ByteArrayOutputStream();
        files.registerOutputStream(out,saved);
        s.onActivityResult(MainActivity.EXPORT,android.app.Activity.RESULT_OK,new android.content.Intent().setData(out));
        Roster.Result back=Roster.read(saved.toByteArray());
        assertEquals(2,back.rows.size());assertTrue(back.rows.get(0).commander);assertEquals("old@gmail.com",back.rows.get(1).email);
        s.search.setText("luna@");assertEquals(View.VISIBLE,s.cards[1].getVisibility());assertEquals(View.GONE,s.cards[2].getVisibility());
        s.onActivityResult(MainActivity.IMPORT,android.app.Activity.RESULT_CANCELED,null);
    }
    static void finish(Screen s,int id,String reply){
        loaded(s,id,MuseUrl.HOME);
        answer(s,id,"{\"state\":\"drafted\"}",700);
        answer(s,id,"{\"state\":\"clicked\",\"count\":0,\"last\":\"\"}",1250);
        String json="{\"state\":\"reply\",\"text\":"+org.json.JSONObject.quote(reply)+"}";
        for(int i=0;i<9;i++)answer(s,id,json,i<8?1250:50);
        loop().idle();
    }
    static Screen crew(){
        Screen s=Robolectric.buildActivity(Screen.class).setup().get();s.profileScript=null;
        for(int i=1;i<=4;i++)s.profiles.edit(i,"M"+i);
        s.lead(1);s.goal="整理台股";s.pilot=true;s.phase=MainActivity.REST;s.startCycle();
        for(int i=1;i<=3;i++){opened(s,i,MuseUrl.HOME);status(s,i,i==3?"approval":"idle","");}
        opened(s,4,MuseUrl.HOME);status(s,4,"idle","");loop().idle();
        return s;
    }
    @Test public void commanderAssignsWork(){
        Screen s=crew();
        assertEquals(MainActivity.ASK,s.phase);
        assertEquals("[1]",s.targets.keySet().toString());
        String asked=s.prompts.get(1);
        assertTrue(asked.contains("整理台股"));assertTrue("a blocked Muse gets no work",asked.contains("可派工的編號：02、04"));
        finish(s,1,"判斷\n【派工】\n▶02｜整理籌碼\n▶03｜不該送出\n▶04｜付款給供應商\n【完】");
        assertEquals(MainActivity.WORK,s.phase);
        assertEquals("[2]",s.targets.keySet().toString());
        assertTrue(s.prompts.get(2).startsWith("整理籌碼"));assertTrue(s.prompts.get(2).contains("不要停下來等"));
        assertTrue("money waits for the owner",s.held.has("4"));
        finish(s,2,"完成");
        assertEquals(MainActivity.REST,s.phase);assertEquals(1,s.rounds);assertTrue(s.pilot);assertNull(s.batch);
        assertTrue(s.nextCycle>System.currentTimeMillis());
        assertTrue(s.store.list("log").get(0).optString("text").contains("派出 1 件"));
        assertEquals("[3]",s.blocked().toString());
        s.show(MainActivity.COMMAND);assertEquals("approval and held work are on top",2,s.urgent.getChildCount());
        // Opening the blocked page clears it once the owner has answered.
        s.open(3);s.follow(3,s.single,"idle");
        org.robolectric.Shadows.shadowOf(s.single).getLastEvaluatedJavascriptCallback().onReceiveValue("{\"now\":\"idle\",\"text\":\"\"}");
        assertTrue(s.blocked().isEmpty());s.close();
        s.rounds=MainActivity.ROUNDS;s.startCycle();assertFalse("stops by itself",s.pilot);
    }
    @Test public void automaticWorkStops(){
        Screen s=crew();
        finish(s,1,"我覺得可以派給 02");
        assertEquals(MainActivity.REST,s.phase);assertTrue(s.store.list("log").get(0).optString("text").contains("看不懂"));
        assertNull("nothing is sent without a clear order",s.batch);
        s=crew();assertNotNull(s.batch);
        s.stop.performClick();assertNull(s.batch);assertFalse(s.pilot);assertEquals(MainActivity.REST,s.phase);
        s=crew();int before=s.rounds;s.foreground=false;s.onPause();
        assertNull(s.batch);assertTrue("resumes after returning",s.pilot);assertEquals("an interrupted round is not counted",before,s.rounds);
    }
}
