package app.tvsurf.browser;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.widget.Toast;
import java.io.*;
import java.net.*;
import java.security.MessageDigest;
import java.util.Arrays;
import org.json.JSONArray;

final class Updates {
    private final Activity host;
    private boolean foreground, busy;
    private AlertDialog prompt;
    private Release pending;
    private AlertDialog downloadDialog;

    Updates(Activity host){this.host=host;}

    void start(){
        foreground=true;
        if(busy || (prompt!=null && prompt.isShowing())) return;
        if(pending!=null){
            Release release=pending;
            pending=null;
            if(canInstall()) download(release);
            else message("Install permission is off. Update skipped.");
            return;
        }
        busy=true;
        new Thread(()->{
            try {
                ByteArrayOutputStream bytes=new ByteArrayOutputStream();
                fetch(Release.API,bytes,4*1024*1024);
                Release release=Release.find(new JSONArray(bytes.toString("UTF-8")),installed().versionName);
                host.runOnUiThread(()->{
                    busy=false;
                    if(active() && release!=null) offer(release);
                });
            } catch(Exception error){
                // Network errors must never block browsing.
                host.runOnUiThread(()->busy=false);
            }
        },"release-check").start();
    }

    void resume(){if(pending!=null) start();}
    void stop(){
        foreground=false;
        if(downloadDialog!=null) downloadDialog.dismiss();
    }
    boolean active(){return foreground && !host.isFinishing() && !host.isDestroyed();}
    private void message(String text){Toast.makeText(host,text,Toast.LENGTH_LONG).show();}
    private PackageInfo installed() throws PackageManager.NameNotFoundException {
        return host.getPackageManager().getPackageInfo(host.getPackageName(),PackageManager.GET_SIGNATURES);
    }

    private void offer(Release release){
        prompt=new AlertDialog.Builder(host).setTitle(Release.NAME+" "+release.version+" available")
            .setMessage("Download from GitHub and open the TV installer? Your saved data will stay on this TV.")
            .setNegativeButton("Later",null)
            .setPositiveButton("Update",(d,i)->{
                if(canInstall()) download(release);
                else permission(release);
            }).show();
    }

    private boolean canInstall(){
        return Build.VERSION.SDK_INT<26 || host.getPackageManager().canRequestPackageInstalls();
    }

    private void permission(Release release){
        prompt=new AlertDialog.Builder(host).setTitle("Allow updates from "+Release.NAME)
            .setMessage("Allow this app to install unknown apps, then press Back. On Fire TV, look under Developer Options. You can turn permission off after updating.")
            .setNegativeButton("Later",null)
            .setPositiveButton("Settings",(d,i)->{
                try {
                    pending=release;
                    host.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:"+host.getPackageName())));
                } catch(ActivityNotFoundException | SecurityException e){
                    pending=null;
                    message("Open Settings and allow installs from "+Release.NAME+", then reopen the app.");
                }
            }).show();
    }

    private void download(Release release){
        busy=true;
        prompt=new AlertDialog.Builder(host).setTitle("Updating "+Release.NAME)
            .setMessage("Downloading and checking version "+release.version+"…")
            .setNegativeButton("Cancel",null).show();
        AlertDialog progress=downloadDialog=prompt;
        new Thread(()->{
            File temp=null;
            try {
                temp=File.createTempFile("download-", ".apk",host.getCacheDir());
                MessageDigest hash=MessageDigest.getInstance("SHA-256");
                try(OutputStream out=new java.security.DigestOutputStream(new FileOutputStream(temp),hash)){
                    fetch(release.url,out,32*1024*1024);
                }
                String actual=String.format(java.util.Locale.US,"%064x",new java.math.BigInteger(1,hash.digest()));
                if(!release.digest.equals(actual)) throw new IOException("Checksum mismatch");
                PackageInfo apk=host.getPackageManager().getPackageArchiveInfo(temp.getPath(),PackageManager.GET_SIGNATURES);
                PackageInfo self=installed();
                if(apk==null || !self.packageName.equals(apk.packageName) || !release.version.equals(apk.versionName)
                    || apk.versionCode<=self.versionCode || self.signatures==null || self.signatures.length==0
                    || !Arrays.equals(self.signatures,apk.signatures)) throw new IOException("Unexpected package or signing key");
                if(!temp.renameTo(UpdateProvider.file(host))) throw new IOException("Cannot save update");
                host.runOnUiThread(()->{
                    busy=false;
                    if(!active() || !progress.isShowing()) return;
                    progress.dismiss();
                    try {
                        host.startActivity(new Intent(Intent.ACTION_VIEW)
                            .setDataAndType(UpdateProvider.uri(host),UpdateProvider.MIME)
                            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
                    } catch(ActivityNotFoundException | SecurityException e){
                        message("The TV installer is unavailable. Update manually from GitHub.");
                    }
                });
            } catch(Exception error){
                host.runOnUiThread(()->{
                    busy=false;
                    if(!active() || !progress.isShowing()) return;
                    progress.dismiss();
                    message("Could not download or verify the update. Your installed app is unchanged.");
                });
            } finally { if(temp!=null) temp.delete(); }
        },"release-download").start();
    }

    private static void fetch(String url,OutputStream out,int limit) throws IOException {
        HttpURLConnection connection=(HttpURLConnection)new URL(url).openConnection();
        connection.setConnectTimeout(7000);
        connection.setReadTimeout(15000);
        connection.setRequestProperty("User-Agent",Release.NAME+"-Android-TV");
        try {
            if(connection.getResponseCode()!=200) throw new IOException("Request failed");
            try(InputStream in=connection.getInputStream()){
                byte[] buffer=new byte[16384];
                int n;
                while((n=in.read(buffer))!=-1){
                    limit-=n;
                    if(limit<0) throw new IOException("Response too large");
                    out.write(buffer,0,n);
                }
            }
        } finally { connection.disconnect(); }
    }
}
