package la.sevenviewer.tv;

import android.app.*;
import android.text.TextUtils;
import android.graphics.*;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.webkit.*;
import android.widget.*;

public class MainActivity extends Activity {
    private Recent recent;
    private String host;
    private android.content.SharedPreferences prefs;
    private int generation;
    private boolean resetHistory;
    private FrameLayout root;
    private WebView web;
    private PageCover cover;
    private Branding branding;
    private View pointer, video;
    private WebChromeClient.CustomViewCallback callback;
    private boolean mouse = false;
    private String navigation;
    private float x, y;
    private long lastBack;
    private final Runnable hide = () -> pointer.setVisibility(View.INVISIBLE);

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);
        setContentView(root);
        web = new WebView(this);
        root.addView(web);
        cover=new PageCover(root,web);
        recent=new Recent(this,web);
        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        try (java.io.InputStream in = getAssets().open("player.js");
             java.util.Scanner reader = new java.util.Scanner(in, "UTF-8")) {
            if (androidx.webkit.WebViewFeature.isFeatureSupported("DOCUMENT_START_SCRIPT")) {
                androidx.webkit.WebViewCompat.addDocumentStartJavaScript(web, reader.useDelimiter("\\A").next(),
                    java.util.Collections.singleton("https://embed.vidrift.net"));
                android.util.Log.i("SevenTV", "Player controls enabled");
            }
        } catch (Exception | LinkageError ex) { android.util.Log.w("SevenTV","Player controls unavailable",ex); }
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setSupportMultipleWindows(true);
        settings.setUseWideViewPort(true);
        settings.setLoadWithOverviewMode(true);
        try (java.io.InputStream in = getAssets().open("navigation.js");
             java.util.Scanner reader = new java.util.Scanner(in, "UTF-8")) {
            navigation = reader.useDelimiter("\\A").next();
        } catch (java.io.IOException ex) { throw new IllegalStateException(ex); }
        web.setWebViewClient(new WebViewClient() {
            @Override public void onPageStarted(WebView view,String url,Bitmap icon){
                if(allowed(Uri.parse(url)))cover.begin(url);
            }
            @Override public void onPageCommitVisible(WebView view,String url){cover.ready(url);}
            @Override public void onPageFinished(WebView view, String url) {
                cover.ready(url);
                if(allowed(Uri.parse(url))) recent.loaded(url);
                if(resetHistory && allowed(Uri.parse(url))) { view.clearHistory(); resetHistory=false; }
                if (!mouse && allowed(Uri.parse(url))) view.evaluateJavascript(navigation, null);
            }
            @Override public boolean shouldOverrideUrlLoading(WebView v, String url) {
                return !allowed(Uri.parse(url));
            }
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest request) {
                return request.isForMainFrame() && !allowed(request.getUrl());
            }
            @Override public void onReceivedError(WebView v, int code, String description, String url) {
                cover.clear();
                if (!isFinishing()) new AlertDialog.Builder(MainActivity.this)
                    .setTitle("Couldn’t open 7Movies").setMessage(description)
                    .setPositiveButton("Retry", (dialog, id) -> cover.load(home()))
                    .setNeutralButton("Change site", (dialog,id)->refreshSites(false))
                    .setNegativeButton("Exit", (dialog, id) -> finish()).show();
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override public boolean onConsoleMessage(ConsoleMessage msg) {
                if (msg.message().startsWith("SevenTV ")) android.util.Log.i("SevenTV", msg.message());
                return true;
            }
            @Override public void onShowCustomView(View view, CustomViewCallback cb) {
                if (video != null) { cb.onCustomViewHidden(); return; }
                video = view;
                callback = cb;
                root.addView(video);
                web.setVisibility(View.INVISIBLE);
                pointer.bringToFront();
                video.requestFocus();
                getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            }
            @Override public void onHideCustomView() { closeVideo(); }
        });
        pointer = new View(this) {
            private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override protected void onDraw(Canvas c) {
                float r = getWidth()/2f;
                paint.setColor(Color.BLACK);
                c.drawCircle(r,r,r,paint);
                paint.setColor(0xff55e3bc);
                c.drawCircle(r,r,r*.8f,paint);
                paint.setColor(Color.BLACK);
                c.drawCircle(r,r,r*.32f,paint);
            }
        };
        pointer.setVisibility(View.INVISIBLE);
        int size = (int)(18 * getResources().getDisplayMetrics().density);
        root.addView(pointer, size, size);
        root.post(() -> { x = root.getWidth()/2f; y = root.getHeight()/2f; });
        branding=new Branding(this);
        prefs=getSharedPreferences("directory",MODE_PRIVATE);
        if(recent.any()){
            new AlertDialog.Builder(this).setTitle("Continue watching")
                .setMessage(recent.latest())
                .setPositiveButton("Resume",(d,i)->recent.resume(this::resumeWatch))
                .setNegativeButton("Browse",(d,i)->refreshSites(true))
                .setOnCancelListener(d->refreshSites(true)).show();
        }else refreshSites(true);
    }

    private String home() { return "https://" + host + "/"; }

    private void refreshSites(boolean startup) {
        if(startup) loadingSites=true;
        final int request = ++generation;
        Dialog loading = new Dialog(this, android.R.style.Theme_Material_Dialog_NoActionBar);
        loading.setOnCancelListener(d -> { generation++; if(startup) finish(); });
        PageCover.showLoading(loading);
        new Thread(() -> {
            java.util.List<String> found = null;
            try { found = Directory.fetch(); }
            catch (Exception | LinkageError ex) { android.util.Log.w("SevenTV","Directory unavailable",ex); }
            final java.util.List<String> live = found;
            runOnUiThread(() -> {
                if (isDestroyed() || isFinishing() || request != generation) return;
                loading.dismiss();
                if (live != null) prefs.edit().putString("sites",TextUtils.join(",",live)).apply();
                java.util.List<String> sites = live != null ? live :
                    java.util.Arrays.asList(prefs.getString("sites","7movies.la").split(","));
                String saved = prefs.getString("preferred","");
                if (startup && sites.contains(saved)) openSite(saved);
                else chooseSite(sites, startup, live == null, saved);
                if(startup){loadingSites=false;if(started) updates.start();}
            });
        }).start();
    }

    private int dp(int n) { return Math.round(n*getResources().getDisplayMetrics().density); }

    private TextView label(String text, int size, int color) {
        TextView v = new TextView(this);
        v.setText(text);
        v.setTextSize(size);
        v.setTextColor(color);
        return v;
    }

    private void chooseSite(java.util.List<String> sites, boolean startup, boolean offline, String saved) {
        Dialog dialog = new Dialog(this, android.R.style.Theme_Material_Dialog_NoActionBar);
        ScrollView scroll = new ScrollView(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(26),dp(20),dp(26),dp(18));
        box.setBackgroundColor(0xff101722);
        scroll.addView(box);
        int mint = 0xff55e3bc;
        box.addView(label("7MOVIES    /    7movies.fyi",13,mint));
        TextView title=label("Choose a site",27,Color.WHITE);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setPadding(0,dp(4),0,dp(10));
        box.addView(title);
        if(offline || (!saved.isEmpty() && !sites.contains(saved))) {
            box.addView(label(offline ? "Directory unavailable. Using fallback links." :
                "Your saved site is no longer listed.",14,0xffffce84));
        }
        CheckBox remember=new CheckBox(this);
        remember.setText("Remember my choice");
        remember.setTextColor(Color.WHITE);
        remember.setTextSize(17);
        remember.setChecked(!saved.isEmpty());
        remember.setButtonTintList(android.content.res.ColorStateList.valueOf(mint));
        remember.setOnFocusChangeListener((v,f)->v.setBackgroundColor(f?0xff335069:Color.TRANSPARENT));
        TextView initial=null;
        for(String site: sites) {
            TextView row=label(site+(site.equals(host)?"     • Current":""),19,Color.WHITE);
            branding.get("https://"+site+"/",(name,art)->{
                if(isDestroyed())return;
                Branding.apply(row,art,dp(30),false);
                if(name!=null && !name.equalsIgnoreCase(site))row.setText(name+"   ·   "+site+(site.equals(host)?"   • Current":""));
            });
            row.setSingleLine();
            row.setEllipsize(TextUtils.TruncateAt.END);
            row.setFocusable(true);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(16),0,dp(16),0);
            View.OnFocusChangeListener paint=(v,f)->{
                android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable();
                bg.setCornerRadius(dp(9));
                bg.setColor(f?mint:0xff222f40);
                row.setBackground(bg);
                row.setTextColor(f?0xff081b20:Color.WHITE);
            };
            paint.onFocusChange(row,false);
            row.setOnFocusChangeListener(paint);
            row.setOnClickListener(v->{
                prefs.edit().putString("preferred",remember.isChecked()?site:"").apply();
                dialog.dismiss();
                openSite(site);
            });
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(46));
            lp.bottomMargin=dp(6);
            box.addView(row,lp);
            if(initial==null || site.equals(host)) initial=row;
        }
        box.addView(remember,new LinearLayout.LayoutParams(-1,dp(42)));
        box.addView(label("Press Menu to change sites anytime.",14,0xffacbbcf));
        dialog.setContentView(scroll);
        dialog.setOnCancelListener(d->{if(startup) finish();});
        dialog.show();
        dialog.getWindow().setLayout(dp(420),WindowManager.LayoutParams.WRAP_CONTENT);
        if(initial!=null) initial.requestFocusFromTouch();
    }

    private void openSite(String site) {
        closeVideo();
        web.stopLoading();
        host=site;
        resetHistory=true;
        web.requestFocus();
        cover.load(home());
    }

    private boolean allowed(Uri uri) {
        String host = uri.getHost();
        return "https".equals(uri.getScheme()) && host != null &&
            this.host!=null && (host.equals(this.host) || host.endsWith("."+this.host));
    }

    private void closeVideo() {
        if (video == null) return;
        root.removeView(video);
        video = null;
        web.setVisibility(View.VISIBLE);
        web.requestFocus();
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        callback.onCustomViewHidden();
        callback = null;
    }

    private void showPointer() {
        pointer.setX(x - pointer.getWidth()/2f);
        pointer.setY(y - pointer.getHeight()/2f);
        pointer.setVisibility(View.VISIBLE);
        pointer.removeCallbacks(hide);
        pointer.postDelayed(hide, 3000);
    }

    private void tap() {
        View target = video == null ? web : video;
        long now = SystemClock.uptimeMillis();
        for (int action : new int[]{MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP}) {
            MotionEvent event = MotionEvent.obtain(now, now, action, x, y, 0);
            event.setSource(InputDevice.SOURCE_TOUCHSCREEN);
            target.dispatchTouchEvent(event);
            event.recycle();
        }
    }

    private void resumeWatch(String url,int seconds){
        Uri uri=Uri.parse(url);
        if(!"https".equals(uri.getScheme()) || uri.getHost()==null || uri.getUserInfo()!=null) return;
        closeVideo();web.stopLoading();
        resetHistory=true;host=uri.getHost();
        recent.request(url,seconds);
        cover.load(url);
    }

    private void menu() {
        String[] items = {"Change site", "Continue watching", mouse ? "Use directional focus" : "Use pointer", "Home", "Reload", "Exit", "Skip intro", "Unmute player"};
        new AlertDialog.Builder(this).setTitle("7Movies").setItems(items, (dialog, index) -> {
            if(index==0) { refreshSites(false); return; }
            if(index==1){recent.show(this::resumeWatch,()->{});return;}
            int i=index-2;
            if (i >= 4) {
                String command = i == 4 ? "seven-skip" : "seven-sound";
                web.evaluateJavascript("document.querySelectorAll('iframe').forEach(f=>f.contentWindow.postMessage('" + command + "','https://embed.vidrift.net'))", null);
            } else if (i == 0) {
                mouse = !mouse;
                if (mouse) {
                    web.evaluateJavascript("if(window.tvNavOff) window.tvNavOff()", null);
                    showPointer();
                } else {
                    hide.run();
                    web.evaluateJavascript(navigation, null);
                }
            } else {
                closeVideo();
                if (i == 1) cover.load(home());
                if (i == 2) web.reload();
                if (i == 3) finish();
            }
        }).show();
    }

    @Override public boolean dispatchKeyEvent(KeyEvent e) {
        int key = e.getKeyCode();
        boolean down = e.getAction() == KeyEvent.ACTION_DOWN;
        if (key == KeyEvent.KEYCODE_MENU) {
            if (down && e.getRepeatCount() == 0) menu();
            return true;
        }
        if (mouse && (key == KeyEvent.KEYCODE_DPAD_CENTER || key == KeyEvent.KEYCODE_ENTER)) {
            if (down && e.getRepeatCount() == 0) { showPointer(); tap(); }
            return true;
        }
        if (mouse && key >= KeyEvent.KEYCODE_DPAD_UP && key <= KeyEvent.KEYCODE_DPAD_RIGHT) {
            if (!down) return true;
            float step = root.getWidth() * (e.getRepeatCount() > 5 ? .026f : .009f);
            if (key == KeyEvent.KEYCODE_DPAD_LEFT) x -= step;
            if (key == KeyEvent.KEYCODE_DPAD_RIGHT) x += step;
            if (key == KeyEvent.KEYCODE_DPAD_UP) y -= step;
            if (key == KeyEvent.KEYCODE_DPAD_DOWN) y += step;
            int h = root.getHeight();
            if (video == null && (y < 0 || y >= h)) web.scrollBy(0, (int)(y < 0 ? -step*3 : step*3));
            x = Math.max(0, Math.min(root.getWidth()-1, x));
            y = Math.max(0, Math.min(h-1, y));
            showPointer();
            return true;
        }
        return super.dispatchKeyEvent(e);
    }

    @Override public void onBackPressed() {
        if (video != null) closeVideo();
        else if (web.canGoBack()) web.goBack();
        else if (SystemClock.elapsedRealtime() - lastBack < 2000) finish();
        else {
            lastBack = SystemClock.elapsedRealtime();
            Toast.makeText(this, "Press Back again to exit", Toast.LENGTH_SHORT).show();
        }
    }

    private boolean loadingSites, started;
    private final Updates updates=new Updates(this);
    @Override protected void onStart(){super.onStart();started=true;if(!loadingSites)updates.start();}
    @Override protected void onStop(){started=false;updates.stop();super.onStop();}
    @Override protected void onPause() { recent.stop();web.onPause(); super.onPause(); }
    @Override protected void onResume() { super.onResume(); updates.resume(); web.onResume();recent.start(); }
    @Override protected void onDestroy() {
        pointer.removeCallbacks(hide);
        closeVideo();
        root.removeView(web);
        web.destroy();
        super.onDestroy();
    }
}
