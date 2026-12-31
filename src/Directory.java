package la.sevenviewer.tv;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;
import java.net.*;
import java.util.*;
import java.io.*;
import javax.net.ssl.HttpsURLConnection;

final class Directory {
    static final String URL = "https://7movies.fyi/";

    static List<String> parse(String html) {
        Set<String> hosts = new LinkedHashSet<>();
        for (Element link : Jsoup.parse(html).select("a.site[href], a[data-host][href]")) {
            try {
                URI uri = new URI(link.attr("href"));
                String host = uri.getHost();
                if (!"https".equals(uri.getScheme()) || host == null || uri.getUserInfo()!=null ||
                    uri.getPort()!=-1 || !host.matches("(?i)[a-z0-9.-]+[.][a-z]{2,63}") ||
                    !(uri.getPath().isEmpty() || uri.getPath().equals("/")) ||
                    (link.hasAttr("data-host") && !host.equalsIgnoreCase(link.attr("data-host")))) continue;
                hosts.add(host.toLowerCase(Locale.ROOT));
            } catch (URISyntaxException ignored) {}
        }
        return new ArrayList<>(hosts);
    }

    static List<String> fetch() throws IOException {
        HttpsURLConnection c = (HttpsURLConnection)new URL(URL).openConnection();
        c.setInstanceFollowRedirects(false);
        c.setUseCaches(false);
        c.setConnectTimeout(4000);
        c.setReadTimeout(4000);
        try {
            if (c.getResponseCode()!=200) throw new IOException("Directory unavailable");
            try(InputStream in=c.getInputStream(); ByteArrayOutputStream out=new ByteArrayOutputStream()){
                byte[] buf=new byte[8192];
                int n;
                while((n=in.read(buf))!=-1){
                    if(out.size()+n>524288) throw new IOException("Large directory");
                    out.write(buf,0,n);
                }
                List<String> result=parse(out.toString("UTF-8"));
                if(result.isEmpty()) throw new IOException("No links");
                return result;
            }
        } finally { c.disconnect(); }
    }
}
