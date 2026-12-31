package app.tvsurf.browser;

import org.json.*;

class ReleaseTest {
    static JSONObject row(String v) throws Exception {
        String hash=String.format("%064d",1);
        return new JSONObject().put("tag_name",Release.PREFIX+v).put("assets",new JSONArray()
            .put(new JSONObject().put("name",Release.NAME+".apk").put("digest","sha256:"+hash)));
    }
    public static void main(String[] args) throws Exception {
        JSONArray list=new JSONArray().put(row("1.0.9")).put(row("1.0.10")).put(row("1.0.11").put("draft",true))
            .put(row("2.0.1").put("prerelease",true)).put(row("9.1.2").put("tag_name","other-v9.1.2"))
            .put(row("2.3.4").put("assets",new JSONArray())).put(row("2.2.0-beta")).put(row("1.0.8"));
        assert Release.find(list,"1.0.9").version.equals("1.0.10");
        assert Release.find(list,"1.0.10")==null;
        assert Release.find(list,"2.0")==null;
        assert Release.find(new JSONArray().put(row("2.0")),"1.9.9").url.endsWith(Release.PREFIX+"2.0/"+Release.NAME+".apk");
        JSONObject wrong=row("2.0");
        wrong.getJSONArray("assets").getJSONObject(0).put("digest","sha256:bad");
        assert Release.find(new JSONArray().put(wrong),"1.0")==null;
    }
}
