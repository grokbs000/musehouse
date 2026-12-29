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
    static final int ACCOUNTS=0, PROMPT=1, MONITOR=2;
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
    final Button[] modes=new Button[3];
    Switch parallel, individual;
    TextView title, subtitle, summary, location, notice, recipients, empty, counter, modeHint, runTitle, runDetail, runEmpty;
    ProgressBar loading, progress;
    Matrix picker, board;
    Batch batch;
    WebView single;
    Runnable slowLoad;
    MuseProfiles profiles;
    String label, script, profileScript;
    boolean dark, foreground;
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
        bar.setPadding(dp(6),dp(4),dp(6),dp(4));
        return bar;
    }
    Button nav(LinearLayout bar,int res,String label,Runnable f){
        FrameLayout slot=new FrameLayout(this);
        bar.addView(slot,new LinearLayout.LayoutParams(0,-2,1));
        Button b=button(label,f);
        b.setTextSize(12);b.setMaxLines(1);b.setCompoundDrawablePadding(dp(2));
        b.setPadding(dp(5),dp(5),dp(5),dp(5));b.setGravity(Gravity.CENTER);
        b.setCompoundDrawables(null,icon(res,21,muted()),null,null);
        slot.addView(b,new FrameLayout.LayoutParams(dp(82),-2,Gravity.CENTER));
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
        try{profileScript=asset("profile.js");}catch(Exception e){toast("自動辨識暫時無法使用");}
        try{script=asset("chat.js");}catch(Exception e){toast("無法載入對話工具");}
        base = box(true);
        base.setBackgroundColor(ground());
        base.setOnApplyWindowInsetsListener((v,i)->{
            v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),
                i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());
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
        actionBar(home);
        line(home);
        LinearLayout dock=navigation();
        homeTab=nav(dock,R.drawable.ic_accounts,"帳號",()->{
            if(tab==ACCOUNTS)list.smoothScrollTo(0,0);else show(ACCOUNTS);
        });
        toggle=nav(dock,R.drawable.ic_prompt,"Prompt",()->show(PROMPT));
        runTab=nav(dock,R.drawable.ic_results,"執行",()->show(MONITOR));
        home.addView(dock);
        restore((Bundle)getLastNonConfigurationInstance());
        filter();show(tab);
    }
    void header(LinearLayout home){
        LinearLayout head=box(false);
        head.setPadding(dp(16),dp(8),dp(8),dp(8));
        ImageView mark=new ImageView(this);
        mark.setImageDrawable(icon(R.drawable.ic_brand,22,accent()));
        mark.setScaleType(ImageView.ScaleType.CENTER);
        mark.setBackground(outline(wash(),accent(),11));
        head.addView(mark,dp(38),dp(38));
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

        LinearLayout find=box(false);
        find.setBackground(outline(surface(),hairline(),14));
        search=new EditText(this);
        search.setHint("搜尋名字或編號");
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
        flex(card,name);
        card.setOnClickListener(v->check.toggle());

        boolean compact=getResources().getConfiguration().screenWidthDp<350 ||
            getResources().getConfiguration().fontScale>1.15f;
        Button login=button(compact?"登入":"登入 Muse",()->open(id));
        login.setTextSize(13);
        login.setBackground(new InsetDrawable(ripple(outline(0x00000000,hairline(),10),10),0,dp(7),0,dp(7)));
        login.setPadding(dp(12),dp(6),dp(12),dp(6));
        login.setContentDescription("登入 Muse 帳號 "+number(id));
        card.addView(login);
        Button menu=symbol(R.drawable.ic_more,"重新命名",()->{});
        menu.setContentDescription("帳號 "+number(id)+" 的更多選項，重新命名");
        menu.setOnClickListener(v->{
            PopupMenu popup=new PopupMenu(this,v);
            popup.getMenu().add("重新命名").setOnMenuItemClickListener(item->{edit(id);return true;});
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
        LinearLayout segment=box(false);
        segment.setBackground(outline(surface(),hairline(),14));segment.setPadding(dp(4),dp(4),dp(4),dp(4));
        String[] labels={"共用 Prompt","個別 Prompt","網頁按鈕"};
        for(int i=0;i<3;i++){
            int n=i;modes[i]=button(labels[i],()->choose(n));
            modes[i].setMaxLines(1);modes[i].setPadding(dp(4),0,dp(4),0);
            flex(segment,modes[i]);
        }
        panel.addView(segment);
        modeHint=text("",13);modeHint.setTextColor(muted());modeHint.setPadding(dp(2),dp(10),dp(2),dp(10));
        panel.addView(modeHint);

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
        TextView keep=text("執行期間請保持 App 在前景。切換 App 或鎖屏會停止本批任務。",13);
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
        parallel=flip("同時執行全部帳號","關閉時每次處理 3 個。全部同時執行較耗記憶體。",advanced);
        individual=flip("使用各帳號儲存的網頁","先在各帳號的網頁按「儲存操作頁」。",advanced);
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
    void choose(int n){
        mode=n;
        for(int i=0;i<3;i++){
            boolean on=i==n;modes[i].setSelected(on);modes[i].setTextColor(on?accent():muted());
            modes[i].setBackground(ripple(shape(on?wash():0x00000000,11),11));
        }
        shared.setVisibility(n==0?View.VISIBLE:View.GONE);counter.setVisibility(shared.getVisibility());
        personal.setVisibility(n==1?View.VISIBLE:View.GONE);
        buttonText.setVisibility(n==2?View.VISIBLE:View.GONE);
        modeHint.setText(n==0?"所有勾選的帳號會收到同一段內容，各傳送一次。":n==1?"每個帳號各自填寫，全部填完才能執行。":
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
        progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
        progress.setProgressTintList(ColorStateList.valueOf(accent()));
        progress.setProgressBackgroundTintList(ColorStateList.valueOf(muted()));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(6));lp.setMargins(dp(3),dp(2),dp(3),dp(10));
        deck.addView(progress,lp);
        board=new Matrix(this,new Matrix.Source(){
            public int fill(int id){return stateFill(id);}
            public int ink(int id){return stateInk(id);}
            public int edge(int id){return 0;}
            public boolean pulse(int id){return batch!=null && RunState.of(status[id])==RunState.RUNNING;}
        },null);
        deck.addView(board,-1,-2);
        body.addView(deck,-1,-2);
        copyAll=chip("複製全部結果",()->copy(report()));
        LinearLayout tools=box(false);tools.addView(copyAll);gap(body,tools,4);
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
        stop=button("停止任務",this::cancel);
        stop.setTextSize(16);stop.setTextColor(tone(RunState.CHECK));
        stop.setBackground(ripple(outline(surface(),tone(RunState.CHECK),14),14));
        review=button("",this::reselect);review.setTextSize(15);
        review.setBackground(ripple(outline(surface(),hairline(),14),14));
        for(Button b:new Button[]{compose,start,stop,review})action.addView(b,-1,dp(52));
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
        mark(homeTab,next==ACCOUNTS);mark(toggle,next==PROMPT);mark(runTab,next==MONITOR);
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
        if(runTab==null)return;
        int n=selected.size();
        summary.setText("已選 "+n+" / 30");
        none.setEnabled(n>0 && batch==null);none.setAlpha(n>0 && batch==null?1:.45f);
        recipients.setText(n==0?"尚未選擇帳號":"傳送給 "+n+" 個帳號");
        visible(peopleScroll,n>0);
        int check=batch==null?count(RunState.CHECK):0;
        visible(stop,batch!=null);
        visible(compose,batch==null && tab==ACCOUNTS && n>0);
        visible(start,batch==null && tab==PROMPT);
        visible(review,batch==null && tab==MONITOR && check>0);
        visible(action,stop.getVisibility()==View.VISIBLE || compose.getVisibility()==View.VISIBLE ||
            start.getVisibility()==View.VISIBLE || review.getVisibility()==View.VISIBLE);
        compose.setText("為 "+n+" 個帳號撰寫 Prompt");
        start.setText(n==0?"選擇帳號":"預覽並確認");
        review.setText("選取 "+check+" 個需查核的帳號");
        subtitle.setTextColor(batch==null?muted():tone(due!=0?RunState.DONE:RunState.RUNNING));
        subtitle.setText(batch==null?(n==0?"待命":"待命 · 已選 "+n):due!=0?"已排程 "+when():"執行中 "+completed+" / "+total);

        boolean any=!targets.isEmpty();
        visible(runEmpty,!any);visible(copyAll,any && batch==null);
        runTitle.setText(any?completed+"/"+total:"0/0");
        progress.setMax(Math.max(1,total));progress.setProgress(completed);
        List<String> parts=new ArrayList<>();
        for(int s:new int[]{RunState.RUNNING,RunState.QUEUED,RunState.DONE,RunState.CHECK})
            if(count(s)>0)parts.add(RunState.label(s)+" "+count(s));
        runDetail.setText(any?TextUtils.join("  ·  ",parts):"待命");
        if(!lines.keySet().equals(targets.keySet()))buildTasks();
        for(int id:lines.keySet())refresh(id);
        picker.invalidate();board.invalidate();
    }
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
        l.name.setText(profiles.name(id));
        l.state.setText(RunState.label(s));l.state.setTextColor(tone(s));
        String reply=replies.get(id);
        l.reply.setText(s==RunState.CHECK?status[id]+(reply==null?"":"\n"+reply):reply!=null?reply:status[id]);
    }
    void state(int id,String value){status[id]=value;update();}
    String report(int id){
        StringBuilder out=new StringBuilder(number(id)).append("  ").append(profiles.name(id)).append(" · ").append(status[id]).append("\n");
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
        AlertDialog.Builder b=new AlertDialog.Builder(this).setTitle(number(id)+"  "+profiles.name(id)).setView(scroll)
            .setPositiveButton("關閉",null);
        if(replies.containsKey(id))b.setNeutralButton("複製回覆",(d,i)->copy(replies.get(id)));
        dialog(b);
    }
    AlertDialog dialog(AlertDialog.Builder b){
        AlertDialog d=b.create();
        if(d.getWindow()!=null)d.getWindow().setBackgroundDrawable(new InsetDrawable(outline(surface(),hairline(),22),dp(20)));
        d.show();return d;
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
            boolean match=number(id).contains(q)||profiles.name(id).toLowerCase(Locale.ROOT).contains(q);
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
    void open(int id){
        if(batch!=null){toast("請先停止批次操作");return;}
        String s=MuseUrl.HOME;
        single=create(id);
        // The full-height stack must leave the layout, not only its ScrollView.
        stack.setVisibility(View.GONE);
        loginPanel=box(true);
        base.addView(loginPanel,-1,-1);
        LinearLayout bar=box(false);
        bar.setPadding(dp(8),0,dp(8),0);
        bar.setBackgroundColor(surface());
        bar.addView(symbol(R.drawable.ic_clear,"關閉網頁並返回帳號",this::close),dp(48),dp(48));
        LinearLayout identity=box(true);
        TextView who=text(number(id)+"  "+profiles.name(id),15);
        who.setTypeface(null,1);who.setSingleLine(true);who.setEllipsize(android.text.TextUtils.TruncateAt.END);
        who.setPadding(dp(4),dp(5),0,0);
        identity.addView(who);
        location=text(s,12);location.setTextColor(muted());location.setTypeface(mono());
        location.setSingleLine(true);location.setEllipsize(android.text.TextUtils.TruncateAt.END);
        identity.addView(location);flex(bar,identity);
        bar.addView(button("儲存操作頁",()->{
            String page=MuseUrl.page(single.getUrl());
            if(page==null || page.contains("?") || page.contains("#")){
                toast("請選擇不含查詢參數或片段的 muse.ai 頁面");return;
            }
            savedPages.put(id,page);
            toast("已儲存帳號 "+number(id)+" 的操作頁");
            individual.setChecked(true);
            close();
        }));
        loginPanel.addView(bar);line(loginPanel);
        loading=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
        loading.setProgressTintList(android.content.res.ColorStateList.valueOf(accent()));
        loginPanel.addView(loading,-1,dp(4));
        notice=text("正在連線至 muse.ai…",13);
        notice.setMaxLines(2);notice.setGravity(Gravity.CENTER);notice.setTextColor(muted());
        loginPanel.addView(notice);
        viewport=new FrameLayout(this);
        loginPanel.addView(viewport,new LinearLayout.LayoutParams(-1,0,1));
        viewport.addView(single,-1,-1);
        LinearLayout webDock=navigation();
        webBack=nav(webDock,R.drawable.ic_back,"返回",this::webPrevious);
        nav(webDock,R.drawable.ic_accounts,"帳號清單",this::close);
        nav(webDock,R.drawable.ic_reload,"重新整理",()->{if(single!=null)single.reload();});
        loginPanel.addView(webDock);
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
            @Override public void onPageStarted(WebView w,String u,android.graphics.Bitmap icon){
                if(w!=single)return;
                navigation++;
                failed=false;
                location.setText(u.split("[?#]",2)[0]);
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
                watch(id,w);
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
        watch(id,single);

    }
    void close(){
        if(single==null)return;
        webBack=null;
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
        stack.setVisibility(View.VISIBLE);
    }
    @Override public void onBackPressed(){
        if(single!=null)webPrevious();
        else if(accounts!=null && tab!=ACCOUNTS)show(ACCOUNTS);
        else if(batch!=null) toast("請按「停止任務」結束本批操作");
        else super.onBackPressed();
    }
    final Runnable launch=()->{
        if(batch==null)return;
        if(!ClockPlan.mayLaunch(foreground,due,System.currentTimeMillis())){
            cancel();toast("排程已取消，請保持 App 在前景");return;
        }
        due=0;
        for(int id:targets.keySet())status[id]=RunState.WAITING;
        update();
        pump();
    };
    String when(){return due==0?"立即執行":android.text.format.DateFormat.format("MM/dd HH:mm",due).toString();}
    void resetLabel(){schedule.setText(due==0?"立即執行（點此排程）":when()+"（點此變更）");}
    void resetTime(){due=0;resetLabel();}
    void render(int id){
        names[id].setText(profiles.name(id));
        checks[id].setContentDescription("選取 "+number(id)+" "+profiles.name(id));
        refresh(id);
        if(empty!=null)filter();
    }
    void watch(int id,WebView w){
        if(profileScript==null || (single!=w && pages.get(id)!=w))return;
        if(MuseUrl.page(w.getUrl())!=null){
            w.evaluateJavascript(profileScript,raw->{
                if((single==w || pages.get(id)==w) && MuseUrl.page(w.getUrl())!=null && profiles.record(id,raw))render(id);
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
        b.putBoolean("individual",individual.isChecked());b.putBoolean("parallel",parallel.isChecked());
        b.putLong("due",due);b.putInt("scroll",list.getScrollY());
        b.putInt("total",total);b.putInt("completed",completed);
        for(int i=1;i<=30;i++){
            b.putBoolean("check"+i,checks[i].isChecked());b.putString("task"+i,status[i]);
            b.putString("custom"+i,custom.get(i));b.putString("page"+i,savedPages.get(i));
            b.putString("target"+i,targets.get(i));b.putString("reply"+i,replies.get(i));b.putString("prompt"+i,prompts.get(i));
        }
        return b;
    }
    void restore(Bundle b){
        if(b==null)return;
        url.setText(b.getString("url"));shared.setText(b.getString("shared"));buttonText.setText(b.getString("action"));
        choose(b.getInt("mode"));individual.setChecked(b.getBoolean("individual"));
        parallel.setChecked(b.getBoolean("parallel"));due=b.getLong("due");resetLabel();
        total=b.getInt("total");completed=b.getInt("completed");
        for(int i=1;i<=30;i++){
            checks[i].setChecked(b.getBoolean("check"+i));status[i]=b.getString("task"+i);
            if(b.getString("custom"+i)!=null)custom.put(i,b.getString("custom"+i));
            if(b.getString("page"+i)!=null)savedPages.put(i,b.getString("page"+i));
            if(b.getString("target"+i)!=null)targets.put(i,b.getString("target"+i));
            if(b.getString("reply"+i)!=null)replies.put(i,b.getString("reply"+i));
            if(b.getString("prompt"+i)!=null)prompts.put(i,b.getString("prompt"+i));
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
        dialog(new AlertDialog.Builder(this).setTitle("重新命名  "+number(id)).setView(scroll)
            .setNegativeButton("取消",null).setPositiveButton("儲存",(d,i)->{
                profiles.edit(id,alias.getText().toString());render(id);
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
                        state(id,RunState.SENT);
                        timer.postDelayed(()->interact(id,w,"read",r,140,"",0),1200);
                        break;
                    case "reply":
                        String s=r.getString("text");
                        if(s.equals(previous)&&stable>=3){
                            replies.put(id,s);end(id,w,RunState.CAPTURED);return;
                        }
                        if(retries<=0){replies.put(id,s);end(id,w,"可能不完整");return;}
                        timer.postDelayed(()->interact(id,w,phase,base,retries-1,s,s.equals(previous)?stable+1:0),1200);
                        break;
                    case "wait":
                        if(retries<=0){end(id,w,phase.equals("read")?"未辨識回覆，請勿重送":"未找到對話欄或傳送鍵");return;}
                        timer.postDelayed(()->interact(id,w,phase,base,retries-1,"",0),phase.equals("read")?1200:700);
                        break;
                    default:end(id,w,state);
                }
            }catch(Exception invalid){end(id,w,"無法辨識頁面，請核對");}
        });
    }
    @Override protected void onResume(){super.onResume();foreground=true;}
    @Override protected void onPause(){
        foreground=false;
        if(batch!=null)cancel();
        super.onPause();
    }
    void selectable(boolean enabled){
        for(int i=1;i<=30;i++){checks[i].setEnabled(enabled);cards[i].setEnabled(enabled);}
        picker.setEnabled(enabled);schedule.setEnabled(enabled);
    }
    void unlock(){
        timer.removeCallbacks(launch);
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        batch=null;selectable(true);resetTime();update();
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
                if(message.isEmpty()){toast(choice==0?"請填寫 Prompt":"請填寫編號 "+number(id)+" 的 Prompt");return;}
                drafts.put(id,message);
                if(choice==1)what.append(number(id)).append("  ").append(message).append("\n");
            }
            who.append(number(id)).append("  ").append(profiles.name(id)).append("\n");
            if(individual.isChecked())where.append(number(id)).append("  ").append(page).append("\n");
        }
        if(!individual.isChecked())where.append(common);
        label=choice==2?buttonText.getText().toString().trim():"";
        if(choice==0)what.append(shared.getText().toString().trim());
        if(choice==2)what.append(label.isEmpty()?"只載入頁面":"每頁點擊一次「"+label+"」");
        ScrollView scroll=new ScrollView(this);
        LinearLayout body=box(true);scroll.addView(body);body.setPadding(dp(24),0,dp(24),dp(8));
        section(body,choice==2?"操作":"Prompt，各傳送一次並擷取回覆",what.toString().trim());
        section(body,"時間",when()+(parallel.isChecked()?"，全部同時執行":"，每次 3 個"));
        section(body,"帳號",who.toString().trim());
        section(body,"網頁",where.toString().trim());
        TextView warn=text("請先確認各編號登入的帳號。停止無法撤回已送出的操作。",13);
        warn.setTextColor(tone(RunState.RUNNING));warn.setPadding(dp(2),dp(18),0,0);body.addView(warn);
        dialog(new AlertDialog.Builder(this).setTitle("確認執行 "+selected.size()+" 個帳號").setView(scroll)
            .setNegativeButton("取消",null).setPositiveButton("執行",(d,i)->{
                if(batch!=null)return;
                if(due!=0 && due<=System.currentTimeMillis()){resetTime();toast("時間已過，請重新設定");return;}
                targets.clear();targets.putAll(plan);
                prompts.clear();prompts.putAll(drafts);replies.clear();
                total=plan.size();completed=0;
                batch=new Batch(plan.keySet(),parallel.isChecked()?30:3);
                for(int id=1;id<=30;id++)status[id]=!plan.containsKey(id)?"":due==0?RunState.WAITING:when()+" "+RunState.WAITING;
                selectable(false);
                monitor.scrollTo(0,0);show(MONITOR);
                getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                if(due==0)launch.run();
                else timer.postDelayed(launch,due-System.currentTimeMillis());
            }));
    }
    void pump(){
        if(batch==null)return;
        if(batch.done()){unlock();return;}
        Integer id;
        while((id=batch.next())!=null)runPage(id);
    }
    void runPage(int id){
        String target=targets.get(id);
        WebView w=create(id);
        pages.put(id,w);
        state(id,RunState.LOADING);
        stack.addView(w,0,new FrameLayout.LayoutParams(-1,-1));
        w.setWebViewClient(new WebViewClient(){
            boolean started;
            @Override public void onReceivedError(WebView v,WebResourceRequest r,WebResourceError e){
                if(r.isForMainFrame())end(id,v,"連線失敗");
            }
            @Override public void onReceivedHttpError(WebView v,WebResourceRequest r,WebResourceResponse e){
                if(r.isForMainFrame())end(id,v,"HTTP "+e.getStatusCode());
            }
            @Override public void onPageFinished(WebView v,String u){
                if(started || pages.get(id)!=v || "about:blank".equals(u))return;
                started=true;
                if(!target.equals(u)){end(id,v,"網址變更，請檢查登入");return;}
                if(prompts.containsKey(id))interact(id,v,"draft",null,20,"",0);
                else if(label.isEmpty())end(id,v,RunState.LOADED);
                else probe(id,v,15);
            }
        });
        Runnable deadline=()->end(id,w,"逾時，請查核結果");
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
        pages.remove(id);
        completed++;
        state(id,message);
        timer.post(()->{dispose(w);pump();});
    }
    void cancel(){
        if(batch==null)return;
        for(int id:batch.cancel())status[id]="已停止，請查核結果";
        unlock();
        for(WebView w:pages.values())dispose(w);
        pages.clear();
    }
    @Override protected void onDestroy(){
        cancel();
        if(single!=null)close();
        super.onDestroy();
    }
}
