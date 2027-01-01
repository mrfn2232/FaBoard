// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;
import android.app.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.concurrent.atomic.AtomicBoolean;

public final class VoiceModelsActivity extends Activity {
    private final AtomicBoolean cancelled=new AtomicBoolean();
    private boolean downloading;
    private KeyboardPrefs.Palette p;
    private LinearLayout page;
    private TextView status,download,remove;
    private ProgressBar progress;
    private Switch spanish;
    @Override public void onCreate(Bundle saved){
        super.onCreate(saved);p=KeyboardPrefs.palette(this);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(p.canvas);
        page=Ui.column(this);page.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        int pad=Ui.dp(this,18);page.setPadding(pad,pad,pad,pad);scroll.addView(page);setContentView(scroll);
        if(Build.VERSION.SDK_INT>=35)scroll.setOnApplyWindowInsetsListener((v,i)->{android.graphics.Insets b=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(b.left,b.top,b.right,b.bottom);return i;});
        Ui.add(page,Ui.button(this,"← بازگشت",p.action,p.ink,this::finish),44,0);
        Ui.add(page,Ui.text(this,"زبان‌های تایپ صوتی",24,p.ink,true),-2,16);
        Ui.add(page,Ui.text(this,"مدل فارسی ترکیبی و انگلیسی همراه برنامه نصب شده‌اند. اسپانیایی پس از یک بار دانلود آفلاین کار می‌کند.",15,p.muted,false),-2,8);
        Switch mixed=new Switch(this);mixed.setText("فارسی v2 · کلمات انگلیسی در جملهٔ فارسی");mixed.setTextColor(p.ink);mixed.setChecked(KeyboardPrefs.flag(this,"voice_mixed",true));
        mixed.setOnCheckedChangeListener((b,v)->KeyboardPrefs.of(this).edit().putBoolean("voice_mixed",v).apply());Ui.add(page,mixed,58,10);
        Ui.add(page,Ui.text(this,"برای تشخیص خودکار زبان در سطح جمله با مدل قدیمی، گزینهٔ فارسی ترکیبی را خاموش کنید.",13,p.muted,false),-2,4);
        Ui.add(page,Ui.text(this,"Español · اسپانیایی",19,p.accent,true),-2,20);
        status=Ui.text(this,"",15,p.ink,false);Ui.add(page,status,-2,8);
        progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);progress.setMax(100);Ui.add(page,progress,10,8);
        download=Ui.button(this,"",p.accent,p.accentText,this::downloadOrCancel);Ui.add(page,download,48,8);
        remove=Ui.button(this,"حذف مدل اسپانیایی",p.action,p.error,()->new AlertDialog.Builder(this).setMessage("فایل مدل اسپانیایی حذف شود؟").setNegativeButton("لغو",null).setPositiveButton("حذف",(d,w)->{
            if(VoiceModels.spanish(this).delete()||!VoiceModels.ready(this)){KeyboardPrefs.of(this).edit().putBoolean("voice_spanish",false).apply();update();}
        }).show());Ui.add(page,remove,44,8);
        spanish=new Switch(this);spanish.setText("شروع دیکته با زبان اسپانیایی");spanish.setTextColor(p.ink);spanish.setChecked(KeyboardPrefs.flag(this,"voice_spanish",false)&&VoiceModels.ready(this));
        spanish.setOnCheckedChangeListener((b,v)->KeyboardPrefs.of(this).edit().putBoolean("voice_spanish",v&&VoiceModels.ready(this)).apply());Ui.add(page,spanish,54,12);
        Ui.add(page,Ui.text(this,"هنگام ضبط نیز با کلید زبان بالای کیبورد بین FA، EN و ES جابه‌جا شوید. زبان صفحه‌کلید تغییر نمی‌کند.",14,p.muted,false),-2,8);
        update();
    }
    private void update(){
        boolean ready=VoiceModels.ready(this);status.setText(ready?"دانلود شده · آمادهٔ استفادهٔ آفلاین":"نیاز به دانلود یک‌بارهٔ ۳۲٫۲ مگابایت");
        progress.setVisibility(downloading?View.VISIBLE:View.GONE);download.setText(downloading?"لغو دانلود":ready?"دانلود مجدد":"دانلود مدل اسپانیایی");
        remove.setEnabled(ready&&!downloading);spanish.setEnabled(ready&&!downloading);if(!ready)spanish.setChecked(false);
    }
    private void downloadOrCancel(){
        if(downloading){cancelled.set(true);download.setEnabled(false);status.setText("در حال لغو…");return;}
        cancelled.set(false);downloading=true;progress.setProgress(0);update();
        android.content.Context app=getApplicationContext();
        new Thread(()->{
            String result;
            try{VoiceModels.download(app,cancelled::get,pct->runOnUiThread(()->{if(!isDestroyed()){progress.setProgress(pct);status.setText(pct==100?"در حال بررسی و نصب مدل…":"در حال دانلود: "+pct+"٪");}}));result="مدل آماده است";}
            catch(Exception e){result=cancelled.get()?"دانلود لغو شد":"دانلود ناموفق؛ اینترنت و فضای آزاد را بررسی کنید";}
            final String message=result;runOnUiThread(()->{if(isDestroyed())return;downloading=false;download.setEnabled(true);update();Toast.makeText(this,message,Toast.LENGTH_LONG).show();});
        },"faboard-model-download").start();
    }
    @Override protected void onDestroy(){cancelled.set(true);super.onDestroy();}
}
