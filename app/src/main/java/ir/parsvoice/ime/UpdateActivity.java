// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.text.DateFormat;
import java.util.Date;
import java.util.concurrent.*;

public final class UpdateActivity extends Activity {
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private TextView status,notes,check,install,notificationButton;
    private boolean busy;
    private UpdateManager.Release latest;
    private final Handler main=new Handler(Looper.getMainLooper());

    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        KeyboardPrefs.Palette p=KeyboardPrefs.palette(this);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(p.canvas);
        LinearLayout page=Ui.column(this);page.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        int pad=Ui.dp(this,18);page.setPadding(pad,pad,pad,pad);scroll.addView(page);setContentView(scroll);
        if(Build.VERSION.SDK_INT>=35)scroll.setOnApplyWindowInsetsListener((v,insets)->{
            android.graphics.Insets b=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(b.left,b.top,b.right,b.bottom);return insets;
        });
        Ui.add(page,Ui.button(this,"← بازگشت",p.action,p.ink,this::finish),43,0);
        Ui.add(page,Ui.text(this,"به‌روزرسانی FaBoard",26,p.ink,true),-2,18);
        Ui.add(page,Ui.text(this,"نسخهٔ نصب‌شده: "+UpdateManager.version(this),17,p.accent,true),-2,10);
        status=Ui.text(this,"",16,p.ink,true);Ui.add(page,status,-2,12);
        check=Ui.button(this,"بررسی به‌روزرسانی",p.accent,p.accentText,this::checkNow);Ui.add(page,check,48,14);
        install=Ui.button(this,"دانلود و نصب",p.accent,p.accentText,this::download);Ui.add(page,install,48,8);
        notes=Ui.text(this,"",14,p.ink,false);Ui.add(page,notes,-2,10);
        Switch automatic=new Switch(this);automatic.setText("بررسی خودکار تقریباً هر ۲۴ ساعت");
        automatic.setTextSize(15);automatic.setTextColor(p.ink);automatic.setChecked(UpdateManager.automatic(this));
        automatic.setOnCheckedChangeListener((v,value)->UpdateManager.automatic(this,value));Ui.add(page,automatic,52,18);
        notificationButton=Ui.button(this,"فعال کردن اعلان به‌روزرسانی",p.action,p.ink,this::enableNotifications);Ui.add(page,notificationButton,48,8);
        Ui.add(page,Ui.text(this,"تایپ، دیکته و دیکشنری همیشه آفلاین‌اند. بررسی نسخه فقط به GitHub متصل می‌شود؛ دانلود فقط با انتخاب شما شروع می‌شود. نصب به تأیید خودتان نیاز دارد.",14,p.muted,false),-2,15);
        Ui.add(page,Ui.button(this,"صفحهٔ رسمی FaBoard در GitHub",p.action,p.ink,()->{
            try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://github.com/"+UpdatePolicy.REPOSITORY)));}catch(ActivityNotFoundException e){Toast.makeText(this,"مرورگر در دسترس نیست",Toast.LENGTH_SHORT).show();}
        }),48,16);
        UpdateManager.schedule(this);refresh();
        if(UpdateManager.automatic(this)&&System.currentTimeMillis()-UpdateManager.lastCheck(this)>=UpdatePolicy.DAY)checkNow();
    }
    @Override public void onResume(){super.onResume();if(!busy&&status!=null)refresh();}
    @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] grants){super.onRequestPermissionsResult(code,permissions,grants);if(!busy)refresh();}
    private void refresh(){
        latest=UpdateManager.cached(this);StringBuilder text=new StringBuilder();
        if(latest!=null)text.append("نسخهٔ ").append(latest.tag.substring(1)).append(" آمادهٔ دانلود است.");
        else if(UpdateManager.lastCheck(this)==0)text.append("هنوز بررسی نشده است.");
        else if(UpdateManager.lastError(this).isEmpty())text.append("برنامه به‌روز است.");
        String error=UpdateManager.lastError(this);if(!error.isEmpty()){if(text.length()>0)text.append("\n");text.append(error);}
        if(UpdateManager.lastCheck(this)>0)text.append("\nآخرین بررسی: ").append(DateFormat.getDateTimeInstance(DateFormat.SHORT,DateFormat.SHORT).format(new Date(UpdateManager.lastCheck(this))));
        status.setText(text);
        install.setVisibility(latest==null?View.GONE:View.VISIBLE);
        if(latest!=null){
            install.setText("دانلود و نصب "+latest.tag.substring(1)+"  •  "+Math.round(latest.size/(1024.0*1024))+" MB");
            notes.setText(latest.notes.isEmpty()?"":"توضیحات انتشار:\n"+latest.notes);
            notes.setVisibility(latest.notes.isEmpty()?View.GONE:View.VISIBLE);
        }else notes.setVisibility(View.GONE);
        NotificationManager nm=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);
        notificationButton.setVisibility(nm!=null&&nm.areNotificationsEnabled()?View.GONE:View.VISIBLE);
        check.setEnabled(true);install.setEnabled(true);
    }
    private void working(String message){
        busy=true;status.setText(message);check.setEnabled(false);install.setEnabled(false);
    }
    private boolean alive(){return !isFinishing()&&!isDestroyed();}
    private void checkNow(){
        if(busy)return;working("در حال بررسی انتشارهای GitHub…");
        worker.execute(()->{
            UpdateManager.Result r=UpdateManager.check(getApplicationContext());
            main.post(()->{if(!alive())return;busy=false;refresh();});
        });
    }
    private void enableNotifications(){
        if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED&&
            (shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)||!UpdateManager.prefs(this).getBoolean("asked_notifications",false))){
            UpdateManager.prefs(this).edit().putBoolean("asked_notifications",true).apply();
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},50201);return;
        }
        try{startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName()));}catch(ActivityNotFoundException ignored){}
    }
    private void download(){
        if(busy||latest==null)return;
        if(!getPackageManager().canRequestPackageInstalls()){
            new AlertDialog.Builder(this).setTitle("اجازه نصب به‌روزرسانی")
                .setMessage("اندروید برای نصب از داخل FaBoard به اجازهٔ نصب برنامه از این منبع نیاز دارد. پس از فعال‌کردن اجازه برای FaBoard، به این صفحه برگرد و دوباره دانلود و نصب را بزن.")
                .setPositiveButton("تنظیمات نصب",(d,w)->{
                    try{startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+getPackageName())));}
                    catch(ActivityNotFoundException e){Toast.makeText(this,"تنظیمات نصب در دسترس نیست",Toast.LENGTH_LONG).show();}
                }).setNegativeButton("لغو",null).show();return;
        }
        UpdateManager.Release selected=latest;working("دانلود فایل جدید… ۰٪");
        worker.execute(()->{
            try{
                UpdateManager.download(getApplicationContext(),selected,percent->main.post(()->{if(alive()&&busy)status.setText("دانلود فایل جدید… "+percent+"٪");}));
                main.post(()->{
                    if(!alive())return;busy=false;refresh();status.setText("فایل بررسی شد. نصب را در صفحهٔ اندروید تأیید کنید.");
                    try{
                        Intent intent=new Intent(Intent.ACTION_VIEW).setDataAndType(UpdateFileProvider.uri(this),"application/vnd.android.package-archive")
                            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                        startActivity(intent);
                    }catch(ActivityNotFoundException|SecurityException e){status.setText("نصب‌کنندهٔ اندروید در دسترس نیست یا اجازهٔ نصب داده نشده است.");}
                });
            }catch(Exception error){main.post(()->{if(!alive())return;busy=false;refresh();
                status.setText(error instanceof SecurityException?"نصب متوقف شد: فایل، نسخه، شناسه یا امضای APK نامعتبر است.":"دانلود انجام نشد؛ اتصال اینترنت یا فضای آزاد را بررسی کنید.");});}
        });
    }
    @Override public void onDestroy(){worker.shutdownNow();main.removeCallbacksAndMessages(null);super.onDestroy();}
}
