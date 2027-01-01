// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;

import android.app.*;
import android.os.Bundle;
import android.text.InputFilter;
import android.text.InputType;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import java.util.*;

public final class DictionaryActivity extends Activity {
    private PersonalStore data;
    private KeyboardPrefs.Palette p;
    private LinearLayout page;
    private EditText trigger,phrase,importBox;
    private TextView stats;
    private int editing=-1;
    private String prefill="";
    @Override public void onCreate(Bundle b){
        super.onCreate(b);data=PersonalStore.get(this);
        String value=getIntent().getStringExtra("word");prefill=value==null?"":value;render();
    }
    private EditText input(String placeholder,int max,boolean multi){
        EditText e=new EditText(this);e.setTextColor(p.ink);e.setHintTextColor(p.muted);e.setTextSize(16);e.setHint(placeholder);e.setPadding(Ui.dp(this,12),Ui.dp(this,10),Ui.dp(this,12),Ui.dp(this,10));e.setBackground(Ui.bg(p.key,10,this));e.setGravity(Gravity.TOP|Gravity.RIGHT);
        e.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS|(multi?InputType.TYPE_TEXT_FLAG_MULTI_LINE:0));
        e.setImeOptions(EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING|(multi?EditorInfo.IME_FLAG_NO_ENTER_ACTION:EditorInfo.IME_ACTION_NEXT));e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(max)});e.setSingleLine(!multi);
        e.setOnFocusChangeListener((v,focused)->{if(focused)v.post(()->revealInput(e));});
        return e;
    }
    private void revealFocusedInput(ScrollView scroll){
        View focus=scroll.findFocus();if(focus instanceof EditText)revealInput((EditText)focus);
    }
    private void revealInput(EditText e){
        if(!e.isFocused()||!e.isAttachedToWindow())return;
        android.text.Layout layout=e.getLayout();
        if(layout==null){e.requestRectangleOnScreen(new android.graphics.Rect(0,0,e.getWidth(),Math.min(e.getHeight(),Ui.dp(this,60))),true);return;}
        int caret=Math.max(0,Math.min(e.length(),e.getSelectionEnd()));
        int line=layout.getLineForOffset(caret);
        int y=e.getTotalPaddingTop()+layout.getLineTop(line)-e.getScrollY();
        int bottom=e.getTotalPaddingTop()+layout.getLineBottom(line)-e.getScrollY();
        int top=Math.max(0,Math.min(e.getHeight()-1,y-Ui.dp(this,10)));
        int end=Math.max(top+1,Math.min(e.getHeight(),bottom+Ui.dp(this,12)));
        e.requestRectangleOnScreen(new android.graphics.Rect(0,top,e.getWidth(),end),true);
    }
    private void render(){
        p=KeyboardPrefs.palette(this);ScrollView scroll=new ScrollView(this);scroll.setBackgroundColor(p.canvas);scroll.setFillViewport(true);
        page=Ui.column(this);page.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);int pad=Ui.dp(this,17);page.setPadding(pad,pad,pad,pad);scroll.addView(page);setContentView(scroll);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        if(android.os.Build.VERSION.SDK_INT>=35){
            // Target SDK 35 enforces edge-to-edge. Resize the visible scrolling area for the IME,
            // not just for system bars; otherwise the learning field sits behind the keyboard.
            getWindow().setDecorFitsSystemWindows(false);
            scroll.setClipToPadding(true);
            scroll.setOnApplyWindowInsetsListener((v,insets)->{
                android.graphics.Insets bars=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
                android.graphics.Insets ime=insets.getInsets(WindowInsets.Type.ime());
                int bottom=Math.max(bars.bottom,ime.bottom);
                boolean changed=v.getPaddingBottom()!=bottom;
                v.setPadding(bars.left,bars.top,bars.right,bottom);
                if(changed&&insets.isVisible(WindowInsets.Type.ime()))scroll.post(()->revealFocusedInput(scroll));
                return insets;
            });
            scroll.requestApplyInsets();
        }
        Ui.add(page,Ui.button(this,"← بازگشت",p.action,p.ink,this::finish),43,0);
        Ui.add(page,Ui.text(this,"دیکشنری شخصی FaBoard",24,p.ink,true),-2,16);
        Ui.add(page,Ui.text(this,"با تایپ میان‌بر، عبارت کامل در پیشنهادها دیده می‌شود. برای یک میان‌بر می‌توانی چند عبارت ثبت کنی. درج عبارت فقط با لمس پیشنهاد انجام می‌شود.",14,p.muted,false),-2,7);
        Ui.add(page,Ui.text(this,"میان‌بر",15,p.ink,true),-2,16);trigger=input("مثال: خانه",40,false);Ui.add(page,trigger,52,5);
        Ui.add(page,Ui.text(this,"عبارت کامل",15,p.ink,true),-2,10);phrase=input("مثال: خیابان قرآن، نشانی دلخواه",500,true);Ui.add(page,phrase,86,5);
        ArrayList<ShortcutBook.Entry> entries=data.list();
        if(editing>=0&&editing<entries.size()){trigger.setText(entries.get(editing).key);phrase.setText(entries.get(editing).phrase);}
        else if(!prefill.isEmpty()){trigger.setText(prefill);phrase.setText(prefill);prefill="";}
        LinearLayout form=Ui.row(this);
        Ui.weight(form,Ui.button(this,editing>=0?"ذخیره ویرایش":"افزودن به دیکشنری",p.accent,p.accentText,()->{
            String k=trigger.getText().toString(),v=phrase.getText().toString();
            if(!data.put(editing,k,v)){Toast.makeText(this,"میان‌بر باید یک واژه باشد؛ عبارت خالی یا تکراری نباشد.",Toast.LENGTH_LONG).show();return;}
            editing=-1;hideKeyboard();render();Toast.makeText(this,"ذخیره شد",Toast.LENGTH_SHORT).show();
        }),3,48,2);
        if(editing>=0)Ui.weight(form,Ui.button(this,"لغو ویرایش",p.action,p.ink,()->{editing=-1;render();}),1,48,2);
        Ui.add(page,form,-2,8);
        Ui.add(page,Ui.text(this,"میان‌برهای ثبت‌شده ("+entries.size()+")",18,p.ink,true),-2,20);
        if(entries.isEmpty())Ui.add(page,Ui.text(this,"هنوز میان‌بری ثبت نشده است.",14,p.muted,false),-2,7);
        for(int i=0;i<entries.size();i++){
            final int index=i;ShortcutBook.Entry s=entries.get(i);LinearLayout card=Ui.column(this);card.setBackground(Ui.bg(p.key,10,this));card.setPadding(Ui.dp(this,10),Ui.dp(this,8),Ui.dp(this,10),Ui.dp(this,8));
            Ui.add(card,Ui.text(this,s.key,17,p.accent,true),-2,0);TextView value=Ui.text(this,s.phrase,15,p.ink,false);value.setMaxLines(3);Ui.add(card,value,-2,4);
            LinearLayout controls=Ui.row(this);Ui.weight(controls,Ui.button(this,"ویرایش",p.action,p.ink,()->{editing=index;render();trigger.requestFocus();}),1,36,2);Ui.weight(controls,Ui.button(this,"حذف",p.action,p.error,()->new AlertDialog.Builder(this).setMessage("این میان‌بر حذف شود؟").setPositiveButton("حذف",(d,w)->{data.remove(index);editing=-1;render();}).setNegativeButton("لغو",null).show()),1,36,2);Ui.add(card,controls,-2,5);Ui.add(page,card,-2,7);
        }
        Ui.add(page,Ui.button(this,"حذف یک واژهٔ یادگرفته‌شده",p.action,p.ink,()->{
            String word=trigger.getText().toString().trim();
            if(!LearningModel.validWord(word)){Toast.makeText(this,"واژه را در کادر میان‌بر وارد کن",Toast.LENGTH_SHORT).show();return;}
            new AlertDialog.Builder(this).setMessage("واژه و آمار مرتبط از یادگیری حذف شوند؟").setNegativeButton("لغو",null).setPositiveButton("حذف",(d,w)->{
                boolean removed=data.forgetWord(word);refreshStats();Toast.makeText(this,removed?"حذف شد":"واژه در حافظه نبود",Toast.LENGTH_SHORT).show();
            }).show();
        }),46,8);
        Ui.add(page,Ui.text(this,"یادگیری از نوشته‌های قبلی",18,p.ink,true),-2,24);
        stats=Ui.text(this,"",14,p.muted,false);Ui.add(page,stats,-2,6);refreshStats();
        Ui.add(page,Ui.button(this,"مدیریت یادگیری‌ها",p.accent,p.accentText,()->{hideKeyboard();startActivity(new android.content.Intent(this,LearningActivity.class));}),46,8);
        Ui.add(page,Ui.text(this,"متن‌های دلخواه را اینجا بچسبان. از آن‌ها فقط فراوانی کلمات و ارتباط دو یا سه کلمه‌ای یاد گرفته می‌شود؛ متن کامل ذخیره نمی‌شود. اطلاعات حساس وارد نکن.",14,p.muted,false),-2,8);
        importBox=input("چند جمله یا نوشتهٔ قبلی…",60000,true);Ui.add(page,importBox,125,7);
        Ui.add(page,Ui.button(this,"یادگیری از متن واردشده",p.accent,p.accentText,()->{
            String text=importBox.getText().toString();if(text.trim().isEmpty()){Toast.makeText(this,"ابتدا متن را وارد کن.",Toast.LENGTH_SHORT).show();return;}
            new AlertDialog.Builder(this).setMessage("فقط آمار واژه‌ها و ترتیب دو یا سه واژه روی گوشی ذخیره می‌شود. ادامه می‌دهی؟").setPositiveButton("یادگیری",(d,w)->{
                int n=data.learnText(text);importBox.setText("");hideKeyboard();refreshStats();Toast.makeText(this,n+" واژه پردازش شد",Toast.LENGTH_SHORT).show();
            }).setNegativeButton("لغو",null).show();
        }),48,7);
        Ui.add(page,Ui.button(this,"پاک کردن همهٔ یادگیری‌ها و ایمیل‌ها",p.action,p.error,()->new AlertDialog.Builder(this).setMessage("آمار واژه‌ها، ارتباط‌ها، اصلاح‌ها و ایمیل‌های آموخته‌شده پاک می‌شود؛ میان‌برهای شخصی باقی می‌مانند.").setPositiveButton("پاک کردن",(d,w)->{data.clearLearning();refreshStats();}).setNegativeButton("لغو",null).show()),48,16);
        page.setFocusableInTouchMode(true);page.requestFocus();
    }
    @Override protected void onResume(){super.onResume();refreshStats();}
    private void refreshStats(){if(stats!=null)stats.setText(data.wordCount()+" واژهٔ شخصی · "+data.contextCount()+" ارتباط · "+data.correctionsCount()+" اصلاح شخصی · "+data.emailCount()+" ایمیل");}
    private void hideKeyboard(){android.view.inputmethod.InputMethodManager imm=(android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE);View v=getCurrentFocus();if(imm!=null&&v!=null)imm.hideSoftInputFromWindow(v.getWindowToken(),0);}
}
