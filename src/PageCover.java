package app.tvsurf.browser;

import android.content.Context;
import android.view.*;
import android.widget.*;
import android.webkit.WebView;
import android.os.Build;
import android.net.Uri;

final class PageCover extends LinearLayout {
    private final WebView web;
    private final TextView label;
    private int generation;
    private String pending;
    private boolean checking;
    private final Runnable timeout=()->finish(generation);

    PageCover(FrameLayout root,WebView web){
        super(root.getContext());
        this.web=web;
        Context c=getContext();
        int unit=Math.round(8*getResources().getDisplayMetrics().density);
        setBackgroundColor(0xff080f18);
        web.setBackgroundColor(0xff080f18);
        setOrientation(VERTICAL);
        setGravity(Gravity.CENTER);
        ProgressBar busy=new ProgressBar(c);
        busy.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(0xff56efcf));
        addView(busy,new LayoutParams(unit*5,unit*5));
        label=new TextView(c);
        label.setTextColor(0xffd8e5f3);label.setTextSize(17);label.setSingleLine();
        label.setPadding(0,unit*2,0,0);
        addView(label);
        setVisibility(GONE);
        root.addView(this,new FrameLayout.LayoutParams(-1,-1));
    }
    void begin(String url){
        if(url==null || !url.startsWith("https://"))return;
        generation++;pending=url;checking=false;
        animate().cancel();setAlpha(1);setVisibility(VISIBLE);
        label.setText(Uri.parse(url).getHost());
        removeCallbacks(timeout);postDelayed(timeout,10000);
    }
    void load(String url){begin(url);web.loadUrl(url);}
    void ready(String url){
        if(pending==null || checking || !url.equals(web.getUrl()))return;
        if(!url.equals(pending) && !url.startsWith(pending+"#"))return;
        checking=true;probe(generation,0);
    }
    private void probe(int id,int attempt){
        if(id!=generation)return;
        web.evaluateJavascript("!!(document.body && (document.body.innerText.trim() || document.querySelector('video,canvas,img,iframe,svg')))",result->{
            if(id!=generation)return;
            if(!"true".equals(result) && attempt<16){
                postDelayed(()->probe(id,attempt+1),90);return;
            }
            if(Build.VERSION.SDK_INT>=23)visual(id);
            else postDelayed(()->finish(id),140);
        });
    }
    @android.annotation.TargetApi(23)
    private void visual(int id){
        web.postVisualStateCallback(id,new WebView.VisualStateCallback(){
            @Override public void onComplete(long token){postOnAnimation(()->finish(id));}
        });
    }
    private void finish(int id){
        if(id!=generation || pending==null)return;
        pending=null;removeCallbacks(timeout);
        animate().alpha(0).setDuration(145).withEndAction(()->{if(id==generation)setVisibility(GONE);}).start();
    }
    void clear(){
        generation++;pending=null;removeCallbacks(timeout);animate().cancel();setVisibility(GONE);
    }
    @Override protected void onDetachedFromWindow(){clear();super.onDetachedFromWindow();}
}
