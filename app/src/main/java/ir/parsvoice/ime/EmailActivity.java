// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Insets;
import android.net.Uri;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Manage the local email memory used for one-tap suggestions (learned, manual, or imported). */
public final class EmailActivity extends Activity {
    private static final int PICK_FILE=4711;
    private KeyboardPrefs.Palette p;
    private LinearLayout page,list;
    private TextView status;
    @Override public void onCreate(Bundle b){super.onCreate(b);render();}
    private void render(){
        p=KeyboardPrefs.palette(this);
        ScrollView scroll=new ScrollView(this);scroll.setBackgroundColor(p.canvas);scroll.setFillViewport(true);
        page=Ui.column(this);page.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);int pad=Ui.dp(this,18);page.setPadding(pad,pad,pad,pad);
        scroll.addView(page);setContentView(scroll);
        if(android.os.Build.VERSION.SDK_INT>=35)scroll.setOnApplyWindowInsetsListener((v,insets)->{Insets i=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(i.left,i.top,i.right,i.bottom);return insets;});
        Ui.add(page,Ui.button(this,"← بازگشت",p.action,p.ink,this::finish),43,0);
        Ui.add(page,Ui.text(this,"حافظهٔ ایمیل FaBoard",25,p.ink,true),-2,16);
        Ui.add(page,Ui.text(this,"ایمیل‌ها فقط روی همین گوشی ذخیره می‌شوند. با تایپ بخشی از آدرس یا حروف اول، مثلاً m.r، پیشنهاد کامل در نوار بالای کیبورد می‌آید.",14,p.muted,false),-2,8);
        EditText input=new EditText(this);input.setHint("name@example.com");input.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);input.setTextColor(p.ink);input.setHintTextColor(p.muted);input.setBackground(Ui.bg(p.key,12,this));input.setPadding(Ui.dp(this,12),Ui.dp(this,10),Ui.dp(this,12),Ui.dp(this,10));
        Ui.add(page,input,50,8);
        LinearLayout actions=Ui.row(this);
        Ui.weight(actions,Ui.button(this,"افزودن ایمیل",p.accent,p.accentText,()->{
            String text=input.getText().toString().trim();
            if(text.isEmpty())return;
            int added=PersonalStore.get(this).importEmails(text);
            input.setText("");setStatus(added>0?"اضافه شد.":"قبلاً ذخیره شده بود یا معتبر نبود.");refreshList();
        }),1.2f,46,2);
        Ui.weight(actions,Ui.button(this,"ورود از فایل متنی",p.action,p.ink,()->{
            Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("text/*");startActivityForResult(i,PICK_FILE);
        }),1.2f,46,2);
        Ui.add(page,actions,-2,6);
        status=Ui.text(this,"",14,p.accent,true);Ui.add(page,status,-2,4);
        list=Ui.column(this);Ui.add(page,list,-2,6);
        Ui.add(page,Ui.button(this,"پاک کردن همهٔ ایمیل‌ها",p.action,p.ink,()->{PersonalStore.get(this).clearEmails();setStatus("همه پاک شد.");refreshList();}),44,12);
        Ui.add(page,Ui.text(this,"فایل متنی می‌تواند یک ایمیل در هر خط باشد؛ ایمیل‌های داخل متن‌های دیگر هم استخراج می‌شوند.",13,p.muted,false),-2,10);
        refreshList();
    }
    private void setStatus(String s){if(status!=null)status.setText(s);}
    private void refreshList(){
        if(list==null)return;list.removeAllViews();
        List<String> emails=PersonalStore.get(this).emailList();
        if(emails.isEmpty()){Ui.add(list,Ui.text(this,"هنوز ایمیلی ذخیره نشده است.",15,p.muted,false),-2,6);return;}
        Ui.add(list,Ui.text(this,emails.size()+" ایمیل ذخیره‌شده",15,p.ink,true),-2,6);
        for(final String email:emails){
            LinearLayout row=Ui.row(this);
            TextView t=Ui.text(this,email,15,p.ink,false);t.setGravity(Gravity.CENTER_VERTICAL);t.setSingleLine(true);t.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);t.setPadding(Ui.dp(this,10),0,Ui.dp(this,10),0);t.setBackground(Ui.bg(p.key,10,this));
            Ui.weight(row,t,1,42,2);
            Ui.weight(row,Ui.button(this,"حذف",p.action,p.muted,()->{PersonalStore.get(this).removeEmail(email);refreshList();}),0.45f,42,2);
            Ui.add(list,row,46,2);
        }
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request!=PICK_FILE||result!=RESULT_OK||data==null||data.getData()==null)return;
        try(InputStream in=getContentResolver().openInputStream(data.getData())){
            if(in==null){setStatus("فایل باز نشد.");return;}
            ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buf=new byte[8192];int n,limit=512*1024;while((n=in.read(buf))>0&&out.size()<limit)out.write(buf,0,Math.min(n,limit-out.size()));
            int added=PersonalStore.get(this).importEmails(new String(out.toByteArray(),StandardCharsets.UTF_8));
            setStatus(added+" ایمیل جدید از فایل اضافه شد.");refreshList();
        }catch(Exception e){setStatus("خواندن فایل ممکن نشد.");}
    }
}
