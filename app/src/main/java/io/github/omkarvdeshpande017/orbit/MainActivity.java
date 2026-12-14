package io.github.omkarvdeshpande017.orbit;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.http.SslError;
import android.os.*;
import android.text.*;
import android.view.*;
import android.view.inputmethod.*;
import android.webkit.*;
import android.widget.*;
import org.json.*;
import java.util.*;

public class MainActivity extends Activity {
    private static final int FULL = -1, FIT = -2, TAB_LIMIT = 16;
    private static final int INK = 0xff232848, ACCENT = 0xff5148de, FIELD = 0xffeff2fc;
    private static class Tab {
        WebView page;
        String url = "", title = "New tab", error = "";
        int progress = 100;
    }
    private final List<Tab> tabs = new ArrayList<>();
    private final Deque<String> closed = new ArrayDeque<>();
    private Tab tab;
    private SharedPreferences prefs;
    private LinearLayout root, finder;
    private FrameLayout stage;
    private EditText address, term;
    private TextView count, matches;
    private ImageButton star, back, forward, reload;
    private ProgressBar progress;
    private int theme, engine;

    private int dp(int v) { return Math.round(v*getResources().getDisplayMetrics().density); }
    private LinearLayout layout(boolean vertical) {
        LinearLayout v=new LinearLayout(this);
        v.setOrientation(vertical ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
        v.setGravity(Gravity.CENTER);
        return v;
    }
    private GradientDrawable round(int color,int radius) {
        GradientDrawable bg=new GradientDrawable();
        bg.setCornerRadius(dp(radius)); bg.setColor(color);
        return bg;
    }
    private TextView text(String name,int size,int color) {
        TextView v=new TextView(this);
        v.setText(name); v.setGravity(Gravity.CENTER); v.setTextSize(size); v.setTextColor(color);
        v.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        v.setSingleLine(true); v.setEllipsize(TextUtils.TruncateAt.END);
        return v;
    }
    private void action(View v,String label,Runnable task) {
        v.setContentDescription(label); v.setTooltipText(label);
        v.setOnClickListener(click -> task.run());
    }
    private ImageButton button(int icon,String label,Runnable task) {
        ImageButton v=new ImageButton(this);
        v.setImageResource(icon); v.setColorFilter(INK);
        v.setBackgroundResource(android.R.drawable.list_selector_background);
        v.setPadding(0,0,0,0);
        action(v,label,task);
        return v;
    }
    private EditText field(String label,boolean url) {
        EditText v=new EditText(this);
        v.setSingleLine(); v.setTextSize(15); v.setHint(label);
        v.setHintTextColor(0xff636b82); v.setTextColor(INK); v.setBackground(round(FIELD,26));
        v.setPadding(dp(15),0,dp(12),0);
        v.setInputType(InputType.TYPE_CLASS_TEXT | (url ? InputType.TYPE_TEXT_VARIATION_URI : InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS));
        v.setImeOptions(EditorInfo.IME_ACTION_GO | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        v.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        v.setSelectAllOnFocus(true);
        v.setTextDirection(View.TEXT_DIRECTION_LTR);
        v.setFilters(new InputFilter[]{new InputFilter.LengthFilter(8192)});
        return v;
    }
    private void toast(String message) { Toast.makeText(this,message,Toast.LENGTH_SHORT).show(); }
    private void dismissKeyboard() {
        getSystemService(InputMethodManager.class).hideSoftInputFromWindow(root.getWindowToken(),0);
        root.requestFocus();
    }
    private LinearLayout.LayoutParams wide(int h) { return new LinearLayout.LayoutParams(0,dp(h),1); }
    private boolean enter(int action,KeyEvent e) {
        return action==EditorInfo.IME_ACTION_GO || (e!=null && e.getKeyCode()==KeyEvent.KEYCODE_ENTER && e.getAction()==KeyEvent.ACTION_DOWN);
    }
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs=getSharedPreferences("orbit",MODE_PRIVATE);
        theme=prefs.getInt("theme",0); engine=prefs.getInt("engine",0);
        if (!prefs.contains("shortcuts")) {
            for(String[] pair:new String[][]{{"YouTube","https://www.youtube.com/"},{"GitHub","https://github.com/"},
                    {"Wikipedia","https://www.wikipedia.org/"},{"Reddit","https://www.reddit.com/"}})
                addItem("shortcuts",pair[0],pair[1],7,false);
        }
        root=layout(true); root.setBackgroundColor(Color.WHITE); root.setFocusableInTouchMode(true);
        if (Build.VERSION.SDK_INT>=30) {
            getWindow().setDecorFitsSystemWindows(false);
            root.setOnApplyWindowInsetsListener((v,insets)->{
                Insets i=insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
                v.setPadding(i.left,i.top,i.right,i.bottom);
                return WindowInsets.CONSUMED;
            });

        }
        LinearLayout header=layout(false);
        header.setPadding(dp(10),0,dp(2),0);
        address=field("Search or enter a URL",true);
        address.setContentDescription("Address");
        address.setOnEditorActionListener((v,a,e)->{
            if (!enter(a,e)) return false;
            go(v.getText().toString()); return true;
        });
        address.setOnFocusChangeListener((v,focused)->{
            if (!focused && tab!=null) reflectUrl();
        });
        header.addView(address,wide(42));
        star=button(R.drawable.ic_star,"Bookmark",this::bookmark);
        header.addView(star,dp(46),dp(48));
        count=text("",15,INK);
        action(count,"Tabs",this::showTabs);
        FrameLayout tile=new FrameLayout(this);
        GradientDrawable outline=round(0,6); outline.setStroke(dp(2),INK);
        View border=new View(this); border.setBackground(outline);
        tile.addView(border,new FrameLayout.LayoutParams(dp(27),dp(27),Gravity.CENTER));
        tile.addView(count,FULL,FULL);
        header.addView(tile,dp(44),dp(48));
        header.addView(button(R.drawable.ic_more,"Menu",this::menu),dp(43),dp(48));
        root.addView(header,FULL,dp(58));
        progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
        progress.setProgressTintList(android.content.res.ColorStateList.valueOf(ACCENT));
        root.addView(progress,FULL,dp(3));
        createFinder();
        stage=new FrameLayout(this); root.addView(stage,new LinearLayout.LayoutParams(FULL,0,1));
        LinearLayout footer=layout(false);
        back=button(R.drawable.ic_back,"Back",()->{if(tab.page.canGoBack()) tab.page.goBack();});
        forward=button(R.drawable.ic_forward,"Forward",()->{if(tab.page.canGoForward()) tab.page.goForward();});
        reload=button(R.drawable.ic_reload,"Reload",this::refresh);
        for(View b:new View[]{back,forward,button(R.drawable.ic_home,"Open home",()->{if(tab.page!=null)newTab("");}),
                reload,button(R.drawable.ic_plus,"New tab",()->newTab(""))}) footer.addView(b,wide(52));
        root.addView(footer,FULL,dp(54));
        setContentView(root); root.requestFocus();
        if(Build.VERSION.SDK_INT>=30) root.post(()->{
            WindowInsetsController controller=getWindow().getInsetsController();
            if(controller!=null) controller.setSystemBarsAppearance(WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS, WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS);
        });
        newTab("");
    }

    private void createFinder() {
        finder=layout(false); finder.setVisibility(View.GONE);
        finder.setPadding(dp(10),0,0,dp(4));
        term=field("Find in page",false);
        term.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int a,int b,int c){}
            public void onTextChanged(CharSequence s,int a,int b,int c){}
            public void afterTextChanged(Editable query) {
                if(tab.page==null) return;
                matches.setText("");
                if(query.length()==0) tab.page.clearMatches();
                else tab.page.findAllAsync(query.toString());
            }
        });
        term.setOnEditorActionListener((v,a,e)->{ if(!enter(a,e)) return false; tab.page.findNext(true); return true; });
        finder.addView(term,wide(40)); matches=text("",12,INK); finder.addView(matches,dp(62),dp(44));
        finder.addView(button(R.drawable.ic_up,"Previous match",()->tab.page.findNext(false)),dp(43),dp(44));
        finder.addView(button(R.drawable.ic_down,"Next match",()->tab.page.findNext(true)),dp(43),dp(44));
        finder.addView(button(R.drawable.ic_x,"Close find",this::endFind),dp(44),dp(44));
        root.addView(finder,FULL,dp(50));
    }
    private void endFind() {
        if(finder.getVisibility()==View.VISIBLE) {
            term.setText(""); finder.setVisibility(View.GONE); dismissKeyboard();
        }
    }
    private void go(String raw) {
        String url=Navigation.destination(raw,engine,true);
        if(url==null) {toast("Enter an HTTPS address or a search phrase.");return;}
        dismissKeyboard(); endFind();
        if(tab.page==null) tab.page=createPage(tab);
        tab.error=""; tab.progress=0; tab.url=url; tab.title=url;
        show(); tab.page.loadUrl(url);
    }
    private void newTab(String url) {
        if(tabs.size()>=TAB_LIMIT) { toast("Close a tab first. The limit is 16."); return; }
        Tab t=new Tab(); tabs.add(t); select(t);
        if(!url.isEmpty()) go(url);
    }
    private void select(Tab next) {
        dismissKeyboard(); endFind();
        if(tab!=null && tab.page!=null) tab.page.onPause();
        tab=next;
        if(tab.page!=null) tab.page.onResume();
        show();
    }
    private void close(Tab t) {
        if(Navigation.allowed(t.url)) { closed.addFirst(t.url); if(closed.size()>20)closed.removeLast(); }
        int i=tabs.indexOf(t); tabs.remove(t);
        if(tabs.isEmpty()) newTab("");
        else if(tab==t) select(tabs.get(Math.min(i,tabs.size()-1)));
        else update();
        if(t.page!=null) { t.page.destroy(); t.page=null; }
    }
    private void showTabs() {
        LinearLayout rows=layout(true);
        ScrollView scroll=new ScrollView(this); scroll.addView(rows);
        AlertDialog box=new AlertDialog.Builder(this).setTitle("Tabs").setView(scroll)
                .setPositiveButton("New tab",(d,i)->newTab("")).setNegativeButton("Done",null).create();
        for(Tab t:tabs) {
            LinearLayout row=layout(false);
            if(t==tab)row.setBackgroundColor(FIELD);
            TextView label=text(t.title,16,INK); label.setGravity(Gravity.CENTER_VERTICAL);
            label.setPadding(dp(21),0,dp(6),0);
            label.setOnClickListener(v->{box.dismiss();select(t);}); row.addView(label,wide(56));
            row.addView(button(R.drawable.ic_x,"Close tab",()->{box.dismiss();close(t);}),dp(56),dp(56));
            rows.addView(row,FULL,FIT);
        }
        box.show();
    }
    private void reflectUrl() {
        address.setText(tab.url);
        address.setSelection(0);
        address.scrollTo(0,0);
    }
    private void active(View v,boolean on) { v.setEnabled(on); v.setAlpha(on?1f:.28f); }
    private void update() {
        if(!address.isFocused())reflectUrl();
        count.setText(Integer.toString(tabs.size()));
        active(back,tab.page!=null && tab.page.canGoBack());
        active(forward,tab.page!=null && tab.page.canGoForward());
        active(star,Navigation.allowed(tab.url) && tab.error.isEmpty());
        boolean saved=index(items("bookmarks"),tab.url)>=0;
        star.setColorFilter(saved?ACCENT:INK); star.setContentDescription(saved?"Remove bookmark":"Bookmark");
        boolean loading=tab.progress<100 && tab.error.isEmpty();
        active(reload,tab.page!=null || !tab.error.isEmpty());
        reload.setImageResource(loading?R.drawable.ic_x:R.drawable.ic_reload);
        reload.setContentDescription(loading?"Stop":"Reload");
        progress.setVisibility(loading?View.VISIBLE:View.INVISIBLE);
        progress.setProgress(tab.progress);
    }
    private void refresh() {
        if(!tab.error.isEmpty())go(tab.url);
        else if(tab.progress<100) { tab.page.stopLoading(); tab.progress=100; update(); }
        else tab.page.reload();
    }
    private void show() {
        stage.removeAllViews();
        if(tab.page==null && tab.error.isEmpty()) stage.addView(home(),FULL,FULL);
        else if(tab.error.isEmpty())stage.addView(tab.page,FULL,FULL);
        else {
            LinearLayout info=layout(true);
            info.addView(text("This page couldn’t open",21,INK));
            info.addView(text(tab.error,14,INK),FULL,dp(52));
            TextView retry=text("Try again",16,Color.WHITE); retry.setBackground(round(ACCENT,24));
            retry.setOnClickListener(v->refresh()); info.addView(retry,dp(144),dp(48));
            stage.addView(info,FULL,FULL);
        }
        update();
    }

    // Each site lives in a WebView. The toolbar and saved lists are native UI.
    @SuppressWarnings("SetJavaScriptEnabled")
    private WebView createPage(final Tab t) {
        WebView page=new WebView(this);
        WebView.setWebContentsDebuggingEnabled(false);
        WebSettings s=page.getSettings();
        s.setAllowFileAccess(false); s.setAllowContentAccess(false);
        s.setAllowFileAccessFromFileURLs(false); s.setAllowUniversalAccessFromFileURLs(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true);
        s.setGeolocationEnabled(false); s.setSafeBrowsingEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(true);
        s.setBuiltInZoomControls(true); s.setDisplayZoomControls(false);
        s.setUseWideViewPort(true); s.setLoadWithOverviewMode(true);
        s.setJavaScriptCanOpenWindowsAutomatically(false);
        CookieManager.getInstance().setAcceptThirdPartyCookies(page,false);
        page.setDownloadListener((u,ua,disposition,mime,size)->toast("Downloads are disabled in this build."));
        page.setFindListener((current,total,done)->{
            if(t==tab && done)matches.setText(total==0?"0":(current+1)+"/"+total);
        });
        page.setWebChromeClient(new WebChromeClient(){
            @Override public void onPermissionRequest(PermissionRequest request){request.deny();}
            @Override public void onProgressChanged(WebView view,int pct) {
                t.progress=pct;
                if(t==tab)update();
            }
            @Override public void onReceivedTitle(WebView view,String title) {
                if(title!=null && !title.trim().isEmpty()) t.title=title.substring(0,Math.min(160,title.length()));
            }
        });
        page.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView view,WebResourceRequest req){
                String url=req.getUrl().toString();
                if(!req.isForMainFrame()) return false;
                if(Navigation.allowed(url)) return false;
                if(t==tab)toast("Only HTTPS links can open here.");
                return true;
            }
            @Override public void onPageStarted(WebView view,String url,Bitmap icon) {
                if(!Navigation.allowed(url)) {
                    view.stopLoading(); fail(t,"Only HTTPS pages can open here.");return;
                }
                t.error=""; t.url=url; t.title=url; t.progress=0;
                if(t==tab){
                    if(stage.indexOfChild(view)<0)show(); else update();
                }
            }
            @Override public void doUpdateVisitedHistory(WebView view,String url,boolean reload){
                if(Navigation.allowed(url)) {t.url=url;if(t==tab)update();}
            }
            @Override public void onPageFinished(WebView view,String url){
                String current=view.getUrl();
                if(!t.error.isEmpty() || !Navigation.allowed(current) || !current.equals(url))return;
                t.url=current; t.progress=100;
                String title=view.getTitle();
                if(title!=null && !title.isEmpty())t.title=title.substring(0,Math.min(160,title.length()));
                addItem("history",t.title,t.url,300,true);
                if(t==tab)update();
            }
            @Override public void onReceivedError(WebView view,WebResourceRequest req,WebResourceError error) {
                if(req.isForMainFrame())fail(t,"Check the address and your connection.");
            }
            @Override public void onReceivedSslError(WebView view,SslErrorHandler handler,SslError error){
                handler.cancel();
                if(error.getUrl().equals(t.url))fail(t,"The site certificate could not be verified.");
            }
            @Override public boolean onRenderProcessGone(WebView view,RenderProcessGoneDetail detail) {
                if(t.page==view){
                    if(t==tab)stage.removeView(view);
                    t.page=null; view.destroy();fail(t,"The page closed unexpectedly.");
                }
                return true;
            }
        });
        page.setOnLongClickListener(v->{
            WebView.HitTestResult hit=page.getHitTestResult();
            if(hit==null || (hit.getType()!=WebView.HitTestResult.SRC_ANCHOR_TYPE &&
                    hit.getType()!=WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE) || !Navigation.allowed(hit.getExtra()))return false;
            new AlertDialog.Builder(this).setMessage(hit.getExtra()).setPositiveButton("Open in new tab",
                    (d,i)->newTab(hit.getExtra())).setNegativeButton("Cancel",null).show();
            return true;
        });
        return page;
    }
    private void fail(Tab t,String message){
        t.error=message; t.progress=100;
        if(t==tab){ endFind(); show(); }
    }

    private View home() {
        Sky sky=new Sky(this,theme);
        int color=theme==2 ? 0xfff5f5ff : theme==1 ? 0xff123e4a : INK;
        ScrollView scroll=new ScrollView(this); scroll.setFillViewport(true);
        LinearLayout stack=layout(true); stack.setPadding(dp(12),dp(14),dp(12),dp(34));
        scroll.addView(stack,FULL,FIT);
        stack.addView(new Space(this),new LinearLayout.LayoutParams(FULL,0,3));
        LinearLayout brand=layout(false);
        ImageView logo=new ImageView(this); logo.setImageResource(R.drawable.orbit);
        brand.addView(logo,dp(57),dp(57));
        TextView word=text("Orbit",42,color); word.setTypeface(Typeface.DEFAULT_BOLD);
        word.setLetterSpacing(-.055f); word.setPadding(dp(6),0,dp(6),0);
        brand.addView(word); stack.addView(brand,FULL,dp(64));
        stack.addView(new Space(this),FULL,dp(22));
        LinearLayout search=layout(false); search.setBackground(round(Color.WHITE,30)); search.setElevation(dp(4));
        search.setPadding(dp(13),0,dp(8),0);
        ImageView glass=new ImageView(this); glass.setImageResource(R.drawable.ic_search); glass.setColorFilter(0xff646e88);
        search.addView(glass,dp(20),dp(20));
        EditText query=field("Search "+Navigation.ENGINES[engine]+" or type a URL",false);
        query.setBackgroundColor(0); query.setPadding(dp(9),0,dp(4),0);
        query.setTextSize(14); query.setContentDescription("Search");
        query.setOnEditorActionListener((v,a,e)->{if(!enter(a,e))return false;go(v.getText().toString());return true;});
        search.addView(query,wide(52));
        ImageButton submit=button(R.drawable.ic_forward,"Go",()->go(query.getText().toString()));
        submit.setBackground(round(ACCENT,24)); submit.setColorFilter(Color.WHITE);
        search.addView(submit,dp(38),dp(38));
        stack.addView(search,FULL,dp(56)); stack.addView(new Space(this),FULL,dp(22));
        JSONArray shortcuts=items("shortcuts");
        int n=shortcuts.length();
        LinearLayout row=null;
        for(int i=0;i<n+(n<7?1:0);i++) {
            if(i%5==0){row=layout(false);stack.addView(row,FULL,dp(83));}
            boolean add=i==n;
            String title=add?"Add":shortcuts.optJSONObject(i).optString("name");
            String url=add?"":shortcuts.optJSONObject(i).optString("url");
            LinearLayout link=layout(true);
            String mark=add?"+":title.substring(0,1).toUpperCase(Locale.ROOT);
            int badge=add?ACCENT:INK;
            if(title.equals("YouTube")){mark="▶";badge=0xffff2142;}
            if(title.equals("GitHub"))mark="GH";
            if(title.equals("Reddit")){mark="r/";badge=0xffff4900;}
            TextView icon=text(mark,add?26:18,badge); icon.setBackground(round(Color.WHITE,25)); icon.setElevation(dp(3));
            link.addView(icon,dp(46),dp(46)); link.addView(text(title,11,color),FULL,dp(29));
            action(link,add?"Add shortcut":title,()->{ if(add)addShortcut();else go(url); });
            if(!add)link.setOnLongClickListener(v->{
                new AlertDialog.Builder(this).setMessage("Remove "+title+" from your home screen?")
                        .setPositiveButton("Remove",(d,j)->{ removeItem("shortcuts",url);show(); })
                        .setNegativeButton("Cancel",null).show();
                return true;
            });
            row.addView(link,wide(82));
        }
        stack.addView(new Space(this),new LinearLayout.LayoutParams(FULL,0,6));
        TextView edit=text("Customize",14,Color.WHITE); edit.setBackground(round(0xd622284d,24));
        edit.setOnClickListener(v->settings());
        stack.addView(edit,dp(130),dp(44));
        sky.addView(scroll,FULL,FULL);
        return sky;
    }

    private JSONArray items(String key) {
        try { return new JSONArray(prefs.getString(key,"[]")); }
        catch(JSONException bad){return new JSONArray();}
    }
    private int index(JSONArray list,String url) {
        for(int i=0;i<list.length();i++) if(url.equals(list.optJSONObject(i).optString("url")))return i;
        return -1;
    }
    private void putList(String key,JSONArray list) {
        prefs.edit().putString(key,list.toString()).apply();
    }
    private void removeItem(String key,String url) {
        JSONArray list=items(key); int i=index(list,url);
        if(i>=0){list.remove(i);putList(key,list);}
    }
    private void addItem(String key,String title,String url,int max,boolean first) {
        if(!Navigation.allowed(url))return;
        JSONArray list=items(key),result=new JSONArray(); int j=index(list,url);
        if(j>=0)list.remove(j);
        try {
            JSONObject entry=new JSONObject().put("name",title).put("url",url);
            if(first)result.put(entry);
            for(int i=0;i<Math.min(max-1,list.length());i++)result.put(list.get(i));
            if(!first)result.put(entry);
            putList(key,result);
        }catch(JSONException invalid){toast("Could not save that address.");}
    }
    private void addShortcut() {
        LinearLayout form=layout(true); form.setPadding(dp(20),dp(14),dp(20),0);
        EditText name=field("Name",false), site=field("example.com",true);
        form.addView(name,FULL,dp(48)); form.addView(new Space(this),FULL,dp(10)); form.addView(site,FULL,dp(48));
        AlertDialog box=new AlertDialog.Builder(this).setTitle("Add shortcut").setView(form)
                .setPositiveButton("Save",null).setNegativeButton("Cancel",null).show();
        box.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            String title=name.getText().toString().trim();
            String url=Navigation.destination(site.getText().toString(),engine,false);
            if(title.isEmpty() || title.length()>30) {name.setError("Use 1 to 30 characters.");return;}
            if(url==null) {site.setError("Use an HTTPS site.");return;}
            addItem("shortcuts",title,url,7,false); box.dismiss(); show();
        });
    }
    private void bookmark() {
        if(index(items("bookmarks"),tab.url)<0) {
            addItem("bookmarks",tab.title,tab.url,500,true); toast("Bookmark saved");
        } else {removeItem("bookmarks",tab.url);toast("Bookmark removed");}
        update();
    }
    private void library(String key,String title) {
        JSONArray list=items(key);
        if(list.length()==0){toast("No "+title.toLowerCase(Locale.ROOT)+" yet.");return;}
        String[] labels=new String[list.length()];
        for(int i=0;i<list.length();i++) {
            JSONObject item=list.optJSONObject(i);
            labels[i]=item.optString("name")+"  ·  "+android.net.Uri.parse(item.optString("url")).getHost();
        }
        AlertDialog.Builder builder=new AlertDialog.Builder(this).setTitle(title)
                .setItems(labels,(d,i)->go(list.optJSONObject(i).optString("url"))).setNegativeButton("Done",null);
        if(key.equals("history"))builder.setNeutralButton("Clear history",(d,i)->new AlertDialog.Builder(this)
                .setMessage("Clear the recent page list and closed tabs? Cookies and open tabs will stay.")
                .setPositiveButton("Clear",(box,n)->{closed.clear(); putList("history",new JSONArray());})
                .setNegativeButton("Cancel",null).show());
        AlertDialog dialog=builder.show();
        dialog.getListView().setOnItemLongClickListener((parent,v,i,id)->{
            dialog.dismiss();removeItem(key,list.optJSONObject(i).optString("url"));update();toast("Removed");return true;
        });
    }
    private void menu() {
        new AlertDialog.Builder(this).setTitle("Orbit").setItems(new String[]{"Bookmarks","History","Find in page",
            "Reopen closed tab","Customize","About Orbit"},(d,i)->{
            switch(i) {
                case 0: library("bookmarks","Bookmarks"); break;
                case 1: library("history","History"); break;
                case 2:
                    if(tab.page==null || !tab.error.isEmpty()) {toast("Open a page first.");break;}
                    finder.setVisibility(View.VISIBLE); term.requestFocus();
                    term.post(()->getSystemService(InputMethodManager.class).showSoftInput(term,InputMethodManager.SHOW_IMPLICIT)); break;
                case 3:
                    if(closed.isEmpty())toast("No closed tabs.");
                    else if(tabs.size()>=TAB_LIMIT)toast("Close a tab first.");
                    else newTab(closed.removeFirst()); break;
                case 4: settings(); break;
                case 5: new AlertDialog.Builder(this).setTitle("Orbit 1.0.0")
                    .setMessage("An experimental browser using Android System WebView. Use public HTTPS pages. Downloads and site permissions are disabled. Orbit saves bookmarks, recent pages, cookies and preferences locally. Keep WebView updated.")
                    .setPositiveButton("OK",null).show();break;
            }
        }).show();
    }
    private void settings() {
        new AlertDialog.Builder(this).setTitle("Customize Orbit")
            .setItems(new String[]{"Theme  ·  "+Sky.THEMES[theme],"Search  ·  "+Navigation.ENGINES[engine],
                "Clear cookies and web storage"},(d,i)->{
            if(i<2) {
                boolean colors=i==0;
                new AlertDialog.Builder(this).setTitle(colors?"Theme":"Search engine")
                    .setSingleChoiceItems(colors?Sky.THEMES:Navigation.ENGINES,colors?theme:engine,(box,j)->{
                        if(colors)theme=j;else engine=j;
                        prefs.edit().putInt("theme",theme).putInt("engine",engine).apply();
                        box.dismiss(); if(tab.page==null)show();
                    }).show();
            } else {
                new AlertDialog.Builder(this).setMessage("Close all tabs, clear cookies and web storage, and sign out of sites?")
                    .setPositiveButton("Clear",(box,n)->{
                        ArrayList<Tab> old=new ArrayList<>(tabs);
                        tabs.clear();newTab("");
                        for(Tab t:old)if(t.page!=null)t.page.destroy();
                        closed.clear();
                        WebStorage.getInstance().deleteAllData();
                        CookieManager.getInstance().removeAllCookies(done->CookieManager.getInstance().flush());
                    }).setNegativeButton("Cancel",null).show();
            }
        }).show();
    }
    @Override public void onBackPressed() {
        if(finder.getVisibility()==View.VISIBLE)endFind();
        else if(address.isFocused())dismissKeyboard();
        else if(tab.page!=null && tab.page.canGoBack())tab.page.goBack();
        else if(tabs.size()>1 || tab.page!=null)close(tab);
        else super.onBackPressed();
    }
    @Override protected void onPause() {
        if(tab!=null && tab.page!=null)tab.page.onPause();
        CookieManager.getInstance().flush();super.onPause();
    }
    @Override protected void onResume() {
        super.onResume();if(tab!=null && tab.page!=null)tab.page.onResume();
    }
    @Override protected void onDestroy() {
        if(stage!=null)stage.removeAllViews();
        for(Tab t:tabs)if(t.page!=null)t.page.destroy();
        super.onDestroy();
    }
}
