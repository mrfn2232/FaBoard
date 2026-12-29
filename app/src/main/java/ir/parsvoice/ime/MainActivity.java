// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.provider.Settings;
import android.view.*;
import android.view.inputmethod.InputMethodInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;

public final class MainActivity extends Activity {
    private TextView micStatus, keyboardStatus, pickStatus, updateButton;
    private InputMethodManager imm;
    private boolean permissionAsked;
    @Override public void onCreate(Bundle b) {
        super.onCreate(b);UpdateManager.schedule(this);
        imm=(InputMethodManager)getSystemService(Context.INPUT_METHOD_SERVICE);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(Ui.BG);
        LinearLayout page=Ui.column(this);page.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        int pad=Ui.dp(this,20);page.setPadding(pad,pad,pad,pad);
        page.setFitsSystemWindows(true);scroll.addView(page);
        setContentView(scroll);
        if(android.os.Build.VERSION.SDK_INT>=35) scroll.setOnApplyWindowInsetsListener((v,insets)->{
            android.graphics.Insets bars=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            v.setPadding(bars.left,bars.top,bars.right,bars.bottom);return insets;
        });
        TextView brand=Ui.text(this,"FaBoard",32,Ui.INK,true);
        Ui.add(page,brand,-2,8);
        Ui.add(page,Ui.text(this,"کیبورد صوتی آفلاین فارسی و انگلیسی",17,Ui.SUB,false),-2,4);
        LinearLayout offline=Ui.column(this);
        offline.setBackground(Ui.bg(Ui.SOFT,18,this));offline.setPadding(pad,pad,pad,pad);
        Ui.add(offline,Ui.text(this,"●  تمام پردازش روی گوشی",18,Ui.GREEN,true),-2,0);
        Ui.add(offline,Ui.text(this,"مدل TinyASR داخل برنامه است. صدا و دیکته به اینترنت فرستاده یا ذخیره نمی‌شوند. تنظیمات، دیکشنری شخصی و شمارش ارتباط واژه‌ها فقط روی گوشی ذخیره می‌شوند.",14,Ui.INK,false),-2,8);
        Ui.add(page,offline,-2,18);
        Ui.add(page,Ui.text(this,"راه‌اندازی کیبورد",21,Ui.INK,true),-2,22);
        micStatus=Ui.text(this,"۱. مجوز میکروفون",15,Ui.INK,true);
        Ui.add(page,micStatus,-2,12);
        Ui.add(page,Ui.button(this,"دادن مجوز میکروفون",Ui.GREEN,Ui.WHITE,()->{
            if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED){refresh();return;}
            if(permissionAsked && !shouldShowRequestPermissionRationale(Manifest.permission.RECORD_AUDIO)) {
                startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:"+getPackageName())));
            } else {permissionAsked=true;requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},10);}
        }),49,6);
        keyboardStatus=Ui.text(this,"۲. فعال کردن FaBoard",15,Ui.INK,true);Ui.add(page,keyboardStatus,-2,14);
        Ui.add(page,Ui.button(this,"باز کردن تنظیمات کیبورد",Ui.GREEN,Ui.WHITE,()->startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))),49,6);
        pickStatus=Ui.text(this,"۳. انتخاب کیبورد",15,Ui.INK,true);Ui.add(page,pickStatus,-2,14);
        Ui.add(page,Ui.button(this,"انتخاب FaBoard",Ui.GREEN,Ui.WHITE,()->imm.showInputMethodPicker()),49,6);
        Ui.add(page,Ui.button(this,"تنظیمات ظاهر و تایپ",Ui.SOFT,Ui.INK,()->startActivity(new Intent(this,SettingsActivity.class))),49,16);
        Ui.add(page,Ui.button(this,"دیکشنری شخصی",Ui.SOFT,Ui.INK,()->startActivity(new Intent(this,DictionaryActivity.class))),49,8);
        updateButton=Ui.button(this,"به‌روزرسانی برنامه",Ui.SOFT,Ui.INK,()->startActivity(new Intent(this,UpdateActivity.class)));
        Ui.add(page,updateButton,49,8);
        Ui.add(page,Ui.text(this,"آزمایش تایپ صوتی",21,Ui.INK,true),-2,23);
        EditText test=new EditText(this);test.setHint("اینجا لمس کنید و صحبت کنید…");
        test.setTextSize(17);test.setMinLines(3);test.setMaxLines(6);
        test.setGravity(Gravity.TOP|Gravity.RIGHT);test.setPadding(pad,pad,pad,pad);
        test.setBackground(Ui.bg(Ui.WHITE,14,this));test.setTextColor(Ui.INK);test.setHintTextColor(Ui.SUB);
        test.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        Ui.add(page,test,-2,10);test.setSaveEnabled(false);test.setSingleLine(false);
        Ui.add(page,Ui.text(this,"روی میکروفون بزنید و حرف بزنید؛ متن همان‌جا تایپ می‌شود. برای توقف دوباره روی همان دکمه بزنید. با نگه داشتن کلید 🌐 می‌توانی کیبوردهای دیگر را انتخاب کنی.",14,Ui.SUB,false),-2,12);
        Ui.add(page,Ui.text(this,"نسخه ۲.۰ · TinyASR / GPL-3.0-or-later · ARM64",12,Ui.SUB,false),-2,24);
        page.setFocusableInTouchMode(true);page.requestFocus();
        refresh();
    }
    @Override protected void onResume(){super.onResume();refresh();}
    @Override public void onRequestPermissionsResult(int request,String[] p,int[] r){super.onRequestPermissionsResult(request,p,r);refresh();}
    private void refresh(){
        if(micStatus==null)return;
        boolean mic=checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED;
        boolean enabled=false,selected=false;
        for(InputMethodInfo info:imm.getEnabledInputMethodList()) if(info.getPackageName().equals(getPackageName())) enabled=true;
        String id=Settings.Secure.getString(getContentResolver(),Settings.Secure.DEFAULT_INPUT_METHOD);
        if(id!=null && id.startsWith(getPackageName()+"/"))selected=true;
        micStatus.setText((mic?"✓ ":"۱. ")+"مجوز میکروفون");
        keyboardStatus.setText((enabled?"✓ ":"۲. ")+"فعال کردن FaBoard");
        if(updateButton!=null)updateButton.setText(UpdateManager.cached(this)==null?"به‌روزرسانی برنامه":"● نسخهٔ جدید FaBoard موجود است");
        pickStatus.setText((selected?"✓ ":"۳. ")+"انتخاب کیبورد");
    }
}
