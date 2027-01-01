// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;
import android.app.*;
import android.os.*;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import java.util.*;

public final class VoiceWordsActivity extends Activity {
    private VoiceWords words;
    private KeyboardPrefs.Palette p;
    private ListView list;
    private EditText search;
    private TextView count;
    private PersonalStore store;
    @Override public void onCreate(Bundle saved){
        super.onCreate(saved);p=KeyboardPrefs.palette(this);store=PersonalStore.get(this);words=store.voiceWords();
        LinearLayout page=Ui.column(this);page.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);page.setBackgroundColor(p.canvas);
        int pad=Ui.dp(this,12);page.setPadding(pad,pad,pad,pad);setContentView(page);
        if(Build.VERSION.SDK_INT>=35)page.setOnApplyWindowInsetsListener((v,i)->{android.graphics.Insets b=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()),m=i.getInsets(WindowInsets.Type.ime());v.setPadding(pad+b.left,pad+b.top,pad+b.right,pad+Math.max(b.bottom,m.bottom));return i;});
        Ui.add(page,Ui.button(this,"← بازگشت",p.action,p.ink,this::finish),44,0);
        Ui.add(page,Ui.text(this,"واژه‌های انگلیسی در دیکته",22,p.ink,true),-2,12);
        Switch enabled=new Switch(this);enabled.setText("تبدیل واژه‌های انتخابی به املای انگلیسی");enabled.setTextColor(p.ink);enabled.setChecked(KeyboardPrefs.flag(this,"voice_word_latin",true));enabled.setOnCheckedChangeListener((v,b)->KeyboardPrefs.of(this).edit().putBoolean("voice_word_latin",b).apply());Ui.add(page,enabled,56,4);
        Ui.add(page,Ui.button(this,"+ افزودن واژه",p.accent,p.accentText,()->edit(null)),46,8);
        Ui.add(page,Ui.text(this,"برای ویرایش یا حذف روی هر مورد بزنید. فقط واژه‌ها و عبارت‌های دقیق این فهرست تبدیل می‌شوند.",13,p.muted,false),-2,6);
        search=new EditText(this);search.setSingleLine(true);search.setTextColor(p.ink);search.setHintTextColor(p.muted);search.setHint("جستجوی فارسی یا English");
        search.setImeOptions(EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);Ui.add(page,search,46,4);
        count=Ui.text(this,"",13,p.muted,false);Ui.add(page,count,-2,4);
        list=new ListView(this);list.setDivider(null);page.addView(list,new LinearLayout.LayoutParams(-1,0,1));refresh();
        search.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){refresh();}
            public void afterTextChanged(android.text.Editable e){}
        });
    }
    private void refresh(){
        Map<String,String> entries=words.entries();ArrayList<String> keys=new ArrayList<>();
        String q=search==null?"":VoiceWords.key(search.getText().toString()).toLowerCase(Locale.ROOT);
        for(Map.Entry<String,String> e:entries.entrySet())if(q.isEmpty()||e.getKey().contains(q)||e.getValue().toLowerCase(Locale.ROOT).contains(q.replace('‌',' ')))keys.add(e.getKey());
        count.setText(keys.size()+" مورد از "+entries.size()+" واژه و عبارت");
        list.setAdapter(new BaseAdapter(){
            public int getCount(){return keys.size();}public Object getItem(int pos){return keys.get(pos);}public long getItemId(int pos){return pos;}
            public View getView(int pos,View old,ViewGroup parent){String key=keys.get(pos);TextView view=Ui.button(VoiceWordsActivity.this,key+"   ←   "+entries.get(key),p.key,p.ink,()->edit(key));view.setMinHeight(Ui.dp(VoiceWordsActivity.this,52));return view;}
        });
    }
    private void edit(String old){
        LinearLayout form=Ui.column(this);int pad=Ui.dp(this,16);form.setPadding(pad,0,pad,0);
        EditText fa=new EditText(this),en=new EditText(this);fa.setHint("واژه یا عبارت خروجی فارسی");en.setHint("املای انگلیسی");fa.setSingleLine(true);en.setSingleLine(true);
        fa.setImeOptions(EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);en.setImeOptions(EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);en.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);en.setTextDirection(View.TEXT_DIRECTION_LTR);
        if(old!=null){fa.setText(old);en.setText(words.entries().get(old));}
        form.addView(fa);form.addView(en);
        AlertDialog.Builder builder=new AlertDialog.Builder(this).setTitle("اصلاح واژهٔ صوتی").setView(form).setNegativeButton("لغو",null).setPositiveButton("ذخیره",null);
        if(old!=null)builder.setNeutralButton("حذف",(d,w)->{words.remove(old);store.saveVoiceWords(words);refresh();});
        AlertDialog dialog=builder.create();dialog.setOnShowListener(v->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(b->{
            VoiceWords next=VoiceWords.decode(words.encode());if(old!=null)next.remove(old);
            if(!next.put(fa.getText().toString(),en.getText().toString())){en.setError("یک واژه یا عبارت فارسی و املای انگلیسی معتبر وارد کنید");return;}
            words=next;store.saveVoiceWords(words);refresh();dialog.dismiss();
        }));dialog.show();
    }
}
