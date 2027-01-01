// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;
import android.app.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.concurrent.atomic.AtomicBoolean;

public final class VoiceModelsActivity extends Activity {
    private final AtomicBoolean cancelled=new AtomicBoolean();
    private Section active;
    private KeyboardPrefs.Palette p;
    private LinearLayout page;
    private Switch mixed,spanish;
    private Section en,es;
    @Override public void onCreate(Bundle saved){
        super.onCreate(saved);p=KeyboardPrefs.palette(this);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(p.canvas);
        page=Ui.column(this);page.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        int pad=Ui.dp(this,18);page.setPadding(pad,pad,pad,pad);scroll.addView(page);setContentView(scroll);
        if(Build.VERSION.SDK_INT>=35)scroll.setOnApplyWindowInsetsListener((v,i)->{android.graphics.Insets b=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(b.left,b.top,b.right,b.bottom);return i;});
        Ui.add(page,Ui.button(this,"← بازگشت",p.action,p.ink,this::finish),44,0);
        Ui.add(page,Ui.text(this,"زبان‌های تایپ صوتی",24,p.ink,true),-2,16);
        Ui.add(page,Ui.text(this,"فارسی v2 همراه برنامه نصب شده است. برای انگلیسی کامل و اسپانیایی می‌توان مدل‌ها را جداگانه دانلود کرد.",15,p.muted,false),-2,8);
        Ui.add(page,Ui.button(this,"واژه‌های انگلیسی در دیکته",p.accent,p.accentText,()->startActivity(new android.content.Intent(this,VoiceWordsActivity.class))),48,10);
        en=new Section(true,"English · انگلیسی و مدل قبلی فارسی","۳۰٫۱ مگابایت");
        mixed=new Switch(this);mixed.setText("استفاده از مدل جدید فارسی v2");mixed.setTextColor(p.ink);
        mixed.setChecked(KeyboardPrefs.flag(this,"voice_mixed",true)||!VoiceModels.legacyReady(this));
        mixed.setOnCheckedChangeListener((b,v)->KeyboardPrefs.of(this).edit().putBoolean("voice_mixed",v||!VoiceModels.legacyReady(this)).apply());Ui.add(page,mixed,54,6);
        Ui.add(page,Ui.text(this,"مدل قبلی فقط برای انگلیسی کامل یا تشخیص خودکار زبان جمله لازم است. فارسی ترکیبی با مدل جدید آفلاین می‌ماند.",13,p.muted,false),-2,4);
        es=new Section(false,"Español · اسپانیایی","۳۲٫۲ مگابایت");
        spanish=new Switch(this);spanish.setText("شروع دیکته با زبان اسپانیایی");spanish.setTextColor(p.ink);spanish.setChecked(KeyboardPrefs.flag(this,"voice_spanish",false)&&VoiceModels.ready(this));
        spanish.setOnCheckedChangeListener((b,v)->KeyboardPrefs.of(this).edit().putBoolean("voice_spanish",v&&VoiceModels.ready(this)).apply());Ui.add(page,spanish,54,12);
        Ui.add(page,Ui.text(this,"هنگام ضبط با کلید زبان بین مدل‌های نصب‌شده جابه‌جا شوید.",14,p.muted,false),-2,8);
        update();
    }
    private final class Section {
        final boolean english;final String size;final TextView status,download,remove;final ProgressBar progress;
        Section(boolean english,String title,String size){
            this.english=english;this.size=size;
            Ui.add(page,Ui.text(VoiceModelsActivity.this,title,19,p.accent,true),-2,20);
            status=Ui.text(VoiceModelsActivity.this,"",15,p.ink,false);Ui.add(page,status,-2,8);
            progress=new ProgressBar(VoiceModelsActivity.this,null,android.R.attr.progressBarStyleHorizontal);progress.setMax(100);Ui.add(page,progress,10,8);
            download=Ui.button(VoiceModelsActivity.this,"",p.accent,p.accentText,()->downloadOrCancel(this));Ui.add(page,download,48,8);
            remove=Ui.button(VoiceModelsActivity.this,"حذف مدل",p.action,p.error,()->new AlertDialog.Builder(VoiceModelsActivity.this).setMessage("فقط فایل این مدل صوتی حذف شود؟ داده‌های یادگیری باقی می‌مانند.").setNegativeButton("لغو",null).setPositiveButton("حذف",(d,w)->{
                java.io.File model=english?VoiceModels.legacy(VoiceModelsActivity.this):VoiceModels.spanish(VoiceModelsActivity.this);
                if(model.delete()||!ready()){
                    if(english)KeyboardPrefs.of(VoiceModelsActivity.this).edit().putBoolean("voice_mixed",true).apply();
                    else KeyboardPrefs.of(VoiceModelsActivity.this).edit().putBoolean("voice_spanish",false).apply();update();
                }
            }).show());Ui.add(page,remove,44,8);
        }
        boolean ready(){return english?VoiceModels.legacyReady(VoiceModelsActivity.this):VoiceModels.ready(VoiceModelsActivity.this);}
        void update(){boolean ready=ready();status.setText(ready?"نصب شده · آمادهٔ استفادهٔ آفلاین":"دانلود یک‌بارهٔ "+size);progress.setVisibility(active==this?View.VISIBLE:View.GONE);download.setEnabled(active==null||active==this);download.setText(active==this?"لغو دانلود":ready?"دانلود مجدد":"دانلود مدل");remove.setEnabled(ready&&active==null);}
    }
    private void update(){
        en.update();es.update();mixed.setEnabled(en.ready()&&active==null);if(!en.ready())mixed.setChecked(true);
        spanish.setEnabled(es.ready()&&active==null);if(!es.ready())spanish.setChecked(false);
    }
    private void downloadOrCancel(Section section){
        if(active!=null){if(active==section){cancelled.set(true);section.download.setEnabled(false);section.status.setText("در حال لغو…");}return;}
        active=section;cancelled.set(false);section.progress.setProgress(0);update();
        android.content.Context app=getApplicationContext();
        new Thread(()->{
            String result;
            try{VoiceModels.download(app,section.english,cancelled::get,pct->runOnUiThread(()->{if(!isDestroyed()){section.progress.setProgress(pct);section.status.setText(pct==100?"در حال بررسی و نصب مدل…":"در حال دانلود: "+pct+"٪");}}));result="مدل آماده است";}
            catch(Exception e){result=cancelled.get()?"دانلود لغو شد":"دانلود ناموفق؛ اینترنت و فضای آزاد را بررسی کنید";}
            final String message=result;runOnUiThread(()->{if(isDestroyed())return;active=null;update();Toast.makeText(this,message,Toast.LENGTH_LONG).show();});
        },"faboard-model-download").start();
    }
    @Override protected void onDestroy(){cancelled.set(true);super.onDestroy();}
}
