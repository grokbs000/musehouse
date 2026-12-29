package tw.muse30;

import android.app.*;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.*;
import android.os.*;
import android.text.TextUtils;
import android.view.*;
import android.webkit.*;
import android.widget.*;
import androidx.webkit.WebViewCompat;
import androidx.webkit.WebViewFeature;

import java.util.*;
import org.json.JSONObject;

public class MainActivity extends Activity {
    static final int ACCOUNTS=0, PROMPT=1, MONITOR=2, COMMAND=3;
    static final int EXPORT=41, IMPORT=42;
    static final int[] EVERY={0,5,15,30};
    final Handler timer = new Handler(Looper.getMainLooper());
    final Map<WebView,Runnable> deadlines=new HashMap<>();
    final Map<Integer,WebView> pages = new HashMap<>();
    final Set<Integer> selected = new TreeSet<>();
    final String[] status = new String[31];
    final CheckBox[] checks = new CheckBox[31];
    final LinearLayout[] cards=new LinearLayout[31];
    final TextView[] names=new TextView[31];
    final Map<Integer,String> savedPages = new HashMap<>();
    final Map<Integer,String> targets = new TreeMap<>();
    final Map<Integer,String> custom=new TreeMap<>(), prompts=new TreeMap<>(), replies=new TreeMap<>();
    // Views of one line in the run monitor.
    static final class Line { LinearLayout card; TextView name, state, reply; }
    final Map<Integer,Line> lines=new TreeMap<>();

    LinearLayout base, panel, accounts, personal, action, people, tasks, loginPanel;
    FrameLayout stack, viewport;
    ScrollView list, drawer, monitor;
    HorizontalScrollView peopleScroll;
    EditText search, url, shared, buttonText;
    Button start, stop, compose, review, all, none, toggle, homeTab, runTab, webBack, clearSearch, schedule, copyAll;
    Button[] modes;
    Switch individual;
    Button share, history, saveGroup, manageGroups;
    Button[] lanes;
    LinearLayout groups, writing;
    HorizontalScrollView groupStrip;
    Gauge gauge;
    Store store;
    List<JSONObject> groupList=new ArrayList<>();
    final Map<Integer,String> runNames=new TreeMap<>();
    static final int[] LANES={1,3,5,10,30};
    int parallel=3;
    int trial;
    long runAt, startedAt, endedAt;
    String runKind="";
    boolean hasRuns, collecting, showAll;
    // ---- Command center ----
    final TextView[] mails=new TextView[31];
    final Map<Integer,WebView> probes=new HashMap<>();
    JSONObject seen=new JSONObject();
    Batch sweep;
    int every, commander, sweepTotal, sweepDone;
    long lastPoll, nextPoll;
    ScrollView command;
    LinearLayout fleet;
    TextView fleetDetail, fleetMeta, leader, pilotNote;
    Button commandTab, pollNow, pilotButton, webNext;
    LinearLayout urgent, webBar, dock, head;
    View dockLine;
    // ---- Automatic assignment: poll, ask the commander, send its orders, repeat ----
    static final int REST=0, LOOK=1, ASK=2, WORK=3, ROUNDS=12;
    static final int[] PACES={30,60,120,240};
    int phase, pace=60, rounds;
    boolean pilot, typing;
    long nextCycle;
    String goal="";
    JSONObject given=new JSONObject(), held=new JSONObject();
    Matrix radar;
    Button collect, refreshAll;
    // Accounts that already had a finished reply before collecting again.
    final Set<Integer> had=new HashSet<>();
    // Text that was on the page before sending, and the conversation each prompt went to.
    final Map<Integer,String> bases=new TreeMap<>(), threads=new TreeMap<>();
    TextView title, subtitle, summary, location, notice, recipients, empty, counter, modeHint, runTitle, runDetail, runMeta, runEmpty;
    ProgressBar loading;
    Matrix picker, board;
    Batch batch;
    WebView single;
    Runnable slowLoad;
    MuseProfiles profiles;
    String label, script, profileScript;
    boolean dark, foreground, reporting;
    long due;
    int total, completed, tab, mode;

    // ---- Design tokens ----
    int ground(){return dark?0xff0b0f17:0xffeff3f8;}
    int surface(){return dark?0xff141a26:0xffffffff;}
    int raised(){return dark?0xff1f2838:0xffe8edf4;}
    int hairline(){return dark?0xff2a3446:0xffd3dce7;}
    int ink(){return dark?0xffe6edf5:0xff142f44;}
    int muted(){return dark?0xff9aabc0:0xff526579;}
    int accent(){return dark?0xff4df0c8:0xff00796b;}
    int onAccent(){return dark?0xff062a24:0xffffffff;}
    int wash(){return dark?0xff123330:0xffdbf5ee;}
    int tone(int state){
        switch(state){
            case RunState.RUNNING:return dark?0xffffc15a:0xff8f5600;
            case RunState.DONE:return dark?0xff6fb1ff:0xff1f5fbf;
            case RunState.CHECK:return dark?0xffff8a7a:0xffb3372b;
            case RunState.PENDING:return dark?0xffc9a2ff:0xff7440b8;
            default:return muted();
        }
    }
    Typeface mono(){return Typeface.MONOSPACE;}

