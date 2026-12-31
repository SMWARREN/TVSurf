package la.sevenviewer.tv;

import org.json.JSONArray;
import org.json.JSONObject;

final class Release {
    static final String NAME="7Movies", PREFIX="7movies-v";
    static final String API="https://api.github.com/repos/SMWARREN/TVSurf/releases?per_page=100";
    final String version, url, digest;

    private Release(String version,String digest) {
        this.version=version;
        this.digest=digest;
        url="https://github.com/SMWARREN/TVSurf/releases/download/"+PREFIX+version+"/"+NAME+".apk";
    }

    static boolean newer(String version,String current) {
        if (!version.matches("[0-9]{1,8}(\\.[0-9]{1,8}){1,2}")) return false;
        String[] a=version.split("\\."), b=current.split("\\.");
        for(int i=0;i<3;i++){
            int left=i<a.length?Integer.parseInt(a[i]):0;
            int right=i<b.length?Integer.parseInt(b[i]):0;
            if(left!=right) return left>right;
        }
        return false;
    }

    static Release find(JSONArray releases,String current) {
        Release best=null;
        for(int i=0;i<releases.length();i++){
            JSONObject item=releases.optJSONObject(i);
            if(item==null || item.optBoolean("draft") || item.optBoolean("prerelease")) continue;
            String tag=item.optString("tag_name");
            if(!tag.startsWith(PREFIX)) continue;
            String version=tag.substring(PREFIX.length());
            if(!newer(version,best==null?current:best.version)) continue;
            JSONArray assets=item.optJSONArray("assets");
            if(assets==null) continue;
            for(int j=0;j<assets.length();j++){
                JSONObject asset=assets.optJSONObject(j);
                if(asset==null || !(NAME+".apk").equals(asset.optString("name"))) continue;
                String digest=asset.optString("digest");
                if(digest.matches("sha256:[0-9a-f]{64}")) best=new Release(version,digest.substring(7));
            }
        }
        return best;
    }
}
