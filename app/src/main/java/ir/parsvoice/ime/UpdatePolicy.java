// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;

import java.net.URI;
import java.util.Locale;
import java.util.regex.Pattern;

/** Strict public release format. No editable update origin, redirects, or arbitrary APK names. */
final class UpdatePolicy {
    static final String REPOSITORY="mrfn2232/FaBoard";
    static final String RELEASES="https://github.com/"+REPOSITORY+"/releases";
    static final String LATEST_API="https://api.github.com/repos/"+REPOSITORY+"/releases/latest";
    static final long MAX_APK=100L*1024*1024;
    static final long DAY=24L*60*60*1000;
    private static final Pattern TAG=Pattern.compile("v(0|[1-9][0-9]{0,5})\\.(0|[1-9][0-9]{0,5})(\\.(0|[1-9][0-9]{0,5}))?");
    private static final Pattern DIGEST=Pattern.compile("[0-9a-f]{64}");
    static boolean tagValid(String tag){return tag!=null&&TAG.matcher(tag).matches();}
    static int compare(String a,String b){
        int[] left=version(a),right=version(b);
        if(left==null||right==null)throw new IllegalArgumentException("Invalid version");
        for(int i=0;i<3;i++){int c=Integer.compare(left[i],right[i]);if(c!=0)return c;}
        return 0;
    }
    private static int[] version(String value){
        if(value==null)return null;String tag=value.startsWith("v")?value:"v"+value;if(!tagValid(tag))return null;
        String[] parts=tag.substring(1).split("\\.");int[] out=new int[3];for(int i=0;i<parts.length;i++)out[i]=Integer.parseInt(parts[i]);
        return out;
    }
    static boolean newer(String tag,String installed){return tagValid(tag)&&compare(tag,installed)>0;}
    static String apkName(String tag){if(!tagValid(tag))throw new IllegalArgumentException("Invalid tag");return "FaBoard-"+tag+"-arm64.apk";}
    static String apkUrl(String tag){return RELEASES+"/download/"+tag+"/"+apkName(tag);}
    static boolean validAsset(String tag,String name,String url,long size,String digest){
        return tagValid(tag)&&apkName(tag).equals(name)&&apkUrl(tag).equals(url)&&size>0&&size<=MAX_APK
            &&digest!=null&&digest.startsWith("sha256:")&&DIGEST.matcher(digest.substring(7).toLowerCase(Locale.ROOT)).matches();
    }
    static String sha256(String digest){return digest.substring(7).toLowerCase(Locale.ROOT);}
    static boolean allowedRedirect(URI uri){
        if(uri==null||!"https".equalsIgnoreCase(uri.getScheme())||uri.getUserInfo()!=null||uri.getPort()!=-1||uri.getFragment()!=null)return false;
        String host=uri.getHost();return "release-assets.githubusercontent.com".equalsIgnoreCase(host)||"objects.githubusercontent.com".equalsIgnoreCase(host);
    }
}