    int dp(int n) { return Math.round(n*getResources().getDisplayMetrics().density); }
    LinearLayout box(boolean vertical) {
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(vertical ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
        v.setGravity(Gravity.CENTER_VERTICAL);
        return v;
    }
    TextView text(String s,int size) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(size); t.setTextColor(ink());
        t.setPadding(dp(4),dp(5),dp(4),dp(5));
        return t;
    }
    TextView heading(String s){
        TextView t=text(s,13);t.setTextColor(muted());t.setTypeface(null,1);
        t.setPadding(dp(2),dp(18),0,dp(8));return t;
    }
    Button button(String s, Runnable f) {
        Button b = new Button(this);
        b.setText(s); b.setAllCaps(false);paint(b,0x00000000,accent());
        b.setOnClickListener(v -> f.run());
        return b;
    }
    Button primary(String s,Runnable f){
        Button b=button(s,f);paint(b,accent(),onAccent());b.setTextSize(16);
        b.setMinHeight(dp(52));b.setMinimumHeight(dp(52));return b;
    }
    Button chip(String s,Runnable f){
        Button b=button(s,f);b.setTextSize(13);b.setTextColor(ink());
        b.setBackground(new InsetDrawable(ripple(outline(surface(),hairline(),10),10),0,dp(6),0,dp(6)));
        b.setPadding(dp(11),0,dp(11),0);return b;
    }
    void flex(LinearLayout row,View v) { row.addView(v,new LinearLayout.LayoutParams(0,-2,1)); }
    void gap(LinearLayout parent,View child,int space){
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.topMargin=dp(space);parent.addView(child,lp);
    }
    void line(LinearLayout parent){
        View v=new View(this);v.setBackgroundColor(hairline());parent.addView(v,-1,Math.max(1,dp(1)));
    }
    GradientDrawable shape(int color,int radius){
        GradientDrawable d=new GradientDrawable();
        d.setColor(color);d.setCornerRadius(dp(radius));return d;
    }
    GradientDrawable outline(int color,int edge,int radius){
        GradientDrawable d=shape(color,radius);d.setStroke(Math.max(1,dp(1)),edge);return d;
    }
    Drawable ripple(Drawable content,int radius){
        return new RippleDrawable(ColorStateList.valueOf((accent()&0xffffff)|0x33000000),content,shape(0xffffffff,radius));
    }
    void paint(Button b,int bg,int fg){
        b.setBackground(ripple(shape(bg,14),14));
        b.setTextColor(new ColorStateList(new int[][]{{-android.R.attr.state_enabled},{}},
            new int[]{(fg&0xffffff)|0x66000000,fg}));
        b.setTextSize(14);b.setTypeface(null,1);
        b.setMinWidth(0);b.setMinimumWidth(0);b.setMinHeight(dp(48));b.setMinimumHeight(dp(48));
        b.setStateListAnimator(null);b.setPadding(dp(10),dp(4),dp(10),dp(4));
    }
    void style(EditText e){
        StateListDrawable d=new StateListDrawable();
        GradientDrawable focus=shape(surface(),14);focus.setStroke(dp(2),accent());
        d.addState(new int[]{android.R.attr.state_focused},focus);
        d.addState(new int[]{},outline(surface(),hairline(),14));
        e.setBackground(d);e.setPadding(dp(14),dp(13),dp(14),dp(13));
        e.setTextSize(16);e.setTextColor(ink());e.setHintTextColor(muted());
    }
    Drawable icon(int res,int size,int color){
        Drawable d=getDrawable(res).mutate();
        d.setTint(color);d.setBounds(0,0,dp(size),dp(size));return d;
    }
    Button symbol(int res,String label,Runnable f){
        Button b=button("",f);
        b.setContentDescription(label);b.setTooltipText(label);
        b.setCompoundDrawables(icon(res,22,muted()),null,null,null);
        b.setPadding(dp(13),0,dp(13),0);
        return b;
    }
    LinearLayout navigation(){
        LinearLayout bar=box(false);
        bar.setGravity(Gravity.CENTER);bar.setBackgroundColor(surface());
        bar.setPadding(dp(6),dp(2),dp(6),dp(2));
        return bar;
    }
    Button nav(LinearLayout bar,int res,String label,Runnable f){
        FrameLayout slot=new FrameLayout(this);
        bar.addView(slot,new LinearLayout.LayoutParams(0,-2,1));
        Button b=button(label,f);
        b.setTextSize(11);b.setMaxLines(1);b.setCompoundDrawablePadding(dp(1));
        b.setPadding(dp(5),dp(4),dp(5),dp(3));b.setGravity(Gravity.CENTER);
        b.setCompoundDrawables(null,icon(res,21,muted()),null,null);
        slot.addView(b,new FrameLayout.LayoutParams(Math.min(dp(82),(getResources().getDisplayMetrics().widthPixels-dp(12))/4),-2,Gravity.CENTER));
        mark(b,false);
        return b;
    }
    void mark(Button b,boolean active){
        b.setSelected(active);
        int color=active?accent():muted();
        b.setTextColor(color);b.getCompoundDrawables()[1].setTint(color);
        b.setBackground(ripple(shape(active?wash():0x00000000,14),14));
    }
    android.text.TextWatcher changed(Runnable f){
        return new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){}
            public void afterTextChanged(android.text.Editable e){f.run();}
        };
    }
    String asset(String name) throws java.io.IOException {
        try(Scanner source=new Scanner(getAssets().open(name),"UTF-8")){
            return source.useDelimiter("\\A").next().trim();
        }
    }

    // ---- Screens ----
    @Override public void onCreate(Bundle state) {
        dark=getPreferences(0).getBoolean("dark",(getResources().getConfiguration().uiMode & 48)==32);
        setTheme(dark?R.style.MuseDark:R.style.MuseLight);
        super.onCreate(state);
        profiles=new MuseProfiles(getPreferences(0));
        store=new Store(getSharedPreferences("library",0),getFilesDir());
        for(int id=1;id<=30;id++){
            String page=MuseUrl.page(profiles.get(id,"page"));
            if(page!=null)savedPages.put(id,page);
        }
        seen=store.object("muses");given=store.object("tasks");held=store.object("held");
        goal=getPreferences(0).getString("goal","");pace=getPreferences(0).getInt("pace",60);
        pilot=getPreferences(0).getBoolean("pilot",false);rounds=getPreferences(0).getInt("rounds",0);nextCycle=getPreferences(0).getLong("nextCycle",0);
        commander=getPreferences(0).getInt("commander",0);every=getPreferences(0).getInt("every",0);
        lastPoll=getPreferences(0).getLong("lastPoll",0);
        try{profileScript=asset("profile.js");}catch(Exception e){toast("自動辨識暫時無法使用");}
        try{script=asset("chat.js");}catch(Exception e){toast("無法載入對話工具");}
        base = box(true);
        base.setBackgroundColor(ground());
        base.setOnApplyWindowInsetsListener((v,i)->{
            v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),
                i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());
            typing(i.getSystemWindowInsetBottom()>dp(160));
            return i;
        });
        setContentView(base);
        if(!dark && Build.VERSION.SDK_INT>=27){
            getWindow().setNavigationBarColor(surface());
            base.setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        }
        if (!supportsProfiles()) {
            TextView t=text("此裝置無法隔離帳號。請更新 Android System WebView 後重試。",18);
            t.setPadding(dp(24),dp(24),dp(24),dp(24));base.addView(t);
            return;
        }
        stack=new FrameLayout(this);
        base.addView(stack,-1,-1);
        LinearLayout home=box(true);
        home.setBackgroundColor(ground());
        home.setClickable(true); // Covers the task pages behind it.
        stack.addView(home,-1,-1);
        home.setFocusableInTouchMode(true);home.requestFocus();
        header(home);
        accountScreen(home);
        promptScreen(home);
        monitorScreen(home);
        commandScreen(home);
        actionBar(home);
        dockLine=new View(this);dockLine.setBackgroundColor(hairline());home.addView(dockLine,-1,Math.max(1,dp(1)));
        dock=navigation();
        commandTab=nav(dock,R.drawable.ic_command,"總覽",()->{
            if(tab==COMMAND)command.smoothScrollTo(0,0);else show(COMMAND);
        });
        homeTab=nav(dock,R.drawable.ic_accounts,"帳號",()->{
            if(tab==ACCOUNTS)list.smoothScrollTo(0,0);else show(ACCOUNTS);
        });
        toggle=nav(dock,R.drawable.ic_prompt,"Prompt",()->show(PROMPT));
        runTab=nav(dock,R.drawable.ic_results,"執行",()->show(MONITOR));
        home.addView(dock);
        hasRuns=store.hasRuns();
        Bundle kept=(Bundle)getLastNonConfigurationInstance();
        if(kept!=null)restore(kept);
        else{restoreDraft();load(store.latest());if(!roster().isEmpty())tab=COMMAND;}
        buildGroups();
        filter();show(tab);
    }
    // The keyboard takes half the screen, so bars that are not needed while typing step aside.
    void typing(boolean on){
        typing=on;
        if(dock!=null){visible(dock,!on);visible(dockLine,!on);visible(head,!on);}
        if(webBar!=null)visible(webBar,!on || location.getVisibility()==View.VISIBLE);
    }
    void header(LinearLayout home){
        head=box(false);
        head.setPadding(dp(16),dp(6),dp(8),dp(6));
        ImageView mark=new ImageView(this);
        mark.setImageDrawable(icon(R.drawable.ic_brand,22,accent()));
        mark.setScaleType(ImageView.ScaleType.CENTER);
        mark.setBackground(outline(wash(),accent(),11));
        head.addView(mark,dp(34),dp(34));
        LinearLayout words=box(true);words.setPadding(dp(12),0,0,0);
        title=text("Muse 30",20);title.setPadding(0,0,0,0);title.setIncludeFontPadding(false);
        title.setTypeface(Typeface.create("sans-serif-medium",0));
        subtitle=text("",12);subtitle.setPadding(0,dp(3),0,0);subtitle.setSingleLine(true);
        subtitle.setEllipsize(TextUtils.TruncateAt.END);
        words.addView(title);words.addView(subtitle);
        flex(head,words);
        head.addView(symbol(dark?R.drawable.ic_sun:R.drawable.ic_moon,dark?"淺色模式":"深色模式",this::theme),dp(48),dp(48));
        home.addView(head);
    }
    void accountScreen(LinearLayout home){
        accounts=box(true);
        accounts.setPadding(dp(12),0,dp(12),0);
        home.addView(accounts,new LinearLayout.LayoutParams(-1,0,1));
        list=new ScrollView(this);list.setVerticalScrollBarEnabled(false);
        accounts.addView(list,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout rows=box(true);
        list.addView(rows);rows.setGravity(Gravity.TOP);
        rows.setPadding(0,dp(2),0,dp(12));

        LinearLayout deck=box(true);
        deck.setBackground(outline(surface(),hairline(),18));
        deck.setPadding(dp(10),dp(8),dp(10),dp(10));
        LinearLayout top=box(false);
        summary=text("",14);summary.setTypeface(null,1);flex(top,summary);
        TextView tip=text("點選，或左右滑動多選",12);tip.setTextColor(muted());top.addView(tip);
        deck.addView(top);
        picker=new Matrix(this,new Matrix.Source(){
            public int fill(int id){
                if(batch!=null)return stateFill(id);
                return selected.contains(id)?accent():raised();
            }
            public int ink(int id){
                if(batch!=null)return stateInk(id);
                return selected.contains(id)?onAccent():muted();
            }
            public int edge(int id){return 0;}
            public boolean pulse(int id){return batch!=null && RunState.of(status[id])==RunState.RUNNING;}
        },new Matrix.Pick(){
            public boolean isOn(int id){return selected.contains(id);}
            public void set(int id,boolean on){if(batch==null)checks[id].setChecked(on);}
        });
        deck.addView(picker,-1,-2);
        rows.addView(deck,-1,-2);

        HorizontalScrollView strip=new HorizontalScrollView(this);strip.setHorizontalScrollBarEnabled(false);
        LinearLayout tools=box(false);strip.addView(tools);
        all=chip("全選",()->select(true));tools.addView(all);
        chipAfter(tools,chip("1–10",()->range(1,10)));
        chipAfter(tools,chip("11–20",()->range(11,20)));
        chipAfter(tools,chip("21–30",()->range(21,30)));
        chipAfter(tools,chip("反選",()->{
            if(batch==null)for(int i=1;i<=30;i++)if(cards[i].getVisibility()==View.VISIBLE)checks[i].toggle();
        }));
        none=chip("清除",()->select(false));none.setContentDescription("取消選取全部帳號");chipAfter(tools,none);
        gap(rows,strip,4);
        groupStrip=new HorizontalScrollView(this);groupStrip.setHorizontalScrollBarEnabled(false);
        groups=box(false);groupStrip.addView(groups);rows.addView(groupStrip,-1,-2);
        saveGroup=chip("＋ 存成群組",()->name("存成群組","群組名稱","",value->{
            List<JSONObject> next=store.list("groups");
            next.add(group(value));store.put("groups",next);buildGroups();
        }));
        saveGroup.setTextColor(accent());
        manageGroups=chip("管理",this::manageGroups);

        LinearLayout find=box(false);
        find.setBackground(outline(surface(),hairline(),14));
        search=new EditText(this);
        search.setHint("搜尋名字、信箱或編號");
        search.setSingleLine(true);search.setTextSize(15);
        search.setBackground(null);search.setPadding(dp(14),0,dp(4),0);
        search.setCompoundDrawables(icon(R.drawable.ic_search,20,muted()),null,null,null);
        search.setCompoundDrawablePadding(dp(9));
        search.setHintTextColor(muted());search.setTextColor(ink());
        search.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
        find.addView(search,new LinearLayout.LayoutParams(0,dp(48),1));
        clearSearch=symbol(R.drawable.ic_clear,"清除搜尋",()->search.setText(""));
        find.addView(clearSearch,dp(48),dp(48));
        gap(rows,find,2);

        for(int id=1;id<=Batch.SIZE;id++)addAccount(rows,id);
        empty=text("找不到符合的帳號",16);
        empty.setGravity(Gravity.CENTER);gap(rows,empty,24);
        search.addTextChangedListener(changed(this::filter));
    }
    void chipAfter(LinearLayout row,View v){
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,-2);lp.leftMargin=dp(7);row.addView(v,lp);
    }
    String number(int id){return String.format(Locale.US,"%02d",id);}
    TextView badge(int id){
        TextView t=text(number(id),14);
        t.setPadding(0,0,0,0);t.setGravity(Gravity.CENTER);
        t.setTypeface(Typeface.create(mono(),Typeface.BOLD));
        t.setTextColor(muted());t.setBackground(shape(raised(),10));
        return t;
    }
    void addAccount(LinearLayout rows,int id){
        LinearLayout card=cards[id]=box(false);
        card.setPadding(0,dp(5),0,dp(5));
        CheckBox check=checks[id]=new CheckBox(this);
        StateListDrawable tick=new StateListDrawable();
        tick.addState(new int[]{android.R.attr.state_checked},getDrawable(dark?R.drawable.ic_checked_dark:R.drawable.ic_checked));
        tick.addState(new int[]{},getDrawable(R.drawable.ic_unchecked));
        check.setButtonDrawable((Drawable)null);
        check.setCompoundDrawablesWithIntrinsicBounds(tick,null,null,null);
        check.setPadding(dp(12),0,dp(12),0);
        card.addView(check,dp(48),dp(48));
        TextView badge=badge(id);card.addView(badge,dp(36),dp(32));
        check.setOnCheckedChangeListener((v,on)->{
            if(on)selected.add(id);else selected.remove(id);
            shade(card,badge,on);update();
        });
        shade(card,badge,false);
        TextView name=names[id]=text("",16);
        name.setPadding(dp(12),0,dp(4),0);name.setTypeface(Typeface.create("sans-serif-medium",0));name.setMaxLines(2);
        name.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout words=box(true);words.addView(name,-1,-2);
        TextView mail=mails[id]=text("",12);mail.setTextColor(muted());mail.setPadding(dp(12),dp(2),dp(4),0);
        mail.setSingleLine(true);mail.setEllipsize(TextUtils.TruncateAt.MIDDLE);words.addView(mail,-1,-2);
        flex(card,words);
        card.setOnClickListener(v->check.toggle());

        boolean compact=getResources().getConfiguration().screenWidthDp<350 ||
            getResources().getConfiguration().fontScale>1.15f;
        Button login=button(compact?"登入":"登入 Muse",()->open(id));
        login.setTextSize(13);
        login.setBackground(new InsetDrawable(ripple(outline(0x00000000,hairline(),10),10),0,dp(7),0,dp(7)));
        login.setPadding(dp(12),dp(6),dp(12),dp(6));
        login.setContentDescription("登入 Muse 帳號 "+number(id));
        card.addView(login);
        Button menu=symbol(R.drawable.ic_more,"更多選項",()->{});
        menu.setContentDescription("帳號 "+number(id)+" 的更多選項");
        menu.setOnClickListener(v->{
            PopupMenu popup=new PopupMenu(this,v);
            popup.getMenu().add("編輯名字與信箱").setOnMenuItemClickListener(item->{edit(id);return true;});
            if(savedPages.containsKey(id))popup.getMenu().add("清除儲存的操作頁").setOnMenuItemClickListener(item->{
                savedPages.remove(id);getPreferences(0).edit().remove(id+".page").apply();toast("已清除帳號 "+number(id)+" 的操作頁");return true;
            });
            popup.show();
        });
        card.addView(menu,dp(48),dp(48));gap(rows,card,6);
        status[id]="";
        render(id);
    }
    void shade(View card,TextView badge,boolean on){
        card.setBackground(ripple(on?outline(wash(),accent(),14):outline(surface(),surface(),14),14));
        badge.setTextColor(on?onAccent():muted());badge.setBackground(shape(on?accent():raised(),10));
    }
    void promptScreen(LinearLayout home){
        drawer=new ScrollView(this);
        drawer.setVisibility(View.GONE);drawer.setVerticalScrollBarEnabled(false);
        home.addView(drawer,new LinearLayout.LayoutParams(-1,0,1));
        panel=box(true);panel.setPadding(dp(16),0,dp(16),dp(20));
        drawer.addView(panel);

        recipients=text("",18);recipients.setTypeface(Typeface.create("sans-serif-medium",0));
        recipients.setPadding(dp(2),dp(8),0,dp(8));panel.addView(recipients);
        peopleScroll=new HorizontalScrollView(this);
        peopleScroll.setHorizontalScrollBarEnabled(false);
        people=box(false);peopleScroll.addView(people);panel.addView(peopleScroll);

        panel.addView(heading("執行方式"));
        modes=segment(panel,new String[]{"共用 Prompt","個別 Prompt","網頁按鈕"},this::choose);
        modeHint=text("",13);modeHint.setTextColor(muted());modeHint.setPadding(dp(2),dp(10),dp(2),dp(10));
        panel.addView(modeHint);

        HorizontalScrollView writingStrip=new HorizontalScrollView(this);writingStrip.setHorizontalScrollBarEnabled(false);
        writing=box(false);writingStrip.addView(writing);
        writing.addView(chip("範本庫",this::templates));
        chipAfter(writing,chip("存成範本",this::saveTemplate));
        chipAfter(writing,chip("＋名字",()->insert(PromptText.NAME)));
        chipAfter(writing,chip("＋編號",()->insert(PromptText.NUMBER)));
        chipAfter(writing,chip("＋先問我",()->{
            EditText e=editor();
            if(e!=null && e.getText().toString().contains(PromptText.GUARD)){toast("已經加入這段提醒");return;}
            if(e!=null)e.setSelection(e.length());
            insert((e!=null && e.length()>0?"\n":"")+PromptText.GUARD);
        }));
        chipAfter(writing,chip("清空",this::clearDraft));
        panel.addView(writingStrip);
        shared=new EditText(this);shared.setHint("輸入要傳送的內容");style(shared);
        shared.setMinLines(5);shared.setMaxLines(10);shared.setGravity(Gravity.TOP);
        panel.addView(shared,-1,-2);
        counter=text("",12);counter.setTypeface(mono());counter.setTextColor(muted());counter.setGravity(Gravity.END);
        panel.addView(counter,-1,-2);
        shared.addTextChangedListener(changed(()->counter.setText(shared.length()+" 字")));
        counter.setText("0 字");
        personal=box(true);panel.addView(personal);
        buttonText=new EditText(this);buttonText.setSingleLine(true);buttonText.setHint("例如：開始");style(buttonText);
        panel.addView(buttonText,-1,-2);

        panel.addView(heading("執行時間"));
        schedule=button("",()->{
            Calendar c=Calendar.getInstance();
            c.add(Calendar.MINUTE,5);
            TimePickerDialog picker=new TimePickerDialog(this,(v,h,m)->{
                due=ClockPlan.next(Calendar.getInstance(),h,m);
                resetLabel();
            },c.get(Calendar.HOUR_OF_DAY),c.get(Calendar.MINUTE),true);
            picker.setButton(-3,"立即執行",(d,i)->resetTime());
            picker.show();
        });
        schedule.setBackground(ripple(outline(surface(),hairline(),14),14));
        schedule.setGravity(Gravity.CENTER_VERTICAL);schedule.setPadding(dp(14),dp(4),dp(14),dp(4));
        schedule.setTextSize(15);schedule.setTextColor(ink());
        panel.addView(schedule,-1,dp(52));resetLabel();
        TextView keep=text("執行期間請保持 App 在前景。切換 App 或鎖屏會停止尚未送出的帳號，已送出的可稍後取回回覆。",13);
        keep.setTextColor(muted());keep.setPadding(dp(2),dp(10),dp(2),0);panel.addView(keep);

        LinearLayout advanced=box(true);
        advanced.setVisibility(View.GONE);
        advanced.setBackground(outline(surface(),hairline(),14));
        advanced.setPadding(dp(14),dp(6),dp(14),dp(14));
        Button more=button("進階設定  ＋",()->{});
        more.setGravity(Gravity.CENTER_VERTICAL);more.setPadding(dp(2),0,0,0);
        more.setOnClickListener(v->{
            boolean show=advanced.getVisibility()!=View.VISIBLE;
            advanced.setVisibility(show?View.VISIBLE:View.GONE);
            more.setText(show?"收合進階設定  −":"進階設定  ＋");
        });
        gap(panel,more,10);panel.addView(advanced);
        TextView lanesTitle=heading("同時處理帳號數");lanesTitle.setPadding(dp(2),dp(10),0,dp(8));advanced.addView(lanesTitle);
        lanes=segment(advanced,new String[]{"1","3","5","10","全部"},i->lane(LANES[i]));lane(parallel);
        TextView lanesHint=text("數字越大越快，也越耗記憶體。建議先用 3。",12);lanesHint.setTextColor(muted());advanced.addView(lanesHint);
        individual=flip("使用各帳號儲存的網頁","先在各帳號的網頁按「儲存操作頁」，會保留到下次。",advanced);
        advanced.addView(heading("共用操作頁"));
        url=new EditText(this);url.setSingleLine(true);
        url.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_URI);
        url.setHint("共用操作頁");url.setText(MuseUrl.HOME);style(url);url.setTypeface(mono());url.setTextSize(14);
        advanced.addView(url);
        individual.setOnCheckedChangeListener((v,on)->{url.setEnabled(!on);url.setAlpha(on?.5f:1);});
        choose(0);
    }
    Switch flip(String name,String detail,LinearLayout parent){
        Switch s=new Switch(this);s.setText(name);s.setTextSize(15);s.setTextColor(ink());s.setMinHeight(dp(48));
        TextView t=text(detail,12);t.setTextColor(muted());t.setPadding(0,0,dp(56),dp(8));
        parent.addView(s,-1,-2);parent.addView(t);return s;
    }
    Button[] segment(LinearLayout parent,String[] labels,java.util.function.IntConsumer pick){
        LinearLayout row=box(false);Button[] out=new Button[labels.length];
        row.setBackground(outline(surface(),hairline(),14));row.setPadding(dp(4),dp(4),dp(4),dp(4));
        for(int i=0;i<labels.length;i++){
            int n=i;out[i]=button(labels[i],()->pick.accept(n));
            out[i].setMaxLines(1);out[i].setPadding(dp(4),0,dp(4),0);flex(row,out[i]);
        }
        parent.addView(row);return out;
    }
    void highlight(Button[] row,int n){
        for(int i=0;i<row.length;i++){
            boolean on=i==n;row[i].setSelected(on);row[i].setTextColor(on?accent():muted());
            row[i].setBackground(ripple(shape(on?wash():0x00000000,11),11));
        }
    }
    void lane(int n){
        parallel=n;
        for(int i=0;i<LANES.length;i++)if(LANES[i]==n)highlight(lanes,i);
    }
    void choose(int n){
        mode=n;
        highlight(modes,n);
        shared.setVisibility(n==0?View.VISIBLE:View.GONE);counter.setVisibility(shared.getVisibility());
        writing.setVisibility(n==2?View.GONE:View.VISIBLE);
        personal.setVisibility(n==1?View.VISIBLE:View.GONE);
        buttonText.setVisibility(n==2?View.VISIBLE:View.GONE);
        modeHint.setText(n==0?"所有勾選的帳號會收到同一段內容，各傳送一次。":n==1?"每個帳號各自填寫，全部填完才能執行。範本會填入空白的欄位。":
            "輸入網頁上按鈕的完整文字，每頁點擊一次。留空則只載入頁面。");
    }
    void monitorScreen(LinearLayout home){
        monitor=new ScrollView(this);monitor.setVisibility(View.GONE);monitor.setVerticalScrollBarEnabled(false);
        home.addView(monitor,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout body=box(true);body.setPadding(dp(12),dp(2),dp(12),dp(16));monitor.addView(body);
        LinearLayout deck=box(true);
        deck.setBackground(outline(surface(),hairline(),18));deck.setPadding(dp(10),dp(8),dp(10),dp(12));
        LinearLayout top=box(false);
        runTitle=text("",24);runTitle.setTypeface(Typeface.create(mono(),Typeface.BOLD));top.addView(runTitle);
        runDetail=text("",13);runDetail.setGravity(Gravity.END);runDetail.setTextColor(muted());flex(top,runDetail);
        deck.addView(top);
        runMeta=text("",12);runMeta.setTextColor(muted());runMeta.setPadding(dp(4),0,dp(4),dp(8));deck.addView(runMeta);
        gauge=new Gauge(this);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(6));lp.setMargins(dp(3),dp(2),dp(3),dp(10));
        deck.addView(gauge,lp);
        board=new Matrix(this,new Matrix.Source(){
            public int fill(int id){return stateFill(id);}
            public int ink(int id){return stateInk(id);}
            public int edge(int id){return 0;}
            public boolean pulse(int id){return batch!=null && RunState.of(status[id])==RunState.RUNNING;}
        },null);
        deck.addView(board,-1,-2);
        body.addView(deck,-1,-2);
        copyAll=chip("複製全部",()->copy(report()));share=chip("分享",this::share);history=chip("歷史紀錄",this::history);
        refreshAll=chip("更新回覆",()->collect(true));
        LinearLayout tools=box(false);
        for(Button b:new Button[]{refreshAll,copyAll,share,history}){
            LinearLayout.LayoutParams each=new LinearLayout.LayoutParams(-2,-2);each.rightMargin=dp(7);tools.addView(b,each);
        }
        HorizontalScrollView toolStrip=new HorizontalScrollView(this);toolStrip.setHorizontalScrollBarEnabled(false);
        toolStrip.addView(tools);gap(body,toolStrip,4);
        runEmpty=text("還沒有執行紀錄。選好帳號、寫好 Prompt 後，進度和回覆會顯示在這裡。",15);
        runEmpty.setTextColor(muted());runEmpty.setGravity(Gravity.CENTER);
        runEmpty.setPadding(dp(28),dp(28),dp(28),dp(28));body.addView(runEmpty);
        tasks=box(true);body.addView(tasks);
    }
    int stateFill(int id){
        int s=RunState.of(status[id]);
        if(s==RunState.IDLE)return raised();
        if(s==RunState.QUEUED)return hairline();
        return tone(s);
    }
    int stateInk(int id){
        int s=RunState.of(status[id]);
        if(s==RunState.IDLE)return targets.isEmpty()?muted():(muted()&0xffffff)|0x73000000;
        if(s==RunState.QUEUED)return ink();
        return dark?0xff0b0f17:0xffffffff;
    }
    void actionBar(LinearLayout home){
        action=box(true);action.setPadding(dp(12),dp(8),dp(12),dp(8));action.setBackgroundColor(ground());
        compose=primary("",()->show(PROMPT));
        start=primary("",this::confirm);
        stop=button("停止任務",()->{if(pilot)pilotOff("你已停止自動派工");cancel();});
        stop.setTextSize(16);stop.setTextColor(tone(RunState.CHECK));
        stop.setBackground(ripple(outline(surface(),tone(RunState.CHECK),14),14));
        review=button("",this::reselect);review.setTextSize(15);
        review.setBackground(ripple(outline(surface(),hairline(),14),14));
        collect=primary("",()->collect(false));
        for(Button b:new Button[]{compose,start,stop,collect,review}){
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(52));
            if(b==review)lp.topMargin=dp(6);
            action.addView(b,lp);
        }
        home.addView(action);
    }

    // ---- State shown on screen ----
    void show(int next){
        tab=next;
        if(next==PROMPT){
            personal.removeAllViews();people.removeAllViews();
            for(int id:selected){
                addPrompt(id);
                TextView t=text(number(id)+"  "+profiles.name(id),13);
                t.setSingleLine(true);t.setMaxWidth(dp(180));t.setEllipsize(TextUtils.TruncateAt.END);
                t.setPadding(dp(10),dp(6),dp(10),dp(6));t.setBackground(shape(raised(),9));
                LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,-2);lp.rightMargin=dp(6);
                people.addView(t,lp);
            }
            drawer.scrollTo(0,0);
        }
        accounts.setVisibility(next==ACCOUNTS?View.VISIBLE:View.GONE);
        drawer.setVisibility(next==PROMPT?View.VISIBLE:View.GONE);
        monitor.setVisibility(next==MONITOR?View.VISIBLE:View.GONE);
        command.setVisibility(next==COMMAND?View.VISIBLE:View.GONE);
        mark(homeTab,next==ACCOUNTS);mark(toggle,next==PROMPT);mark(runTab,next==MONITOR);mark(commandTab,next==COMMAND);keepAwake();
        android.view.inputmethod.InputMethodManager keyboard=getSystemService(android.view.inputmethod.InputMethodManager.class);
        if(keyboard!=null)keyboard.hideSoftInputFromWindow(base.getWindowToken(),0);
        update();
    }
    void addPrompt(int id){
        TextView who=text(number(id)+"  "+profiles.name(id),14);who.setTypeface(null,1);
        who.setPadding(dp(2),dp(10),0,dp(6));personal.addView(who);
        EditText e=new EditText(this);e.setMinLines(2);e.setHint("給這個帳號的內容");style(e);
        e.setText(custom.get(id));personal.addView(e);
        e.addTextChangedListener(changed(()->custom.put(id,e.getText().toString().trim())));
    }
    int count(int state){
        int n=0;for(int id:targets.keySet())if(RunState.of(status[id])==state)n++;return n;
    }
    void visible(View v,boolean on){v.setVisibility(on?View.VISIBLE:View.GONE);}
    void update(){
        if(commandTab==null)return;
        int n=selected.size();
        summary.setText("已選 "+n+" / 30");
        none.setEnabled(n>0 && batch==null);none.setAlpha(n>0 && batch==null?1:.45f);
        recipients.setText(n==0?"尚未選擇帳號":"傳送給 "+n+" 個帳號");
        visible(peopleScroll,n>0);
        int check=batch==null?count(RunState.CHECK):0;
        visible(stop,batch!=null);
        visible(compose,batch==null && tab==ACCOUNTS && n>0);
        visible(start,batch==null && tab==PROMPT);
        int waiting=batch==null?count(RunState.PENDING):0;
        visible(review,batch==null && tab==MONITOR && check>0);
        visible(collect,batch==null && tab==MONITOR && waiting>0);
        collect.setText("取回 "+waiting+" 個帳號的回覆");
        if(tab==COMMAND)fleet();
        visible(action,stop.getVisibility()==View.VISIBLE || compose.getVisibility()==View.VISIBLE ||
            start.getVisibility()==View.VISIBLE || review.getVisibility()==View.VISIBLE || collect.getVisibility()==View.VISIBLE);
        compose.setText("為 "+n+" 個帳號撰寫 Prompt");
        start.setText(n==0?"選擇帳號":"預覽並確認");
        review.setText("選取 "+check+" 個需查核的帳號");
        subtitle.setTextColor(batch==null?muted():tone(due!=0?RunState.DONE:RunState.RUNNING));
        for(int i=0;i<groupList.size();i++){
            boolean on=n>0 && members(groupList.get(i)).equals(selected);View chip=groups.getChildAt(i);
            if(chip==null || chip.isSelected()==on)continue;
            chip.setSelected(on);((Button)chip).setTextColor(on?accent():ink());
            chip.setBackground(new InsetDrawable(ripple(outline(on?wash():surface(),on?accent():hairline(),10),10),0,dp(6),0,dp(6)));
            chip.setPadding(dp(11),0,dp(11),0); // The new background resets it.
        }
        visible(saveGroup,n>0 && batch==null);visible(manageGroups,!groupList.isEmpty() && batch==null);
        visible(groupStrip,n>0 || !groupList.isEmpty());
        time();

        boolean any=!targets.isEmpty();
        visible(runEmpty,!any);visible(copyAll,any && batch==null);
        runTitle.setText(any?completed+"/"+total:"0/0");
        int[] cells=new int[targets.size()];int at=0;
        for(int st:new int[]{RunState.DONE,RunState.PENDING,RunState.CHECK,RunState.RUNNING,RunState.QUEUED})
            for(int i=count(st);i>0 && at<cells.length;i--)cells[at++]=st==RunState.QUEUED?hairline():tone(st);
        gauge.set(cells);visible(gauge,any);
        visible(share,any && batch==null);visible(refreshAll,!bases.isEmpty() && batch==null);visible(history,hasRuns && batch==null);
        List<String> parts=new ArrayList<>();
        for(int s:new int[]{RunState.RUNNING,RunState.QUEUED,RunState.DONE,RunState.PENDING,RunState.CHECK})
            if(count(s)>0)parts.add(RunState.label(s)+" "+count(s));
        runDetail.setText(any?TextUtils.join("  ·  ",parts):"待命");
        if(!lines.keySet().equals(targets.keySet()))buildTasks();
        for(int id:lines.keySet())refresh(id);
        picker.invalidate();board.invalidate();
    }
    String shown(int id){return runNames.getOrDefault(id,profiles.name(id));}
    // Refreshed every second while a batch runs.
    void time(){
        int n=selected.size();
        String used=startedAt==0 || collecting?"":PromptText.clock((batch!=null || endedAt==0?System.currentTimeMillis():endedAt)-startedAt);
        subtitle.setText(batch==null?(sweep!=null?"輪詢中 "+sweepDone+" / "+sweepTotal:pilot?"自動派工中 · 第 "+Math.min(ROUNDS,rounds+1)+" / "+ROUNDS+" 輪":n==0?"待命":"待命 · 已選 "+n):due!=0?"已排程 "+when():collecting?"取回回覆 "+completed+" / "+total:"執行中 "+completed+" / "+total+" · "+used);
        List<String> parts=new ArrayList<>();
        if(runAt!=0)parts.add(stamp(runAt));
        if(!runKind.isEmpty())parts.add(runKind);
        if(!used.isEmpty() && (batch!=null || endedAt!=0))parts.add("用時 "+used);
        runMeta.setText(TextUtils.join("  ·  ",parts));
        visible(runMeta,!targets.isEmpty() && !parts.isEmpty());
    }
    final Runnable tick=new Runnable(){public void run(){
        if(batch==null || startedAt==0)return;
        time();timer.postDelayed(this,1000);
    }};
    String stamp(long t){return android.text.format.DateFormat.format("MM/dd HH:mm",t).toString();}
    void buildTasks(){
        tasks.removeAllViews();lines.clear();
        for(int id:targets.keySet()){
            Line l=new Line();lines.put(id,l);
            l.card=box(false);l.card.setGravity(Gravity.TOP);
            l.card.setPadding(dp(12),dp(12),dp(14),dp(12));
            l.card.setBackground(ripple(outline(surface(),surface(),14),14));
            l.card.addView(badge(id),dp(36),dp(32));
            LinearLayout words=box(true);words.setPadding(dp(12),0,0,0);
            LinearLayout top=box(false);
            l.name=text("",16);l.name.setPadding(0,0,dp(8),0);l.name.setSingleLine(true);
            l.name.setEllipsize(TextUtils.TruncateAt.END);l.name.setTypeface(Typeface.create("sans-serif-medium",0));
            l.state=text("",13);l.state.setTypeface(null,1);l.state.setPadding(0,0,0,0);
            flex(top,l.name);top.addView(l.state);words.addView(top);
            l.reply=text("",14);l.reply.setTextColor(muted());l.reply.setPadding(0,dp(4),0,0);
            l.reply.setMaxLines(3);l.reply.setEllipsize(TextUtils.TruncateAt.END);words.addView(l.reply);
            flex(l.card,words);
            l.card.setOnClickListener(v->detail(id));
            gap(tasks,l.card,6);
        }
    }
    void refresh(int id){
        Line l=lines.get(id);if(l==null)return;
        int s=RunState.of(status[id]);
        l.name.setText(shown(id));
        l.state.setText(RunState.label(s));l.state.setTextColor(tone(s));
        String reply=replies.get(id);
        l.reply.setText(s==RunState.CHECK || s==RunState.PENDING?status[id]+(reply==null?"":"\n"+reply):reply!=null?reply:status[id]);
    }
    void state(int id,String value){status[id]=value;update();}
    String report(int id){
        StringBuilder out=new StringBuilder(number(id)).append("  ").append(shown(id)).append(" · ").append(status[id]).append("\n");
        if(prompts.containsKey(id))out.append("\nPrompt\n").append(prompts.get(id)).append("\n");
        if(prompts.containsKey(id) || replies.containsKey(id))
            out.append("\n回覆\n").append(replies.getOrDefault(id,"（尚未取得回覆）")).append("\n");
        return out.toString();
    }
    String report(){
        StringBuilder out=new StringBuilder();
        for(int id:targets.keySet())out.append(report(id)).append("\n");
        return out.toString().trim();
    }
    void copy(String value){
        // Large batches can exceed what the system clipboard accepts.
        try{
            getSystemService(android.content.ClipboardManager.class)
                .setPrimaryClip(android.content.ClipData.newPlainText("Muse 30",value));
            if(Build.VERSION.SDK_INT<33)toast("已複製");
        }catch(RuntimeException tooLarge){toast("內容過長，請逐一開啟帳號複製");}
    }
    void detail(int id){
        ScrollView scroll=new ScrollView(this);
        TextView body=text(report(id),16);body.setTextIsSelectable(true);
        body.setPadding(dp(24),dp(12),dp(24),dp(10));scroll.addView(body);
        AlertDialog.Builder b=new AlertDialog.Builder(this).setTitle(number(id)+"  "+shown(id)).setView(scroll)
            .setPositiveButton("關閉",null);
        if(batch==null)b.setNegativeButton("開啟網頁",(d,i)->open(id,threads.getOrDefault(id,targets.getOrDefault(id,MuseUrl.HOME))));
        if(replies.containsKey(id))b.setNeutralButton("複製回覆",(d,i)->copy(replies.get(id)));
        dialog(b);
    }
    AlertDialog dialog(AlertDialog.Builder b){
        AlertDialog d=b.create();
        if(d.getWindow()!=null)d.getWindow().setBackgroundDrawable(new InsetDrawable(outline(surface(),hairline(),22),dp(20)));
        d.show();return d;
    }
    void share(){
        try{
            startActivity(android.content.Intent.createChooser(new android.content.Intent(android.content.Intent.ACTION_SEND)
                .setType("text/plain").putExtra(android.content.Intent.EXTRA_TEXT,report()),"分享執行結果"));
        }catch(RuntimeException tooLarge){toast("內容過長，請逐一開啟帳號複製");}
    }

    // ---- Groups ----
    interface Named { void use(String value); }
    void name(String title,String hint,String value,Named done){
        LinearLayout body=box(true);body.setPadding(dp(24),dp(12),dp(24),dp(4));
        EditText e=new EditText(this);e.setSingleLine(true);e.setHint(hint);e.setText(value);e.setSelection(e.length());style(e);
        e.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(24)});
        body.addView(e,-1,-2);
        dialog(new AlertDialog.Builder(this).setTitle(title).setView(body).setNegativeButton("取消",null)
            .setPositiveButton("儲存",(d,i)->{
                String s=e.getText().toString().trim();
                if(s.isEmpty())toast("請輸入名稱");else done.use(s);
            }));
    }
    JSONObject json(Object... pairs){
        JSONObject o=new JSONObject();
        try{for(int i=0;i<pairs.length;i+=2)o.put((String)pairs[i],pairs[i+1]);}
        catch(org.json.JSONException e){throw new IllegalArgumentException(e);}
        return o;
    }
    JSONObject group(String name){return json("name",name,"ids",new org.json.JSONArray(selected));}
    Set<Integer> members(JSONObject g){
        Set<Integer> out=new TreeSet<>();org.json.JSONArray a=g.optJSONArray("ids");
        for(int i=0;a!=null && i<a.length();i++){int id=a.optInt(i);if(id>=1 && id<=30)out.add(id);}
        return out;
    }
    void buildGroups(){
        groupList=store.list("groups");groups.removeAllViews();
        for(JSONObject g:groupList){
            Button b=chip(g.optString("name")+"  "+members(g).size(),()->{
                if(batch!=null)return;
                Set<Integer> ids=members(g);
                for(int i=1;i<=30;i++)checks[i].setChecked(ids.contains(i));
            });
            b.setContentDescription("選取群組 "+g.optString("name"));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,-2);lp.rightMargin=dp(7);groups.addView(b,lp);
        }
        groups.addView(saveGroup);chipAfter(groups,manageGroups);update();
    }
    // A list whose rows open on tap and can be removed one at a time.
    AlertDialog rows(String title,List<String[]> items,java.util.function.IntConsumer open,java.util.function.IntConsumer remove,String extra,Runnable act){
        ScrollView scroll=new ScrollView(this);LinearLayout body=box(true);scroll.addView(body);
        body.setPadding(dp(14),dp(8),dp(14),dp(4));
        AlertDialog[] shown=new AlertDialog[1];
        for(int i=0;i<items.size();i++){
            int n=i;LinearLayout row=box(false);row.setPadding(dp(12),dp(8),remove==null?dp(12):0,dp(8));
            row.setBackground(ripple(shape(raised(),12),12));
            LinearLayout words=box(true);
            TextView head=text(items.get(i)[0],15);head.setTypeface(null,1);head.setPadding(0,0,0,0);words.addView(head);
            TextView sub=text(items.get(i)[1],13);sub.setTextColor(muted());sub.setPadding(0,dp(3),0,0);
            sub.setMaxLines(2);sub.setEllipsize(TextUtils.TruncateAt.END);words.addView(sub);
            flex(row,words);
            row.setOnClickListener(v->{shown[0].dismiss();open.accept(n);});
            if(remove!=null)row.addView(symbol(R.drawable.ic_clear,"刪除 "+items.get(i)[0],()->{shown[0].dismiss();remove.accept(n);}),dp(48),dp(48));
            gap(body,row,6);
        }
        AlertDialog.Builder b=new AlertDialog.Builder(this).setTitle(title).setView(scroll).setPositiveButton("關閉",null);
        if(extra!=null)b.setNeutralButton(extra,(d,i)->act.run());
        return shown[0]=dialog(b);
    }
    void ask(String message,String yes,Runnable act){
        dialog(new AlertDialog.Builder(this).setMessage(message).setNegativeButton("取消",null).setPositiveButton(yes,(d,i)->act.run()));
    }
    void manageGroups(){
        List<String[]> items=new ArrayList<>();
        for(JSONObject g:groupList){
            List<String> ids=new ArrayList<>();for(int id:members(g))ids.add(number(id));
            items.add(new String[]{g.optString("name"),TextUtils.join("、",ids)});
        }
        rows("群組",items,n->{
            JSONObject g=groupList.get(n);
            name("修改群組","群組名稱",g.optString("name"),value->{
                List<JSONObject> next=store.list("groups");
                next.set(n,json("name",value,"ids",g.optJSONArray("ids")));store.put("groups",next);buildGroups();
            });
        },n->ask("刪除群組「"+groupList.get(n).optString("name")+"」？帳號不會受影響。","刪除",()->{
            List<JSONObject> next=store.list("groups");next.remove(n);store.put("groups",next);buildGroups();
        }),null,null);
    }

    // ---- Writing ----
    EditText editor(){
        if(mode==0)return shared;
        View v=personal.getFocusedChild();
        if(v instanceof EditText)return (EditText)v;
        return null;
    }
    void insert(String token){
        EditText e=editor();
        if(e==null){toast("請先點選要插入的欄位");return;}
        int from=Math.max(0,Math.min(e.getSelectionStart(),e.getSelectionEnd())),to=Math.max(from,Math.max(e.getSelectionStart(),e.getSelectionEnd()));
        e.getText().replace(from,to,token);
    }
    void clearDraft(){
        if(mode==0?shared.length()==0:custom.isEmpty())return;
        ask(mode==0?"清空共用 Prompt？":"清空所有個別 Prompt？","清空",()->{
            if(mode==0)shared.setText("");else{custom.clear();show(PROMPT);}
        });
    }
    void saveTemplate(){
        EditText e=editor();
        String value=e==null?"":e.getText().toString().trim();
        if(value.isEmpty()){toast(e==null?"請先點選要儲存的欄位":"請先輸入內容");return;}
        String first=value.split("\n",2)[0];
        name("存成範本","範本名稱",first.length()>12?first.substring(0,12):first,title->{
            List<JSONObject> next=store.list("templates");
            next.add(0,json("name",title,"text",value));store.put("templates",next);toast("已存成範本");
        });
    }
    void templates(){
        List<JSONObject> all=store.list("templates");
        if(all.isEmpty()){starters();return;}
        List<String[]> items=new ArrayList<>();
        for(JSONObject t:all)items.add(new String[]{t.optString("name"),t.optString("text")});
        rows("範本庫",items,n->apply(all.get(n).optString("text")),n->ask("刪除範本「"+all.get(n).optString("name")+"」？","刪除",()->{
            all.remove(n);store.put("templates",all);
        }),"內建範本",this::starters);
    }
    void starters(){
        rows("內建範本",Arrays.asList(PromptText.STARTERS),n->{
            apply(PromptText.STARTERS[n][1]);
            if(PromptText.STARTERS[n][1].contains("["))toast("請把 [ ] 換成你的內容");
        },null,null,null);
    }
    void apply(String value){
        if(mode==1){
            int filled=0;
            for(int id:selected)if(custom.getOrDefault(id,"").isEmpty()){custom.put(id,value);filled++;}
            show(PROMPT);toast(filled==0?"沒有空白的欄位":"已填入 "+filled+" 個空白欄位");
        }else if(shared.getText().toString().trim().isEmpty() || shared.getText().toString().trim().equals(value))shared.setText(value);
        else ask("以範本取代目前的 Prompt？","取代",()->shared.setText(value));
    }
    void saveDraft(){
        if(url==null || store==null)return;
        JSONObject each=new JSONObject();
        try{for(int id:custom.keySet())each.put(""+id,custom.get(id));}catch(org.json.JSONException impossible){}
        store.draft(json("shared",shared.getText().toString(),"button",buttonText.getText().toString(),"mode",mode,"parallel",parallel,"custom",each));
    }
    void restoreDraft(){
        JSONObject d=store.draft();
        shared.setText(d.optString("shared"));buttonText.setText(d.optString("button"));
        choose(Math.max(0,Math.min(2,d.optInt("mode"))));
        for(int n:LANES)if(n==d.optInt("parallel",3))lane(n);
        JSONObject each=d.optJSONObject("custom");
        for(int id=1;each!=null && id<=30;id++)if(!each.optString(""+id).isEmpty())custom.put(id,each.optString(""+id));
    }

    // ---- Past runs ----
    // Written after every account, so an app killed mid-batch keeps what it already collected.
    void record(){
        if(runAt==0)return;
        org.json.JSONArray items=new org.json.JSONArray();
        for(int id:targets.keySet()){
            JSONObject o=json("id",id,"name",shown(id),"status",status[id]);
            try{
                if(prompts.containsKey(id))o.put("prompt",prompts.get(id));
                if(replies.containsKey(id))o.put("reply",replies.get(id));
                if(bases.containsKey(id))o.put("base",bases.get(id));
                if(threads.containsKey(id))o.put("thread",threads.get(id));
            }catch(org.json.JSONException impossible){}
            items.put(o);
        }
        if(store.save(json("at",runAt,"started",startedAt,"ended",endedAt,"kind",runKind,"completed",completed,"items",items)))hasRuns=true;
        else toast("儲存空間不足，本批結果只保留到關閉 App");
    }
    void load(JSONObject run){
        if(run==null || batch!=null)return;
        trial=0;
        targets.clear();prompts.clear();replies.clear();bases.clear();threads.clear();runNames.clear();Arrays.fill(status,"");
        org.json.JSONArray items=run.optJSONArray("items");
        for(int i=0;items!=null && i<items.length();i++){
            JSONObject o=items.optJSONObject(i);int id=o==null?0:o.optInt("id");
            if(id<1 || id>30)continue;
            targets.put(id,MuseUrl.HOME);runNames.put(id,o.optString("name"));status[id]=RunState.settle(o.optString("status"),"App 中斷，請查核對話");
            if(o.has("prompt"))prompts.put(id,o.optString("prompt"));
            if(o.has("reply"))replies.put(id,o.optString("reply"));
            if(o.has("base"))bases.put(id,o.optString("base"));
            String thread=MuseUrl.page(o.optString("thread"));if(thread!=null)threads.put(id,thread);
        }
        runAt=run.optLong("at");startedAt=run.optLong("started");endedAt=run.optLong("ended");
        runKind=run.optString("kind");total=targets.size();completed=Math.min(total,run.optInt("completed"));
        lines.clear();
    }
    void history(){
        if(batch!=null)return;
        List<JSONObject> all=store.runs();List<String[]> items=new ArrayList<>();
        for(JSONObject run:all){
            org.json.JSONArray list=run.optJSONArray("items");int done=0,n=list==null?0:list.length();String first="";
            for(int i=0;i<n;i++){
                JSONObject o=list.optJSONObject(i);if(o==null)continue;
                if(RunState.of(o.optString("status"))==RunState.DONE)done++;
                if(first.isEmpty())first=o.optString("prompt");
            }
            items.add(new String[]{stamp(run.optLong("at"))+"  ·  完成 "+done+" / "+n,first.isEmpty()?run.optString("kind"):first});
        }
        if(items.isEmpty()){toast("沒有可讀取的紀錄");return;}
        rows("歷史紀錄",items,n->{load(all.get(n));show(MONITOR);monitor.scrollTo(0,0);},null,"全部清除",
            ()->ask("清除全部歷史紀錄和輪詢狀態？Muse 網站上的對話不受影響。","清除",()->{
                store.clearRuns();hasRuns=false;
                seen=new JSONObject();store.object("muses",seen);given=new JSONObject();store.object("tasks",given);store.put("log",new ArrayList<>());
                if(batch==null){targets.clear();prompts.clear();replies.clear();bases.clear();threads.clear();runNames.clear();Arrays.fill(status,"");runAt=startedAt=endedAt=0;runKind="";total=completed=0;}
                update();
            }));
    }
    void reselect(){
        if(batch!=null)return;
        for(int i=1;i<=30;i++)checks[i].setChecked(targets.containsKey(i) && RunState.of(status[i])==RunState.CHECK);
        show(ACCOUNTS);
        toast("已選取需查核的帳號，請先核對對話再決定是否重送");
    }
    void filter(){
        String q=search.getText().toString().trim().toLowerCase(Locale.ROOT);
        clearSearch.setVisibility(search.length()==0?View.GONE:View.VISIBLE);
        int count=0;
        for(int id=1;id<=30;id++){
            boolean match=number(id).contains(q)||profiles.name(id).toLowerCase(Locale.ROOT).contains(q)||profiles.get(id,"email").toLowerCase(Locale.ROOT).contains(q);
            visible(cards[id],match);
            if(match)count++;
        }
        visible(empty,count==0);
        all.setText(q.isEmpty()?"全選":"選取結果");
    }
    void select(boolean on){
        if(batch!=null)return;
        for(int i=1;i<=30;i++)if(!on || cards[i].getVisibility()==View.VISIBLE)checks[i].setChecked(on);
    }
    // A second tap on a fully selected range clears it.
    void range(int from,int to){
        if(batch!=null)return;
        boolean full=true;
        for(int i=from;i<=to;i++)full&=selected.contains(i);
        for(int i=from;i<=to;i++)checks[i].setChecked(!full);
    }
    void toast(String s){ Toast.makeText(this,s,Toast.LENGTH_LONG).show(); }

    // ---- Command center ----
    void keepAwake(){
        if(batch!=null || pilot || every>0 && tab==COMMAND)getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }
    // Accounts the owner has set up: a name or a mailbox is enough.
    Set<Integer> roster(){
        Set<Integer> out=new TreeSet<>();
        for(int id=1;id<=30;id++)if(!profiles.name(id).equals("未命名") || !profiles.get(id,"email").isEmpty() || id==commander)out.add(id);
        return out;
    }
    int muse(int id){JSONObject o=seen.optJSONObject(""+id);return o==null?MuseState.NONE:o.optInt("state");}
    void note(int id,int state,String said){
        int before=muse(id);JSONObject was=seen.optJSONObject(""+id);
        long at=System.currentTimeMillis();
        try{seen.put(""+id,json("state",state,"at",at,"since",before==state && was!=null?was.optLong("since",at):at,"text",said.length()>300?said.substring(0,300):said));}
        catch(org.json.JSONException impossible){}
        store.object("muses",seen);
        if(state==MuseState.APPROVAL && before!=state && sweep!=null){
            base.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            toast(number(id)+" "+profiles.name(id)+" 等待批准");
        }
    }
    int museTone(int state){
        switch(state){
            case MuseState.NONE:return muted();
            case MuseState.IDLE:return tone(RunState.DONE);
            case MuseState.WORKING:return tone(RunState.RUNNING);
            case MuseState.APPROVAL:return tone(RunState.PENDING);
            default:return tone(RunState.CHECK);
        }
    }
    final Runnable autoPoll=()->poll(true);
    void schedulePoll(){
        timer.removeCallbacks(autoPoll);nextPoll=0;
        if(every==0 || !foreground || store==null || url==null)return;
        long wait=Math.max(3000,lastPoll+every*60000L-System.currentTimeMillis());
        nextPoll=System.currentTimeMillis()+wait;
        timer.postDelayed(autoPoll,wait);
    }
    // Opens each account's own page and reads it. Nothing is typed, pressed or sent.
    void poll(boolean automatic){
        if(sweep!=null)return;
        Set<Integer> ids=roster();
        if(batch!=null || single!=null || script==null || !foreground || ids.isEmpty()){
            if(!automatic)toast(script==null?"對話工具未載入":"目前無法輪詢");
            else if(every>0 && foreground)timer.postDelayed(autoPoll,60000);
            return;
        }
        timer.removeCallbacks(autoPoll);
        sweep=new Batch(ids,Math.min(3,parallel));sweepTotal=ids.size();sweepDone=0;
        update();pumpPoll();
    }
    void pumpPoll(){
        if(sweep==null)return;
        if(sweep.done()){
            sweep=null;lastPoll=System.currentTimeMillis();
            getPreferences(0).edit().putLong("lastPoll",lastPoll).apply();
            schedulePoll();update();
            if(phase==LOOK)timer.post(this::ask);
            return;
        }
        Integer id;
        while(sweep!=null && (id=sweep.next())!=null)probePage(id);
    }
    void probePage(int id){
        WebView w=create(id);probes.put(id,w);
        stack.addView(w,0,new FrameLayout.LayoutParams(-1,-1));
        w.setWebViewClient(new WebViewClient(){
            boolean started;
            @Override public boolean onRenderProcessGone(WebView v,RenderProcessGoneDetail d){settle(id,v,MuseState.ERROR,"記憶體不足，網頁已關閉");return true;}
            @Override public void onReceivedError(WebView v,WebResourceRequest q,WebResourceError e){if(q.isForMainFrame())settle(id,v,MuseState.ERROR,"");}
            @Override public void onReceivedHttpError(WebView v,WebResourceRequest q,WebResourceResponse e){if(q.isForMainFrame())settle(id,v,MuseState.ERROR,"HTTP "+e.getStatusCode());}
            @Override public void onPageFinished(WebView v,String u){
                if(started || probes.get(id)!=v || "about:blank".equals(u))return;
                started=true;
                if(MuseUrl.page(u)==null)settle(id,v,MuseState.LOGIN,"");else sample(id,v,12,"");
            }
        });
        Runnable deadline=()->settle(id,w,MuseState.ERROR,"載入逾時");
        deadlines.put(w,deadline);timer.postDelayed(deadline,40000);
        w.loadUrl(MuseUrl.HOME);
        watch(id,w);
    }
    // A page changes while it loads, so a state counts only when two readings agree.
    void sample(int id,WebView w,int tries,String previous){
        if(probes.get(id)!=w)return;
        w.evaluateJavascript(script+"('status','','',null)",raw->{
            if(probes.get(id)!=w)return;
            String now="unknown",said="";
            try{JSONObject o=new JSONObject(raw);now=o.optString("now","unknown");said=o.optString("text");}catch(Exception invalid){}
            boolean clear=!now.equals("unknown") && !now.equals("loading");
            if(clear && now.equals(previous) || tries<=0){settle(id,w,MuseState.of(now),said);return;}
            String last=now;
            timer.postDelayed(()->sample(id,w,tries-1,last),1500);
        });
    }
    void settle(int id,WebView w,int state,String said){
        if(probes.get(id)!=w || sweep==null || !sweep.finish(id))return;
        probes.remove(id);sweepDone++;
        note(id,state,said);update();
        timer.post(()->{dispose(w);pumpPoll();});
    }
    void stopPoll(){
        if(sweep==null)return;
        sweep=null;
        for(WebView w:new ArrayList<>(probes.values()))dispose(w);
        probes.clear();
        // Counts as a visit, so automatic polling does not restart at once.
        lastPoll=System.currentTimeMillis();
        schedulePoll();update();
        if(phase==LOOK)rest("輪詢中斷",5);
    }
    // ---- Automatic assignment ----
    void keepPilot(){
        getPreferences(0).edit().putBoolean("pilot",pilot).putInt("rounds",rounds).putLong("nextCycle",nextCycle).putInt("pace",pace).putString("goal",goal).apply();
    }
    void log(String line){
        List<JSONObject> all=store.list("log");
        all.add(0,json("at",System.currentTimeMillis(),"text",line));
        store.put("log",all.size()>40?all.subList(0,40):all);
    }
    void pilotOff(String why){
        pilot=false;phase=REST;nextCycle=0;timer.removeCallbacks(cycle);log(why);keepPilot();keepAwake();update();
    }
    void rest(String line,int minutes){
        phase=REST;log(line);nextCycle=System.currentTimeMillis()+minutes*60000L;keepPilot();scheduleCycle();update();
    }
    void round(String line){rounds++;rest("第 "+rounds+" 輪："+line,pace);}
    final Runnable cycle=this::startCycle;
    void scheduleCycle(){
        timer.removeCallbacks(cycle);
        if(!pilot || !foreground || phase!=REST)return;
        timer.postDelayed(cycle,Math.max(3000,nextCycle-System.currentTimeMillis()));
    }
    void startCycle(){
        if(!pilot || !foreground || phase!=REST)return;
        if(rounds>=ROUNDS){pilotOff("已完成 "+ROUNDS+" 輪，自動停止");toast("自動派工已完成 "+ROUNDS+" 輪");return;}
        // The owner is using a page or running a batch, so this round waits.
        if(batch!=null || single!=null){timer.postDelayed(cycle,60000);return;}
        if(commander==0 || goal.isEmpty() || script==null){pilotOff("缺少指揮官或目標，已停止");return;}
        phase=LOOK;
        if(sweep==null)poll(true);
        if(sweep==null)rest("無法輪詢，稍後再試",5);
    }
    List<Integer> free(){
        List<Integer> out=new ArrayList<>();
        for(int id:roster())if(id!=commander && muse(id)==MuseState.IDLE && !held.has(""+id))out.add(id);
        return out;
    }
    void ask(){
        if(phase!=LOOK)return;
        if(batch!=null || single!=null || !foreground){rest("畫面使用中，稍後再試",5);return;}
        if(muse(commander)!=MuseState.IDLE){rest("指揮官目前是「"+MuseState.label(muse(commander))+"」，稍後再試",10);return;}
        List<String> ids=new ArrayList<>();for(int id:free())ids.add(number(id));
        if(ids.isEmpty()){round("沒有空閒的 Muse");return;}
        phase=ASK;
        String message=Briefing.assign(goal,ids,situation());
        begin(Collections.singletonMap(commander,MuseUrl.HOME),Collections.singletonMap(commander,message),0,0);
        if(batch==null)rest("無法詢問指揮官，稍後再試",5);
    }
    void advance(){
        if(phase==ASK){
            if(!status[commander].equals(RunState.CAPTURED)){round("指揮官沒有完成回覆（"+status[commander]+"）");return;}
            Map<Integer,String> last=new HashMap<>();
            for(int id=1;id<=30;id++)if(given.has(""+id))last.put(id,given.optString(""+id));
            Orders o=Orders.read(replies.getOrDefault(commander,""),new HashSet<>(free()),last);
            if(!o.found){round("看不懂指揮官的派工格式");return;}
            for(int id:o.held.keySet())keep(held,"held",id,o.held.get(id));
            String extra=o.held.isEmpty()?"":"，"+o.held.size()+" 件待你決定";
            if(o.send.isEmpty()){round("沒有新工作"+extra);return;}
            Map<Integer,String> plan=new TreeMap<>(),drafts=new TreeMap<>();
            for(int id:o.send.keySet()){
                plan.put(id,MuseUrl.HOME);drafts.put(id,o.send.get(id)+"\n\n"+PromptText.KEEP_GOING);
                keep(given,"tasks",id,o.send.get(id));
            }
            phase=WORK;begin(plan,drafts,1,0);
            if(batch==null)round("無法送出工作");
        }else if(phase==WORK){
            List<String> parts=new ArrayList<>();
            for(int st:new int[]{RunState.DONE,RunState.PENDING,RunState.CHECK})if(count(st)>0)parts.add(RunState.label(st)+" "+count(st));
            round("派出 "+total+" 件，"+TextUtils.join("、",parts));
        }
    }
    void keep(JSONObject o,String key,int id,String value){
        try{if(value==null)o.remove(""+id);else o.put(""+id,value);}catch(org.json.JSONException impossible){}
        store.object(key,o);
    }
    void pilotSetup(){
        if(commander==0){appoint();return;}
        ScrollView scroll=new ScrollView(this);LinearLayout body=box(true);scroll.addView(body);body.setPadding(dp(24),0,dp(24),dp(8));
        body.addView(heading("給指揮官的目標"));
        EditText aim=new EditText(this);style(aim);aim.setMinLines(3);aim.setMaxLines(8);aim.setGravity(Gravity.TOP);
        aim.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(3000)});
        aim.setHint("例如：每天整理台股盤勢，01 負責新聞，03 負責籌碼，07 負責撰稿");aim.setText(goal);body.addView(aim,-1,-2);
        body.addView(heading("每輪間隔"));
        int[] chosen={pace};Button[][] row=new Button[1][];
        row[0]=segment(body,new String[]{"30 分","1 小時","2 小時","4 小時"},i->{chosen[0]=PACES[i];highlight(row[0],i);});
        for(int i=0;i<PACES.length;i++)if(PACES[i]==pace)highlight(row[0],i);
        TextView note=text("啟用後，指揮官的派工會直接送出，不再逐筆問你，最多 "+ROUNDS+" 輪。\n\n"+
            "・Muse 仍會在寄信、發文等動作前依它自己的設定請你批准。\n・涉及付款、購買、刪除或密碼的工作不會送出，會留給你決定。\n"+
            "・其他帳號的名字、狀態、最近回覆會傳給指揮官。\n・App 需保持開啟，螢幕會常亮，建議接上電源。",13);
        note.setTextColor(muted());note.setPadding(dp(2),dp(16),0,0);body.addView(note);
        AlertDialog.Builder b=new AlertDialog.Builder(this).setTitle(pilot?"自動派工設定":"啟用自動派工").setView(scroll)
            .setNegativeButton("取消",null).setPositiveButton(pilot?"儲存":"啟用",(d,i)->{
                String value=aim.getText().toString().trim();
                if(value.isEmpty()){toast("請先寫下目標");return;}
                goal=value;pace=chosen[0];
                if(!pilot){pilot=true;rounds=0;phase=REST;nextCycle=0;log("啟用自動派工");}
                keepPilot();keepAwake();scheduleCycle();update();
            });
        if(pilot)b.setNeutralButton("停用",(d,i)->{boolean running=phase!=REST;pilotOff("你已停止自動派工");if(running && batch!=null)cancel();});
        dialog(b);
    }
    void journal(){
        List<JSONObject> all=store.list("log");
        if(all.isEmpty()){toast("還沒有派工紀錄");return;}
        StringBuilder t=new StringBuilder();
        for(JSONObject o:all)t.append(stamp(o.optLong("at"))).append("\n").append(o.optString("text")).append("\n\n");
        ScrollView scroll=new ScrollView(this);TextView body=text(t.toString().trim(),15);body.setPadding(dp(24),dp(12),dp(24),dp(10));scroll.addView(body);
        dialog(new AlertDialog.Builder(this).setTitle("派工紀錄").setView(scroll).setPositiveButton("關閉",null));
    }
    void decide(){
        List<Integer> ids=new ArrayList<>();List<String[]> items=new ArrayList<>();
        for(int id=1;id<=30;id++)if(held.has(""+id)){ids.add(id);items.add(new String[]{number(id)+"  "+profiles.name(id),held.optString(""+id)});}
        rows("待你決定的工作",items,n->{
            if(batch!=null){toast("請等本批結束");return;}
            int id=ids.get(n);
            for(int i=1;i<=30;i++)checks[i].setChecked(i==id);
            custom.put(id,held.optString(""+id));keep(held,"held",id,null);choose(1);show(PROMPT);
        },n->{keep(held,"held",ids.get(n),null);update();},null,null);
    }

    // ---- Overview ----
    List<Integer> blocked(){
        List<Integer> out=new ArrayList<>();
        for(int id:roster())if(muse(id)==MuseState.APPROVAL)out.add(id);
        out.sort((a,b)->Long.compare(since(a),since(b)));
        return out;
    }
    long since(int id){JSONObject o=seen.optJSONObject(""+id);return o==null?0:o.optLong("since",o.optLong("at"));}
    LinearLayout panelBox(LinearLayout body,int edge,int space){
        LinearLayout p=box(true);p.setBackground(outline(surface(),edge,18));p.setPadding(dp(14),dp(10),dp(8),dp(12));gap(body,p,space);return p;
    }
    void commandScreen(LinearLayout home){
        command=new ScrollView(this);command.setVisibility(View.GONE);command.setVerticalScrollBarEnabled(false);
        home.addView(command,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout body=box(true);body.setPadding(dp(12),0,dp(12),dp(16));command.addView(body);
        urgent=box(true);body.addView(urgent);

        LinearLayout chief=panelBox(body,hairline(),2);
        LinearLayout top=box(false);
        leader=text("",16);leader.setPadding(0,0,dp(6),0);leader.setTypeface(Typeface.create("sans-serif-medium",0));leader.setMaxLines(2);flex(top,leader);
        pilotButton=button("",this::pilotSetup);top.addView(pilotButton);
        Button more=symbol(R.drawable.ic_more,"指揮官選項",()->{});
        more.setOnClickListener(v->{
            PopupMenu m=new PopupMenu(this,v,Gravity.END);
            m.getMenu().add("更換指揮官").setOnMenuItemClickListener(i->{appoint();return true;});
            m.getMenu().add("只匯報狀況").setOnMenuItemClickListener(i->{if(commander==0)appoint();else reportToCommander();return true;});
            m.getMenu().add("派工紀錄").setOnMenuItemClickListener(i->{journal();return true;});
            m.show();
        });
        top.addView(more,dp(44),dp(48));chief.addView(top);
        pilotNote=text("",13);pilotNote.setTextColor(muted());pilotNote.setPadding(0,dp(2),dp(6),0);
        pilotNote.setOnClickListener(v->journal());chief.addView(pilotNote);

        LinearLayout deck=panelBox(body,hairline(),8);deck.setPadding(dp(10),dp(6),dp(10),dp(10));
        LinearLayout line=box(false);
        fleetDetail=text("",14);fleetDetail.setTypeface(null,1);flex(line,fleetDetail);
        pollNow=symbol(R.drawable.ic_reload,"立即輪詢",()->{
            if(sweep!=null){stopPoll();toast("已停止輪詢");}else if(roster().isEmpty())pick();else poll(false);
        });
        line.addView(pollNow,dp(48),dp(44));deck.addView(line);
        radar=new Matrix(this,new Matrix.Source(){
            public int fill(int id){return muse(id)==MuseState.NONE?raised():museTone(muse(id));}
            public int ink(int id){return muse(id)==MuseState.NONE?muted():dark?0xff0b0f17:0xffffffff;}
            public int edge(int id){return id==commander?accent():0;}
            public boolean pulse(int id){return probes.containsKey(id);}
        },null);
        radar.tapped=this::open;
        deck.addView(radar,-1,-2);
        fleetMeta=text("",12);fleetMeta.setTextColor(muted());fleetMeta.setPadding(dp(4),dp(6),dp(4),0);deck.addView(fleetMeta);

        LinearLayout tools=box(false);
        TextView title=text("Muse 清單",15);title.setTypeface(null,1);flex(tools,title);
        Button menu=button("清單選項",()->{});
        menu.setOnClickListener(v->{
            PopupMenu m=new PopupMenu(this,v,Gravity.END);
            m.getMenu().add("匯入清單").setOnMenuItemClickListener(i->{pick();return true;});
            m.getMenu().add("匯出清單").setOnMenuItemClickListener(i->{export();return true;});
            m.getMenu().add(showAll?"只顯示已設定的帳號":"顯示全部 30 個").setOnMenuItemClickListener(i->{showAll=!showAll;update();return true;});
            m.getMenu().add("自動輪詢間隔").setOnMenuItemClickListener(i->{interval();return true;});
            m.show();
        });
        tools.addView(menu);gap(body,tools,6);
        fleet=box(true);body.addView(fleet);
    }
    void interval(){
        String[] names={"關閉","每 5 分鐘","每 15 分鐘","每 30 分鐘"};int now=0;
        for(int i=0;i<EVERY.length;i++)if(EVERY[i]==every)now=i;
        dialog(new AlertDialog.Builder(this).setTitle("自動輪詢").setSingleChoiceItems(names,now,(d,i)->{every(EVERY[i]);d.dismiss();}).setNegativeButton("取消",null));
    }
    void every(int minutes){
        every=minutes;getPreferences(0).edit().putInt("every",every).apply();keepAwake();schedulePoll();update();
    }
    void alert(int color,String head,String detail,String label,Runnable act){
        LinearLayout p=box(false);p.setBackground(outline(surface(),color,18));p.setPadding(dp(14),dp(10),dp(8),dp(10));
        LinearLayout words=box(true);
        TextView t=text(head,16);t.setTextColor(color);t.setTypeface(null,1);t.setPadding(0,0,0,0);words.addView(t);
        TextView d=text(detail,13);d.setTextColor(muted());d.setPadding(0,dp(3),dp(6),0);d.setMaxLines(2);d.setEllipsize(TextUtils.TruncateAt.END);words.addView(d);
        flex(p,words);
        Button b=button(label,act);paint(b,color,dark?0xff0b0f17:0xffffffff);b.setPadding(dp(16),0,dp(16),0);p.addView(b);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(8);urgent.addView(p,lp);
    }
    void fleet(){
        Set<Integer> ids=roster();long now=System.currentTimeMillis();
        urgent.removeAllViews();
        List<Integer> stuck=blocked();
        if(!stuck.isEmpty()){
            List<String> who=new ArrayList<>();for(int id:stuck)who.add(number(id)+" "+profiles.name(id));
            alert(tone(RunState.PENDING),stuck.size()+" 個 Muse 等你批准",
                "最久 "+MuseState.waited(since(stuck.get(0)),now)+"  ·  "+TextUtils.join("、",who),"處理",()->open(stuck.get(0)));
        }
        if(held.length()>0)alert(tone(RunState.RUNNING),held.length()+" 件工作待你決定","涉及付款、購買、刪除或密碼，沒有自動送出","查看",this::decide);
        List<String> parts=new ArrayList<>();
        for(int st:new int[]{MuseState.APPROVAL,MuseState.WORKING,MuseState.IDLE,MuseState.LIMIT,MuseState.LOGIN,MuseState.ERROR,MuseState.UNKNOWN,MuseState.NONE}){
            int n=0;for(int id:ids)if(muse(id)==st)n++;
            // Word joiners keep each label on one line.
            if(n>0)parts.add((MuseState.label(st)+"\u00a0"+n).replaceAll("(?<=.)(?=.)","\u2060"));
        }
        fleetDetail.setText(ids.isEmpty()?"還沒有帳號資料":TextUtils.join("  ",parts));
        fleetMeta.setText(sweep!=null?"輪詢中 "+sweepDone+" / "+sweepTotal+"  ·  再按一次停止":(lastPoll==0?"尚未輪詢":"上次輪詢 "+stamp(lastPoll))+
            (nextPoll>now?"  ·  約 "+Math.max(1,(nextPoll-now+59999)/60000)+" 分後自動輪詢":"")+"  ·  點格子開啟對話");
        pollNow.getCompoundDrawables()[0].setTint(sweep!=null?accent():muted());
        pollNow.setContentDescription(sweep!=null?"停止輪詢":"立即輪詢");
        leader.setText(commander==0?"尚未指定指揮官":"指揮官  "+number(commander)+" "+profiles.name(commander));
        pilotButton.setText(commander==0?"指定":pilot?"設定":"自動派工");
        paint(pilotButton,pilot || commander==0?wash():accent(),pilot || commander==0?accent():onAccent());pilotButton.setPadding(dp(14),0,dp(14),0);
        List<JSONObject> log=store.list("log");String last=log.isEmpty()?"":"\n"+log.get(0).optString("text");
        pilotNote.setText(!pilot?(commander==0?"指定一個 Muse 負責看狀況和分配工作":"讓指揮官看所有 Muse 的狀況並直接分配工作")+last:
            (phase==LOOK?"正在查看各 Muse 狀況":phase==ASK?"等待指揮官分配工作":phase==WORK?"各 Muse 執行中":
                nextCycle<=now?"即將開始下一輪":"約 "+Math.max(1,(nextCycle-now+59999)/60000)+" 分後開始第 "+(rounds+1)+" 輪")+last);
        radar.invalidate();
        fleet.removeAllViews();
        if(ids.isEmpty() && !showAll){
            TextView t=text("匯入 CSV 清單，或在「帳號」頁的 ⋮ 編輯名字與信箱，帳號就會出現在這裡。\n\n沒有清單檔時，先從「清單選項」匯出空白範本。",15);
            t.setTextColor(muted());t.setPadding(dp(24),dp(20),dp(24),dp(20));fleet.addView(t);
            fleet.addView(primary("匯入 Muse 清單",this::pick),-1,dp(52));return;
        }
        for(int id=1;id<=30;id++)if(showAll || ids.contains(id))member(id,now);
    }
    void member(int id,long now){
        JSONObject o=seen.optJSONObject(""+id);int st=muse(id);
        LinearLayout card=box(false);card.setPadding(dp(12),dp(9),0,dp(9));
        card.setBackground(ripple(outline(surface(),id==commander?accent():surface(),14),14));
        TextView badge=badge(id);badge.setTextColor(st==MuseState.NONE?muted():dark?0xff0b0f17:0xffffffff);
        badge.setBackground(shape(st==MuseState.NONE?raised():museTone(st),10));card.addView(badge,dp(36),dp(32));
        LinearLayout words=box(true);words.setPadding(dp(12),0,0,0);
        LinearLayout top=box(false);
        TextView name=text(profiles.name(id),16);name.setPadding(0,0,dp(8),0);name.setSingleLine(true);
        name.setEllipsize(TextUtils.TruncateAt.END);name.setTypeface(Typeface.create("sans-serif-medium",0));flex(top,name);
        TextView state=text(probes.containsKey(id)?"檢查中":st==MuseState.APPROVAL?"等批准 "+MuseState.waited(since(id),now):MuseState.label(st),13);state.setTypeface(null,1);
        state.setTextColor(probes.containsKey(id)?accent():museTone(st));state.setPadding(0,0,0,0);top.addView(state);words.addView(top);
        String mail=profiles.get(id,"email");
        TextView address=text(mail.isEmpty()?"未填登入信箱":mail,12);address.setTextColor(muted());
        address.setPadding(0,dp(1),0,0);address.setSingleLine(true);address.setEllipsize(TextUtils.TruncateAt.MIDDLE);words.addView(address);
        String said=o==null?"":o.optString("text").replaceAll("\\s+"," ");
        if(!said.isEmpty()){
            TextView t=text(said,13);t.setPadding(0,dp(2),0,0);t.setSingleLine(true);t.setEllipsize(TextUtils.TruncateAt.END);words.addView(t);
        }
        flex(card,words);
        card.setOnClickListener(v->open(id));
        card.setContentDescription(number(id)+" "+profiles.name(id)+"，"+MuseState.label(st)+"，開啟對話");
        Button menu=symbol(R.drawable.ic_more,"更多選項",()->{});
        menu.setOnClickListener(v->{
            PopupMenu m=new PopupMenu(this,v,Gravity.END);
            m.getMenu().add("編輯名字與信箱").setOnMenuItemClickListener(i->{edit(id);return true;});
            if(!mail.isEmpty())m.getMenu().add("複製信箱").setOnMenuItemClickListener(i->{copy(mail);return true;});
            if(id!=commander)m.getMenu().add("設為指揮官").setOnMenuItemClickListener(i->{lead(id);return true;});
            m.show();
        });
        card.addView(menu,dp(44),dp(48));
        gap(fleet,card,5);
    }
    void lead(int id){
        commander=id;getPreferences(0).edit().putInt("commander",id).apply();
        if(id==0 && pilot)pilotOff("已取消指揮官，自動派工停止");
        update();
    }
    void appoint(){
        List<Integer> ids=new ArrayList<>(roster());
        if(ids.isEmpty()){toast("請先設定帳號名字或信箱");return;}
        List<String[]> items=new ArrayList<>();
        for(int id:ids)items.add(new String[]{number(id)+"  "+profiles.name(id),profiles.get(id,"email").isEmpty()?"未填登入信箱":profiles.get(id,"email")});
        rows("指定指揮官",items,n->lead(ids.get(n)),null,commander==0?null:"取消指定",()->lead(0));
    }
    List<Briefing.Item> situation(){
        long now=System.currentTimeMillis();List<Briefing.Item> items=new ArrayList<>();
        for(int id:roster()){
            if(id==commander)continue;
            JSONObject o=seen.optJSONObject(""+id);
            Briefing.Item item=new Briefing.Item(number(id),profiles.name(id),MuseState.label(muse(id)),o==null?"沒有資料":MuseState.ago(o.optLong("at"),now),o==null?"":o.optString("text"));
            item.task=given.optString(""+id);items.add(item);
        }
        return items;
    }
    // Mailboxes stay in the app. The owner sees the whole text before it is sent.
    void reportToCommander(){
        if(batch!=null || commander==0)return;
        if(script==null){toast("對話工具未載入");return;}
        long now=System.currentTimeMillis(),oldest=now;
        for(int id:roster())if(id!=commander && seen.optJSONObject(""+id)!=null)oldest=Math.min(oldest,seen.optJSONObject(""+id).optLong("at"));
        List<Briefing.Item> items=situation();
        if(items.isEmpty()){toast("除了指揮官以外，還沒有其他帳號");return;}
        String message=Briefing.write(items);int id=commander;
        ScrollView scroll=new ScrollView(this);LinearLayout body=box(true);scroll.addView(body);body.setPadding(dp(24),0,dp(24),dp(8));
        TextView warn=text("會把其他帳號的名字、狀態和最近回覆傳給這個 Muse。信箱不會傳送。"+
            (now-oldest>900000?"\n部分狀態已超過 15 分鐘，建議先輪詢。":""),13);
        warn.setTextColor(tone(RunState.RUNNING));body.addView(warn);
        section(body,"內容",message);
        dialog(new AlertDialog.Builder(this).setTitle("匯報給 "+number(id)+"  "+profiles.name(id)).setView(scroll)
            .setNegativeButton("取消",null).setNeutralButton("複製",(d,i)->copy(message)).setPositiveButton("傳送",(d,i)->{
                if(batch!=null)return;
                resetTime();reporting=true;
                try{begin(Collections.singletonMap(id,MuseUrl.HOME),Collections.singletonMap(id,message),0,0);}
                finally{reporting=false;}
            }));
    }

    // ---- Account list files ----
    void export(){
        try{
            startActivityForResult(new android.content.Intent(android.content.Intent.ACTION_CREATE_DOCUMENT)
                .addCategory(android.content.Intent.CATEGORY_OPENABLE).setType("text/csv")
                .putExtra(android.content.Intent.EXTRA_TITLE,"Muse清單.csv"),EXPORT);
        }catch(android.content.ActivityNotFoundException none){toast("手機沒有可用的檔案管理程式");}
    }
    void pick(){
        if(batch!=null){toast("請先停止批次操作");return;}
        try{
            // File managers label CSV in many ways, so the content is checked instead of the type.
            startActivityForResult(new android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT)
                .addCategory(android.content.Intent.CATEGORY_OPENABLE).setType("*/*"),IMPORT);
        }catch(android.content.ActivityNotFoundException none){toast("手機沒有可用的檔案管理程式");}
    }
    List<Roster.Row> sheet(){
        Set<Integer> ids=roster();List<Roster.Row> out=new ArrayList<>();
        for(int id=1;id<=30;id++)if(ids.isEmpty() || ids.contains(id)){
            String name=profiles.name(id);
            out.add(new Roster.Row(id,name.equals("未命名")?"":name,profiles.get(id,"email"),id==commander));
        }
        return out;
    }
    @Override protected void onActivityResult(int request,int result,android.content.Intent data){
        super.onActivityResult(request,result,data);
        if(result!=RESULT_OK || data==null || data.getData()==null || url==null)return;
        try{
            if(request==EXPORT){
                try(java.io.OutputStream out=getContentResolver().openOutputStream(data.getData(),"wt")){
                    out.write(Roster.write(sheet()).getBytes("UTF-8"));
                }
                toast(roster().isEmpty()?"已匯出空白範本":"已匯出 "+roster().size()+" 個帳號");
            }else if(request==IMPORT){
                java.io.ByteArrayOutputStream all=new java.io.ByteArrayOutputStream();
                try(java.io.InputStream in=getContentResolver().openInputStream(data.getData())){
                    byte[] part=new byte[8192];int n;
                    while((n=in.read(part))>0){
                        all.write(part,0,n);
                        if(all.size()>1000000){toast("檔案太大，請確認是 CSV 清單");return;}
                    }
                }
                byte[] file=all.toByteArray();
                if(file.length>1 && file[0]=='P' && file[1]=='K'){toast("這是 Excel 檔，請另存成 CSV 再匯入");return;}
                preview(Roster.read(file));
            }
        }catch(java.io.IOException|RuntimeException e){toast(request==EXPORT?"無法寫入檔案":"無法讀取檔案");}
    }
    void preview(Roster.Result r){
        List<String> changes=new ArrayList<>();
        for(Roster.Row x:r.rows){
            List<String> each=new ArrayList<>();
            if(!x.name.isEmpty() && !x.name.equals(profiles.name(x.id)))each.add(profiles.name(x.id)+" → "+x.name);
            String old=profiles.get(x.id,"email");
            if(!x.email.isEmpty() && !x.email.equals(old))each.add(old.isEmpty()?x.email:old+" → "+x.email);
            if(x.commander && x.id!=commander)each.add("設為指揮官");
            if(!each.isEmpty())changes.add(number(x.id)+"  "+TextUtils.join("\n      ",each));
        }
        ScrollView scroll=new ScrollView(this);LinearLayout body=box(true);scroll.addView(body);body.setPadding(dp(24),0,dp(24),dp(8));
        if(r.secrets)r.problems.add(0,"檔案含有密碼類欄位，已忽略。建議從檔案中刪除。");
        if(!r.problems.isEmpty()){section(body,"請留意",TextUtils.join("\n",r.problems));}
        section(body,"變更",changes.isEmpty()?"沒有需要更新的資料":TextUtils.join("\n",changes));
        TextView note=text("空白欄位不會清除原有資料。登入狀態不受影響，請自行確認各編號登入的帳號。",13);
        note.setTextColor(muted());note.setPadding(dp(2),dp(16),0,0);body.addView(note);
        AlertDialog.Builder b=new AlertDialog.Builder(this).setTitle("匯入清單").setView(scroll).setNegativeButton(changes.isEmpty()?"關閉":"取消",null);
        if(!changes.isEmpty())b.setPositiveButton("更新 "+changes.size()+" 個",(d,i)->{
            for(Roster.Row x:r.rows){
                if(!x.name.isEmpty() && !x.name.equals(profiles.name(x.id)))profiles.edit(x.id,x.name);
                if(!x.email.isEmpty())profiles.email(x.id,x.email);
                if(x.commander)lead(x.id);
                render(x.id);
            }
            update();toast("已更新 "+changes.size()+" 個帳號");
        });
        dialog(b);
    }

    // ---- Account pages ----
    void webPrevious(){
        if(single==null)return;
        if(single.canGoBack())single.goBack();else close();
    }
    boolean supportsProfiles(){return WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE);}
    void flush(WebView w){WebViewCompat.getProfile(w).getCookieManager().flush();}
    WebView create(int id){
        WebView w=new WebView(this);
        WebViewCompat.setProfile(w,"muse"+id);
        w.getSettings().setAllowFileAccess(false);
        w.getSettings().setAllowContentAccess(false);
        w.getSettings().setDomStorageEnabled(true);
        w.getSettings().setJavaScriptEnabled(true);
        return w;
    }
    void open(int id){open(id,MuseUrl.HOME);}
    void open(int id,String s){
        if(batch!=null){toast(phase!=REST?"自動派工執行中，完成這一步後再開啟":"請先停止批次操作");return;}
        stopPoll();
        single=create(id);viewing=id;
        // The full-height stack must leave the layout, not only its ScrollView.
        stack.setVisibility(View.GONE);
        loginPanel=box(true);
        base.addView(loginPanel,-1,-1);
        LinearLayout bar=webBar=box(false);
        bar.setPadding(dp(2),0,dp(2),0);
        bar.setBackgroundColor(surface());
        bar.addView(symbol(R.drawable.ic_clear,"關閉網頁",this::close),dp(48),dp(48));
        LinearLayout identity=box(true);
        TextView who=text(number(id)+"  "+profiles.name(id),15);
        who.setTypeface(null,1);who.setSingleLine(true);who.setEllipsize(android.text.TextUtils.TruncateAt.END);
        who.setPadding(dp(2),0,0,0);
        identity.addView(who);
        // Only shown away from muse.ai, where knowing the address matters before typing anything.
        location=text("",12);location.setTextColor(tone(RunState.RUNNING));location.setTypeface(mono());location.setPadding(dp(2),0,0,0);
        location.setSingleLine(true);location.setEllipsize(android.text.TextUtils.TruncateAt.END);location.setVisibility(View.GONE);
        identity.addView(location);flex(bar,identity);
        webNext=button("",this::openNext);webNext.setVisibility(View.GONE);bar.addView(webNext);
        webBack=symbol(R.drawable.ic_back,"上一頁",this::webPrevious);bar.addView(webBack,dp(48),dp(48));
        Button more=symbol(R.drawable.ic_more,"網頁選項",()->{});
        String mail=profiles.get(id,"email");
        more.setOnClickListener(v->{
            PopupMenu m=new PopupMenu(this,v,Gravity.END);
            m.getMenu().add("重新整理").setOnMenuItemClickListener(i->{if(single!=null)single.reload();return true;});
            if(!mail.isEmpty())m.getMenu().add("複製登入信箱").setOnMenuItemClickListener(i->{copy(mail);return true;});
            m.getMenu().add("儲存操作頁").setOnMenuItemClickListener(i->{savePage(id);return true;});
            m.getMenu().add("檢測頁面").setOnMenuItemClickListener(i->{inspect();return true;});
            m.show();
        });
        bar.addView(more,dp(48),dp(48));
        loginPanel.addView(bar);
        loading=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
        loading.setProgressTintList(android.content.res.ColorStateList.valueOf(accent()));
        loginPanel.addView(loading,-1,dp(2));
        notice=text("正在連線至 muse.ai…",13);
        notice.setMaxLines(2);notice.setGravity(Gravity.CENTER);notice.setTextColor(muted());
        viewport=new FrameLayout(this);
        loginPanel.addView(viewport,new LinearLayout.LayoutParams(-1,0,1));
        viewport.addView(single,-1,-1);
        notice.setBackgroundColor(surface());
        viewport.addView(notice,new FrameLayout.LayoutParams(-1,-2,Gravity.TOP));
        typing(typing);nextLabel();
        WebView current=single;
        slowLoad=()->{
            if(single==current)notice.setText("載入時間較長，請檢查網路或重試");
        };
        single.setWebChromeClient(new WebChromeClient(){
            @Override public void onProgressChanged(WebView w,int progress){
                if(w==single)loading.setProgress(progress);
            }
        });
        single.setWebViewClient(new WebViewClient(){
            boolean failed;
            int navigation;
            @Override public boolean onRenderProcessGone(WebView w,RenderProcessGoneDetail d){
                if(w==single){close();toast("網頁因記憶體不足而關閉，請重新開啟");}
                return true;
            }
            @Override public void onPageStarted(WebView w,String u,android.graphics.Bitmap icon){
                if(w!=single)return;
                navigation++;
                failed=false;
                boolean home=MuseUrl.page(u)!=null;
                String host=android.net.Uri.parse(u).getHost();
                location.setText(host==null?u:host);visible(location,!home);typing(typing);
                notice.setVisibility(View.VISIBLE);notice.setText("載入中…");
                loading.setVisibility(View.VISIBLE);
                timer.removeCallbacks(slowLoad);
                timer.postDelayed(slowLoad,20000);
            }
            void error(WebView w,String message){
                if(w!=single)return;
                failed=true;
                timer.removeCallbacks(slowLoad);
                loading.setVisibility(View.GONE);
                notice.setVisibility(View.VISIBLE);notice.setText(message);
            }
            @Override public void onReceivedError(WebView w,WebResourceRequest r,WebResourceError e){
                if(r.isForMainFrame())error(w,"無法載入（"+e.getErrorCode()+"）"+e.getDescription());
            }
            @Override public void onReceivedHttpError(WebView w,WebResourceRequest r,WebResourceResponse e){
                if(r.isForMainFrame())error(w,"網站回應 HTTP "+e.getStatusCode());
            }
            @Override public void onPageFinished(WebView w,String u){
                if(w!=single || failed || !u.equals(w.getUrl()))return;
                timer.removeCallbacks(slowLoad);
                loading.setVisibility(View.GONE);
                notice.setVisibility(View.GONE);
                timer.removeCallbacksAndMessages(w);
                watch(id,w);follow(id,w,"");
                int page=navigation;
                timer.postDelayed(()->{
                    if(single!=w || failed || page!=navigation)return;
                    w.evaluateJavascript("!!(document.body && (document.body.innerText.trim() || document.querySelector('input,textarea,button,iframe,canvas,[contenteditable=true]')))",r->{
                        if(single==w && !failed && page==navigation && "false".equals(r)){
                            notice.setVisibility(View.VISIBLE);
                            notice.setText("頁面仍空白，請重新整理或更新 Android System WebView");
                        }
                    });
                },5000);
            }
        });
        single.loadUrl(s);
        watch(id,single);follow(id,single,"");

    }
    void savePage(int id){
        if(single==null)return;
        String page=MuseUrl.page(single.getUrl());
        if(page==null || page.contains("?") || page.contains("#")){
            toast("請選擇不含查詢參數或片段的 muse.ai 頁面");return;
        }
        savedPages.put(id,page);getPreferences(0).edit().putString(id+".page",page).apply();
        toast("已儲存帳號 "+number(id)+" 的操作頁");
        individual.setChecked(true);
        close();
    }
    // Keeps the overview right while the owner answers approvals on the page itself.
    void follow(int id,WebView w,String previous){
        if(single!=w || script==null)return;
        String[] now={""};
        if(MuseUrl.page(w.getUrl())!=null)w.evaluateJavascript(script+"('status','','',null)",raw->{
            if(single!=w)return;
            try{
                JSONObject o=new JSONObject(raw);now[0]=o.optString("now");
                int st=MuseState.of(now[0]);
                if(now[0].equals(previous) && st!=MuseState.UNKNOWN && st!=MuseState.LOGIN && muse(id)!=st){note(id,st,o.optString("text"));nextLabel();}
            }catch(Exception loading){}
        });
        timer.postAtTime(()->follow(id,w,now[0]),w,SystemClock.uptimeMillis()+2000);
    }
    int viewing;
    List<Integer> others(){List<Integer> out=blocked();out.remove((Integer)viewing);return out;}
    void nextLabel(){
        if(webNext==null)return;
        int n=others().size();visible(webNext,n>0);
        webNext.setText("下一個 "+n);webNext.setContentDescription("開啟下一個等你批准的 Muse，還有 "+n+" 個");
    }
    void openNext(){
        List<Integer> left=others();
        if(left.isEmpty())return;
        close();open(left.get(0));
    }
    void close(){
        if(single==null)return;
        webBack=null;webBar=null;webNext=null;
        WebView w=single; single=null;
        timer.removeCallbacksAndMessages(w);
        timer.removeCallbacks(slowLoad);
        slowLoad=null;
        viewport.removeView(w);
        viewport=null;
        base.removeView(loginPanel);
        loginPanel=null;
        loading=null;
        notice=null;
        location=null;
        flush(w);
        w.destroy();
        stack.setVisibility(View.VISIBLE);typing(typing);update();
    }
    @Override public void onBackPressed(){
        if(single!=null)webPrevious();
        else if(accounts!=null && tab!=(roster().isEmpty()?ACCOUNTS:COMMAND))show(roster().isEmpty()?ACCOUNTS:COMMAND);
        else if(batch!=null) toast("請按「停止任務」結束本批操作");
        else super.onBackPressed();
    }
    final Runnable launch=()->{
        if(batch==null)return;
        if(!ClockPlan.mayLaunch(foreground,due,System.currentTimeMillis())){
            cancel();toast("排程已取消，請保持 App 在前景");return;
        }
        due=0;startedAt=System.currentTimeMillis();
        for(int id:targets.keySet())status[id]=RunState.WAITING;
        update();
        timer.removeCallbacks(tick);timer.postDelayed(tick,1000);
        pump();
    };
    String when(){return due==0?"立即執行":android.text.format.DateFormat.format("MM/dd HH:mm",due).toString();}
    void resetLabel(){schedule.setText(due==0?"立即執行（點此排程）":when()+"（點此變更）");}
    void resetTime(){due=0;resetLabel();}
    void render(int id){
        names[id].setText(profiles.name(id));
        String mail=profiles.get(id,"email");mails[id].setText(mail);visible(mails[id],!mail.isEmpty());
        checks[id].setContentDescription("選取 "+number(id)+" "+profiles.name(id));
        refresh(id);
        if(empty!=null)filter();
    }
    void watch(int id,WebView w){
        if(profileScript==null || (single!=w && pages.get(id)!=w && probes.get(id)!=w))return;
        if(MuseUrl.page(w.getUrl())!=null){
            w.evaluateJavascript(profileScript,raw->{
                if((single==w || pages.get(id)==w || probes.get(id)==w) && MuseUrl.page(w.getUrl())!=null && profiles.record(id,raw))render(id);
            });
        }
        timer.postAtTime(()->watch(id,w),w,SystemClock.uptimeMillis()+2500);
    }
    void theme(){
        if(batch!=null){toast("請等本批結束後再切換主題");return;}
        getPreferences(0).edit().putBoolean("dark",!dark).apply();
        recreate();
    }
    @Override public Object onRetainNonConfigurationInstance(){
        if(url==null)return null;
        Bundle b=new Bundle();
        b.putString("search",search.getText().toString());b.putInt("tab",tab);
        b.putString("url",url.getText().toString());b.putString("shared",shared.getText().toString());
        b.putString("action",buttonText.getText().toString());b.putInt("mode",mode);
        b.putBoolean("individual",individual.isChecked());b.putInt("parallel",parallel);b.putLong("runAt",runAt);b.putLong("startedAt",startedAt);b.putLong("endedAt",endedAt);b.putString("runKind",runKind);
        b.putLong("due",due);b.putInt("scroll",list.getScrollY());
        b.putInt("total",total);b.putInt("completed",completed);
        for(int i=1;i<=30;i++){
            b.putBoolean("check"+i,checks[i].isChecked());b.putString("task"+i,status[i]);
            b.putString("custom"+i,custom.get(i));b.putString("runName"+i,runNames.get(i));b.putString("page"+i,savedPages.get(i));
            b.putString("target"+i,targets.get(i));b.putString("reply"+i,replies.get(i));b.putString("prompt"+i,prompts.get(i));b.putString("base"+i,bases.get(i));b.putString("thread"+i,threads.get(i));
        }
        return b;
    }
    void restore(Bundle b){
        url.setText(b.getString("url"));shared.setText(b.getString("shared"));buttonText.setText(b.getString("action"));
        choose(b.getInt("mode"));individual.setChecked(b.getBoolean("individual"));
        lane(b.getInt("parallel"));runAt=b.getLong("runAt");startedAt=b.getLong("startedAt");endedAt=b.getLong("endedAt");runKind=b.getString("runKind");due=b.getLong("due");resetLabel();
        total=b.getInt("total");completed=b.getInt("completed");
        for(int i=1;i<=30;i++){
            checks[i].setChecked(b.getBoolean("check"+i));status[i]=b.getString("task"+i);
            if(b.getString("runName"+i)!=null)runNames.put(i,b.getString("runName"+i));
            if(b.getString("custom"+i)!=null)custom.put(i,b.getString("custom"+i));
            if(b.getString("page"+i)!=null)savedPages.put(i,b.getString("page"+i));
            if(b.getString("target"+i)!=null)targets.put(i,b.getString("target"+i));
            if(b.getString("reply"+i)!=null)replies.put(i,b.getString("reply"+i));
            if(b.getString("prompt"+i)!=null)prompts.put(i,b.getString("prompt"+i));
            if(b.getString("base"+i)!=null)bases.put(i,b.getString("base"+i));
            if(b.getString("thread"+i)!=null)threads.put(i,b.getString("thread"+i));
            render(i);
        }
        search.setText(b.getString("search"));tab=b.getInt("tab");
        list.post(()->list.scrollTo(0,b.getInt("scroll")));
    }
    EditText field(LinearLayout body,String label,String value){
        body.addView(text(label,14));
        EditText input=new EditText(this);input.setSingleLine(true);
        input.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(64)});
        input.setHint("留空使用自動辨識");input.setText(value);style(input);body.addView(input);
        return input;
    }
    void edit(int id){
        ScrollView scroll=new ScrollView(this);
        LinearLayout body=box(true);scroll.addView(body);body.setPadding(dp(24),dp(8),dp(24),dp(10));
        String name=profiles.get(id,"name");
        if(!name.isEmpty())body.addView(text("Muse 名字  ·  "+name,14));
        EditText alias=field(body,"本機顯示名稱",profiles.get(id,"alias"));
        EditText mail=field(body,"登入信箱（Gmail）",profiles.get(id,"email"));mail.setHint("name@gmail.com");
        mail.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(254)});
        mail.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        TextView note=text("只用來對照帳號，不會自動登入，也不儲存密碼。",12);note.setTextColor(muted());body.addView(note);
        dialog(new AlertDialog.Builder(this).setTitle("編輯帳號  "+number(id)).setView(scroll)
            .setNegativeButton("取消",null).setPositiveButton("儲存",(d,i)->{
                String address=mail.getText().toString().trim();
                profiles.edit(id,alias.getText().toString());
                if(address.isEmpty() || Roster.email(address))profiles.email(id,address);else toast("信箱格式不正確，未儲存信箱");
                render(id);update();
            }));
    }
    void interact(int id,WebView w,String phase,JSONObject base,int retries,String previous,int stable){
        if(pages.get(id)!=w)return;
        if(!foreground && !phase.equals("read")){end(id,w,"已離開前景，停止傳送");return;}
        String js=script+"("+JSONObject.quote(phase)+","+JSONObject.quote(targets.get(id))+","+
            JSONObject.quote(prompts.get(id))+","+base+")";
        w.evaluateJavascript(js,raw->{
            if(pages.get(id)!=w)return;
            try{
                JSONObject r=new JSONObject(raw);
                String state=r.getString("state");
                switch(state){
                    case "drafted":
                        timer.postDelayed(()->interact(id,w,"send",null,10,"",0),650);
                        break;
                    case "clicked":
                        bases.put(id,r.optString("last"));locate(id,w);
                        state(id,RunState.SENT);record();
                        timer.postDelayed(()->interact(id,w,"read",r,140,"",0),1200);
                        break;
                    case "reply":
                        String s=r.getString("text");
                        // Several messages arrive with pauses between them, so wait for about ten quiet seconds.
                        if(s.equals(previous)&&stable>=7){
                            replies.put(id,s);end(id,w,RunState.CAPTURED);return;
                        }
                        if(retries<=0){replies.put(id,s);end(id,w,RunState.STILL);return;}
                        timer.postDelayed(()->interact(id,w,phase,base,retries-1,s,s.equals(previous)?stable+1:0),1200);
                        break;
                    case "approval":
                        // Seen twice, so a card that is just closing is not reported.
                        if(!previous.equals("\0approval")){
                            timer.postDelayed(()->interact(id,w,phase,base,retries,"\0approval",0),1200);return;
                        }
                        if(!r.optString("text").isEmpty())replies.put(id,r.getString("text"));
                        end(id,w,RunState.APPROVAL);
                        break;
                    case "limit":end(id,w,RunState.LIMIT);break;
                    case "wait":
                        if(retries<=0){end(id,w,!phase.equals("read")?"未找到對話欄或傳送鍵":
                            collecting || r.optBoolean("busy")?RunState.STILL:"未辨識回覆，請勿重送");return;}
                        timer.postDelayed(()->interact(id,w,phase,base,retries-1,"",0),phase.equals("read")?1200:700);
                        break;
                    default:end(id,w,state);
                }
            }catch(Exception invalid){end(id,w,"無法辨識頁面，請核對");}
        });
    }
    @Override protected void onResume(){super.onResume();foreground=true;schedulePoll();scheduleCycle();}
    @Override protected void onPause(){
        foreground=false;
        if(batch!=null)cancel();
        stopPoll();timer.removeCallbacks(autoPoll);timer.removeCallbacks(cycle);
        if(phase!=REST)rest("切換 App，本輪中斷",5);
        saveDraft();
        super.onPause();
    }
    void selectable(boolean enabled){
        for(int i=1;i<=30;i++){checks[i].setEnabled(enabled);cards[i].setEnabled(enabled);}
        picker.setEnabled(enabled);schedule.setEnabled(enabled);
    }
    void unlock(){
        timer.removeCallbacks(launch);
        timer.removeCallbacks(tick);
        batch=null;
        if(!collecting)endedAt=startedAt==0?0:System.currentTimeMillis();
        collecting=false;record();
        keepAwake();selectable(true);resetTime();update();
    }
    void section(LinearLayout body,String name,String value){
        body.addView(heading(name));
        TextView t=text(value,15);t.setPadding(dp(2),0,0,0);body.addView(t);
    }
    void confirm(){
        if(batch!=null)return;
        if(selected.isEmpty()){show(ACCOUNTS);toast("請先勾選帳號");return;}
        Map<Integer,String> plan=new TreeMap<>(), drafts=new TreeMap<>();
        int choice=mode;
        if(choice!=2 && script==null){toast("對話工具未載入");return;}
        if(due!=0 && due<=System.currentTimeMillis()){resetTime();toast("時間已過，請重新設定");return;}
        String common=MuseUrl.page(url.getText().toString().trim());
        StringBuilder who=new StringBuilder(), what=new StringBuilder(), where=new StringBuilder();
        for(int id:selected){
            String page=individual.isChecked()?savedPages.get(id):common;
            if(page==null){
                toast(individual.isChecked()?"請先登入帳號 "+number(id)+" 並按「儲存操作頁」，或關閉進階設定中的個別網頁":"請使用 https://muse.ai/ 網址");
                return;
            }
            plan.put(id,page);
            if(choice!=2){
                String message=choice==0?shared.getText().toString().trim():custom.getOrDefault(id,"");
                if(message.contains(PromptText.NAME) && profiles.name(id).equals("未命名")){
                    toast("帳號 "+number(id)+" 尚未命名，無法帶入"+PromptText.NAME);return;
                }
                message=PromptText.fill(message,number(id),profiles.name(id));
                if(message.isEmpty()){toast(choice==0?"請填寫 Prompt":"請填寫編號 "+number(id)+" 的 Prompt");return;}
                drafts.put(id,message);
                if(choice==1)what.append(number(id)).append("  ").append(message).append("\n");
            }
            who.append(number(id)).append("  ").append(profiles.name(id)).append("\n");
            if(individual.isChecked())where.append(number(id)).append("  ").append(page).append("\n");
        }
        if(!individual.isChecked())where.append(common);
        label=choice==2?buttonText.getText().toString().trim():"";
        String raw=shared.getText().toString().trim();
        if(choice==0){
            int one=selected.iterator().next();
            if(PromptText.dynamic(raw))what.append("以 ").append(number(one)).append(" 為例，其他帳號會帶入各自的資料：\n").append(drafts.get(one));
            else what.append(raw);
        }
        if(choice==2)what.append(label.isEmpty()?"只載入頁面":"每頁點擊一次「"+label+"」");
        ScrollView scroll=new ScrollView(this);
        LinearLayout body=box(true);scroll.addView(body);body.setPadding(dp(24),0,dp(24),dp(8));
        section(body,choice==2?"操作":"Prompt，各傳送一次並擷取回覆",what.toString().trim());
        section(body,"時間",when()+(parallel==30?"，全部同時執行":"，每次 "+parallel+" 個"));
        section(body,"帳號",who.toString().trim());
        section(body,"網頁",where.toString().trim());
        boolean acts=false,blank=false;
        for(String m:drafts.values()){acts|=PromptText.acts(m);blank|=java.util.regex.Pattern.compile("\\[[^\\]\n]{1,20}\\](?!\\()").matcher(m).find();}
        List<String> alerts=new ArrayList<>();
        if(acts && plan.size()>1)alerts.add("內容可能要求寄信、付款或發文。Muse 會代為執行，"+plan.size()+" 個帳號可能各做一次。");
        if(blank)alerts.add("內容還有 [ ] 沒有填寫。");
        if(plan.size()>1)alerts.add("第一次使用這段內容，建議先試跑 1 個帳號。");
        if(!alerts.isEmpty()){
            TextView a=text(TextUtils.join("\n",alerts),14);a.setTextColor(ink());
            a.setPadding(dp(12),dp(10),dp(12),dp(10));
            a.setBackground(outline(raised(),acts || blank?tone(RunState.RUNNING):hairline(),12));gap(body,a,16);
        }
        TextView warn=text("請先確認各編號登入的帳號。停止無法撤回已送出的操作。",13);
        warn.setTextColor(tone(RunState.RUNNING));warn.setPadding(dp(2),dp(18),0,0);body.addView(warn);
        AlertDialog.Builder ready=new AlertDialog.Builder(this).setTitle("確認執行 "+selected.size()+" 個帳號").setView(scroll)
            .setNegativeButton("取消",null).setPositiveButton("執行",(d,i)->begin(plan,drafts,choice,0));
        int first=plan.keySet().iterator().next();
        if(plan.size()>1)ready.setNeutralButton("先試跑 "+number(first),(d,i)->
            begin(Collections.singletonMap(first,plan.get(first)),drafts.containsKey(first)?Collections.singletonMap(first,drafts.get(first)):drafts,choice,first));
        dialog(ready);
    }
    // A trial runs one account and, once it succeeds, leaves only the others selected.
    void begin(Map<Integer,String> plan,Map<Integer,String> drafts,int choice,int only){
        if(batch!=null)return;
        stopPoll();
        if(phase!=REST && due!=0)resetTime();
        if(due!=0 && due<=System.currentTimeMillis()){resetTime();toast("時間已過，請重新設定");return;}
        trial=reporting || phase!=REST?0:only;collecting=false;
        targets.clear();targets.putAll(plan);
        prompts.clear();prompts.putAll(drafts);replies.clear();bases.clear();threads.clear();
        total=plan.size();completed=0;
        runNames.clear();for(int id:plan.keySet())runNames.put(id,profiles.name(id));
        runAt=System.currentTimeMillis();startedAt=endedAt=0;
        runKind=phase==ASK?"自動派工 · 詢問指揮官":phase==WORK?"自動派工 · 執行":reporting?"指揮官匯報":(only==0?"":"試跑 · ")+(choice==0?"共用 Prompt":choice==1?"個別 Prompt":label.isEmpty()?"載入頁面":"按鈕「"+label+"」");
        batch=new Batch(plan.keySet(),parallel);
        for(int id=1;id<=30;id++)status[id]=!plan.containsKey(id)?"":due==0?RunState.WAITING:when()+" "+RunState.WAITING;
        record();selectable(false);
        if(phase==REST){monitor.scrollTo(0,0);show(MONITOR);}else update();
        keepAwake();
        if(due==0)launch.run();
        else timer.postDelayed(launch,due-System.currentTimeMillis());
    }
    void pump(){
        if(batch==null)return;
        if(batch.done()){
            unlock();
            int check=count(RunState.CHECK),waiting=count(RunState.PENDING);
            if(trial!=0 && RunState.of(status[trial])==RunState.DONE){checks[trial].setChecked(false);trial=0;}
            if(phase!=REST){timer.post(this::advance);return;}
            base.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            toast("本批結束：完成 "+count(RunState.DONE)+(waiting==0?"":"，待處理 "+waiting)+(check==0?"":"，需查核 "+check));
            return;
        }
        Integer id;
        while((id=batch.next())!=null)runPage(id);
    }
    void runPage(int id){
        String target=collecting?threads.getOrDefault(id,targets.get(id)):targets.get(id);
        WebView w=create(id);
        pages.put(id,w);
        state(id,collecting?RunState.COLLECTING:RunState.LOADING);
        stack.addView(w,0,new FrameLayout.LayoutParams(-1,-1));
        w.setWebViewClient(new WebViewClient(){
            boolean started;
            // Without this the whole app closes when Android reclaims a page's memory.
            @Override public boolean onRenderProcessGone(WebView v,RenderProcessGoneDetail d){
                end(id,v,RunState.settle(status[id],"記憶體不足，網頁已關閉，未送出"));
                return true;
            }
            @Override public void onReceivedError(WebView v,WebResourceRequest r,WebResourceError e){
                if(r.isForMainFrame())end(id,v,"連線失敗");
            }
            @Override public void onReceivedHttpError(WebView v,WebResourceRequest r,WebResourceResponse e){
                if(r.isForMainFrame())end(id,v,"HTTP "+e.getStatusCode());
            }
            @Override public void onPageFinished(WebView v,String u){
                if(started || pages.get(id)!=v || "about:blank".equals(u))return;
                started=true;
                if(collecting){
                    if(MuseUrl.page(u)==null)end(id,v,"網址變更，請檢查登入");
                    else interact(id,v,"read",baseline(id),35,"",0);
                    return;
                }
                if(!target.equals(u)){end(id,v,"網址變更，請檢查登入");return;}
                if(prompts.containsKey(id))interact(id,v,"draft",null,20,"",0);
                else if(label.isEmpty())end(id,v,RunState.LOADED);
                else probe(id,v,15);
            }
        });
        Runnable deadline=()->end(id,w,RunState.settle(status[id],"逾時，請查核結果"));
        deadlines.put(w,deadline);
        timer.postDelayed(deadline,prompts.containsKey(id)?220000:30000);
        w.loadUrl(target);
        watch(id,w);
    }
    void probe(int id,WebView w,int attempts){
        if(pages.get(id)!=w)return;
        String js="(()=>{if(location.href!=="+JSONObject.quote(targets.get(id))+")return -1;"+
            "const a=Array.from(document.querySelectorAll('button,[role=button],input[type=button],input[type=submit]'))"+
            ".filter(b=>!b.disabled&&!b.closest('[aria-disabled=true],[inert]')&&b.getClientRects().length&&"+
            "getComputedStyle(b).visibility==='visible'&&(b.tagName==='INPUT'?b.value:b.innerText||'').trim()==="+JSONObject.quote(label)+");"+
            "if(a.length===1)a[0].click();return a.length})()";
        w.evaluateJavascript(js,r->{
            if(pages.get(id)!=w)return;
            if("0".equals(r)&&attempts>0)timer.postDelayed(()->probe(id,w,attempts-1),500);
            else if("1".equals(r))timer.postDelayed(()->end(id,w,RunState.CLICKED),3000);
            else end(id,w,"0".equals(r)?"找不到按鈕":"-1".equals(r)?"網址變更":"無法確認唯一按鈕");
        });
    }
    void locate(int id,WebView w){
        if(!bases.containsKey(id))return;
        String page=MuseUrl.page(w.getUrl());
        if(page!=null && !page.contains("?") && !page.contains("#"))threads.put(id,page);
    }
    JSONObject baseline(int id){return json("count",-1,"last",bases.getOrDefault(id,""));}
    // Reopens the conversations and reads them. Nothing is typed or pressed.
    void collect(boolean everything){
        if(batch!=null)return;
        if(script==null){toast("對話工具未載入");return;}
        Set<Integer> ids=new TreeSet<>();
        for(int id:targets.keySet())if(RunState.of(status[id])==RunState.PENDING || everything && bases.containsKey(id))ids.add(id);
        if(ids.isEmpty())return;
        had.clear();for(int id:ids)if(RunState.of(status[id])==RunState.DONE)had.add(id);
        stopPoll();
        collecting=true;completed=total-ids.size();
        batch=new Batch(ids,parallel);
        for(int id:ids)status[id]=RunState.WAITING;
        selectable(false);
        keepAwake();
        update();pump();
    }
    void inspect(){
        WebView w=single;
        if(w==null || script==null)return;
        w.evaluateJavascript(script+"('inspect','','',null)",raw->{
            if(single!=w)return;
            String out;
            try{
                JSONObject o=new JSONObject(raw);
                if(!"inspect".equals(o.getString("state")))out=o.getString("state");
                else out=findings(o);
            }catch(Exception invalid){out="無法讀取這個頁面，請確認已在 muse.ai 並重新整理。";}
            String result=out;
            ScrollView scroll=new ScrollView(this);TextView body=text(result,15);
            body.setPadding(dp(24),dp(12),dp(24),dp(10));body.setTextIsSelectable(true);scroll.addView(body);
            dialog(new AlertDialog.Builder(this).setTitle("頁面檢測").setView(scroll)
                .setPositiveButton("關閉",null).setNeutralButton("複製報告",(d,i)->copy(result)));
        });
    }
    static String findings(JSONObject o){
        int fields=o.optInt("fields"),send=o.optInt("send"),messages=o.optInt("messages");
        StringBuilder t=new StringBuilder();
        boolean login=o.optBoolean("login");
        if(login)t.append("看起來尚未登入，請先登入後再檢測。\n\n");
        else if(fields==1 && messages>0)t.append("可以辨識輸入框和回覆。\n\n");
        else t.append("有項目無法辨識。請在有對話內容的頁面再試一次，仍不行就複製報告給開發者。\n\n");
        t.append(fields==1?"✓":"✗").append(" 輸入框：").append(fields).append(" 個 ").append(o.optString("field")).append("\n")
            .append(send==1?"✓":"－").append(" 傳送按鈕：").append(send).append(" 個").append(send==0?"（輸入文字後才出現屬正常）":"").append("\n")
            .append(messages>0?"✓":"✗").append(" Muse 回覆：").append(messages).append(" 則，你的訊息 ").append(o.optInt("asks")).append(" 則\n")
            .append("－ 執行中：").append(o.optBoolean("busy")?"是":"否").append("\n")
            .append("－ 等待批准：").append(o.optBoolean("approval")?"是":"否").append("\n")
            .append("－ 用量上限：").append(o.optBoolean("limit")?"是":"否").append("\n\n頁面標記（不含對話內容）\n");
        org.json.JSONArray marks=o.optJSONArray("marks");
        if(marks==null || marks.length()==0)t.append("無");
        else for(int i=0;i<marks.length();i++)t.append(marks.optString(i)).append("\n");
        return t.append("\nMuse 30 v").append(VERSION).toString().trim();
    }
    static final String VERSION="1.2";
    void dispose(WebView w){
        timer.removeCallbacksAndMessages(w);
        Runnable deadline=deadlines.remove(w);
        if(deadline!=null)timer.removeCallbacks(deadline);
        stack.removeView(w);
        w.stopLoading();
        w.destroy();
    }
    void end(int id,WebView w,String message){
        if(pages.get(id)!=w || batch==null || !batch.finish(id))return;
        locate(id,w);
        if(collecting && had.contains(id) && message.equals(RunState.STILL))message=RunState.CAPTURED;
        pages.remove(id);
        completed++;
        int now=MuseState.fromRun(message);
        if(now!=MuseState.NONE)note(id,now,replies.getOrDefault(id,""));
        state(id,message);record();
        timer.post(()->{dispose(w);pump();});
    }
    void cancel(){
        if(batch==null)return;
        for(Map.Entry<Integer,WebView> e:pages.entrySet())locate(e.getKey(),e.getValue());
        // Accounts not reached while collecting were sent earlier, so they stay collectable.
        for(int id:batch.cancel())status[id]=collecting?had.contains(id)?RunState.CAPTURED:RunState.STILL:RunState.settle(status[id],"已停止，請查核結果");
        unlock();
        for(WebView w:pages.values())dispose(w);
        pages.clear();
    }
    @Override protected void onDestroy(){
        cancel();stopPoll();timer.removeCallbacks(autoPoll);timer.removeCallbacks(cycle);
        if(single!=null)close();
        super.onDestroy();
    }
}
