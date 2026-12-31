package app.tvsurf.browser;

import org.json.*;
import java.util.*;

final class Site {
    boolean autoName;
    String name="", primary="", source="", preferred="";
    List<String> manual=new ArrayList<>(), cached=new ArrayList<>();

    List<String> servers(){
        Set<String> all=new LinkedHashSet<>();
        all.add(primary);
        all.addAll(manual);
        all.addAll(cached);
        return new ArrayList<>(all);
    }

    Site(){}
    Site(JSONObject data) throws JSONException {
        name=data.getString("name");
        primary=data.getString("primary");
        autoName=data.optBoolean("autoName",name.equals(java.net.URI.create(primary).getHost()));
        source=data.optString("source");
        preferred=data.optString("preferred");
        load(data.optJSONArray("manual"),manual);
        load(data.optJSONArray("cached"),cached);
    }
    private void load(JSONArray urls,List<String> into)throws JSONException{
        if(urls!=null) for(int i=0;i<urls.length();i++) into.add(urls.getString(i));
    }
    JSONObject json() throws JSONException {
        return new JSONObject().put("autoName",autoName).put("name",name).put("primary",primary)
            .put("source",source).put("preferred",preferred)
            .put("manual",new JSONArray(manual)).put("cached",new JSONArray(cached));
    }
}
