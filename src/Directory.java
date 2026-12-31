package app.tvsurf.browser;

import org.jsoup.Jsoup;
import org.jsoup.nodes.*;
import org.jsoup.select.Elements;
import java.net.*;
import java.util.*;
import java.io.*;
import javax.net.ssl.HttpsURLConnection;

final class Directory {
    static String url(String input) {
        String s=input.trim();
        if(s.isEmpty() || s.length()>4096) throw new IllegalArgumentException();
        if(!s.contains("://")) s="https://"+s;
        URI u=URI.create(s);
        if(!"https".equalsIgnoreCase(u.getScheme()) || u.getHost()==null ||
           u.getRawUserInfo()!=null || u.getPort()>65535 || u.getPort()==0)
            throw new IllegalArgumentException();
        return "https://"+u.getRawAuthority().toLowerCase(Locale.ROOT)+
            (u.getRawPath().isEmpty()?"/":"")+s.substring(s.indexOf("://")+3+u.getRawAuthority().length());
    }

    static List<String> parse(String base,String html) {
        Document doc=Jsoup.parse(html,base);
        Elements links=doc.select("a.site[href],a[data-host][href]");
        boolean tagged=!links.isEmpty();
        if(!tagged) links=doc.select("a[href]");
        Set<String> result=new LinkedHashSet<>();
        for(Element a:links) {
            try {
                String absolute=a.absUrl("href");
                if(!absolute.startsWith("https://") || a.hasAttr("download") || a.attr("rel").contains("sponsored")) continue;
                String target=url(absolute);
                URI u=URI.create(target);
                if(target.equals(base) || (!tagged && u.getRawAuthority().equalsIgnoreCase(URI.create(base).getRawAuthority()))) continue;
                if(a.hasAttr("data-host") && !u.getHost().equalsIgnoreCase(a.attr("data-host"))) continue;
                result.add(target);
                if(result.size()>=40) break;
            } catch(IllegalArgumentException ignored) {}
        }
        return new ArrayList<>(result);
    }

    static List<String> fetch(String source) throws IOException {
        String current=url(source);
        for(int i=0;i<4;i++){
            HttpsURLConnection c=(HttpsURLConnection)new URL(current).openConnection();
            c.setInstanceFollowRedirects(false);
            c.setUseCaches(false);
            c.setConnectTimeout(4500);
            c.setReadTimeout(4500);
            try {
                int code=c.getResponseCode();
                if(code>=300 && code<400 && c.getHeaderField("Location")!=null){
                    current=url(new URL(new URL(current),c.getHeaderField("Location")).toString());
                    continue;
                }
                if(code!=200) throw new IOException("Directory unavailable");
                try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
                    byte[] buf=new byte[8192];
                    int n;
                    while((n=in.read(buf))!=-1){
                        if(out.size()+n>1048576) throw new IOException("Directory too large");
                        out.write(buf,0,n);
                    }
                    List<String> result=parse(current,out.toString("UTF-8"));
                    if(result.isEmpty()) throw new IOException("No links");
                    return result;
                }
            } finally { c.disconnect(); }
        }
        throw new IOException("Too many redirects");
    }
}
