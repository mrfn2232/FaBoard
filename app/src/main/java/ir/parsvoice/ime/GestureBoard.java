// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;

/** Native keyboard layout with accessible key views and a unified finger-tracking surface. */
final class GestureBoard extends FrameLayout {
    interface Listener {
        void tap(Key k);
        void longPress(Key k);
        void deleteWords(int count);
        boolean wordDeleteEnabled();
        void alternative(String value);
        void beforeOptions();
        void glide(List<Lexicon.Pt> points,Map<Character,Lexicon.Pt> keyCenters,String literal);
        void cursor(int delta);
        void feedback(View key);
        boolean glideEnabled();
    }
    static final class Key {
        String label,value; String shiftedValue,baseValue; final boolean letter,action; boolean accent;final String[] alternatives;final float weight;
        Key(String label,String value,float weight,boolean letter,boolean action,boolean accent,String...alts){
            this.label=label;this.value=value;this.weight=weight;this.letter=letter;this.action=action;this.accent=accent;alternatives=alts;
        }
    }
    private static final class Tile extends FrameLayout {
        final Key key; final KeyboardPrefs.Palette palette; final TextView label; private boolean micActive,micFinishing;
        Tile(Context c,Key k,KeyboardPrefs.Palette p,int size,boolean hints){
            super(c);key=k;palette=p;
            setBackground(Ui.bg(k.accent?p.accent:k.action?p.action:p.key,9,c));setClickable(true);setFocusable(true);
            setContentDescription("#MIC".equals(k.value)?"تایپ صوتی آفلاین":"#SPACE".equals(k.value)?"فاصله":"#DEL".equals(k.value)?"حذف":"#ENTER".equals(k.value)?"ورود":"#LANG".equals(k.value)?"تغییر زبان":"#ZWNJ".equals(k.value)?"نیم‌فاصله":"#NUMPAD".equals(k.value)?"صفحهٔ عددی":"#SYMBOLS_ONLY".equals(k.value)?"علائم":k.label);
            label=Ui.text(c,k.label,size,k.accent?p.accentText:p.ink,k.action);label.setGravity(Gravity.CENTER);label.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG);
            label.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            addView(label,new FrameLayout.LayoutParams(-1,-1));
            if(hints&&k.alternatives.length>0&&!k.action){
                String sample=k.alternatives[0];if(sample.length()==1&&Character.getType(sample.charAt(0))==Character.NON_SPACING_MARK)sample="◌"+sample;TextView hint=Ui.text(c,sample,10,p.muted,false);hint.setGravity(Gravity.TOP|Gravity.END);hint.setPadding(0,Ui.dp(c,1),Ui.dp(c,4),0);hint.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);addView(hint,new FrameLayout.LayoutParams(-1,-1));
            }
        }
        void deletionPreview(int count){
            if(!"#DEL".equals(key.value))return;
            label.setText(count>0?"×"+count:key.label);
        }
        void setMicState(boolean recording,boolean finishing){
            if(!"#MIC".equals(key.value))return;
            micActive=recording;micFinishing=finishing;
            label.setText(recording?"■":finishing?"…":key.label);
            label.setTextColor(recording?palette.canvas:key.accent?palette.accentText:palette.ink);
            setContentDescription(recording?"توقف دیکته":finishing?"در حال تکمیل دیکته":"تایپ صوتی آفلاین");
            highlight(false);
        }
        void highlight(boolean on){
            int color=on?palette.pressed:micActive?palette.error:micFinishing?palette.pressed:key.accent?palette.accent:key.action?palette.action:palette.key;
            if(getBackground() instanceof GradientDrawable)((GradientDrawable)getBackground()).setColor(color);
            else setBackground(Ui.bg(color,9,getContext()));
        }
        void shift(boolean upper,boolean locked){
            if(key.shiftedValue!=null){key.value=upper?key.shiftedValue:key.baseValue;key.label=key.value;label.setText(key.label);setContentDescription(key.label);}
            else if(key.letter){key.value=upper?key.value.toUpperCase(Locale.ROOT):key.value.toLowerCase(Locale.ROOT);key.label=key.value;label.setText(key.label);setContentDescription(key.label);}
            else if("#SHIFT".equals(key.value)){key.accent=upper;key.label=locked?"⇪":upper?"⬆":"⇧";label.setText(key.label);label.setTextColor(upper?palette.accentText:palette.ink);highlight(false);}
        }
    }
    final Listener listener;final KeyboardPrefs.Palette palette;
    final List<Tile> tiles=new ArrayList<>();
    private final LinearLayout rows;
    private FrameLayout popupLayer;
    private AlternativeGrid popupGrid;
    private String[] popupValues;
    private final List<TextView> popupCells=new ArrayList<>();
    private int popupSelected=-1;
    private boolean popupFromHold,popupEntered,popupSwallow,popupDefault;

    private final Handler handler=new Handler(Looper.getMainLooper());
    private final List<Lexicon.Pt> points=new ArrayList<>();
    private final StringBuilder hit=new StringBuilder();
    private final Paint trailPaint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private Tile down,hover;
    private boolean moved,longDone,sweeping,spaceDrag,deleteDrag;
    private int deleteCount;
    private float startX,startY,cursorX,unit=1;
    private final FastTouch touch=new FastTouch();
    private final Runnable hold=new Runnable(){public void run(){
        if(down==null||moved||sweeping||spaceDrag)return;
        longDone=true;listener.feedback(down);
        if(needsPopup(down.key))openPopup(down,true);else listener.longPress(down.key);
        if("#DEL".equals(down.key.value))handler.postDelayed(repeat,listener.wordDeleteEnabled()?WordDeletion.REPEAT_MS:65);
    }};
    private final Runnable repeat=new Runnable(){public void run(){if(down!=null&&longDone&&!moved){
        boolean word=listener.wordDeleteEnabled();
        if(word)listener.deleteWords(1);else listener.tap(down.key);
        handler.postDelayed(this,word?WordDeletion.REPEAT_MS:65);
    }}};
    GestureBoard(Context c,KeyboardPrefs.Palette p,Listener l){
        super(c);listener=l;palette=p;setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        rows=Ui.column(c);rows.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);addView(rows,new FrameLayout.LayoutParams(-1,-2));
        trailPaint.setStyle(Paint.Style.STROKE);trailPaint.setStrokeWidth(Ui.dp(c,4));trailPaint.setStrokeCap(Paint.Cap.ROUND);trailPaint.setStrokeJoin(Paint.Join.ROUND);trailPaint.setColor(p.trail);trailPaint.setAlpha(210);
    }
    void addRow(List<Key> row,int height,int font,boolean hints){addRow(row,height,font,hints,1f);}
    void addRow(List<Key> row,int height,int font,boolean hints,float widthFraction){
        LinearLayout line=Ui.row(getContext());line.setGravity(Gravity.CENTER);
        for(Key k:row){
            Tile v=new Tile(getContext(),k,palette,k.action?Math.min(font,18):font,hints);
            v.setOnClickListener(w->{listener.feedback(v);listener.tap(k);});v.setOnLongClickListener(w->{listener.feedback(v);if(needsPopup(k))openPopup(v,false);else listener.longPress(k);return true;});
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,Ui.dp(getContext(),height),k.weight);lp.setMargins(Ui.dp(getContext(),2),Ui.dp(getContext(),2),Ui.dp(getContext(),2),Ui.dp(getContext(),2));line.addView(v,lp);tiles.add(v);
        }
        int width=widthFraction>=1f?-1:Math.round(getContext().getResources().getDisplayMetrics().widthPixels*KeyboardPrefs.value(getContext(),"width",100)/100f*widthFraction);
        LinearLayout.LayoutParams rowParams=new LinearLayout.LayoutParams(width,-2);rowParams.gravity=Gravity.CENTER_HORIZONTAL;rows.addView(line,rowParams);
    }
    private Rect rect(Tile tile){Rect r=new Rect();tile.getDrawingRect(r);offsetDescendantRectToMyCoords(tile,r);return r;}
    void setEnglishShift(boolean upper,boolean locked){for(Tile tile:tiles)tile.shift(upper,locked);}
    private boolean contains(Tile tile,float x,float y,int margin){
        View line=(View)tile.getParent();int left=rows.getLeft()+line.getLeft()+tile.getLeft(),top=rows.getTop()+line.getTop()+tile.getTop();
        return x>=left-margin&&y>=top-margin&&x<left+tile.getWidth()+margin&&y<top+tile.getHeight()+margin;
    }
    private Tile hitAt(float x,float y){
        for(Tile v:tiles)if(contains(v,x,y,0))return v;
        int margin=Ui.dp(getContext(),3);for(Tile v:tiles)if(contains(v,x,y,margin))return v;
        return null;
    }
    private void updateHover(Tile t){if(hover==t)return;if(hover!=null)hover.highlight(false);hover=t;if(t!=null)t.highlight(true);}
    private void point(float x,float y){
        Lexicon.Pt p=new Lexicon.Pt(x/unit,y/unit);
        if(points.isEmpty()||points.get(points.size()-1).dist2(p)>0.01f){
            if(points.size()<220)points.add(p);else points.set(points.size()-1,p);
        }
        Tile v=hitAt(x,y);
        if(v!=null&&v.key.letter){
            String k=Lexicon.pathForm(v.key.value);
            if(k.length()==1&&(hit.length()==0||hit.charAt(hit.length()-1)!=k.charAt(0)))hit.append(k);
        }
    }
    private Map<Character,Lexicon.Pt> centers(){
        Map<Character,Lexicon.Pt> map=new HashMap<>();
        for(Tile v:tiles)if(v.key.letter){String k=Lexicon.pathForm(v.key.value);Rect r=rect(v);if(k.length()==1)map.put(k.charAt(0),new Lexicon.Pt(r.exactCenterX()/unit,r.exactCenterY()/unit));}
        return map;
    }
    private static boolean needsPopup(Key key){return KeyAlternatives.popup(key.value,key.alternatives.length);}
    void setMicState(boolean recording,boolean finishing){for(Tile tile:tiles)tile.setMicState(recording,finishing);}
    private static boolean mark(String s){return s.length()==1&&(Character.getType(s.charAt(0))==Character.NON_SPACING_MARK||Character.getType(s.charAt(0))==Character.COMBINING_SPACING_MARK);}
    private static String name(String s){
        switch(s){case "َ":return "فتحه";case "ِ":return "کسره";case "ُ":return "ضمه";case "ّ":return "تشدید";case "ْ":return "سکون";case "ً":return "تنوین فتحه";case "ٍ":return "تنوین کسره";case "ٌ":return "تنوین ضمه";case "ٓ":return "مد";case "ٔ":return "همزهٔ بالا";case "ٕ":return "همزهٔ پایین";case "ٰ":return "الف خنجری";default:return s;}
    }
    /** The popup is inside the keyboard window. An uninterrupted drag remains on this touch surface. */
    private void openPopup(Tile anchor,boolean fromHold){
        if(getWidth()<=0||getHeight()<=0){listener.longPress(anchor.key);return;}
        listener.beforeOptions();dismissOptions();Context c=getContext();Rect r=rect(anchor);
        popupValues=anchor.key.alternatives.clone();
        popupGrid=AlternativeGrid.create(getWidth(),getHeight(),r.centerX(),r.top,r.bottom,popupValues.length,c.getResources().getDisplayMetrics().density);
        popupSelected=-1;popupFromHold=fromHold;popupEntered=false;popupSwallow=false;
        popupLayer=new FrameLayout(c);popupLayer.setBackgroundColor(0x4a000000);popupLayer.setClickable(true);
        addView(popupLayer,new FrameLayout.LayoutParams(-1,-1));
        FrameLayout panel=new FrameLayout(c);
        GradientDrawable panelBg=Ui.bg(palette.canvas,15,c);panelBg.setStroke(Math.max(1,Ui.dp(c,1)),palette.border);panel.setBackground(panelBg);panel.setElevation(Ui.dp(c,7));
        FrameLayout.LayoutParams panelParams=new FrameLayout.LayoutParams(popupGrid.width,popupGrid.height);panelParams.leftMargin=popupGrid.x;panelParams.topMargin=popupGrid.y;popupLayer.addView(panel,panelParams);
        if(android.os.Build.VERSION.SDK_INT>=28)panel.setAccessibilityPaneTitle("انتخاب حرف یا علامت");
        int inset=Ui.dp(c,2);
        for(int i=0;i<popupValues.length;i++){
            final int index=i;String v=popupValues[i];String shown=mark(v)?"◌"+v:v;
            TextView t=Ui.text(c,shown,25,palette.ink,false);t.setGravity(Gravity.CENTER);t.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG);t.setContentDescription(name(v));t.setClickable(true);t.setFocusable(true);
            t.setBackground(Ui.bg(palette.key,8,c));t.setOnClickListener(w->choosePopup(index));popupCells.add(t);
            FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(Math.max(1,popupGrid.cellW-2*inset),Math.max(1,popupGrid.cellH-2*inset));
            lp.leftMargin=popupGrid.cellLeft(i)+inset;lp.topMargin=popupGrid.cellTop(i)+inset;panel.addView(t,lp);
        }
        rows.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        popupDefault=fromHold&&KeyAlternatives.defaultPeriod(anchor.key.value);
        if(popupDefault){selectPopup(0);popupEntered=false;}
        popupLayer.announceForAccessibility("حرف یا علامت دلخواه را انتخاب کنید");
        invalidate();
    }
    boolean hasOptions(){return popupLayer!=null;}
    void dismissOptions(){
        if(popupLayer!=null){removeView(popupLayer);popupLayer=null;}
        popupGrid=null;popupValues=null;popupSelected=-1;popupCells.clear();popupFromHold=false;popupEntered=false;popupSwallow=false;popupDefault=false;
        rows.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);invalidate();
    }
    private void selectPopup(int index){
        if(index==popupSelected)return;
        if(popupSelected>=0&&popupSelected<popupCells.size()){
            TextView old=popupCells.get(popupSelected);old.setBackground(Ui.bg(palette.key,8,getContext()));old.setTextColor(palette.ink);
        }
        popupSelected=index;
        if(index>=0&&index<popupCells.size()){
            popupEntered=true;TextView next=popupCells.get(index);next.setBackground(Ui.bg(palette.accent,8,getContext()));next.setTextColor(palette.accentText);
        }
    }
    private void choosePopup(int index){
        if(popupValues==null||index<0||index>=popupValues.length)return;
        String selected=popupValues[index];View cell=popupCells.get(index);listener.feedback(cell);dismissOptions();clear();listener.alternative(selected);
    }
    private boolean popupTouch(MotionEvent ev){
        int action=ev.getActionMasked();
        if(action==MotionEvent.ACTION_DOWN){
            // A second tap is allowed if the finger was lifted directly over the original period.
            clear();popupFromHold=false;popupEntered=false;
            touch.begin(ev.getPointerId(0));int index=popupGrid.indexAt(ev.getX(),ev.getY());
            if(index<0){dismissOptions();popupSwallow=true;return true;}
            selectPopup(index);return true;
        }
        if(action==MotionEvent.ACTION_CANCEL||action==MotionEvent.ACTION_POINTER_DOWN){dismissOptions();clear();return true;}
        int ix=ev.findPointerIndex(touch.active());if(ix<0){dismissOptions();clear();return true;}
        int index=popupGrid.indexAt(ev.getX(ix),ev.getY(ix));
        if(action==MotionEvent.ACTION_MOVE){if(index>=0||!popupDefault||popupEntered)selectPopup(index);return true;}
        if(action==MotionEvent.ACTION_UP){
            boolean keep=popupFromHold&&!popupEntered&&index<0;
            if(index>=0){choosePopup(index);return true;}
            if(popupDefault&&!popupEntered){choosePopup(0);return true;}
            if(keep){clear();popupFromHold=false;selectPopup(-1);}
            else{dismissOptions();clear();}
            return true;
        }
        return true;
    }
    private boolean beginTouch(MotionEvent ev,int ix){
        clear();down=hitAt(ev.getX(ix),ev.getY(ix));if(down==null)return false;
        touch.begin(ev.getPointerId(ix));startX=cursorX=ev.getX(ix);startY=ev.getY(ix);unit=Math.max(1,getWidth()/11f);
        updateHover(down);if(down.key.letter)point(startX,startY);handler.postDelayed(hold,"#DEL".equals(down.key.value)&&listener.wordDeleteEnabled()?WordDeletion.HOLD_MS:420);return true;
    }
    private void finishTouch(float x,float y,boolean rollover){
        if(down==null)return;
        Tile original=down,last=rollover?down:hitAt(x,y);
        if(deleteDrag||(!longDone&&"#DEL".equals(original.key.value)&&listener.wordDeleteEnabled()&&(WordDeletion.dragCount(x-startX,y-startY,unit)>0||Math.abs(x-startX)>unit*.7f||Math.abs(y-startY)>unit*.8f))){
            int count=WordDeletion.dragCount(x-startX,y-startY,unit);
            clear();if(count>0){listener.feedback(original);listener.deleteWords(count);}return;
        }
        // Some devices coalesce fast swipes into DOWN/UP with no intermediate MOVE.
        // Recognize a distinct final letter without stealing ordinary same-key taps.
        if(!rollover&&!longDone&&!sweeping&&!spaceDrag&&original.key.letter&&last!=null&&last.key.letter&&listener.glideEnabled()
                &&FastTouch.glideRelease(x-startX,y-startY,unit,original!=last))sweeping=true;
        boolean didGlide=sweeping&&!longDone,doTap=!spaceDrag&&!longDone;
        if(didGlide)point(x,y);
        String literal=hit.toString();List<Lexicon.Pt> route=didGlide?new ArrayList<>(points):Collections.emptyList();
        Map<Character,Lexicon.Pt> map=didGlide?centers():Collections.emptyMap();
        boolean wasMoved=moved;clear();
        if(didGlide&&literal.length()>=2){listener.feedback(original);listener.glide(route,map,literal);}
        else if(doTap){
            // A tap belongs to its down key. In particular, vertical jitter must never erase a space.
            Tile target=original;
            if(!rollover&&wasMoved&&original.key.letter&&last!=null&&last.key.letter)target=last;
            listener.feedback(target);listener.tap(target.key);
        }
    }
    @Override public boolean dispatchTouchEvent(MotionEvent ev){
        int action=ev.getActionMasked(),index=ev.getActionIndex();
        if(popupLayer!=null)return popupTouch(ev);
        if(popupSwallow){if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL)popupSwallow=false;else if(action==MotionEvent.ACTION_DOWN)popupSwallow=false;else return true;if(action!=MotionEvent.ACTION_DOWN)return true;}
        if(action==MotionEvent.ACTION_DOWN)return beginTouch(ev,index)||super.dispatchTouchEvent(ev);
        if(action==MotionEvent.ACTION_CANCEL){clear();return true;}
        if(action==MotionEvent.ACTION_POINTER_DOWN){
            // Two-thumb rollover: finalize the first tap in down order, then track the second.
            // A real glide or horizontal cursor gesture keeps ownership until its finger is lifted.
            if(down!=null&&(sweeping||spaceDrag||deleteDrag))return true;
            if(down!=null){int old=ev.findPointerIndex(touch.active());finishTouch(old>=0?ev.getX(old):startX,old>=0?ev.getY(old):startY,true);}
            if(isAttachedToWindow())beginTouch(ev,index);
            return true;
        }
        if(action==MotionEvent.ACTION_POINTER_UP||action==MotionEvent.ACTION_UP){
            // An already-finalized finger can lift later; it must not cancel the newer tap.
            if(down!=null&&touch.owns(ev.getPointerId(index)))finishTouch(ev.getX(index),ev.getY(index),false);
            return true;
        }
        if(down==null)return true;
        int ix=ev.findPointerIndex(touch.active());if(ix<0){clear();return true;}
        float x=ev.getX(ix),y=ev.getY(ix);
        if(action==MotionEvent.ACTION_MOVE){
            if(longDone)return true;
            float dx=x-startX,dy=y-startY;
            if("#DEL".equals(down.key.value)&&listener.wordDeleteEnabled()){
                int count=WordDeletion.dragCount(dx,dy,unit);
                if(deleteDrag||count>0||Math.abs(dx)>unit*.7f||Math.abs(dy)>unit*.8f){
                    deleteDrag=true;moved=true;handler.removeCallbacks(hold);handler.removeCallbacks(repeat);
                    if(count!=deleteCount){deleteCount=count;down.deletionPreview(count);}
                    updateHover(down);return true;
                }
            }else if("#SPACE".equals(down.key.value)){
                if(!spaceDrag&&FastTouch.spaceDrag(dx,dy,unit)){moved=true;spaceDrag=true;handler.removeCallbacks(hold);}
                else if(!spaceDrag&&Math.abs(dy)>unit*.33f)handler.removeCallbacks(hold);
            }else if(!moved&&Math.hypot(dx,dy)>unit*.50f){
                moved=true;handler.removeCallbacks(hold);handler.removeCallbacks(repeat);
                if(down.key.letter&&listener.glideEnabled())sweeping=true;
            }
            if(spaceDrag){
                int step=(int)((x-cursorX)/(unit*.52f));if(step!=0){int bounded=Math.max(-8,Math.min(8,step));listener.cursor(bounded);cursorX+=bounded*unit*.52f;}updateHover(down);
            }else if(sweeping){
                for(int i=0;i<ev.getHistorySize();i++)point(ev.getHistoricalX(ix,i),ev.getHistoricalY(ix,i));
                point(x,y);updateHover(hitAt(x,y));invalidate();
            }else if(moved)updateHover(hitAt(x,y));
            return true;
        }
        return true;
    }
    private void clear(){
        handler.removeCallbacks(hold);handler.removeCallbacks(repeat);if(down!=null&&deleteDrag)down.deletionPreview(0);updateHover(null);down=null;touch.clear();
        moved=longDone=sweeping=spaceDrag=deleteDrag=false;deleteCount=0;points.clear();hit.setLength(0);invalidate();
    }
    @Override protected void onDetachedFromWindow(){dismissOptions();clear();super.onDetachedFromWindow();}
    @Override protected void dispatchDraw(Canvas c){
        super.dispatchDraw(c);
        if(popupLayer==null&&sweeping&&KeyboardPrefs.flag(getContext(),"trail",true)&&points.size()>1){
            Path path=new Path();path.moveTo(points.get(0).x*unit,points.get(0).y*unit);
            for(int i=1;i<points.size();i++)path.lineTo(points.get(i).x*unit,points.get(i).y*unit);
            c.drawPath(path,trailPaint);
        }
    }
}

