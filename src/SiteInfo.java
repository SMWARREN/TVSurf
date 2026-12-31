package app.tvsurf.browser;

import java.io.*;
import java.net.*;
import java.util.*;
import javax.net.ssl.HttpsURLConnection;
import org.jsoup.Jsoup;
import org.jsoup.nodes.*;

final class SiteInfo {
    String name;
    final Set<String> images=new LinkedHashSet<>();
    static String clean(String s){
        s=s.replaceAll("[\\p{Cc}\\p{Cf}]+"," ").replaceAll("\\s+"," ").trim();
        if(s.matches("(?i)(just a moment.*|access denied.*|attention required.*|please wait.*|403 forbidden.*|404 not found.*)"))return "";
        return s.substring(0,Math.min(96,s.length()));
    }
    static String meta(Document d,String key){
        Element e=d.selectFirst("meta[property="+key+"],meta[name="+key+"]");
        return e==null?"":clean(e.attr("content"));
    }
    void image(String address){
        try{
            if(!address.startsWith("https://") || address.toLowerCase(Locale.ROOT).matches(".*\\.svg([?#].*)?$"))return;
            URI u=URI.create(address);
            if(u.getHost()!=null && u.getRawUserInfo()==null && address.length()<=4096)images.add(address);
        }catch(IllegalArgumentException ignored){}
    }
    static SiteInfo parse(String address,String html){
        Document d=Jsoup.parse(html,address);
        SiteInfo info=new SiteInfo();
        URI uri=URI.create(address);
        String brand=meta(d,"og:site_name");
        if(brand.isEmpty())brand=meta(d,"application-name");
        String title=meta(d,"og:title");
        if(title.isEmpty())title=meta(d,"twitter:title");
        if(title.isEmpty())title=clean(d.title());
        boolean home=uri.getPath().isEmpty() || "/".equals(uri.getPath());
        if(home && !brand.isEmpty())title=brand;
        else if(home)title=title.split("\\s+[|–—-]\\s+",2)[0];
        if(title.isEmpty())title=brand;
        info.name=title.isEmpty()?uri.getHost():title;
        for(String selector:new String[]{"meta[property=og:image]","meta[name=twitter:image]","link[rel~=apple-touch-icon]","link[rel~=icon][type=image/png]","link[rel~=icon]","header img[src][alt~=(?i)logo]"}){
            for(Element e:d.select(selector))info.image(e.absUrl(e.hasAttr("href")?"href":e.hasAttr("content")?"content":"src"));
        }
        info.image(uri.resolve("/favicon.ico").toString());
        return info;
    }

    interface Reader<T>{T read(String url,byte[] data)throws IOException;}
    static <T> T read(String url,int limit,Reader<T> reader)throws IOException{
        for(int i=0;i<4;i++){
            URL u=new URL(url);
            if(!"https".equals(u.getProtocol()) || u.getUserInfo()!=null)throw new IOException("HTTPS required");
            HttpsURLConnection c=(HttpsURLConnection)u.openConnection();
            c.setConnectTimeout(3200);c.setReadTimeout(3800);c.setInstanceFollowRedirects(false);
            try{
                int code=c.getResponseCode();
                if(code>=300 && code<400 && c.getHeaderField("Location")!=null){
                    url=new URL(u,c.getHeaderField("Location")).toString();continue;
                }
                if(code!=200)throw new IOException("Unavailable");
                try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
                    byte[] buf=new byte[8192];
                    int n;
                    while(out.size()<limit && (n=in.read(buf,0,Math.min(buf.length,limit-out.size())))>0)out.write(buf,0,n);
                    return reader.read(url,out.toByteArray());
                }
            }finally{c.disconnect();}
        }
        throw new IOException("Too many redirects");
    }
    static SiteInfo fetch(String address)throws IOException{
        return read(address,262144,(url,data)->parse(url,new String(data,"UTF-8")));
    }
}
