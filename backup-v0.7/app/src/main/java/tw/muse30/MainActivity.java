package tw.muse30;

import android.app.*;
import android.os.*;
import android.view.*;
import android.webkit.*;
import android.widget.*;
import androidx.webkit.WebViewCompat;
import androidx.webkit.WebViewFeature;

import java.util.*;
import org.json.JSONObject;

public class MainActivity extends Activity {
    final Handler timer = new Handler(Looper.getMainLooper());
    final Map<WebView,Runnable> deadlines=new HashMap<>();
    final Map<Integer,WebView> pages = new HashMap<>();
    final Set<Integer> selected = new TreeSet<>();
    final String[] status = new String[31];
    final CheckBox[] checks = new CheckBox[31];
    LinearLayout base, panel;
    FrameLayout stack;
    CheckBox parallel;
    ScrollView list;
    EditText url, action;
    Button start;
    TextView summary, location;
    Batch batch;
    WebView single;
    LinearLayout loginPanel;
    FrameLayout viewport;
    ProgressBar loading;
    TextView notice;
    Runnable slowLoad;
    final Map<Integer,String> savedPages = new HashMap<>();
    final Map<Integer,String> targets = new TreeMap<>();
    CheckBox individual;
    String label;
    int total, completed;

    int dp(int n) { return Math.round(n*getResources().getDisplayMetrics().density); }
    LinearLayout box(boolean vertical) {
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(vertical ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
        v.setGravity(Gravity.CENTER_VERTICAL);
        return v;
    }
    TextView text(String s,int size) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(size); t.setTextColor(dark?0xffe6edf5:0xff142f44);
        t.setPadding(dp(4),dp(5),dp(4),dp(5));
        return t;
    }
    Button button(String s, Runnable f) {
        Button b = new Button(this);
        b.setText(s); b.setAllCaps(false);paint(b,0x00000000,accent());
        b.setOnClickListener(v -> f.run());
        return b;
    }
    void flex(LinearLayout row,View v) {
        row.addView(v,new LinearLayout.LayoutParams(0,-2,1));
    }
    EditText input(String hint) {
        EditText v = new EditText(this);
        v.setSingleLine(); v.setHint(hint); v.setTextSize(15);
        panel.addView(v);
        return v;
    }
    @Override public void onCreate(Bundle state) {
        dark=getPreferences(0).getBoolean("dark",(getResources().getConfiguration().uiMode & 48)==32);
        setTheme(dark?android.R.style.Theme_Material_NoActionBar:android.R.style.Theme_Material_Light_NoActionBar);
        super.onCreate(state);
        profiles=new MuseProfiles(getPreferences(0));
        try(Scanner source=new Scanner(getAssets().open("profile.js"),"UTF-8")){
            profileScript=source.useDelimiter("\\A").next();
        }catch(Exception e){toast("自動辨識暫時無法使用");}
        base = box(true);
        base.setBackgroundColor(dark?0xff10161e:0xfff3f7fa);
        base.setOnApplyWindowInsetsListener((v,i)->{
            v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),
                i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());
            return i;
        });
        setContentView(base);
        if (!supportsProfiles()) {
            base.addView(text("此裝置無法隔離帳號。請更新 Android System WebView 後重試。",18));
            return;
        }
        stack=new FrameLayout(this);
        base.addView(stack,-1,-1);
        LinearLayout home=box(true);
        home.setBackgroundColor(dark?0xff10161e:0xfff3f7fa);
        stack.addView(home,-1,-1);
        home.setFocusableInTouchMode(true);home.requestFocus();
        LinearLayout head=box(false);
        head.setPadding(dp(16),dp(6),dp(10),dp(6));
        ImageView mark=new ImageView(this);
        mark.setImageDrawable(icon(R.drawable.ic_brand,24,dark?0xff09332c:0xffffffff));
        mark.setScaleType(ImageView.ScaleType.CENTER);
        mark.setBackground(shape(accent(),12));
        head.addView(mark,dp(36),dp(36));
        title=text("Muse 30",23);
        title.setPadding(dp(10),0,0,0);
        title.setTypeface(android.graphics.Typeface.create("sans-serif-medium",0));
        title.setLetterSpacing(-0.025f);
        flex(head,title);
        head.addView(symbol(dark?R.drawable.ic_sun:R.drawable.ic_moon,dark?"淺色模式":"深色模式",this::theme),dp(48),dp(48));
        home.addView(head);
        accounts=box(true);
        accounts.setPadding(dp(12),0,dp(12),0);
        home.addView(accounts,new LinearLayout.LayoutParams(-1,0,1));
        search=new EditText(this);
        search.setHint("搜尋 Muse 名字或編號");
        search.setSingleLine(true);search.setTextSize(15);
        LinearLayout find=box(false);
        find.setBackground(shape(surface(),15));
        search.setBackground(null);search.setPadding(dp(14),0,dp(4),0);
        search.setCompoundDrawables(icon(R.drawable.ic_search,20,muted()),null,null,null);
        search.setCompoundDrawablePadding(dp(9));
        search.setHintTextColor(muted());search.setTextColor(dark?0xffe6edf5:0xff142f44);
        find.addView(search,new LinearLayout.LayoutParams(0,dp(48),1));
        clearSearch=symbol(R.drawable.ic_clear,"清除搜尋",()->search.setText(""));
        find.addView(clearSearch,dp(48),dp(48));
        search.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
        accounts.addView(find,-1,dp(48));
        LinearLayout tools=box(false);
        summary=text("",14);summary.setTextColor(muted());flex(tools,summary);
        all=button("全選",()->select(true));
        tools.addView(all);tools.addView(button("取消選取",()->select(false)));
        accounts.addView(tools);
        list=new ScrollView(this);list.setVerticalScrollBarEnabled(false);
        accounts.addView(list,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout rows=box(true);
        list.addView(rows);rows.setGravity(Gravity.TOP);
        rows.setPadding(0,dp(2),0,dp(8));
        for(int id=1;id<=Batch.SIZE;id++)addAccount(rows,id);
        empty=text("找不到符合的帳號",16);
        empty.setGravity(Gravity.CENTER);rows.addView(empty);
        search.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){}
            public void afterTextChanged(android.text.Editable e){filter();list.scrollTo(0,0);}
        });
        drawer=new ScrollView(this);
        drawer.setVisibility(View.GONE);
        home.addView(drawer,new LinearLayout.LayoutParams(-1,0,1));
        panel=box(true);panel.setPadding(dp(16),0,dp(16),dp(12));
        drawer.addView(panel);
        recipients=text("",16);recipients.setTypeface(null,1);panel.addView(recipients);
        action=input("按鈕完整文字（留空只載入頁面）");
        action.setVisibility(View.GONE);
        features();
        LinearLayout advanced=box(true);
        advanced.setVisibility(View.GONE);
        Button more=button("進階設定  ＋",()->{});
        more.setOnClickListener(v->{
            boolean show=advanced.getVisibility()!=View.VISIBLE;
            advanced.setVisibility(show?View.VISIBLE:View.GONE);
            more.setText(show?"收合進階設定  −":"進階設定  ＋");
        });
        panel.addView(more);panel.addView(advanced);
        url=new EditText(this);url.setSingleLine(true);url.setTextSize(15);
        url.setHint("共用操作頁");url.setText(MuseUrl.HOME);
        advanced.addView(url);
        individual=new CheckBox(this);
        individual.setText("使用每個帳號各自儲存的網頁");
        individual.setOnCheckedChangeListener((v,on)->url.setEnabled(!on));
        advanced.addView(individual);
        parallel=new CheckBox(this);
        parallel.setText("同時執行全部帳號（預設每次 3 個）");
        advanced.addView(parallel);
        start=primary("預覽並確認",()->{if(batch==null)confirm();else cancel();});
        gap(panel,start,12);
        stop=button("停止任務",this::cancel);
        stop.setTextColor(dark?0xffffaca4:0xffaf302c);
        stop.setVisibility(View.GONE);
        home.addView(stop);
        LinearLayout dock=navigation();
        homeTab=nav(dock,R.drawable.ic_accounts,"帳號",()->{
            if(drawer.getVisibility()==View.VISIBLE)expand(false);
            else list.smoothScrollTo(0,0);
        });
        toggle=nav(dock,R.drawable.ic_prompt,"Prompt",()->expand(drawer.getVisibility()!=View.VISIBLE));
        nav(dock,R.drawable.ic_results,"執行結果",this::results);
        home.addView(dock);
        restore((Bundle)getLastNonConfigurationInstance());
        filter();update();
    }

    Button homeTab,webBack,clearSearch;
    TextView title;
    int muted(){return dark?0xffa9bbcc:0xff526579;}
    android.graphics.drawable.Drawable icon(int res,int size,int color){
        android.graphics.drawable.Drawable d=getDrawable(res).mutate();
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
        bar.setGravity(Gravity.CENTER);bar.setBackgroundColor(surface());bar.setElevation(dp(6));
        bar.setPadding(dp(6),dp(4),dp(6),dp(4));
        return bar;
    }
    Button nav(LinearLayout bar,int res,String label,Runnable f){
        FrameLayout slot=new FrameLayout(this);
        bar.addView(slot,new LinearLayout.LayoutParams(0,-2,1));
        Button b=button(label,f);
        b.setTextSize(12);b.setSingleLine();b.setCompoundDrawablePadding(dp(2));
        b.setPadding(dp(5),dp(5),dp(5),dp(5));b.setGravity(Gravity.CENTER);
        b.setCompoundDrawables(null,icon(res,21,muted()),null,null);
        slot.addView(b,new FrameLayout.LayoutParams(dp(82),-2,Gravity.CENTER));
        mark(b,false);
        return b;
    }
    void mark(Button b,boolean active){
        b.setSelected(active);
        int ink=active?accent():muted();
        b.setTextColor(ink);b.getCompoundDrawables()[1].setTint(ink);
        b.setBackground(new android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(0x22009186),
            shape(active?wash():0x00000000,16),shape(0xffffffff,16)));
    }
    void webPrevious(){
        if(single==null)return;
        if(single.canGoBack())single.goBack();else close();
    }
    LinearLayout accounts,personal;
    final LinearLayout[] cards=new LinearLayout[31];
    EditText search;
    ScrollView drawer;
    TextView recipients,empty;
    Button all,toggle,stop;
    int surface(){return dark?0xff1b2635:0xffffffff;}
    int accent(){return dark?0xff8ce5d1:0xff006b60;}
    int wash(){return dark?0xff163e3e:0xffdbf5ee;}
    android.graphics.drawable.GradientDrawable shape(int color,int radius){
        android.graphics.drawable.GradientDrawable d=new android.graphics.drawable.GradientDrawable();
        d.setColor(color);d.setCornerRadius(dp(radius));return d;
    }
    void paint(Button b,int bg,int fg){
        b.setBackground(new android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(0x3000aa99),shape(bg,12),shape(0xffffffff,12)));
        b.setTextColor(fg);b.setTextSize(14);b.setTypeface(null,1);
        b.setMinWidth(0);b.setMinimumWidth(0);b.setMinHeight(dp(48));b.setMinimumHeight(dp(48));
        b.setStateListAnimator(null);b.setPadding(dp(10),dp(4),dp(10),dp(4));
    }
    Button primary(String label,Runnable click){
        Button b=button(label,click);paint(b,accent(),dark?0xff092e2c:0xffffffff);return b;
    }
    void gap(LinearLayout parent,View child,int space){
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.topMargin=dp(space);parent.addView(child,lp);
    }
    String number(int id){return String.format(Locale.US,"%02d",id);}
    void addAccount(LinearLayout rows,int id){
        LinearLayout card=cards[id]=box(false);
        card.setPadding(0,dp(7),0,dp(7));card.setBackground(shape(surface(),16));
        CheckBox check=checks[id]=new CheckBox(this);
        android.graphics.drawable.StateListDrawable tick=new android.graphics.drawable.StateListDrawable();
        tick.addState(new int[]{android.R.attr.state_checked},getDrawable(R.drawable.ic_checked));
        tick.addState(new int[]{},getDrawable(R.drawable.ic_unchecked));
        check.setButtonDrawable((android.graphics.drawable.Drawable)null);
        check.setCompoundDrawablesWithIntrinsicBounds(tick,null,null,null);
        check.setPadding(dp(12),0,dp(12),0);
        card.addView(check,dp(48),dp(48));
        check.setOnCheckedChangeListener((v,on)->{
            if(on)selected.add(id);else selected.remove(id);
            android.graphics.drawable.GradientDrawable bg=shape(on?wash():surface(),16);
            if(on)bg.setStroke(dp(1),accent());
            card.setBackground(bg);update();
        });
        TextView badge=text(number(id),14);
        badge.setGravity(Gravity.CENTER);badge.setTextColor(accent());badge.setTypeface(null,1);
        badge.setBackground(shape(dark?0xff2b394c:0xffedf2f8,12));
        badge.setTextColor(dark?0xffcbdaec:0xff425a75);card.addView(badge,dp(36),dp(36));
        TextView name=names[id]=text("",16);
        name.setPadding(dp(10),0,dp(4),0);name.setTypeface(null,1);name.setMaxLines(2);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        flex(card,name);
        card.setOnClickListener(v->check.toggle());

        boolean compact=getResources().getConfiguration().screenWidthDp<350 ||
            getResources().getConfiguration().fontScale>1.15f;
        Button login=button(compact?"登入":"登入 Muse",()->open(id));paint(login,wash(),accent());
        login.setTextSize(13);
        login.setBackground(new android.graphics.drawable.InsetDrawable(
            new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x28009186),
            shape(wash(),18),shape(0xffffffff,18)),0,dp(6),0,dp(6)));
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
        card.addView(menu,dp(48),dp(48));gap(rows,card,7);
        status[id]="";
        render(id);
    }
    void filter(){
        String q=search.getText().toString().trim().toLowerCase(Locale.ROOT);
        clearSearch.setVisibility(search.length()==0?View.GONE:View.VISIBLE);
        int count=0;
        for(int id=1;id<=30;id++){
            boolean match=number(id).contains(q)||profiles.name(id).toLowerCase(Locale.ROOT).contains(q);
            cards[id].setVisibility(match?View.VISIBLE:View.GONE);
            if(match)count++;
        }
        empty.setVisibility(count==0?View.VISIBLE:View.GONE);
        all.setText(q.isEmpty()?"全選":"選取結果");
    }
    void select(boolean on){
        if(batch!=null)return;
        for(int i=1;i<=30;i++)if(!on || cards[i].getVisibility()==View.VISIBLE)checks[i].setChecked(on);
    }
    void expand(boolean show){
        if(show && batch==null){
            personal.removeAllViews();
            for(int id:selected)addPrompt(id);
            recipients.setText(selected.isEmpty()?"請返回清單勾選帳號":"傳送對象  ·  "+selected.size()+" 個帳號");
            drawer.scrollTo(0,0);
        }
        accounts.setVisibility(show?View.GONE:View.VISIBLE);
        drawer.setVisibility(show?View.VISIBLE:View.GONE);
        android.view.inputmethod.InputMethodManager keyboard=getSystemService(android.view.inputmethod.InputMethodManager.class);
        if(keyboard!=null)keyboard.hideSoftInputFromWindow(base.getWindowToken(),0);
        update();
    }
    void addPrompt(int id){
        personal.addView(text(number(id)+"  "+profiles.name(id),15));
        EditText e=new EditText(this);e.setMinLines(2);e.setHint("輸入個別 Prompt");
        e.setText(custom.get(id));personal.addView(e);
        e.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){}
            public void afterTextChanged(android.text.Editable value){custom.put(id,value.toString().trim());}
        });
    }
    void update(){
        summary.setText("已選 "+selected.size()+" / 30");
        if(toggle==null)return;
        boolean showing=drawer.getVisibility()==View.VISIBLE;
        if(toggle.isSelected()!=showing || homeTab.isSelected()==showing){
            mark(homeTab,!showing);mark(toggle,showing);
            homeTab.setText(showing?"返回帳號":"帳號");
            homeTab.setCompoundDrawables(null,icon(showing?R.drawable.ic_back:R.drawable.ic_accounts,21,showing?muted():accent()),null,null);
            title.setText(showing?"Prompt":"Muse 30");
            toggle.setContentDescription(showing?"收合 Prompt":"展開 Prompt");
        }
        if(batch!=null)recipients.setText(due!=0?"預定執行  "+when():"本批進度  "+completed+" / "+total);
    }
    void toast(String s){ Toast.makeText(this,s,Toast.LENGTH_LONG).show(); }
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
        TextView who=text(number(id)+"   "+profiles.name(id),15);
        who.setTypeface(null,1);who.setSingleLine(true);who.setEllipsize(android.text.TextUtils.TruncateAt.END);
        who.setPadding(dp(4),dp(5),0,0);
        identity.addView(who);
        location=text(s,12);location.setTextColor(muted());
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
        loginPanel.addView(bar);
        loading=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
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
        else if(drawer!=null && drawer.getVisibility()==View.VISIBLE)expand(false);
        else if(batch!=null) toast("請按「停止任務」結束本批操作");
        else super.onBackPressed();
    }
    final Map<Integer,String> custom=new TreeMap<>(), prompts=new TreeMap<>(), replies=new TreeMap<>();
    String script;
    EditText shared;
    Spinner mode;
    Button schedule;
    long due;
    boolean foreground;
    final Runnable launch=()->{
        if(batch==null)return;
        if(!ClockPlan.mayLaunch(foreground,due,System.currentTimeMillis())){
            cancel();toast("排程已取消，請保持 App 在前景");return;
        }
        due=0;update();
        for(int id:targets.keySet())status[id]="等待中";
        pump();
    };
    void features(){
        try(java.io.InputStream in=getAssets().open("chat.js");
            Scanner scanner=new Scanner(in,"UTF-8")){
            script=scanner.useDelimiter("\\A").next().trim();
        }catch(Exception e){toast("無法載入對話工具");}
        mode=new Spinner(this);mode.setMinimumHeight(dp(48));
        mode.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,
            new String[]{"共用 Prompt","個別 Prompt","網頁按鈕 / 載入頁面"}));
        panel.addView(mode,1);
        personal=box(true);personal.setVisibility(View.GONE);
        panel.addView(personal);
        shared=input("輸入要傳送給所有勾選帳號的 Prompt");
        shared.setSingleLine(false); shared.setMinLines(3);shared.setMaxLines(6);
        shared.setGravity(Gravity.TOP);
        mode.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
            public void onNothingSelected(AdapterView<?> p){}
            public void onItemSelected(AdapterView<?> p,View v,int n,long id){
                personal.setVisibility(n==1?View.VISIBLE:View.GONE);
                shared.setVisibility(n==0?View.VISIBLE:View.GONE);
                action.setVisibility(n==2?View.VISIBLE:View.GONE);
            }
        });
        LinearLayout bar=box(false);
        schedule=button("立即執行 ▾",()->{
            Calendar c=Calendar.getInstance();
            c.add(Calendar.MINUTE,5);
            TimePickerDialog picker=new TimePickerDialog(this,(v,h,m)->{
                due=ClockPlan.next(Calendar.getInstance(),h,m);
                schedule.setText(when());
            },c.get(Calendar.HOUR_OF_DAY),c.get(Calendar.MINUTE),true);
            picker.setButton(-3,"立即執行",(d,i)->resetTime());
            picker.show();
        });
        flex(bar,schedule);

        panel.addView(bar);
        panel.addView(text("單次排程需保持前景。切換 App 會停止本批任務。回覆僅保留至下次執行或關閉。",13));
    }
    String when(){return due==0?"立即執行":android.text.format.DateFormat.format("MM/dd HH:mm",due).toString();}
    void resetTime(){due=0;schedule.setText("立即執行 ▾");}
    boolean dark;
    MuseProfiles profiles;
    String profileScript;
    final TextView[] names=new TextView[31];
    void render(int id){
        names[id].setText(profiles.name(id));
        checks[id].setContentDescription("選取 "+number(id)+" "+profiles.name(id));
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
        b.putString("search",search.getText().toString());b.putBoolean("drawer",drawer.getVisibility()==View.VISIBLE);
        b.putString("url",url.getText().toString());b.putString("shared",shared.getText().toString());
        b.putString("action",action.getText().toString());b.putInt("mode",mode.getSelectedItemPosition());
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
        url.setText(b.getString("url"));shared.setText(b.getString("shared"));action.setText(b.getString("action"));
        mode.setSelection(b.getInt("mode"));individual.setChecked(b.getBoolean("individual"));
        parallel.setChecked(b.getBoolean("parallel"));due=b.getLong("due");if(due!=0)schedule.setText(when());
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
        search.setText(b.getString("search"));if(b.getBoolean("drawer"))expand(true);
        list.post(()->list.scrollTo(0,b.getInt("scroll")));
    }
    EditText field(LinearLayout body,String label,String value){
        body.addView(text(label,14));
        EditText input=new EditText(this);input.setSingleLine(true);
        input.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(64)});
        input.setHint("留空使用自動辨識");input.setText(value);body.addView(input);
        return input;
    }
    void edit(int id){
        ScrollView scroll=new ScrollView(this);
        LinearLayout body=box(true);scroll.addView(body);body.setPadding(dp(18),0,dp(18),dp(10));
        String name=profiles.get(id,"name");
        if(!name.isEmpty())body.addView(text("Muse 名字  ·  "+name,14));
        EditText alias=field(body,"本機顯示名稱",profiles.get(id,"alias"));
        new AlertDialog.Builder(this).setTitle("重新命名  "+number(id)).setView(scroll)
            .setNegativeButton("取消",null).setPositiveButton("儲存",(d,i)->{
                profiles.edit(id,alias.getText().toString());render(id);
            }).show();
    }
    void results(){
        if(targets.isEmpty()){toast("尚無執行紀錄");return;}
        StringBuilder out=new StringBuilder();
        for(int id:targets.keySet()){
            out.append(String.format(Locale.US,"%02d  ",id)).append(profiles.name(id)).append(" · ").append(status[id]).append("\n");
            if(prompts.containsKey(id))out.append(prompts.get(id)).append("\n");
            out.append(replies.getOrDefault(id,"（尚未取得回覆）")).append("\n\n");
        }
        ScrollView scroll=new ScrollView(this);
        TextView body=text(out.toString(),16);
        body.setTextIsSelectable(true);body.setPadding(dp(18),dp(10),dp(18),dp(10));
        scroll.addView(body);
        new AlertDialog.Builder(this).setTitle("執行結果 · "+replies.size()+" 則回覆").setView(scroll)
            .setPositiveButton("關閉",null).show();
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
                        status[id]="已點擊傳送，等待回覆";
                        timer.postDelayed(()->interact(id,w,"read",r,140,"",0),1200);
                        break;
                    case "reply":
                        String s=r.getString("text");
                        if(s.equals(previous)&&stable>=3){
                            replies.put(id,s);end(id,w,"已擷取，請核對");return;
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
        all.setEnabled(enabled);
        stop.setVisibility(enabled?View.GONE:View.VISIBLE);
        start.setVisibility(enabled?View.VISIBLE:View.GONE);
        for(int i=1;i<=30;i++){checks[i].setEnabled(enabled);cards[i].setEnabled(enabled);}
    }
    void unlock(){
        timer.removeCallbacks(launch);
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        batch=null;selectable(true);start.setText("預覽並確認");schedule.setEnabled(true);resetTime();update();
        recipients.setText("本批結束，請查看執行結果");
    }
    void confirm(){
        if(selected.isEmpty()){toast("請先勾選帳號");return;}
        Map<Integer,String> plan=new TreeMap<>(), drafts=new TreeMap<>();
        int choice=mode.getSelectedItemPosition();
        if(choice!=2 && script==null){toast("對話工具未載入");return;}
        if(due!=0 && due<=System.currentTimeMillis()){resetTime();toast("時間已過，請重新設定");return;}
        String common=MuseUrl.page(url.getText().toString().trim());
        StringBuilder preview=new StringBuilder();
        for(int id:selected){
            String page=individual.isChecked()?savedPages.get(id):common;
            if(page==null){
                toast(individual.isChecked()?"請先登入帳號 "+id+" 並按「儲存操作頁」，或關閉進階設定中的個別網頁":"請使用 https://muse.ai/ 網址");
                return;
            }
            plan.put(id,page);
            if(choice!=2){
                String message=choice==0?shared.getText().toString().trim():custom.getOrDefault(id,"");
                if(message.isEmpty()){toast("請填寫編號 "+id+" 的 Prompt");return;}
                drafts.put(id,message);
                if(choice==1)preview.append(id).append(" · ").append(message).append("\n");
            }
            if(individual.isChecked())preview.append(id).append("  ").append(page).append("\n");
        }
        if(!individual.isChecked())preview.append(common);
        label=choice==2?action.getText().toString().trim():"";
        if(choice==0)preview.append("\n").append(shared.getText());
        preview.append("\n").append(when());
        for(int id:selected)preview.append("\n").append(number(id)).append("  ").append(profiles.name(id));
        new AlertDialog.Builder(this).setTitle("確認執行 "+selected.size()+" 個工作階段")
            .setMessage(preview+"\n"+(choice!=2?"各傳送一次並擷取回覆":label.isEmpty()?"只載入頁面":"每頁點擊一次「"+label+"」")+
                "\n請先確認各編號登入的帳號。停止無法撤回已送出的操作。")
            .setNegativeButton("取消",null).setPositiveButton("執行",(d,i)->{
                if(due!=0 && due<=System.currentTimeMillis()){resetTime();toast("時間已過，請重新設定");return;}
                targets.clear();targets.putAll(plan);
                prompts.clear();prompts.putAll(drafts);replies.clear();
                total=selected.size();completed=0;
                batch=new Batch(selected,parallel.isChecked()?30:3);
                for(int id:selected)status[id]="等待中";
                selectable(false);
                update();
                schedule.setEnabled(false);
                getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                if(due==0)launch.run();
                else {
                    for(int id:targets.keySet())status[id]=when()+" 等待中";
                    timer.postDelayed(launch,due-System.currentTimeMillis());
                }
            }).show();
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
        status[id]="載入中";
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
                else if(label.isEmpty())end(id,v,"頁面已載入");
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
            else if("1".equals(r))timer.postDelayed(()->end(id,w,"已點擊，請核對結果"),3000);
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
        status[id]=message;
        completed++;
        update();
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
