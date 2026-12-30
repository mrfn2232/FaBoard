// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;

import android.Manifest;
import android.app.*;
import android.app.job.*;
import android.content.*;
import android.content.pm.*;
import android.os.Build;
import android.os.SystemClock;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import javax.net.ssl.HttpsURLConnection;
import org.json.*;

/** GitHub Releases access; independent from IME text, speech, and learned data. */
final class UpdateManager {
    private static final String PREFS="faboard_updates",CHANNEL="faboard_updates";
    private static final int PERIODIC=50301,INITIAL=50302,NOTIFICATION=50303;
    private static final Object CHECK_LOCK=new Object();
    static final class Release {
        final String tag,url,digest,notes;final long size;
        Release(String tag,String url,String digest,long size,String notes){this.tag=tag;this.url=url;this.digest=digest;this.size=size;this.notes=notes;}
    }
    static final class Result {
        final Release release;final String error;
        Result(Release release,String error){this.release=release;this.error=error;}
    }
    interface Progress{void progress(int percent);}
    static SharedPreferences prefs(Context c){return c.getSharedPreferences(PREFS,Context.MODE_PRIVATE);}
    static boolean automatic(Context c){return prefs(c).getBoolean("automatic",true);}
    static void automatic(Context c,boolean enabled){
        prefs(c).edit().putBoolean("automatic",enabled).apply();
        if(enabled)schedule(c);else{
            JobScheduler scheduler=(JobScheduler)c.getSystemService(Context.JOB_SCHEDULER_SERVICE);
            if(scheduler!=null){scheduler.cancel(PERIODIC);scheduler.cancel(INITIAL);}
        }
    }
    static String version(Context c){
        try{return c.getPackageManager().getPackageInfo(c.getPackageName(),0).versionName;}catch(PackageManager.NameNotFoundException e){return "2.1";}
    }
    static long versionCode(PackageInfo info){return Build.VERSION.SDK_INT>=28?info.getLongVersionCode():info.versionCode;}
    static void schedule(Context c){
        if(!automatic(c))return;
        try{
            JobScheduler scheduler=(JobScheduler)c.getSystemService(Context.JOB_SCHEDULER_SERVICE);if(scheduler==null)return;
            ComponentName service=new ComponentName(c,UpdateJobService.class);
            if(scheduler.getPendingJob(PERIODIC)==null)scheduler.schedule(new JobInfo.Builder(PERIODIC,service)
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPeriodic(UpdatePolicy.DAY,60L*60*1000).setPersisted(true).build());
            long checked=prefs(c).getLong("checked",0);
            if(checked==0&&scheduler.getPendingJob(INITIAL)==null)scheduler.schedule(new JobInfo.Builder(INITIAL,service)
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPersisted(true).build());
        }catch(RuntimeException ignored){/* manual updates remain available */}
    }
    static Release cached(Context c){
        SharedPreferences p=prefs(c);String tag=p.getString("tag",""),url=p.getString("url",""),digest=p.getString("digest","");
        long size=p.getLong("size",0);
        try{
            if(!UpdatePolicy.newer(tag,version(c))||!UpdatePolicy.validAsset(tag,UpdatePolicy.apkName(tag),url,size,digest))return null;
            return new Release(tag,url,digest,size,p.getString("notes",""));
        }catch(RuntimeException invalid){return null;}
    }
    static long lastCheck(Context c){return prefs(c).getLong("checked",0);}
    static String lastError(Context c){return prefs(c).getString("error","");}
    private static HttpsURLConnection connection(String url,String accept)throws IOException{
        URL u=new URL(url);if(!"https".equals(u.getProtocol()))throw new IOException("HTTPS only");
        HttpsURLConnection conn=(HttpsURLConnection)u.openConnection();conn.setInstanceFollowRedirects(false);
        conn.setConnectTimeout(15000);conn.setReadTimeout(15000);conn.setRequestProperty("Accept",accept);
        conn.setRequestProperty("User-Agent","FaBoard-Android");conn.setUseCaches(false);return conn;
    }
    private static void interrupted()throws IOException{if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();}
    private static byte[] bounded(InputStream input,int max)throws IOException{
        try(InputStream in=input;ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[] buf=new byte[8192];int n;
            while((n=in.read(buf))!=-1){interrupted();if(out.size()+n>max)throw new IOException("Response too large");out.write(buf,0,n);}
            return out.toByteArray();
        }
    }
    static Result check(Context c){
        synchronized(CHECK_LOCK){
            HttpsURLConnection conn=null;
            try{
                interrupted();conn=connection(UpdatePolicy.LATEST_API,"application/vnd.github+json");
                conn.setRequestProperty("X-GitHub-Api-Version","2022-11-28");
                int code=conn.getResponseCode();
                if(code==404)return store(c,null,"هنوز انتشار عمومی در GitHub در دسترس نیست.",true);
                if(code==403||code==429)return store(c,cached(c),"محدودیت موقت GitHub؛ بعداً دوباره بررسی کنید.",false);
                if(code!=200)throw new IOException("HTTP "+code);
                JSONObject o=new JSONObject(new String(bounded(conn.getInputStream(),1024*1024),StandardCharsets.UTF_8));
                String tag=o.getString("tag_name");
                if(o.optBoolean("draft",true)||o.optBoolean("prerelease",true)||!UpdatePolicy.tagValid(tag))throw new IOException("Invalid release");
                if(!UpdatePolicy.newer(tag,version(c)))return store(c,null,"",true);
                JSONArray assets=o.getJSONArray("assets");
                for(int i=0;i<assets.length();i++){
                    JSONObject a=assets.getJSONObject(i);
                    String name=a.optString("name"),url=a.optString("browser_download_url"),digest=a.optString("digest");
                    long size=a.optLong("size",0);
                    if("uploaded".equals(a.optString("state"))&&UpdatePolicy.validAsset(tag,name,url,size,digest)){
                        String body=o.optString("body","").trim();if(body.length()>3000)body=body.substring(0,3000)+"…";
                        interrupted();return store(c,new Release(tag,url,digest,size,body),"",true);
                    }
                }
                return store(c,cached(c),"نسخهٔ جدید هنوز فایل APK معتبر برای ARM64 ندارد.",false);
            }catch(Exception failure){
                return store(c,cached(c),"بررسی انجام نشد؛ اتصال اینترنت و GitHub را بررسی کنید.",false);
            }finally{if(conn!=null)conn.disconnect();}
        }
    }
    private static Result store(Context c,Release r,String error,boolean replace){
        SharedPreferences.Editor e=prefs(c).edit().putLong("checked",System.currentTimeMillis()).putString("error",error);
        if(replace){
            if(r==null)e.remove("tag").remove("url").remove("digest").remove("size").remove("notes");
            else e.putString("tag",r.tag).putString("url",r.url).putString("digest",r.digest).putLong("size",r.size).putString("notes",r.notes);
        }
        e.apply();return new Result(r,error);
    }
    static void notifyNew(Context c,Release r){
        if(r==null||!automatic(c))return;
        SharedPreferences p=prefs(c);
        if(r.tag.equals(p.getString("notified","")))return;
        if(Build.VERSION.SDK_INT>=33&&c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)return;
        NotificationManager manager=(NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE);
        if(manager==null||!manager.areNotificationsEnabled())return;
        try{
            NotificationChannel channel=new NotificationChannel(CHANNEL,"به‌روزرسانی FaBoard",NotificationManager.IMPORTANCE_DEFAULT);
            manager.createNotificationChannel(channel);
            if(manager.getNotificationChannel(CHANNEL).getImportance()==NotificationManager.IMPORTANCE_NONE)return;
            PendingIntent open=PendingIntent.getActivity(c,0,new Intent(c,UpdateActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
            Notification n=new Notification.Builder(c,CHANNEL).setSmallIcon(R.drawable.ic_update_notify).setContentTitle("به‌روزرسانی FaBoard")
                .setContentText("نسخهٔ "+r.tag.substring(1)+" آماده است. برای بررسی و نصب لمس کنید.").setContentIntent(open).setAutoCancel(true).build();
            manager.notify(NOTIFICATION,n);p.edit().putString("notified",r.tag).apply();
        }catch(RuntimeException ignored){}
    }
    static File verifiedFile(Context c){return new File(new File(c.getCacheDir(),"updates"),"verified.apk");}
    private static HttpsURLConnection downloadConnection(Release r)throws IOException{
        if(!UpdatePolicy.validAsset(r.tag,UpdatePolicy.apkName(r.tag),r.url,r.size,r.digest))throw new IOException("Invalid release");
        String current=r.url;
        for(int i=0;i<5;i++){
            interrupted();
            HttpsURLConnection conn=connection(current,"application/octet-stream");
            boolean keep=false;
            try{
                int code=conn.getResponseCode();
                if(code==200){keep=true;return conn;}
                if(code<300||code>399)throw new IOException("Download HTTP "+code);
                String location=conn.getHeaderField("Location");if(location==null)throw new IOException("Redirect missing");
                URI redirected=new URI(current).resolve(location);
                if(!UpdatePolicy.allowedRedirect(redirected))throw new IOException("Unapproved redirect");
                current=redirected.toString();
            }catch(URISyntaxException invalid){throw new IOException("Invalid redirect",invalid);}
            finally{if(!keep)conn.disconnect();}
        }
        throw new IOException("Too many redirects");
    }
    static File download(Context c,Release r,Progress listener)throws Exception{
        if(!UpdatePolicy.newer(r.tag,version(c)))throw new IOException("Version not newer");
        File dest=verifiedFile(c),dir=dest.getParentFile();if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException("Cannot create cache");
        File temp=File.createTempFile("download-",".apk",dir);HttpsURLConnection conn=null;
        try{
            conn=downloadConnection(r);MessageDigest hash=MessageDigest.getInstance("SHA-256");
            long total=0,reported=-1;byte[] buffer=new byte[65536];
            try(InputStream in=conn.getInputStream();FileOutputStream out=new FileOutputStream(temp)){
                int n;while((n=in.read(buffer))!=-1){
                    interrupted();total+=n;if(total>r.size||total>UpdatePolicy.MAX_APK)throw new IOException("Unexpected size");
                    hash.update(buffer,0,n);out.write(buffer,0,n);
                    int progress=(int)(total*100/r.size);if(progress/5!=reported){reported=progress/5;listener.progress(progress);}
                }out.getFD().sync();
            }
            if(total!=r.size||!hex(hash.digest()).equals(UpdatePolicy.sha256(r.digest)))throw new SecurityException("APK SHA-256 mismatch");
            validatePackage(c,temp,r);interrupted();
            Files.move(temp.toPath(),dest.toPath(),StandardCopyOption.REPLACE_EXISTING);return dest;
        }finally{if(conn!=null)conn.disconnect();temp.delete();}
    }
    static void validatePackage(Context c,File apk,Release r)throws Exception{
        PackageManager pm=c.getPackageManager();
        int flags=Build.VERSION.SDK_INT>=28?PackageManager.GET_SIGNING_CERTIFICATES:PackageManager.GET_SIGNATURES;
        PackageInfo installed=pm.getPackageInfo(c.getPackageName(),flags),candidate=pm.getPackageArchiveInfo(apk.getAbsolutePath(),flags);
        if(candidate==null||!c.getPackageName().equals(candidate.packageName)||versionCode(candidate)<=versionCode(installed)
            ||UpdatePolicy.compare(r.tag,candidate.versionName)!=0||!signatures(installed).equals(signatures(candidate)))throw new SecurityException("APK package, version or signer mismatch");
    }
    private static Set<String> signatures(PackageInfo info)throws Exception{
        Signature[] sig=Build.VERSION.SDK_INT>=28&&info.signingInfo!=null?info.signingInfo.getApkContentsSigners():info.signatures;
        if(sig==null||sig.length==0)throw new SecurityException("APK has no signature");
        Set<String> result=new HashSet<>();for(Signature s:sig)result.add(hex(MessageDigest.getInstance("SHA-256").digest(s.toByteArray())));return result;
    }
    private static String hex(byte[] bytes){
        StringBuilder b=new StringBuilder(bytes.length*2);for(byte value:bytes)b.append(String.format(Locale.ROOT,"%02x",value&255));return b.toString();
    }
}

