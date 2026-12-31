package app.tvsurf.browser;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.BitmapDrawable;
import android.os.*;
import android.widget.TextView;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

final class Branding {
    interface Result{void show(String name,Bitmap icon);}
    private static final ExecutorService IO=Executors.newFixedThreadPool(3);
    private final Handler ui=new Handler(Looper.getMainLooper());
    private final File cache;
    private final Map<String,ArrayList<Result>> loading=new HashMap<>();
    private final android.util.LruCache<String,Entry> memory=new android.util.LruCache<>(32);
    private static class Entry{String name;Bitmap image;}
    Branding(Context c){cache=new File(c.getCacheDir(),"site-art-v2");cache.mkdirs();}
    static void apply(TextView label,Bitmap image,int size,boolean top){
        if(image==null){label.setCompoundDrawables(null,null,null,null);return;}
        BitmapDrawable b=new BitmapDrawable(label.getResources(),image);
        float scale=(float)size/Math.max(image.getWidth(),image.getHeight());
        b.setBounds(0,0,Math.round(image.getWidth()*scale),Math.round(image.getHeight()*scale));
        label.setCompoundDrawables(top?null:b,top?b:null,null,null);
        label.setCompoundDrawablePadding(size/5);
    }
    void get(String address,Result listener){
        Entry known=memory.get(address);
        if(known!=null){listener.show(known.name,known.image);return;}
        if(loading.containsKey(address)){loading.get(address).add(listener);return;}
        ArrayList<Result> listeners=new ArrayList<>();listeners.add(listener);
        loading.put(address,listeners);
        IO.execute(()->{
            Entry entry=load(address);
            ui.post(()->{
                loading.remove(address);
                if(entry.name!=null)memory.put(address,entry);
                for(Result cb:listeners)cb.show(entry.name,entry.image);
            });
        });
    }
    private static Bitmap decode(byte[] data){
        BitmapFactory.Options opts=new BitmapFactory.Options();opts.inJustDecodeBounds=true;
        BitmapFactory.decodeByteArray(data,0,data.length,opts);
        int max=Math.max(opts.outWidth,opts.outHeight);
        if(Math.min(opts.outWidth,opts.outHeight)<12 || max>8192)return null;
        opts.inJustDecodeBounds=false;opts.inSampleSize=1;
        while(max/opts.inSampleSize>448)opts.inSampleSize*=2;
        return BitmapFactory.decodeByteArray(data,0,data.length,opts);
    }
    private Entry load(String address){
        String id=UUID.nameUUIDFromBytes(address.getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString();
        File file=new File(cache,id);
        Entry e=new Entry();
        if(file.isFile()){
            try(DataInputStream in=new DataInputStream(new BufferedInputStream(new FileInputStream(file)))){
                e.name=in.readUTF();e.image=BitmapFactory.decodeStream(in);
                if(System.currentTimeMillis()-file.lastModified()<604800000L && e.image!=null)return e;
            }catch(IOException ignored){}
        }
        try{
            SiteInfo info=SiteInfo.fetch(address);
            e.name=info.name;
            int count=0;
            for(String candidate:info.images){
                if(count++==5)break;
                try{
                    Bitmap image=SiteInfo.read(candidate,2097152,(s,data)->decode(data));
                    if(image!=null){e.image=image;break;}
                }catch(Exception ignored){}
            }
            if(e.image!=null){
                try(DataOutputStream out=new DataOutputStream(new BufferedOutputStream(new FileOutputStream(file)))){
                    out.writeUTF(e.name);e.image.compress(Bitmap.CompressFormat.PNG,100,out);
                }
            }
        }catch(Exception | LinkageError ignored){}
        return e;
    }
}
