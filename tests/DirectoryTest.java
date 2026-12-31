package app.tvsurf.browser;
import java.util.*;
class DirectoryTest{
    public static void main(String[] args)throws Exception{
        String base="https://list.example/";
        assert Directory.url("Example.org").equals("https://example.org/");
        assert Directory.url("example.org?a=b").equals("https://example.org/?a=b");
        assert Directory.url("example.org/path?q=1#abc").equals("https://example.org/path?q=1#abc");
        for(String bad:new String[]{"http://bad.example/","javascript:alert(1)","https://person:pass@bad.example/","file:///etc",""}){
            try{Directory.url(bad);throw new AssertionError(bad);}catch(IllegalArgumentException ok){}
        }
        String html="<a href='/about'>A</a><a href='//new.example/watch'>B</a><a href='http://old.example'>C</a>";
        assert Directory.parse(base,html+html).equals(Arrays.asList("https://new.example/watch"));
        assert Directory.parse(base,html+"<a class=site href='https://mirror.example'>Mirror</a>").equals(Arrays.asList("https://mirror.example/"));
        System.out.println("Directory tests passed");
        if(args.length>0)System.out.println(Directory.fetch(args[0]));
    }
}
