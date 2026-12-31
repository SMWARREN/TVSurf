package app.tvsurf.browser;

import android.content.Context;
import android.view.*;
import android.widget.*;
import android.webkit.WebView;
import android.os.Build;
import android.app.Dialog;

final class PageCover extends FrameLayout {
    private final WebView web;
    private int generation;
    private String pending;
    private boolean checking;
    private final Runnable timeout=()->finish(generation);

    PageCover(FrameLayout root,WebView web){
        super(root.getContext());
        this.web=web;
        web.setBackgroundColor(0xff080f18);
        style(this);
        setVisibility(GONE);
        root.addView(this,new FrameLayout.LayoutParams(-1,-1));
    }
    private static void style(FrameLayout parent){
        Context c=parent.getContext();
        int size=Math.round(40*c.getResources().getDisplayMetrics().density);
        parent.setBackgroundColor(0xff080f18);
        ProgressBar busy=new ProgressBar(c);
        busy.setContentDescription("Loading");
        busy.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(0xff56efcf));
        parent.addView(busy,new FrameLayout.LayoutParams(size,size,Gravity.CENTER));
    }
    static void showLoading(Dialog dialog){
        FrameLayout content=new FrameLayout(dialog.getContext());
        style(content);
        dialog.setContentView(content);
        Window window=dialog.getWindow();
        window.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0xff080f18));
        window.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        window.setWindowAnimations(0);
        dialog.show();
        window.setLayout(-1,-1);
    }
    void begin(String url){
        if(url==null || !url.startsWith("https://"))return;
        generation++;pending=url;checking=false;
        animate().cancel();setAlpha(1);setVisibility(VISIBLE);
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
