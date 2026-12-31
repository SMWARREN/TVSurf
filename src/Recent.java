package la.sevenviewer.tv;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.webkit.WebView;
import java.util.*;
import org.json.*;

final class Recent {
    interface Open { void play(String url,int seconds); }
    private final Activity activity;
    private final SharedPreferences prefs;
    private final WebView web;
    private final String script;
    private String requested;
    private int seek, revision;
    private JSONArray rows;
    private final Runnable poll=new Runnable(){
        public void run(){capture();web.postDelayed(this,4500);}
    };

    Recent(Activity a,WebView w){
        activity=a;web=w;
        prefs=a.getSharedPreferences("watch",0);
        try{rows=new JSONArray(prefs.getString("rows","[]"));}catch(JSONException ex){rows=new JSONArray();}
        try(Scanner in=new Scanner(a.getAssets().open("history.js"),"UTF-8")){
            script=in.useDelimiter("\\A").next();
        }catch(Exception ex){throw new IllegalStateException(ex);}
    }

    void request(String url,int seconds){requested=url;seek=seconds;}
    void loaded(String url){
        if(!url.equals(web.getUrl())) return;
        int at=url.equals(requested)?seek:0;
        requested=null;
        web.evaluateJavascript(script+"("+at+");",null);
    }
    void start(){web.removeCallbacks(poll);web.postDelayed(poll,2500);}
    void stop(){web.removeCallbacks(poll);capture();}
    private void persist(){prefs.edit().putString("rows",rows.toString()).apply();}
    private void capture(){
        String url=web.getUrl();
        if(url==null || !url.startsWith("https://") || url.length()>4096 || Uri.parse(url).getUserInfo()!=null) return;
        String title=web.getTitle();
        int token=revision;
        web.evaluateJavascript("window.tvReadPlayback ? window.tvReadPlayback() : null",value->{
            if(token!=revision || !url.equals(web.getUrl()) || value==null || !value.startsWith("[")) return;
            try{
                JSONArray sample=new JSONArray(value);
                int at=sample.getInt(0),total=sample.getInt(1);
                if(at<5 || total<30 || at>total) return;
                JSONArray next=new JSONArray();
                if(total-at>Math.min(20,total/20)) next.put(new JSONObject().put("url",url)
                    .put("title",title==null?"":title.substring(0,Math.min(title.length(),140)))
                    .put("at",at).put("total",total));
                for(int i=0;i<rows.length() && next.length()<12;i++){
                    JSONObject old=rows.getJSONObject(i);
                    if(!url.equals(old.getString("url"))) next.put(old);
                }
                rows=next;persist();
            }catch(JSONException ignored){}
        });
    }
    void resume(Open open){if(any()){JSONObject o=rows.optJSONObject(0);open.play(o.optString("url"),o.optInt("at"));}}
    boolean any(){return rows.length()>0;}
    private String time(int n){return String.format(Locale.US,"%d:%02d",n/60,n%60);}
    private String label(JSONObject o){
        Uri uri=Uri.parse(o.optString("url"));
        String title=o.optString("title").replaceFirst("(?i)^Watch +","").replaceFirst(" — (7Movies|7Shows)$","");
        String ep=uri.getQueryParameter("episode"), season=uri.getQueryParameter("season");
        if(ep!=null) title+="  ·  S"+(season==null?"1":season)+" E"+ep;
        return (title.isEmpty()?uri.getHost():title)+"\n"+uri.getHost()+"    "+time(o.optInt("at"))+" / "+time(o.optInt("total"));
    }
    String latest(){return any()?label(rows.optJSONObject(0)):"";}
    void show(Open open,Runnable cleared){
        JSONArray snapshot=rows;
        if(!any()){
            new AlertDialog.Builder(activity).setTitle("Continue watching").setMessage("Play a supported video to save your place on this TV.").setPositiveButton("OK",null).show();
            return;
        }
        String[] labels=new String[snapshot.length()+1];
        for(int i=0;i<snapshot.length();i++) labels[i]=label(snapshot.optJSONObject(i));
        labels[snapshot.length()]="Clear watch history";
        new AlertDialog.Builder(activity).setTitle("Continue watching").setItems(labels,(d,i)->{
            if(i==snapshot.length()){
                new AlertDialog.Builder(activity).setMessage("Clear saved playback positions on this TV?")
                    .setPositiveButton("Clear",(a,b)->{revision++;rows=new JSONArray();persist();cleared.run();})
                    .setNegativeButton("Cancel",null).show();
            }else{
                JSONObject o=snapshot.optJSONObject(i);
                open.play(o.optString("url"),o.optInt("at"));
            }
        }).show();
    }
}
