package app.tvsurf.browser;

import android.app.*;
import org.json.*;
import java.util.*;
import android.text.TextUtils;
import android.graphics.*;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.webkit.*;
import android.widget.*;

public class MainActivity extends Activity {

    private android.content.SharedPreferences prefs;

    private boolean resetHistory;
    private FrameLayout root;
    private WebView web;
    private PageCover cover;
    private Branding branding;
    private View pointer, video;
    private WebChromeClient.CustomViewCallback callback;
    private boolean mouse = false;
    private String navigation,remote;
    private String script(String file){
        try(java.util.Scanner reader=new java.util.Scanner(getAssets().open(file),"UTF-8")){
            return reader.useDelimiter("\\A").next();
        }catch(java.io.IOException ex){throw new IllegalStateException(ex);}
    }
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
        remote=script("remote.js");
        try {
            if (androidx.webkit.WebViewFeature.isFeatureSupported("DOCUMENT_START_SCRIPT")) {
                androidx.webkit.WebViewCompat.addDocumentStartJavaScript(web, script("player.js")+"\n"+remote,
                    java.util.Collections.singleton("https://embed.vidrift.net"));
                android.util.Log.i("TVSurf", "Player controls enabled");
            }
        } catch (Exception | LinkageError ex) { android.util.Log.w("TVSurf","Player controls unavailable",ex); }
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setSupportMultipleWindows(true);
        settings.setUseWideViewPort(true);
        settings.setLoadWithOverviewMode(true);
        navigation=script("navigation.js");
        web.setWebViewClient(new WebViewClient() {
            @Override public void onPageStarted(WebView view,String url,Bitmap icon){
                if(allowed(Uri.parse(url)))cover.begin(url);
            }
            @Override public void onPageCommitVisible(WebView view,String url){cover.ready(url);}
            @Override public void onPageFinished(WebView view, String url) {
                cover.ready(url);
                if(!allowed(Uri.parse(url)) || !url.equals(web.getUrl())) return;
                recent.loaded(url);
                view.evaluateJavascript(remote,null);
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
                failed(url);
            }
            @Override public void onReceivedHttpError(WebView v,WebResourceRequest req,WebResourceResponse response){
                if(req.isForMainFrame() && response.getStatusCode()>=400)failed(req.getUrl().toString());
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override public boolean onConsoleMessage(ConsoleMessage msg) {
                if (msg.message().startsWith("TVSurf ")) android.util.Log.i("TVSurf", msg.message());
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
        prefs=getSharedPreferences("library",MODE_PRIVATE);
        try{
            JSONArray data=new JSONArray(prefs.getString("sites","[]"));
            for(int i=0;i<data.length();i++) library.add(new Site(data.getJSONObject(i)));
        }catch(JSONException e){Toast.makeText(this,"Could not read saved sites",Toast.LENGTH_LONG).show();}
        home();
    }
    private final ArrayList<Site> library=new ArrayList<>();
    private Site active;
    private Recent recent;
    private View shelf;
    private boolean browsing;
    private static final int MINT=0xff56efcf, PALE=0xffb0c4dd;

    private void save(){
        JSONArray data=new JSONArray();
        try{for(Site site:library)data.put(site.json());}
        catch(JSONException e){throw new IllegalStateException(e);}
        prefs.edit().putString("sites",data.toString()).apply();
    }

    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private LinearLayout column(){
        LinearLayout layout=new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }
    private LinearLayout line(){
        LinearLayout layout=new LinearLayout(this);
        layout.setGravity(Gravity.CENTER_VERTICAL);
        return layout;
    }
    private TextView text(String value,int size,int color){
        TextView v=new TextView(this);
        v.setText(value);v.setTextSize(size);v.setTextColor(color);
        return v;
    }
    private TextView button(String title,Runnable action){
        TextView v=text(title,17,Color.WHITE);
        v.setTypeface(Typeface.DEFAULT_BOLD);
        v.setGravity(Gravity.CENTER);
        v.setPadding(dp(15),dp(7),dp(15),dp(7));
        v.setFocusable(true);
        v.setMaxLines(2);v.setEllipsize(TextUtils.TruncateAt.END);
        v.setOnClickListener(view->action.run());
        View.OnFocusChangeListener paint=(view,focus)->{
            android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable();
            bg.setColor(focus?MINT:0xff162839);
            bg.setCornerRadius(dp(10));
            bg.setStroke(dp(1),focus?MINT:0xff34495b);
            v.setBackground(bg);v.setTextColor(focus?0xff071e2c:Color.WHITE);
        };
        paint.onFocusChange(v,false);v.setOnFocusChangeListener(paint);
        return v;
    }
    private void cell(LinearLayout row,View view,int width,int height){
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(width),dp(height),width==0?1:0);
        lp.setMargins(0,dp(4),dp(8),dp(4));row.addView(view,lp);
    }
    private static final int DEEP=0xff07111c;
    private android.graphics.drawable.GradientDrawable panel(int color,int radius,int border){
        android.graphics.drawable.GradientDrawable g=new android.graphics.drawable.GradientDrawable();
        g.setColor(color);g.setCornerRadius(dp(radius));
        if(border!=0)g.setStroke(dp(1),border);
        return g;
    }
    private void icon(TextView label,String name,int ink,int size){
        label.setCompoundDrawables(new SurfArt(name,ink,dp(size)),null,null,null);
        label.setCompoundDrawablePadding(dp(8));
    }
    private void motion(View v,boolean focus){
        if(v.getParent() instanceof SurfMotion.Rail)((View)v.getParent()).postInvalidateOnAnimation();
        float scale=focus?1.03f:1;
        v.animate().scaleX(scale).scaleY(scale).setDuration(focus?300:150)
            .setInterpolator(new android.view.animation.OvershootInterpolator(focus?1.7f:0)).start();
    }
    private TextView action(String label,String mark,Runnable run){
        TextView b=button(label,run);
        b.setTextSize(16);
        b.setPadding(dp(17),0,dp(17),0);
        View.OnFocusChangeListener draw=(v,f)->{
            int fg=f?DEEP:Color.WHITE;
            b.setTextColor(fg);icon(b,mark,fg,17);
            b.setBackground(panel(f?Color.WHITE:0xc91b2b39,24,f?Color.WHITE:0x40ffffff));
            motion(b,f);
        };
        draw.onFocusChange(b,false);b.setOnFocusChangeListener(draw);
        return b;
    }
    private TextView siteTile(Site s,Runnable run){
        TextView tile=button(s==null?"Add site":s.name,run);
        tile.setTextSize(s==null?17:23);tile.setLetterSpacing(-.025f);
        if(s==null){
            tile.setCompoundDrawables(null,new SurfArt("add",Color.WHITE,dp(25)),null,null);
            tile.setCompoundDrawablePadding(dp(5));
            tile.setPadding(dp(10),dp(21),dp(10),dp(10));
        }
        View.OnFocusChangeListener draw=(v,f)->{
            android.graphics.drawable.GradientDrawable g;
            if(s==null){
                g=panel(f?0xff193d49:0xff101d29,14,0);
                if(!f)g.setStroke(dp(1),0xff597181,dp(5),dp(4));
            }else{
                int[][] colors={{0xff076d8d,0xff073356},{0xff6c46bc,0xff242358},{0xffba4954,0xff642439},{0xff007e75,0xff003b49},{0xff426acc,0xff162968}};
                int[] pair=colors[Math.max(0,library.indexOf(s))%colors.length];
                g=new WaveTile(pair,dp(14));
                if(tile.getTag() instanceof Bitmap)((WaveTile)g).setImage((Bitmap)tile.getTag());
                g.setCornerRadius(dp(14));g.setStroke(dp(1),0x44ffffff);
            }
            if(f)g.setStroke(dp(2),Color.WHITE);
            tile.setBackground(g);motion(tile,f);
            tile.animate().translationY(f?-dp(4):0).setDuration(280).start();
            if(g instanceof WaveTile)((WaveTile)g).flow(f);
        };
        tile.setOnFocusChangeListener(draw);draw.onFocusChange(tile,false);
        return tile;
    }
    private void home(){
        closeVideo();hide.run();mouse=false;
        if(browsing){web.stopLoading();web.loadUrl("about:blank");}
        cover.clear();browsing=false;web.setVisibility(View.GONE);
        if(shelf!=null)root.removeView(shelf);
        FrameLayout scene=new FrameLayout(this);
        shelf=scene;
        ImageView sea=new ImageView(this);
        sea.setImageResource(R.drawable.swell);
        sea.setScaleType(ImageView.ScaleType.CENTER_CROP);
        scene.addView(sea);
        View shade=new View(this);
        shade.setBackground(new android.graphics.drawable.GradientDrawable(
            android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{0x55030b15,0x00040b14,0x22040b14,0xe0050d16,0xff050d16}));
        View tint=new View(this);
        scene.addView(tint);
        scene.addView(shade);
        scene.addView(new SurfMotion.Spray(this));
        LinearLayout page=column();
        page.setPadding(dp(48),dp(22),dp(48),dp(22));
        page.setClipChildren(false);page.setClipToPadding(false);
        scene.addView(page);
        LinearLayout bar=line();bar.setClipChildren(false);
        TextView brand=text("TVSurf",24,Color.WHITE);
        brand.setTypeface(Typeface.DEFAULT_BOLD);brand.setLetterSpacing(-.045f);
        brand.setGravity(Gravity.CENTER_VERTICAL);icon(brand,"wave",MINT,32);
        cell(bar,brand,0,40);
        TextView watch=action(recent.any()?"Continue watching":"History","history",this::history);
        bar.addView(watch,new LinearLayout.LayoutParams(-2,dp(38)));
        TextClock clock=new TextClock(this);clock.setTextSize(16);clock.setTextColor(Color.WHITE);
        clock.setPadding(dp(21),0,0,0);bar.addView(clock);
        page.addView(bar);
        boolean empty=library.isEmpty();
        if(!empty && !library.contains(active))active=library.get(0);
        TextView title=text("",47,Color.WHITE);
        title.setTypeface(Typeface.DEFAULT_BOLD);title.setLetterSpacing(-.045f);title.setSingleLine();
        title.setEllipsize(TextUtils.TruncateAt.END);
        TextView detail=text("",17,0xffd0e0ea);detail.setSingleLine();detail.setEllipsize(TextUtils.TruncateAt.END);
        detail.setGravity(Gravity.CENTER_VERTICAL);
        title.setMaxWidth(dp(475));
        Runnable update=()->{
            title.setText(empty?"Your first site":active.name);
            if(empty)detail.setText("Save a website to open it here with your remote.");
            else{
                int[] tones={0x00000000,0x777446cc,0x70c54350,0x5901b997,0x773560c4};
                int color=tones[library.indexOf(active)%tones.length];
                android.graphics.drawable.GradientDrawable glow=new android.graphics.drawable.GradientDrawable(
                    android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT,new int[]{color,0});
                glow.setGradientType(android.graphics.drawable.GradientDrawable.RADIAL_GRADIENT);
                glow.setGradientCenter(.1f,.4f);glow.setGradientRadius(dp(515));
                tint.setBackground(glow);tint.setAlpha(0);tint.animate().alpha(1).setDuration(380).start();
                Site selected=active;
                Branding.apply(title,null,0,false);
                branding.get(selected.primary,(name,image)->{
                    if(active==selected && shelf==scene && image!=null && image.getWidth()<image.getHeight()*1.33f)Branding.apply(title,image,dp(49),false);
                });
                icon(detail,"web",0xffb7d4e2,17);
                String address=active.preferred.isEmpty()?active.primary:active.preferred;
                detail.setText(Uri.parse(address).getHost());
            }
        };
        update.run();
        page.addView(new View(this),new LinearLayout.LayoutParams(-1,0,1));
        page.addView(title,new LinearLayout.LayoutParams(dp(490),dp(62)));
        page.addView(detail,new LinearLayout.LayoutParams(dp(470),dp(28)));
        LinearLayout actions=new SurfMotion.Rail(this,28);actions.setClipChildren(false);actions.setClipToPadding(false);
        actions.setPadding(0,dp(18),0,dp(4));
        TextView launch=empty?action("Add site","add",()->edit(null)):action("Open site","play",()->servers(active,false));
        launch.setId(View.generateViewId());
        cell(actions,launch,145,44);
        if(!empty){
            cell(actions,action("Servers","servers",()->servers(active,true)),134,44);
            cell(actions,action("Edit","edit",()->edit(active)),100,44);
        }
        page.addView(actions);
        page.addView(new View(this),new LinearLayout.LayoutParams(-1,0,1));
        if(!empty){
            TextView heading=text("My sites",21,Color.WHITE);
            heading.setTypeface(Typeface.DEFAULT_BOLD);heading.setLetterSpacing(-.025f);
            page.addView(heading);
            HorizontalScrollView strip=new HorizontalScrollView(this);
            strip.setHorizontalScrollBarEnabled(false);strip.setClipToPadding(false);
            LinearLayout row=new SurfMotion.Rail(this,17);row.setClipChildren(false);row.setClipToPadding(false);
            row.setPadding(dp(6),dp(11),dp(6),dp(12));
            int width=Math.round(getResources().getDisplayMetrics().widthPixels/getResources().getDisplayMetrics().density);
            int tileWidth=library.size()>=4?Math.max(140,(width-102)/5-8):185;
            for(Site site:library){
                TextView tile=siteTile(site,()->servers(site,false));
                tile.setId(View.generateViewId());
                if(active==site)launch.setNextFocusDownId(tile.getId());
                tile.setNextFocusUpId(launch.getId());
                if(tileWidth<185)tile.setTextSize(20);
                String requested=site.primary;
                branding.get(requested,(name,image)->{
                    if(isDestroyed() || !library.contains(site) || !requested.equals(site.primary))return;
                    if(site.autoName && name!=null && !name.equals(site.name)){
                        site.name=name;save();
                    }
                    if(shelf!=scene)return;
                    if(active==site)title.setText(site.name);
                    tile.setText(site.name);
                    if(image!=null){
                        tile.setContentDescription(site.name);
                        tile.setText("");
                        tile.setTag(image);
                        ((WaveTile)tile.getBackground()).setImage(image);
                    }
                });
                if(site==active)tile.post(()->tile.requestRectangleOnScreen(new Rect(0,0,tile.getWidth(),tile.getHeight()),true));
                View.OnFocusChangeListener original=tile.getOnFocusChangeListener();
                tile.setOnFocusChangeListener((v,f)->{
                    original.onFocusChange(v,f);
                    if(f){
                        if(v.getId()==View.NO_ID)v.setId(View.generateViewId());
                        launch.setNextFocusDownId(v.getId());
                    }
                    if(f && active!=site){
                        int sign=library.indexOf(site)>library.indexOf(active)?1:-1;
                        active=site;update.run();
                        SurfMotion.reveal(title,0,sign*dp(47),0);
                        SurfMotion.reveal(detail,42,sign*dp(32),0);
                    }
                });
                cell(row,tile,tileWidth,96);
            }
            cell(row,siteTile(null,()->edit(null)),tileWidth,96);
            SurfMotion.stagger(row,library.indexOf(active),165,dp(40));
            strip.addView(row);
            LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-1,-2);
            params.leftMargin=-dp(6);
            page.addView(strip,params);
        }
        if(recent.any()){
            TextView last=button(recent.latest().replace("\n","    ·    "),()->recent.resume(this::resume));
            icon(last,"play",Color.WHITE,15);
            View.OnFocusChangeListener focus=last.getOnFocusChangeListener();
            last.setOnFocusChangeListener((v,f)->{focus.onFocusChange(v,f);icon(last,"play",f?DEEP:Color.WHITE,15);});
            last.setSingleLine();last.setEllipsize(TextUtils.TruncateAt.END);last.setGravity(Gravity.CENTER_VERTICAL);
            last.setTextSize(15);page.addView(last,new LinearLayout.LayoutParams(-1,dp(40)));
        }
        root.addView(scene);launch.requestFocusFromTouch();
        launch.post(()->{if(scene==shelf && !scene.hasFocus())launch.requestFocusFromTouch();});
        SurfMotion.reveal(bar,0,0,-dp(14));
        SurfMotion.reveal(title,25,-dp(30),0);
        SurfMotion.reveal(detail,80,-dp(22),0);
        SurfMotion.reveal(actions,130,0,dp(17));
    }
    private void sheet(Dialog dialog,View content,int width){
        dialog.setContentView(content);
        Window win=dialog.getWindow();
        win.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
        win.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);
        win.setDimAmount(.43f);
        win.setWindowAnimations(R.style.DrawerMotion);
        win.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        dialog.show();
        win.setLayout(dp(width),-1);
        content.setBackgroundColor(0xff091521);
        ViewGroup items=content instanceof ScrollView?(ViewGroup)((ScrollView)content).getChildAt(0):(ViewGroup)content;
        SurfMotion.stagger(items,0,65,dp(14));
    }
    private TextView heading(String title){
        TextView h=text(title,27,Color.WHITE);
        h.setTypeface(Typeface.DEFAULT_BOLD);h.setLetterSpacing(-.035f);
        h.setSingleLine();h.setEllipsize(TextUtils.TruncateAt.END);
        h.setPadding(0,0,0,dp(8));return h;
    }
    private void options(String[] labels,android.content.DialogInterface.OnClickListener choice){
        options("TVSurf",labels,choice);
    }
    private void options(String title,String[] labels,android.content.DialogInterface.OnClickListener choice){
        Dialog dialog=new Dialog(this,android.R.style.Theme_Material_Dialog_NoActionBar);
        ScrollView scroll=new ScrollView(this);
        LinearLayout box=column();scroll.addView(box);
        box.setPadding(dp(26),dp(28),dp(26),dp(24));
        TextView h=heading(title);icon(h,"wave",MINT,30);box.addView(h);
        for(int index=0;index<labels.length;index++){
            final int id=index;
            TextView item=button(labels[index],()->{dialog.dismiss();choice.onClick(dialog,id);});
            item.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(labels[index].contains("\n")?70:45));
            lp.topMargin=dp(7);box.addView(item,lp);
        }
        sheet(dialog,scroll,title.equals("TVSurf")?333:440);
        box.getChildAt(1).requestFocusFromTouch();
    }
    private EditText field(LinearLayout box,String label,String value,String hint,boolean url){
        TextView caption=text(label,14,PALE);
        caption.setPadding(0,dp(9),0,dp(5));box.addView(caption);
        EditText f=new EditText(this);
        f.setSingleLine(true);
        f.setTextSize(17);
        f.setHint(hint);f.setText(value);
        f.setTextSize(16);f.setTextColor(Color.WHITE);f.setHintTextColor(0xff889daf);
        f.setPadding(dp(13),0,dp(13),0);
        f.setBackground(panel(0xff122537,9,0xff34495b));
        f.setOnFocusChangeListener((v,focus)->{
            v.setBackground(panel(focus?0xff193748:0xff122537,9,focus?MINT:0xff34495b));
        });
        f.setInputType(android.text.InputType.TYPE_CLASS_TEXT | (url?android.text.InputType.TYPE_TEXT_VARIATION_URI:0));
        box.addView(f,new LinearLayout.LayoutParams(-1,dp(45)));
        return f;
    }
    private void edit(Site original){
        Site site=original==null?new Site():original;
        Dialog d=new Dialog(this,android.R.style.Theme_Material_Dialog_NoActionBar);
        ScrollView scroll=new ScrollView(this);
        LinearLayout box=column();
        box.setPadding(dp(26),dp(28),dp(26),dp(22));
        box.setBackgroundColor(0xff091521);
        scroll.addView(box);
        box.addView(heading(original==null?"Add a site":"Edit site"));
        EditText primary=field(box,"Website",site.primary,"example.com",true);
        EditText name=field(box,"Name  ·  optional",site.autoName?"":site.name,site.autoName?site.name:"Use website title",false);
        View.OnFocusChangeListener highlight=primary.getOnFocusChangeListener();
        primary.setOnFocusChangeListener((v,focus)->{
            highlight.onFocusChange(v,focus);
            if(focus)return;
            String raw=primary.getText().toString();
            name.setHint("Use website title");
            Branding.apply(name,null,0,false);
            try{
                String address=Directory.url(raw);
                name.setHint(Uri.parse(address).getHost());
                branding.get(address,(suggestion,image)->{
                    if(d.isShowing() && raw.equals(primary.getText().toString())){
                        if(suggestion!=null)name.setHint(suggestion);
                        Branding.apply(name,image,dp(24),false);
                    }
                });
            }catch(IllegalArgumentException ignored){}
        });
        EditText backups=field(box,"Fallback addresses  ·  optional",TextUtils.join(", ",site.manual),"Separate addresses with commas",true);
        EditText source=field(box,"Directory page  ·  optional",site.source,"Page listing alternate sites",true);
        source.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
        LinearLayout row=line();
        row.setPadding(0,dp(19),0,0);
        cell(row,button("Save",()->{
            String main,dir="";
            LinkedHashSet<String> more=new LinkedHashSet<>();
            try{main=Directory.url(primary.getText().toString());}
            catch(Exception e){primary.setError("Enter an HTTPS address");primary.requestFocus();return;}
            try{
                for(String value:backups.getText().toString().split("[,\\s]+"))
                    if(!value.isEmpty())more.add(Directory.url(value));
            }catch(Exception e){backups.setError("Check the backup addresses");backups.requestFocus();return;}
            try{
                if(source.length()>0) dir=Directory.url(source.getText().toString());
            }catch(Exception e){source.setError("Enter an HTTPS address");source.requestFocus();return;}
            more.remove(main);
            if(!dir.equals(site.source))site.cached.clear();
            site.primary=main;site.source=dir;site.manual=new ArrayList<>(more);
            site.name=name.getText().toString().trim();
            site.autoName=site.name.isEmpty();
            if(site.autoName) site.name=Uri.parse(main).getHost();
            if(!site.servers().contains(site.preferred))site.preferred="";
            if(original==null)library.add(site);
            active=site;save();d.dismiss();home();
        }),0,44);
        cell(row,button("Cancel",d::dismiss),0,44);
        if(original!=null) cell(row,button("Remove",()->new AlertDialog.Builder(this)
            .setMessage("Remove "+site.name+" from My sites?")
            .setNegativeButton("Cancel",null).setPositiveButton("Remove",(a,b)->{
                library.remove(site);active=null;save();d.dismiss();home();
            }).show()),0,44);
        box.addView(row);
        sheet(d,scroll,448);
        primary.requestFocusFromTouch();
        d.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
    }
    private void servers(Site site,boolean explicit){
        if(site.source.isEmpty()){select(site,explicit,false);return;}
        Dialog loading=new Dialog(this,android.R.style.Theme_Material_Dialog_NoActionBar);
        PageCover.showLoading(loading);
        new Thread(()->{
            List<String> result=null;
            try{result=Directory.fetch(site.source);}catch(Exception | LinkageError ignored){}
            final List<String> found=result;
            runOnUiThread(()->{
                if(isFinishing() || isDestroyed() || !loading.isShowing())return;
                loading.dismiss();
                if(found!=null){site.cached=found;save();}
                select(site,explicit,found==null);
            });
        }).start();
    }
    private void select(Site site,boolean explicit,boolean offline){
        List<String> urls=site.servers();
        if(!explicit && !offline && (urls.size()==1 || urls.contains(site.preferred))){
            open(site,urls.contains(site.preferred)?site.preferred:site.primary,0);return;
        }
        Dialog d=new Dialog(this,android.R.style.Theme_Material_Dialog_NoActionBar);
        LinearLayout box=column();
        box.setPadding(dp(28),dp(34),dp(28),dp(28));
        box.setBackgroundColor(0xff091521);
        TextView eyebrow=text(site.name,16,MINT);
        eyebrow.setSingleLine();eyebrow.setEllipsize(TextUtils.TruncateAt.END);box.addView(eyebrow);
        box.addView(heading("Choose a server"));
        if(offline)box.addView(text("Directory unavailable. Showing saved links.",15,PALE));
        CheckBox remember=new CheckBox(this);
        remember.setText("Remember for this site");
        remember.setChecked(urls.contains(site.preferred));
        remember.setTextSize(16);
        remember.setOnFocusChangeListener((v,f)->v.setBackgroundColor(f?0xff34495b:Color.TRANSPARENT));
        remember.setButtonTintList(android.content.res.ColorStateList.valueOf(MINT));
        box.addView(remember,new LinearLayout.LayoutParams(-1,dp(46)));
        ScrollView scroll=new ScrollView(this);
        LinearLayout links=column();links.setPadding(0,dp(10),0,0);scroll.addView(links);
        View first=null;
        for(String url:urls){
            String type=url.equals(site.primary)?"Primary":site.manual.contains(url)?"Fallback":"From directory";
            String address=url.substring(8);
            if(address.endsWith("/") && address.indexOf('/')==address.length()-1)address=address.substring(0,address.length()-1);
            TextView option=button("",()->{
                site.preferred=remember.isChecked()?url:"";
                save();d.dismiss();open(site,url,0);
            });
            android.text.SpannableString caption=new android.text.SpannableString(address+"\n"+type+(url.equals(site.preferred)?"  •  Saved":""));
            caption.setSpan(new android.text.style.RelativeSizeSpan(.80f),address.length()+1,caption.length(),0);
            option.setText(caption);
            option.setGravity(Gravity.CENTER_VERTICAL);
            option.setTextSize(16);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(64));
            lp.bottomMargin=dp(6);links.addView(option,lp);
            if(first==null || url.equals(site.preferred))first=option;
        }
        box.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        sheet(d,box,405);
        SurfMotion.stagger(links,0,170,dp(24));
        if(first!=null) first.requestFocusFromTouch();
    }
    private void history(){
        if(!recent.any()){
            Dialog d=new Dialog(this,android.R.style.Theme_Material_Dialog_NoActionBar);
            LinearLayout box=column();box.setPadding(dp(29),dp(36),dp(29),dp(24));
            box.addView(heading("Continue watching"));
            box.addView(text("Your last 12 unfinished videos will appear here when the player shares your progress.",17,PALE));
            TextView close=action("Back","history",d::dismiss);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(110),dp(42));lp.topMargin=dp(24);
            box.addView(close,lp);sheet(d,box,405);close.requestFocusFromTouch();
        }else recent.show(this::resume,()->{if(!browsing)home();},(labels,handler)->options("Continue watching",labels,handler));
    }
    private void resume(String url,int at){
            Site match=null;
            for(Site s:library) for(String server:s.servers())
                if(Uri.parse(server).getHost().equals(Uri.parse(url).getHost())) match=s;
            open(match,url,at);
    }
    private void open(Site s,String url,int at){
        closeVideo();
        active=s;resetHistory=true;browsing=true;
        if(shelf!=null){root.removeView(shelf);shelf=null;}
        web.setVisibility(View.VISIBLE);web.requestFocus();
        recent.request(url,at);
        cover.load(url);
    }
    private boolean allowed(Uri uri){return "https".equals(uri.getScheme()) && uri.getHost()!=null && uri.getUserInfo()==null;}
    private void failed(String url){
        if(!browsing || isFinishing() || url==null || !allowed(Uri.parse(url)))return;
        new AlertDialog.Builder(this).setTitle("Couldn’t open "+Uri.parse(url).getHost())
            .setPositiveButton("Retry",(d,i)->web.reload())
            .setNeutralButton(active==null?"Add site":"Servers",(d,i)->{if(active!=null)servers(active,true);else edit(null);})
            .setNegativeButton("My sites",(d,i)->home()).show();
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

    private void menu() {
        if(!browsing){
            options(new String[]{"Add site","Continue watching","Exit"},(d,i)->{
                if(i==0)edit(null);if(i==1)history();if(i==2)finish();
            });
            return;
        }
        String[] items={"My sites","Change server","Continue watching",mouse?"Use directional focus":"Use pointer","Reload","Skip intro","Unmute player","Exit"};
        options(items,(dialog,i)->{
            if(i==0)home();
            if(i==1){if(active!=null)servers(active,true);else home();}
            if(i==2)history();
            if(i==3){
                mouse=!mouse;
                if(mouse){web.evaluateJavascript("if(window.tvNavOff) window.tvNavOff()",null);showPointer();}
                else{hide.run();web.evaluateJavascript(navigation,null);}
            }
            if(i==4){closeVideo();web.reload();}
            if(i==5 || i==6){
                String cmd=i==5?"tvsurf-skip":"tvsurf-sound";
                web.evaluateJavascript("document.querySelectorAll('iframe').forEach(f=>f.contentWindow.postMessage('"+cmd+"','https://embed.vidrift.net'))",null);
                if(i==5)web.evaluateJavascript("Array.from(document.querySelectorAll('button,[role=button]')).find(b=>/^skip (intro|recap)$/i.test(b.innerText.trim()) && b.offsetWidth>0)?.click()",null);
                if(i==6)web.evaluateJavascript("document.querySelectorAll('video').forEach(v=>{v.muted=false;if(!v.volume)v.volume=1})",null);
            }
            if(i==7)finish();
        });
    }

    @Override public boolean dispatchKeyEvent(KeyEvent e) {
        int key = e.getKeyCode();
        boolean down = e.getAction() == KeyEvent.ACTION_DOWN;
        if (browsing && (key==KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE || key==KeyEvent.KEYCODE_MEDIA_PLAY ||
                key==KeyEvent.KEYCODE_MEDIA_PAUSE || key==KeyEvent.KEYCODE_MEDIA_REWIND ||
                key==KeyEvent.KEYCODE_MEDIA_FAST_FORWARD)) {
            if(down && e.getRepeatCount()==0){
                KeyEvent original=new KeyEvent(e);
                web.evaluateJavascript("typeof tvRemoteKey==='function' && tvRemoteKey("+key+")",handled->{
                    if(!"true".equals(handled) && browsing && !isFinishing()){
                        super.dispatchKeyEvent(original);
                        super.dispatchKeyEvent(KeyEvent.changeAction(original,KeyEvent.ACTION_UP));
                    }
                });
            }
            return true;
        }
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
        else if (browsing && web.canGoBack()) web.goBack();
        else if(browsing) home();
        else if (SystemClock.elapsedRealtime() - lastBack < 2000) finish();
        else {
            lastBack = SystemClock.elapsedRealtime();
            Toast.makeText(this, "Press Back again to exit", Toast.LENGTH_SHORT).show();
        }
    }

    private final Updates updates=new Updates(this);
    @Override protected void onStart(){super.onStart();updates.start();}
    @Override protected void onStop(){updates.stop();super.onStop();}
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
