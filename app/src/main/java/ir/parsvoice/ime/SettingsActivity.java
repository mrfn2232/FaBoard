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
        Ui.add(page,Ui.text(this,"انتخاب کیبورد",18,p.accent,true),-2,16);
        Ui.add(page,Ui.text(this,"بین کیبورد FaBoard و حالت «سبک سامسونگ» یکی را انتخاب کن. «سبک سامسونگ» یک پیاده‌سازی مستقل داخل خود FaBoard است: چیدمان، نوار ابزار بالا، کلیدهای گرد و رنگ‌بندی تخت شبیه One UI. همه امکانات FaBoard (تایپ صوتی آفلاین، تایپ کشیدنی، یادگیری، پیشنهاد ایمیل و بنر رمز) در هر دو حالت کار می‌کنند.",14,p.muted,false),-2,8);
        LinearLayout styles=Ui.row(this);String[] styleLabels={"کیبورد FaBoard","سبک سامسونگ"};String[] styleValues={KeyboardPrefs.STYLE_FABOARD,KeyboardPrefs.STYLE_SAMSUNG};
        for(int i=0;i<styleValues.length;i++){
            final String value=styleValues[i];boolean selected=KeyboardPrefs.style(this).equals(value);
            TextView b=Ui.button(this,(selected?"✓ ":"")+styleLabels[i],selected?p.accent:p.action,selected?p.accentText:p.ink,()->{prefs.edit().putString("kb_style",value).apply();render();});
            Ui.weight(styles,b,1,48,3);
        }
        Ui.add(page,styles,-2,8);
        Ui.add(page,Ui.text(this,"نکته: کیبورد واقعی سامسونگ برنامه‌ای جداست و داخل FaBoard اجرا نمی‌شود. اگر آن را می‌خواهی، از تنظیمات گوشی Samsung Keyboard را فعال کن؛ برای آن حالت، بنر رمز زیر همین کیبورد در MySMS نشان داده می‌شود.",13,p.muted,false),-2,8);
        Ui.add(page,Ui.text(this,"حافظهٔ ایمیل",18,p.accent,true),-2,18);
        Ui.add(page,Ui.text(this,"هر ایمیلی که یک بار تایپ کنی ذخیره می‌شود. بعداً با تایپ پیشوند یا حروف اول، مثلاً m.r، بقیهٔ آدرس در نوار پیشنهاد کامل می‌شود. ایمیل‌های قبلی را هم می‌توانی دستی وارد کنی یا از فایل متنی بیاوری.",14,p.muted,false),-2,6);
        Ui.add(page,Ui.button(this,"ایمیل‌های ذخیره‌شده، افزودن دستی و ورود از فایل",p.accent,p.accentText,()->startActivity(new android.content.Intent(this,EmailActivity.class))),50,12);
        Ui.add(page,Ui.button(this,"دیکشنری شخصی و یادگیری از نوشته‌ها",p.accent,p.accentText,()->startActivity(new android.content.Intent(this,DictionaryActivity.class))),50,12);
        toggle("یادگیری شخصی از تایپ‌های جدید (آفلاین)","learn",true);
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
        toggle("در ۱۲۳ صفحهٔ عددی اختصاصی باز شود","last_number_pad",false);
        toggle("ارقام فارسی در صفحهٔ عددی","pad_persian_digits",false);
        toggle("نمایش راهنمای نگه‌داشتن کلید","key_hint",true);
        Ui.add(page,Ui.text(this,"تایپ و بازخورد",18,p.accent,true),-2,22);
        toggle("تایپ با کشیدن انگشت روی حروف","glide",true);
        toggle("نمایش مسیر حرکت انگشت","trail",true);
        toggle("پیشنهاد کلمات آفلاین","suggest",true);
        toggle("اصلاح خودکار هنگام فاصله (قابل برگشت)","autocorrect",true);
        toggle("دو بار فاصله = نقطه و فاصله","double_space",true);
        toggle("حروف بزرگ انگلیسی ابتدای جمله","auto_caps",true);
        toggle("لرزش هنگام لمس کلید","haptic",true);
        toggle("صدای کلید","sound",false);
        toggle("مکث پخش صدا هنگام دیکته","pause_media",true);
        Ui.add(page,Ui.text(this,"تایپ کشیدنی در نسخهٔ اولیهٔ موتور FaBoard است. ممکن است پیشنهاد مناسب همیشه اول نباشد؛ سه گزینه نمایش داده می‌شوند.",14,p.muted,false),-2,12);
        Ui.add(page,Ui.button(this,"بازگردانی تنظیمات ظاهری و تایپ",p.action,p.ink,()->{
            SharedPreferences.Editor e=prefs.edit();for(String k:new String[]{"theme","color","key_height","key_font","width","side","emoji_row","number_row","last_number_pad","pad_persian_digits","key_hint","glide","trail","suggest","autocorrect","double_space","auto_caps","haptic","sound","pause_media"})e.remove(k);e.apply();render();
        }),48,18);
        Ui.add(page,Ui.text(this,"یادگیری واژه‌ها، ارتباط آن‌ها و اصلاح‌های انتخابی فقط روی گوشی انجام می‌شود. در فیلدهای خصوصی غیرفعال است. می‌توانی آن را خاموش و داده‌ها را در دیکشنری شخصی پاک کنی.",13,p.muted,false),-2,14);
        Ui.add(page,Ui.button(this,"به‌روزرسانی برنامه",p.accent,p.accentText,()->startActivity(new android.content.Intent(this,UpdateActivity.class))),48,16);
        Ui.add(page,Ui.text(this,"نسخه ۲.۰ · پردازش آفلاین؛ اینترنت فقط برای به‌روزرسانی",12,p.muted,false),-2,18);
    }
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
