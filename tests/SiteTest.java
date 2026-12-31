package app.tvsurf.browser;
import java.util.*;
public class SiteTest {
    public static void main(String[] args)throws Exception{
        Site s=new Site();
        s.name="One";
        s.primary="https://one.example/";
        s.manual.add("https://backup.example/");
        s.source="https://list.example/";
        s.preferred="https://mirror.example/";
        s.cached=Directory.parse(s.source,"<a href='"+s.preferred+"'>M</a><a href='"+s.primary+"'>P</a>");
        Site restored=new Site(new org.json.JSONObject(s.json().toString()));
        assert restored.servers().equals(Arrays.asList(s.primary,s.manual.get(0),s.preferred));
        assert restored.preferred.equals(s.preferred);
        restored.cached=Directory.parse(s.source,"<a href='https://changed.example/'>C</a>");
        assert !restored.servers().contains(restored.preferred);
        assert restored.servers().contains("https://changed.example/");
        assert s.servers().contains(s.preferred);
        System.out.println("Profile persistence, duplicate links, stale mirrors and isolation passed");
    }
}
