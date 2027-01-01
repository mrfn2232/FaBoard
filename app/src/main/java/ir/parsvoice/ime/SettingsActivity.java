// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;

import android.app.Activity;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.*;
import android.widget.*;

public final class SettingsActivity extends Activity {
    private SharedPreferences prefs;
    private KeyboardPrefs.Palette p;
    private LinearLayout page;
    private static final int EXPORT=81,IMPORT=82;
    private static final String[] BOOLS={"learn","email_suggest","english","emoji_row","number_row","compact_layout","word_delete","clipboard_history","voice_auto_language","voice_mixed","voice_spanish","voice_punctuation","voice_paragraph","last_number_pad","pad_persian_digits","key_hint","glide","trail","suggest","autocorrect","double_space","auto_caps","haptic","sound","pause_media"};
    private static final String[] STRINGS={"theme","color","side"};
    private static final String[] INTS={"key_height","key_font","width","voice_silence_seconds"};
    private void backupPicker(boolean restore){
        android.content.Intent intent=new android.content.Intent(restore?android.content.Intent.ACTION_OPEN_DOCUMENT:android.content.Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(android.content.Intent.CATEGORY_OPENABLE);intent.setType("application/octet-stream");
        if(!restore)intent.putExtra(android.content.Intent.EXTRA_TITLE,"FaBoard-backup.fbk");
        try{startActivityForResult(intent,restore?IMPORT:EXPORT);}catch(Exception e){Toast.makeText(this,"انتخاب فایل ممکن نشد",Toast.LENGTH_LONG).show();}
    }
    @Override protected void onActivityResult(int request,int result,android.content.Intent data){
        super.onActivityResult(request,result,data);
        if((request!=EXPORT&&request!=IMPORT)||result!=RESULT_OK||data==null||data.getData()==null)return;
        boolean restore=request==IMPORT;android.net.Uri uri=data.getData();
        EditText pass=new EditText(this);pass.setSingleLine(true);pass.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        pass.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        new android.app.AlertDialog.Builder(this).setTitle(restore?"بازیابی نسخهٔ پشتیبان":"رمز نسخهٔ پشتیبان").setMessage(restore?"بازیابی، یادگیری و تنظیمات فعلی را با داده‌های فایل جایگزین می‌کند. رمز فایل را وارد کنید.":"حداقل ۸ نویسه؛ این رمز برای بازیابی لازم است. فایل شامل دیکشنری و ایمیل‌های ذخیره‌شده است.").setView(pass).setNegativeButton("لغو",null).setPositiveButton(restore?"بازیابی":"ذخیره",(d,w)->{
            char[] password=pass.getText().toString().toCharArray();pass.setText("");
            if(password.length<8){java.util.Arrays.fill(password,'\0');Toast.makeText(this,"رمز حداقل ۸ نویسه لازم است",Toast.LENGTH_LONG).show();return;}
            new Thread(()->{
                try{
                    if(restore){
                        byte[] raw;
                        try(java.io.InputStream in=getContentResolver().openInputStream(uri);java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream()){
                            if(in==null)throw new java.io.IOException();
                            byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){if(out.size()+n>BackupCodec.MAX+48)throw new java.io.IOException();out.write(b,0,n);}raw=out.toByteArray();
                        }
                        org.json.JSONObject json=new org.json.JSONObject(new String(BackupCodec.decrypt(raw,password),java.nio.charset.StandardCharsets.UTF_8));
                        if(json.getInt("format")!=1)throw new java.io.IOException();
                        org.json.JSONObject settings=json.getJSONObject("settings");
                        SharedPreferences.Editor editor=prefs.edit();
                        for(String k:BOOLS){if(settings.has(k))editor.putBoolean(k,settings.getBoolean(k));else editor.remove(k);}
                        for(String k:STRINGS){if(settings.has(k))editor.putString(k,settings.getString(k));else editor.remove(k);}
                        for(String k:INTS){if(settings.has(k)){int v=settings.getInt(k);int low=k.equals("width")?68:k.equals("key_height")?36:16,high=k.equals("width")?100:k.equals("key_height")?64:26;if(k.equals("voice_silence_seconds")?!SilenceStop.validSeconds(v):v<low||v>high)throw new java.io.IOException();editor.putInt(k,v);}else editor.remove(k);}
                        PersonalStore.get(this).restoreSnapshot(json.getJSONObject("personal"));if(!editor.commit())throw new java.io.IOException();
                    }else{
                        org.json.JSONObject settings=new org.json.JSONObject();java.util.Map<String,?> all=prefs.getAll();
                        for(String k:BOOLS)if(all.containsKey(k))settings.put(k,all.get(k));for(String k:STRINGS)if(all.containsKey(k))settings.put(k,all.get(k));for(String k:INTS)if(all.containsKey(k))settings.put(k,all.get(k));
                        org.json.JSONObject json=new org.json.JSONObject().put("format",1).put("settings",settings).put("personal",PersonalStore.get(this).snapshot());
                        byte[] encrypted=BackupCodec.encrypt(json.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8),password);
                        try(java.io.OutputStream out=getContentResolver().openOutputStream(uri,"wt")){if(out==null)throw new java.io.IOException();out.write(encrypted);}
                    }
                    runOnUiThread(()->{Toast.makeText(this,restore?"بازیابی شد":"پشتیبان ذخیره شد",Toast.LENGTH_LONG).show();if(restore)render();});
                }catch(Exception failure){runOnUiThread(()->Toast.makeText(this,"عملیات ناموفق؛ رمز یا فایل را بررسی کنید",Toast.LENGTH_LONG).show());}
                finally{java.util.Arrays.fill(password,'\0');}
            },"faboard-backup").start();
        }).show();
    }
    @Override public void onCreate(Bundle b){super.onCreate(b);prefs=KeyboardPrefs.of(this);render();}
    private void render(){
        p=KeyboardPrefs.palette(this);
        ScrollView scroll=new ScrollView(this);scroll.setBackgroundColor(p.canvas);scroll.setFillViewport(true);
        page=Ui.column(this);page.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);int pad=Ui.dp(this,18);page.setPadding(pad,pad,pad,pad);
        scroll.addView(page);setContentView(scroll);
        if(android.os.Build.VERSION.SDK_INT>=35)scroll.setOnApplyWindowInsetsListener((v,insets)->{android.graphics.Insets b=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(b.left,b.top,b.right,b.bottom);return insets;});
        getWindow().setStatusBarColor(p.canvas);getWindow().setNavigationBarColor(p.canvas);
        if(android.os.Build.VERSION.SDK_INT>=30&&getWindow().getInsetsController()!=null){
            boolean light=android.graphics.Color.red(p.canvas)>140;int flags=WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS|WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;getWindow().getInsetsController().setSystemBarsAppearance(light?flags:0,flags);
        }
        Ui.add(page,Ui.button(this,"← بازگشت",p.action,p.ink,this::finish),43,0);
        Ui.add(page,Ui.text(this,"تنظیمات FaBoard",27,p.ink,true),-2,20);
        Ui.add(page,Ui.button(this,"دیکشنری شخصی و یادگیری از نوشته‌ها",p.accent,p.accentText,()->startActivity(new android.content.Intent(this,DictionaryActivity.class))),50,12);
        toggle("یادگیری شخصی از تایپ‌های جدید (آفلاین)","learn",true);
        LinearLayout backup=Ui.row(this);Ui.weight(backup,Ui.button(this,"پشتیبان‌گیری",p.action,p.ink,()->backupPicker(false)),1,46,2);Ui.weight(backup,Ui.button(this,"بازیابی",p.action,p.ink,()->backupPicker(true)),1,46,2);Ui.add(page,backup,-2,6);
        toggle("پیشنهاد ایمیل‌های قبلی از دو نویسه (آفلاین)","email_suggest",true);
        Ui.add(page,Ui.button(this,"پاک کردن حافظهٔ ایمیل‌ها",p.action,p.ink,()->new android.app.AlertDialog.Builder(this).setMessage("ایمیل‌های یادگرفته‌شده پاک شوند؟").setNegativeButton("لغو",null).setPositiveButton("پاک کردن",(dialog,which)->PersonalStore.get(this).clearEmails()).show()),42,8);
        Ui.add(page,Ui.text(this,"ظاهر و چیدمان",18,p.accent,true),-2,20);
        LinearLayout colors=Ui.row(this);String[] labels={"سیاه","سفید","آبی","سبز"},palettes={"black","white","blue","green"};int[] swatches={0xff202226,0xffffffff,0xff3c7dd2,0xff188168},fg={0xffeeeeee,0xff232832,0xffffffff,0xffffffff};
        for(int i=0;i<palettes.length;i++){final String selected=palettes[i];String label=(prefs.getString("color","green").equals(selected)?"✓ ":"")+labels[i];TextView tab=Ui.button(this,label,swatches[i],fg[i],()->{prefs.edit().putString("color",selected).apply();render();});Ui.weight(colors,tab,1,46,3);}
        Ui.add(page,colors,-2,9);
        Ui.add(page,Ui.text(this,"حالت روشن و تاریک (برای آبی و سبز)",14,p.muted,false),-2,10);
        String[] themes={"هماهنگ با گوشی","روشن","تاریک"};
        String[] values={"auto","light","dark"};
        RadioGroup group=new RadioGroup(this);group.setOrientation(RadioGroup.VERTICAL);
        String chosen=prefs.getString("theme","auto");
        for(int i=0;i<values.length;i++){
            RadioButton radio=new RadioButton(this);radio.setId(View.generateViewId());radio.setText(themes[i]);radio.setTextColor(p.ink);radio.setTextSize(16);
            radio.setButtonTintList(android.content.res.ColorStateList.valueOf(p.accent));group.addView(radio);radio.setChecked(chosen.equals(values[i]));final String value=values[i];
            radio.setOnClickListener(v->{prefs.edit().putString("theme",value).apply();render();});
        }
        Ui.add(page,group,-2,5);
        slider("ارتفاع کلیدها","key_height",36,64,46," dp");
        slider("اندازه حروف","key_font",16,26,20,"");
        slider("عرض کیبورد","width",68,100,100,"٪");
        Ui.add(page,Ui.text(this,"جهت کیبورد کوچک‌شده",14,p.muted,false),-2,10);
        LinearLayout side=Ui.row(this);
        addChoice(side,"چپ","left");addChoice(side,"وسط","center");addChoice(side,"راست","right");Ui.add(page,side,-2,5);
        toggle("ردیف ایموجی‌های پرکاربرد","emoji_row",true);
        toggle("ردیف اعداد","number_row",true);
        Ui.add(page,Ui.text(this,"مدل چینش کیبورد",15,p.ink,true),-2,10);
        RadioGroup layouts=new RadioGroup(this);layouts.setOrientation(RadioGroup.VERTICAL);
        for(boolean familiar:new boolean[]{false,true}){
            RadioButton radio=new RadioButton(this);radio.setId(View.generateViewId());
            radio.setText(familiar?"چینش آشنا (سبک گوشی سامسونگ)":"FaBoard Classic");
            radio.setTextColor(p.ink);radio.setTextSize(16);
            radio.setButtonTintList(android.content.res.ColorStateList.valueOf(p.accent));
            layouts.addView(radio);
            radio.setChecked(prefs.getBoolean("compact_layout",false)==familiar);
            radio.setOnClickListener(v->{prefs.edit().putBoolean("compact_layout",familiar).apply();});
        }
        Ui.add(page,layouts,-2,4);
        toggle("در ۱۲۳ صفحهٔ عددی اختصاصی باز شود","last_number_pad",false);
        toggle("ارقام فارسی در صفحهٔ عددی","pad_persian_digits",false);
        toggle("نمایش راهنمای نگه‌داشتن کلید","key_hint",true);
        Ui.add(page,Ui.text(this,"تایپ و بازخورد",18,p.accent,true),-2,22);
        toggle("حذف کلمه با نگه‌داشتن یا کشیدن کلید ⌫ به چپ","word_delete",true);
        toggle("تایپ با کشیدن انگشت روی حروف","glide",true);
        toggle("نمایش مسیر حرکت انگشت","trail",true);
        toggle("پیشنهاد کلمات آفلاین","suggest",true);
        toggle("اصلاح خودکار هنگام فاصله (قابل برگشت)","autocorrect",true);
        toggle("دو بار فاصله = نقطه و فاصله","double_space",true);
        toggle("حروف بزرگ انگلیسی ابتدای جمله","auto_caps",true);
        toggle("لرزش هنگام لمس کلید","haptic",true);
        toggle("صدای کلید","sound",false);
        toggle("مکث پخش صدا هنگام دیکته","pause_media",true);
        Ui.add(page,Ui.button(this,"زبان‌های تایپ صوتی · فارسی ترکیبی و اسپانیایی",p.accent,p.accentText,()->startActivity(new android.content.Intent(this,VoiceModelsActivity.class))),52,10);
        toggle("تشخیص خودکار فارسی/انگلیسی با مدل قدیمی (فارسی ترکیبی خاموش)","voice_auto_language",false);
        toggle("نشانه‌گذاری خودکار هنگام پایان جمله در دیکته","voice_punctuation",true);
        toggle("پاراگراف‌بندی متن طولانی در دیکتهٔ تک‌زبانه (آفلاین، آزمایشی)","voice_paragraph",false);
        int[] times={0,5,8,15,30};String[] silenceLabels={"دستی (غیرفعال)","۵ ثانیه","۸ ثانیه","۱۵ ثانیه","۳۰ ثانیه"};
        TextView silence=Ui.button(this,"توقف پس از سکوت: "+silenceLabel(times,silenceLabels),p.action,p.ink,()->{});
        silence.setOnClickListener(v->{
            int checked=0;for(int i=0;i<times.length;i++)if(times[i]==prefs.getInt("voice_silence_seconds",0))checked=i;
            new android.app.AlertDialog.Builder(this).setTitle("توقف خودکار دیکته پس از سکوت").setSingleChoiceItems(silenceLabels,checked,(d,which)->{
                prefs.edit().putInt("voice_silence_seconds",times[which]).apply();
                silence.setText("توقف پس از سکوت: "+silenceLabels[which]);d.dismiss();
            }).setNegativeButton("لغو",null).show();
        });Ui.add(page,silence,46,5);
        toggle("تاریخچهٔ موقت کلیپ‌بورد (تا ۱۵ دقیقه؛ هنگام فعال بودن کیبورد)","clipboard_history",false);
        Ui.add(page,Ui.text(this,"تایپ کشیدنی در نسخهٔ اولیهٔ موتور FaBoard است. ممکن است پیشنهاد مناسب همیشه اول نباشد؛ سه گزینه نمایش داده می‌شوند.",14,p.muted,false),-2,12);
        Ui.add(page,Ui.button(this,"بازگردانی تنظیمات ظاهری و تایپ",p.action,p.ink,()->{
            SharedPreferences.Editor e=prefs.edit();for(String k:new String[]{"theme","color","key_height","key_font","width","side","emoji_row","number_row","compact_layout","word_delete","last_number_pad","pad_persian_digits","key_hint","glide","trail","suggest","autocorrect","double_space","auto_caps","haptic","sound","pause_media"})e.remove(k);e.apply();render();
        }),48,18);
        Ui.add(page,Ui.text(this,"یادگیری واژه‌ها، ارتباط آن‌ها و اصلاح‌های انتخابی فقط روی گوشی انجام می‌شود. در فیلدهای خصوصی غیرفعال است. می‌توانی آن را خاموش و داده‌ها را در دیکشنری شخصی پاک کنی.",13,p.muted,false),-2,14);
        Ui.add(page,Ui.button(this,"به‌روزرسانی برنامه",p.accent,p.accentText,()->startActivity(new android.content.Intent(this,UpdateActivity.class))),48,16);
        Ui.add(page,Ui.text(this,"نسخه "+UpdateManager.version(this)+" · پردازش آفلاین؛ اینترنت فقط برای به‌روزرسانی و دانلود مدل",12,p.muted,false),-2,18);
    }
    private String silenceLabel(int[] times,String[] labels){int current=prefs.getInt("voice_silence_seconds",0);for(int i=0;i<times.length;i++)if(times[i]==current)return labels[i];return labels[0];}
    private void addChoice(LinearLayout row,String label,String value){
        boolean selected=prefs.getString("side","center").equals(value);
        TextView b=Ui.button(this,label,selected?p.accent:p.action,selected?p.accentText:p.ink,()->{prefs.edit().putString("side",value).apply();render();});Ui.weight(row,b,1,41,2);
    }
    private void slider(String title,String key,int min,int max,int def,String suffix){
        TextView label=Ui.text(this,title+"  •  "+prefs.getInt(key,def)+suffix,15,p.ink,true);Ui.add(page,label,-2,13);
        SeekBar slider=new SeekBar(this);slider.setMax(max-min);slider.setProgress(prefs.getInt(key,def)-min);slider.setProgressTintList(android.content.res.ColorStateList.valueOf(p.accent));slider.setThumbTintList(android.content.res.ColorStateList.valueOf(p.accent));
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){prefs.edit().putInt(key,s.getProgress()+min).apply();}public void onProgressChanged(SeekBar s,int n,boolean user){label.setText(title+"  •  "+(n+min)+suffix);}});
        Ui.add(page,slider,42,0);
    }
    private void toggle(String label,String key,boolean fallback){
        Switch s=new Switch(this);s.setText(label);s.setTextColor(p.ink);s.setTextSize(15);
        s.setChecked(prefs.getBoolean(key,fallback));s.setOnCheckedChangeListener((b,v)->prefs.edit().putBoolean(key,v).apply());Ui.add(page,s,48,4);
    }
}

