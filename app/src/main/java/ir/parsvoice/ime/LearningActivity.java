// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;

import android.app.*;
import android.os.*;
import android.text.*;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import java.util.*;

/** Inspect and delete learned statistics; no network access or raw message history. */
public final class LearningActivity extends Activity {
    private PersonalStore data;
    private KeyboardPrefs.Palette p;
    private LinearLayout page,tabs;
    private TextView totals,selectAll,delete;
    private EditText search;
    private ListView list;
    private int category=LearnedEntry.WORD;
    private List<LearnedEntry> all=Collections.emptyList(),visible=Collections.emptyList();
    private final Set<String> selected=new HashSet<>();
    private RowAdapter adapter;
    @Override public void onCreate(Bundle saved){
        super.onCreate(saved);data=PersonalStore.get(this);p=KeyboardPrefs.palette(this);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        page=Ui.column(this);page.setBackgroundColor(p.canvas);page.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        int pad=Ui.dp(this,12);page.setPadding(pad,pad,pad,pad);setContentView(page);
        if(Build.VERSION.SDK_INT>=35){
            getWindow().setDecorFitsSystemWindows(false);
            page.setOnApplyWindowInsetsListener((v,insets)->{
                android.graphics.Insets b=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()),i=insets.getInsets(WindowInsets.Type.ime());
                v.setPadding(pad+b.left,pad+b.top,pad+b.right,pad+Math.max(b.bottom,i.bottom));return insets;
            });page.requestApplyInsets();
        }
        Ui.add(page,Ui.button(this,"← بازگشت به دیکشنری",p.action,p.ink,this::finish),40,0);
        Ui.add(page,Ui.text(this,"مدیریت یادگیری‌ها",22,p.ink,true),-2,9);
        tabs=Ui.row(this);tabs.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);Ui.add(page,tabs,44,8);renderTabs();
        search=new EditText(this);search.setSingleLine(true);search.setTextSize(15);search.setTextColor(p.ink);search.setHintTextColor(p.muted);search.setHint("جستجو در این بخش");search.setPadding(pad,0,pad,0);search.setBackground(Ui.bg(p.key,9,this));search.setImeOptions(EditorInfo.IME_ACTION_SEARCH|EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);search.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        Ui.add(page,search,43,8);
        search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int c,int f){}public void onTextChanged(CharSequence s,int a,int b,int c){applyFilter(true);}public void afterTextChanged(Editable e){}});
        totals=Ui.text(this,"",13,p.muted,false);Ui.add(page,totals,-2,6);
        LinearLayout actions=Ui.row(this);actions.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        selectAll=Ui.button(this,"انتخاب همه",p.action,p.ink,()->{
            if(visible.isEmpty())return;if(selected.size()==visible.size())selected.clear();else{selected.clear();for(LearnedEntry e:visible)selected.add(e.id);}updateSelection();adapter.notifyDataSetChanged();
        });
        delete=Ui.button(this,"حذف انتخاب‌ها",p.action,p.error,this::confirmDelete);
        Ui.weight(actions,selectAll,1,39,2);Ui.weight(actions,delete,1,39,2);Ui.add(page,actions,41,5);
        list=new ListView(this);list.setDivider(null);list.setCacheColorHint(0);adapter=new RowAdapter();list.setAdapter(adapter);page.addView(list,new LinearLayout.LayoutParams(-1,0,1));
        page.setFocusableInTouchMode(true);page.requestFocus();reload();
    }
    private void renderTabs(){
        tabs.removeAllViews();String[] labels={"واژه‌ها","ارتباط‌ها","اصلاحات","ایمیل‌ها"};
        for(int i=0;i<labels.length;i++){final int next=i;TextView t=Ui.button(this,labels[i],category==i?p.accent:p.action,category==i?p.accentText:p.ink,()->{
            if(next==category)return;category=next;search.setText("");renderTabs();reload();
        });t.setPadding(0,0,0,0);t.setSingleLine(true);t.setAutoSizeTextTypeUniformWithConfiguration(10,15,1,android.util.TypedValue.COMPLEX_UNIT_SP);Ui.weight(tabs,t,1,40,2);}
    }
    private void reload(){all=LearnedEntry.sorted(data.learnedEntries(category));applyFilter(true);}
    private void applyFilter(boolean clear){if(search==null||adapter==null)return;if(clear)selected.clear();visible=LearnedEntry.filter(all,search.getText().toString());adapter.notifyDataSetChanged();list.setSelection(0);updateSelection();}
    private void updateSelection(){
        totals.setText(visible.size()+" نتیجه از "+all.size()+" مورد · "+selected.size()+" انتخاب‌شده");
        selectAll.setText(!visible.isEmpty()&&selected.size()==visible.size()?"لغو همه":"انتخاب همهٔ نتایج");
        selectAll.setEnabled(!visible.isEmpty());delete.setEnabled(!selected.isEmpty());delete.setAlpha(selected.isEmpty()?.45f:1f);
    }
    private void confirmDelete(){
        if(selected.isEmpty())return;
        final Set<String> ids=new HashSet<>(selected);final int section=category;
        String message=ids.size()+" مورد انتخاب‌شده حذف شوند؟"+(section==LearnedEntry.WORD?" ارتباط‌ها و اصلاح‌های وابسته به واژه‌های انتخابی هم حذف می‌شوند.":"");
        new AlertDialog.Builder(this).setTitle("حذف یادگیری‌ها").setMessage(message).setNegativeButton("لغو",null).setPositiveButton("حذف",(d,w)->{
            int n=data.deleteLearned(section,ids);reload();Toast.makeText(this,n+" مورد حذف شد",Toast.LENGTH_SHORT).show();
        }).show();
    }
    private final class RowAdapter extends BaseAdapter{
        public int getCount(){return visible.size();}
        public Object getItem(int pos){return visible.get(pos);}
        public long getItemId(int pos){return pos;}
        public View getView(int pos,View old,ViewGroup parent){
            Row row;
            if(old instanceof Row)row=(Row)old;else row=new Row();
            LearnedEntry e=visible.get(pos);
            row.check.setOnCheckedChangeListener(null);row.check.setChecked(selected.contains(e.id));
            row.check.setContentDescription("انتخاب "+e.label);row.name.setText(e.label);row.name.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG);
            String detail=e.detail+(category==LearnedEntry.EMAIL?"":(e.detail.isEmpty()?"":" · ")+e.count+" بار");
            row.detail.setText(detail);row.detail.setVisibility(detail.isEmpty()?View.GONE:View.VISIBLE);
            row.check.setOnCheckedChangeListener((b,checked)->{if(checked)selected.add(e.id);else selected.remove(e.id);updateSelection();});
            row.setOnClickListener(v->row.check.setChecked(!row.check.isChecked()));return row;
        }
    }
    private final class Row extends LinearLayout{
        final CheckBox check;final TextView name,detail;
        Row(){super(LearningActivity.this);setOrientation(HORIZONTAL);setLayoutDirection(View.LAYOUT_DIRECTION_RTL);setGravity(Gravity.CENTER_VERTICAL);
            setPadding(Ui.dp(LearningActivity.this,5),Ui.dp(LearningActivity.this,6),Ui.dp(LearningActivity.this,5),Ui.dp(LearningActivity.this,6));
            check=new CheckBox(LearningActivity.this);check.setButtonTintList(android.content.res.ColorStateList.valueOf(p.accent));check.setContentDescription("انتخاب مورد");addView(check);
            LinearLayout words=Ui.column(LearningActivity.this);words.setPadding(Ui.dp(LearningActivity.this,9),0,Ui.dp(LearningActivity.this,9),0);
            name=Ui.text(LearningActivity.this,"",16,p.ink,true);detail=Ui.text(LearningActivity.this,"",13,p.muted,false);Ui.add(words,name,-2,0);Ui.add(words,detail,-2,3);addView(words,new LinearLayout.LayoutParams(0,-2,1));
            setBackground(Ui.bg(p.key,8,LearningActivity.this));setMinimumHeight(Ui.dp(LearningActivity.this,54));
        }
    }
}
