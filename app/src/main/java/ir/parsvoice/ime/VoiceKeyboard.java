// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;

import android.Manifest;
import android.content.*;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.inputmethodservice.InputMethodService;
import android.media.AudioManager;
import android.os.*;
import android.text.InputType;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.Pattern;

public final class VoiceKeyboard extends InputMethodService implements GestureBoard.Listener {
    private static final int LETTERS=NumberLayout.LETTERS,SYMBOLS=NumberLayout.SYMBOLS,EMOJI=2,CLIPBOARD=3,KEYPAD=NumberLayout.KEYPAD;
    private static final String[] QUICK={"👍","😂","❤️","😊","🙏","😍","😘","🌹","😅","👏","🥰","😎","🤔","🎉","✅"};
    private static final String[][] EMOJI_CATS={
        {"😀 چهره","😀 😃 😄 😁 😆 😅 😂 🤣 😊 🙂 🙃 😉 😌 😍 🥰 😘 😗 😙 😚 😋 😛 😜 🤪 😝 🤑 🤗 🤭 🤫 🤔 🤐 🤨 😐 😑 😶 😏 😒 🙄 😬 😔 😪 😴 😷 🤒 🤕 🤢 🤧 🥵 🥶 😵 🤯 🤠 🥳 😎 🤓 🧐 😕 😟 🙁 ☹️ 😮 😯 😲 😳 🥺 😦 😧 😨 😰 😥 😢 😭 😱 😖 😣 😞 😓 😩 😫 😤 😡 😠 🤬 😇 😈 💀 🤡"},
        {"👍 دست","👍 👎 👏 🙌 🤝 🙏 ✌️ 🤞 🤟 🤘 🤙 👌 🤏 👈 👉 👆 👇 ☝️ ✋ 🤚 🖐️ 🖖 👋 🤜 🤛 ✊ 👊 👐 💪 🫶 🫰 💅 👀 👁️ 👂"},
        {"❤️ قلب","❤️ 🧡 💛 💚 💙 💜 🖤 🤍 🤎 💔 ❤️‍🔥 💕 💞 💓 💗 💖 💘 💝 💟 ♥️ 🩷 🩵 🩶 💌 💋 💐 🌹 🌷 🌸 🥀"},
        {"🐱 طبیعت","🐶 🐱 🐭 🐹 🐰 🦊 🐻 🐼 🐨 🐯 🦁 🐮 🐷 🐸 🐵 🐔 🐧 🐦 🦆 🦉 🦋 🐝 🐞 🐢 🐠 🐬 🐳 🐘 🦒 🐎 🌱 🌿 🍀 🌲 🌳 🌴 🌵 🌻 🌺 🌼 🌙 ⭐ ☀️ 🌤️ ☁️ 🌧️ ❄️ 🌈 🔥 💧"},
        {"🍕 خوراک","🍎 🍐 🍊 🍋 🍌 🍉 🍇 🍓 🍒 🍑 🥭 🍍 🥝 🍅 🥑 🍆 🥕 🥒 🌽 🍞 🥐 🧀 🍳 🥚 🥗 🍗 🍖 🍔 🍟 🍕 🌭 🥪 🌮 🍚 🍜 🍝 🍲 🍣 🍰 🎂 🍪 🍩 🍫 🍦 🍿 ☕ 🍵 🥤 🧃 🧊"},
        {"⚽ سفر","⚽ 🏀 🏐 🎾 🏓 🏆 🥇 🎮 🎲 🎯 🎵 🎶 🎸 🎤 🎬 🏋️ 🚴 🚗 🚕 🚌 🚎 🚆 🚇 ✈️ 🚀 🚁 🚢 ⛵ 🚲 🛵 🏍️ 🏠 🏡 🏢 🏙️ 🏞️ 🏕️ 🏖️ 🏔️ 🗺️ 🧳 🎒"},
        {"✨ نشانه","✅ ❌ ⚠️ ❗ ❓ ‼️ ⁉️ ✔️ ☑️ ➕ ➖ ➗ ✖️ ♻️ 💯 🔴 🟠 🟡 🟢 🔵 🟣 ⚫ ⚪ 🔔 🔕 📌 📍 📎 🔗 🔒 🔑 🔍 💡 📱 💻 ⌚ 📷 📞 💬 💭 📩 📧 📅 ⏰ ⏳ 📝 📖 📚 💰 💳 🎁 🎉 🎊 🎈 ✨ 💫"}
    };
    private static final Pattern WORD_END=Pattern.compile("[\\p{L}\\p{M}‌'’]+$");
    private final ClipboardHistory clipHistory=new ClipboardHistory();
    private void captureHistory(String clip){
        if(ClipboardHistory.safe(clip)&&(!capturedClip||clip.hashCode()!=lastCapturedClipHash)){
            clipHistory.remember(clip,SystemClock.elapsedRealtime());lastCapturedClipHash=clip.hashCode();capturedClip=true;
        }
    }
    private int lastCapturedClipHash;private boolean capturedClip;
    private boolean findMode,findReplacing;private String findNeedle="",findReplacement="";private int findSelection=-1;
    private final Handler main=new Handler(Looper.getMainLooper());
    private ExecutorService lexWorker;
    private Future<?> predictionTask;
    private volatile Lexicon faLex,enLex;
    private VoiceEngine engine;
    private DictationAudio dictationAudio;
    private PersonalStore personal;
    private VoiceEngine.Job job;
    private FrameLayout outer;
    private LinearLayout root, toolbar, quickRow, suggestions, content;
    private GestureBoard board;
    private InlineDictation voiceDraft;
    private List<String> voiceContext=Collections.emptyList();
    private String voiceStatusText="";
    private KeyboardPrefs.Palette p;
    private boolean english,recording,finishing,password,numeric,directEntry,privateLearning,shift,capsLock,alternateSymbols,altOpen;
    private boolean popupBackConsumed,emailEditor,emailArmed,glideTextField;
    private final EmailMemory.Draft emailDraft=new EmailMemory.Draft();
    private int panel=LETTERS,emojiCategory=-1,generation;
    private volatile int typedRevision;
    private volatile long predictionRequest;
    private String pendingWord="",pendingOriginal="",hintStatus="",manualTail="";
    private List<String> manualContext=Collections.emptyList();
    private List<String> pendingChoices=Collections.emptyList();
    private List<String> pendingContext=Collections.emptyList();
    private List<LearningModel.Event> pendingEvents=Collections.emptyList();
    private long lastShift,lastSpace;
    private int lastSelStart=-1,lastSelEnd=-1;
    private final ClipboardManager.OnPrimaryClipChangedListener clipListener=()->{
        if(isInputViewShown()&&!password&&!privateLearning&&!numeric&&!directEntry&&pref("clipboard_history",false)){
            captureHistory(readClip());
            if(panel==CLIPBOARD)renderContent();
        }
    };
    private final Runnable refresh=()->refreshPredictions();
    private final android.content.SharedPreferences.OnSharedPreferenceChangeListener prefListener=(prefs,key)->{
        if("clipboard_history".equals(key)&&!prefs.getBoolean(key,false)){clipHistory.clear();capturedClip=false;}
        if(outer!=null&&isInputViewShown()&&!recording&&!finishing && !"recent_emoji".equals(key) && !"english".equals(key) && !"pinned_clips".equals(key) && !"last_number_pad".equals(key) && !"pad_persian_digits".equals(key))rebuild();
    };

    @Override public void onCreate(){
        super.onCreate();ClipboardManager cm=(ClipboardManager)getSystemService(CLIPBOARD_SERVICE);if(cm!=null)cm.addPrimaryClipChangedListener(clipListener);UpdateManager.schedule(this);engine=new VoiceEngine(this);personal=PersonalStore.get(this);
        dictationAudio=new DictationAudio(this,main,()->{if(recording)finishRecording();});
        english=KeyboardPrefs.of(this).getBoolean("english",false);
        KeyboardPrefs.of(this).registerOnSharedPreferenceChangeListener(prefListener);
        lexWorker=Executors.newSingleThreadExecutor();
        lexWorker.execute(()->{
            try{faLex=new Lexicon(getAssets().open("lexicon-fa.tsv.gz"));}catch(Exception ignored){}
            try{enLex=new Lexicon(getAssets().open("lexicon-en.tsv.gz"));}catch(Exception ignored){}
            main.post(()->{if(outer!=null)refreshPredictions();});
        });
    }
    @Override public boolean onEvaluateFullscreenMode(){return false;}
    @Override public View onCreateInputView(){
        outer=new FrameLayout(this);rebuild();return outer;
    }
    @Override public void onConfigurationChanged(Configuration c){super.onConfigurationChanged(c);if(outer!=null&&!recording&&!finishing)rebuild();}
    private int height(){
        int h=KeyboardPrefs.value(this,"key_height",46);
        if(getResources().getConfiguration().orientation==Configuration.ORIENTATION_LANDSCAPE)h=Math.min(h,36);
        return h;
    }
    private int font(){return KeyboardPrefs.value(this,"key_font",20);}
    private boolean pref(String key,boolean def){return KeyboardPrefs.flag(this,key,def);}
    private Lexicon lex(){return english?enLex:faLex;}
    private void rebuild(){
        if(outer==null)return;
        altOpen=false;p=KeyboardPrefs.palette(this);outer.removeAllViews();outer.setBackgroundColor(p.canvas);
        root=Ui.column(this);root.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);root.setPadding(Ui.dp(this,5),Ui.dp(this,4),Ui.dp(this,5),Ui.dp(this,5));
        int width=Math.max(68,Math.min(100,KeyboardPrefs.value(this,"width",100)));
        String side=KeyboardPrefs.of(this).getString("side","center");
        int gravity="left".equals(side)?Gravity.LEFT:"right".equals(side)?Gravity.RIGHT:Gravity.CENTER_HORIZONTAL;
        FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(width==100?-1:getResources().getDisplayMetrics().widthPixels*width/100,-2,gravity);
        outer.addView(root,lp);
        toolbar=Ui.row(this);Ui.add(root,toolbar,41,0);renderToolbar();
        suggestions=Ui.row(this);Ui.add(root,suggestions,37,3);
        content=Ui.column(this);Ui.add(root,content,-2,3);
        renderContent();refreshPredictions();
    }
    private TextView btn(String label,int bg,int fg,Runnable action){
        TextView t=Ui.button(this,label,bg,fg,action);t.setTextSize(14);return t;
    }
    /** Single combined emoji/tools strip. Voice is now in the bottom-left key row. */
    private void renderToolbar(){
        if(toolbar==null)return;
        toolbar.removeAllViews();
        if(findMode){
            Ui.weight(toolbar,btn("بعدی",p.action,p.ink,this::findNext),1,38,2);
            Ui.weight(toolbar,btn("جایگزین",p.accent,p.accentText,this::replaceFound),1,38,2);
            Ui.weight(toolbar,btn("خروج",p.action,p.ink,()->{clearFind();renderToolbar();refreshPredictions();}),.8f,38,2);return;
        }
        quickRow=Ui.row(this);
        toolbar.addView(quickRow,new LinearLayout.LayoutParams(0,-1,1f));renderQuick();
        addCompactTool("▤","چسباندن (نگه دارید: کلیپ‌بورد)",panel==CLIPBOARD,this::pasteNow,false);
        addCompactTool("⚙","تنظیمات (نگه دارید: دیکشنری شخصی)",false,this::settings,true);
    }
    private void addCompactTool(String label,String description,boolean selected,Runnable r,boolean dictionary){
        TextView t=btn(label,selected?p.pressed:p.action,p.ink,r);t.setTextSize(19);t.setContentDescription(description);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(Ui.dp(this,39),Ui.dp(this,37));lp.setMargins(Ui.dp(this,2),0,Ui.dp(this,2),0);toolbar.addView(t,lp);
        t.setPadding(0,0,0,0);t.setSingleLine(true);
        if(dictionary)t.setOnLongClickListener(v->{openDictionary(null);return true;});
        else t.setOnLongClickListener(v->{showPanel(panel==CLIPBOARD?LETTERS:CLIPBOARD);return true;});
    }
    private void renderQuick(){
        if(quickRow==null)return;quickRow.removeAllViews();
        LinkedHashSet<String> items=new LinkedHashSet<>();
        if(pref("emoji_row",true)&&getResources().getConfiguration().orientation!=Configuration.ORIENTATION_LANDSCAPE){
            String saved=KeyboardPrefs.of(this).getString("recent_emoji","");
            if(!saved.isEmpty())items.addAll(Arrays.asList(saved.split("\\|")));
            items.addAll(Arrays.asList(QUICK));
        }
        int widthPercent=Math.max(68,Math.min(100,KeyboardPrefs.value(this,"width",100)));
        float dpWidth=getResources().getDisplayMetrics().widthPixels/getResources().getDisplayMetrics().density*widthPercent/100f;
        int limit=NumberLayout.quickEmojiCount(dpWidth,items.size());
        int n=0;for(String emoji:items){
            if(emoji.isEmpty())continue;if(n>=limit)break;
            TextView t=btn(emoji,p.chip,p.ink,()->insertEmoji(emoji));
            t.setPadding(0,0,0,0);t.setSingleLine(true);t.setIncludeFontPadding(false);
            t.setAutoSizeTextTypeUniformWithConfiguration(12,20,1,android.util.TypedValue.COMPLEX_UNIT_SP);
            t.setContentDescription(emoji+"، نگه دارید: همه ایموجی‌ها");
            t.setOnLongClickListener(v->{showPanel(panel==EMOJI?LETTERS:EMOJI);return true;});
            Ui.weight(quickRow,t,1,36,1);n++;
        }
        TextView all=btn("⋯",p.action,p.ink,()->showPanel(panel==EMOJI?LETTERS:EMOJI));
        all.setPadding(0,0,0,0);all.setTextSize(18);all.setSingleLine(true);all.setContentDescription("همه ایموجی‌ها");
        if(n==0){quickRow.addView(all,new LinearLayout.LayoutParams(Ui.dp(this,36),Ui.dp(this,36)));}else Ui.weight(quickRow,all,1,36,1);
    }
    private void openDictionary(String word){
        stopForEdit();
        Intent i=new Intent(this,DictionaryActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);if(word!=null&&LearningModel.validWord(word))i.putExtra("word",word);startActivity(i);
    }
    private void settings(){
        stopForEdit();
        startActivity(new Intent(this,SettingsActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }
    private void picker(){
        cancelRecording();clearPending();altOpen=false;
        ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showInputMethodPicker();
    }
    private void changeLanguage(){
        stopForEdit();
        english=!english;shift=false;capsLock=false;typedRevision++;hintStatus="";altOpen=false;clearPending();lastSpace=0;
        KeyboardPrefs.of(this).edit().putBoolean("english",english).apply();
        panel=LETTERS;renderToolbar();renderContent();refreshPredictions();
    }
    private void showPanel(int next){
        stopForEdit();if(next==EMOJI||next==CLIPBOARD)clearFind();
        if((password&&(next==EMOJI||next==CLIPBOARD))||(privateLearning&&next==CLIPBOARD)){hintStatus="در فیلد رمز غیرفعال است";refreshPredictions();return;}
        panel=next;typedRevision++;hintStatus="";altOpen=false;clearPending();renderToolbar();renderContent();refreshPredictions();
    }
    private void renderContent(){
        if(content==null)return;
        content.removeAllViews();board=null;
        if(panel==EMOJI){renderEmoji();return;}
        if(panel==CLIPBOARD){renderClipboard();return;}
        board=new GestureBoard(this,p,this);Ui.add(content,board,-2,0);
        if(panel==SYMBOLS){renderSymbols();return;}
        if(panel==KEYPAD){renderNumberPad();return;}
        if(pref("number_row",true)){
            if(english){
                List<GestureBoard.Key> numbers=new ArrayList<>();
                String[] signs="! @ # $ % ^ & * ( )".split(" ");
                for(int j=0;j<10;j++){
                    String digit=String.valueOf((j+1)%10),value=shift||capsLock?signs[j]:digit;
                    GestureBoard.Key k=letter(value,false,null);k.baseValue=digit;k.shiftedValue=signs[j];numbers.add(k);
                }
                add(numbers,Math.max(31,height()-8));
            }else addLetters("۱ ۲ ۳ ۴ ۵ ۶ ۷ ۸ ۹ ۰",false,false,Math.max(31,height()-8));
        }
        if(english){
            addLetters("q w e r t y u i o p",true,true,height());
            if(pref("compact_layout",false)){
                List<GestureBoard.Key> middle=new ArrayList<>();
                for(String c:"a s d f g h j k l".split(" "))middle.add(letter(c,true,null));
                board.addRow(middle,height(),font(),pref("key_hint",true),0.9f);
            }else addLetters("a s d f g h j k l",true,false,height());
            List<GestureBoard.Key> row=new ArrayList<>();row.add(action(capsLock?"⇪":shift?"⬆":"⇧","#SHIFT",1.25f,shift||capsLock));
            for(String c:"z x c v b n m".split(" "))row.add(letter(c,true,null));
            row.add(action("⌫","#DEL",1.3f,false));add(row,height());
        }else{
            addLetters("ض ص ث ق ف غ ع ه خ ح ج",true,true,height());
            addLetters("ش س ی ب ل ا ت ن م ک گ",true,false,height());
            List<GestureBoard.Key> row=new ArrayList<>();
            for(String c:"ظ ط ژ ز ر ذ د پ و چ".split(" "))row.add(letter(c,true,null));
            row.add(action("⌫","#DEL",pref("compact_layout",false)?1.6f:1.25f,false));add(row,height());
        }
        addBottom(false);
    }
    private GestureBoard.Key action(String label,String value,float weight,boolean accent){return new GestureBoard.Key(label,value,weight,false,true,accent);}
    private GestureBoard.Key letter(String c,boolean isLetter,String hint){
        String value=english&&isLetter&&(shift||capsLock)?c.toUpperCase(Locale.ROOT):c;
        return new GestureBoard.Key(value,value,1,isLetter,false,false,".".equals(c)?KeyAlternatives.period(english):KeyAlternatives.options(c,hint));
    }
    private void addLetters(String letters,boolean isLetter,boolean top,int h){
        List<GestureBoard.Key> row=new ArrayList<>();String[] a=letters.split(" ");
        String[] digits=(english?"1 2 3 4 5 6 7 8 9 0":"۱ ۲ ۳ ۴ ۵ ۶ ۷ ۸ ۹ ۰").split(" ");
        for(int i=0;i<a.length;i++)row.add(letter(a[i],isLetter,top&&i<digits.length?digits[i]:null));add(row,h);
    }
    private void add(List<GestureBoard.Key> keys,int h){board.addRow(keys,h,font(),pref("key_hint",true));}
    private void addBottom(boolean symbols){
        List<GestureBoard.Key> row=new ArrayList<>();
        boolean compact=pref("compact_layout",false);
        row.add(action("🎙","#MIC",1.05f,!password&&!numeric));
        row.add(action(symbols?(english?"ABC":"ا‌ب‌پ"):(english?"?123":"۱۲۳؟"),"#SYM",1.30f,true));
        row.add(symbols?action(english?"1234":"۱۲۳۴","#NUMPAD",1.12f,false):action("🌐","#LANG",0.93f,false));
        if(compact&&english&&symbols&&alternateSymbols)row.add(letter("<",false,null));
        else row.add(new GestureBoard.Key(english?",":"،",english?",":"،",0.80f,false,true,false,"؛","!","؟"));
        row.add(action("","#SPACE",NumberLayout.spaceWeight(english,compact),false));
        if(compact&&english&&symbols&&alternateSymbols)row.add(letter(">",false,null));
        else row.add(new GestureBoard.Key(".", ".",NumberLayout.periodWeight(english),false,false,false,KeyAlternatives.period(english)));

        if(!english)row.add(action("‌|‌","#ZWNJ",1.04f,false));
        row.add(action(enterLabel(),"#ENTER",1.52f,true));
        add(row,height()+1);updateMic();
    }
    private String enterLabel(){
        EditorInfo info=getCurrentInputEditorInfo();if(info==null)return "↵";
        switch(info.imeOptions&EditorInfo.IME_MASK_ACTION){case EditorInfo.IME_ACTION_SEARCH:return "⌕";case EditorInfo.IME_ACTION_SEND:return "➤";case EditorInfo.IME_ACTION_NEXT:return "→";case EditorInfo.IME_ACTION_DONE:return "✓";default:return "↵";}
    }
    private void renderSymbols(){
        if(english&&alternateSymbols&&pref("compact_layout",false)){
            addLetters("~ ` | • √ π ÷ × § ∆",false,false,height());
            addLetters("€ ¥ $ ¢ ^ ° = { } \\",false,false,height());
            List<GestureBoard.Key> special=new ArrayList<>();special.add(action("?123","#MORE",1.35f,false));
            for(String c:"% © ® ™ ✓ [ ]".split(" "))special.add(letter(c,false,null));
            special.add(action("⌫","#DEL",1.3f,false));add(special,height());addBottom(true);return;
        }
        addLetters(english?"1 2 3 4 5 6 7 8 9 0":"۱ ۲ ۳ ۴ ۵ ۶ ۷ ۸ ۹ ۰",false,false,height());
        addLetters(alternateSymbols?"~ ` | • √ π ÷ × ¶ ∆":"@ # $ % & - + ( ) /",false,false,height());
        addLetters(alternateSymbols?"© ® ™ ✓ € £ ¥ ¢ ° ≈":"* \" ' : ; ! ? = _",false,false,height());
        List<GestureBoard.Key> row=new ArrayList<>();row.add(action(alternateSymbols?"1/2":"2/2","#MORE",1.35f,false));
        for(String c:(alternateSymbols?"< > { } [ ] ^":"، . ؟ ؛ \u005c\u005c [ ]").split(" "))if(!c.isEmpty())row.add(letter(c,false,null));
        row.add(action("⌫","#DEL",1.3f,false));add(row,height());addBottom(true);
    }
    private boolean preferPad(){return pref("last_number_pad",false);}
    private boolean persianPad(){return NumberLayout.persian(pref("pad_persian_digits",false),numeric);}
    private void chooseNumberPage(int next){
        boolean remember=NumberLayout.remember(next,preferPad(),numeric);
        if(remember!=preferPad())KeyboardPrefs.of(this).edit().putBoolean("last_number_pad",remember).apply();
        showPanel(next);
    }
    private GestureBoard.Key padDigit(int n,boolean fa){
        String value=NumberLayout.digit(n,fa);
        return new GestureBoard.Key(value,value,1.55f,false,false,false);
    }
    private GestureBoard.Key padAction(String label,String value,float weight){
        return new GestureBoard.Key(label,value,weight,false,true,false);
    }
    private void renderNumberPad(){
        boolean fa=persianPad();int h=height()+4,large=Math.min(34,font()+10);
        String[][] side={{"+","%"},{"-","/"},{"*","⌫"}};
        String[][] values={{"+","%"},{"-","/"},{"*","#DEL"}};
        for(int line=0;line<3;line++){
            List<GestureBoard.Key> row=new ArrayList<>();
            row.add(padAction(side[line][0],values[line][0],0.9f));
            for(int n=line*3+1;n<=line*3+3;n++)row.add(padDigit(n,fa));
            row.add(padAction(side[line][1],values[line][1],0.9f));
            board.addRow(row,h,large,false);
        }
        List<GestureBoard.Key> bottom=new ArrayList<>();
        float[] w=NumberLayout.bottomWeights();
        bottom.add(action(english?"ABC":"ا‌ب‌پ","#SYM",w[0],true));
        bottom.add(padAction("!?#","#SYMBOLS_ONLY",w[1]));
        bottom.add(padAction("=","=",w[2]));
        bottom.add(new GestureBoard.Key(NumberLayout.digit(0,fa),NumberLayout.digit(0,fa),w[3],false,false,false));
        String decimal=NumberLayout.decimal(fa);
        bottom.add(new GestureBoard.Key(decimal,decimal,w[4],false,false,false,KeyAlternatives.period(english)));
        bottom.add(padAction("␣","#SPACE",w[5]));
        bottom.add(action(enterLabel(),"#ENTER",w[6],true));
        board.addRow(bottom,h,large,false);
    }
    private void numberPadTools(){
        suggestions.removeAllViews();
        TextView label=Ui.text(this,"صفحهٔ عددی",13,p.muted,true);label.setGravity(Gravity.CENTER);
        Ui.weight(suggestions,label,2,36,2);
        if(!numeric){
            TextView toggle=btn(persianPad()?"۱۲۳ ← 123":"123 ← ۱۲۳",p.action,p.ink,()->{
                KeyboardPrefs.of(this).edit().putBoolean("pad_persian_digits",!persianPad()).apply();
                renderContent();refreshPredictions();
            });
            toggle.setContentDescription("تغییر نوع ارقام؛ انتخاب ذخیره می‌شود");
            Ui.weight(suggestions,toggle,1.35f,36,2);
        }
    }
    private void renderEmoji(){
        HorizontalScrollView bar=new HorizontalScrollView(this);bar.setHorizontalScrollBarEnabled(false);
        LinearLayout tabs=Ui.row(this);bar.addView(tabs);Ui.add(content,bar,39,0);
        TextView recent=btn("◷ اخیر",emojiCategory<0?p.pressed:p.action,p.ink,()->{emojiCategory=-1;renderContent();});tabs.addView(recent,new LinearLayout.LayoutParams(Ui.dp(this,78),-1));
        for(int i=0;i<EMOJI_CATS.length;i++){final int n=i;TextView tab=btn(EMOJI_CATS[i][0],emojiCategory==i?p.pressed:p.action,p.ink,()->{emojiCategory=n;renderContent();});LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(Ui.dp(this,87),-1);lp.leftMargin=Ui.dp(this,3);tabs.addView(tab,lp);}
        ScrollView vertical=new ScrollView(this);vertical.setFillViewport(true);LinearLayout list=Ui.column(this);vertical.addView(list);
        String stored=KeyboardPrefs.of(this).getString("recent_emoji","");
        String[] emojis=emojiCategory<0?(stored.isEmpty()?QUICK:stored.split("\\|")):EMOJI_CATS[emojiCategory][1].split(" ");
        for(int i=0;i<emojis.length;i+=8){LinearLayout row=Ui.row(this);for(int j=0;j<8;j++){
            int index=i+j;if(index<emojis.length){String e=emojis[index];TextView t=btn(e,p.key,p.ink,()->insertEmoji(e));t.setPadding(0,0,0,0);t.setSingleLine(true);t.setIncludeFontPadding(false);t.setAutoSizeTextTypeUniformWithConfiguration(13,23,1,android.util.TypedValue.COMPLEX_UNIT_SP);Ui.weight(row,t,1,43,1);}else Ui.weight(row,new View(this),1,43,1);
        }Ui.add(list,row,-2,2);}
        Ui.add(content,vertical,Math.min(height()*4,245),4);
        LinearLayout line=Ui.row(this);Ui.weight(line,btn("بازگشت به حروف",p.accent,p.accentText,()->showPanel(LETTERS)),3,42,2);Ui.weight(line,btn("⌫",p.action,p.ink,this::delete),1,42,2);Ui.add(content,line,-2,3);
    }
    private void insertEmoji(String e){
        if(password)return;stopForEdit();
        insertText(e);LinkedHashSet<String> set=new LinkedHashSet<>();set.add(e);String old=KeyboardPrefs.of(this).getString("recent_emoji","");if(!old.isEmpty())set.addAll(Arrays.asList(old.split("\\|")));
        ArrayList<String> list=new ArrayList<>(set);if(list.size()>40)list=new ArrayList<>(list.subList(0,40));KeyboardPrefs.of(this).edit().putString("recent_emoji",String.join("|",list)).apply();renderQuick();if(panel==EMOJI&&emojiCategory<0)renderContent();
    }
    private void renderClipboard(){
        Ui.add(content,Ui.text(this,"کلیپ‌بورد دستگاه",17,p.ink,true),-2,6);
        TextView text=Ui.text(this,"متن قابل‌نمایش در کلیپ‌بورد نیست.",16,p.muted,false);text.setPadding(Ui.dp(this,12),Ui.dp(this,10),Ui.dp(this,12),Ui.dp(this,10));text.setBackground(Ui.bg(p.key,12,this));text.setGravity(Gravity.CENTER_VERTICAL|Gravity.RIGHT);text.setMaxLines(2);
        String clip=readClip();
        if(pref("clipboard_history",false)&&!privateLearning&&!numeric&&!directEntry)captureHistory(clip);else{clipHistory.clear();capturedClip=false;}
        if(clip!=null&&!clip.isEmpty()){text.setText(clip.length()>150?clip.substring(0,150)+"…":clip);text.setTextColor(p.ink);}
        Ui.add(content,text,Math.max(height(),52),4);
        LinearLayout line=Ui.row(this);
        Ui.weight(line,btn("چسباندن",p.accent,p.accentText,()->{contextAction(android.R.id.paste);showPanel(LETTERS);}),1,40,2);
        Ui.weight(line,btn("کپی",p.action,p.ink,()->{contextAction(android.R.id.copy);renderContent();}),0.8f,40,2);
        Ui.weight(line,btn("برش",p.action,p.ink,()->{contextAction(android.R.id.cut);renderContent();}),0.8f,40,2);
        Ui.weight(line,btn("انتخاب همه",p.action,p.ink,()->contextAction(android.R.id.selectAll)),1.2f,40,2);Ui.add(content,line,-2,4);
        LinearLayout navigation=Ui.row(this);
        Ui.weight(navigation,btn("◀",p.action,p.ink,()->cursor(-1)),1,36,2);Ui.weight(navigation,btn("▲",p.action,p.ink,()->sendDownUpKeyEvents(KeyEvent.KEYCODE_DPAD_UP)),1,36,2);
        Ui.weight(navigation,btn("▼",p.action,p.ink,()->sendDownUpKeyEvents(KeyEvent.KEYCODE_DPAD_DOWN)),1,36,2);Ui.weight(navigation,btn("▶",p.action,p.ink,()->cursor(1)),1,36,2);
        Ui.add(content,navigation,-2,4);
        LinearLayout controls=Ui.row(this);
        TextView pin=btn("سنجاق متن فعلی",p.action,p.ink,()->{String c=readClip();if(c!=null&&!c.isEmpty()&&c.length()<=4000){java.util.ArrayList<String> pins=readPins();pins.remove(c);pins.add(0,c);if(pins.size()>8)pins.remove(pins.size()-1);savePins(pins);renderContent();}});
        pin.setEnabled(clip!=null&&!clip.isEmpty()&&clip.length()<=4000);pin.setAlpha(pin.isEnabled()?1f:.45f);
        Ui.weight(controls,pin,2,38,2);Ui.weight(controls,btn("پاک کردن سنجاق‌ها",p.action,p.ink,()->{savePins(new ArrayList<>());renderContent();}),2,38,2);Ui.add(content,controls,-2,4);
        ArrayList<String> pins=readPins();
        if(!pins.isEmpty()){
            HorizontalScrollView shelf=new HorizontalScrollView(this);shelf.setHorizontalScrollBarEnabled(false);LinearLayout items=Ui.row(this);shelf.addView(items);
            for(String saved:pins){
                LinearLayout item=Ui.column(this);item.setBackground(Ui.bg(p.key,8,this));
                String label=saved.replace("\n"," ");if(label.length()>24)label=label.substring(0,24)+"…";
                TextView paste=btn(label,p.key,p.ink,()->{insertText(saved);showPanel(LETTERS);});paste.setMaxLines(1);Ui.add(item,paste,35,0);
                Ui.add(item,btn("حذف",p.action,p.muted,()->{ArrayList<String> a=readPins();a.remove(saved);savePins(a);renderContent();}),30,1);
                LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(Ui.dp(this,126),-2);lp.setMargins(Ui.dp(this,2),0,Ui.dp(this,2),0);items.addView(item,lp);
            }
            Ui.add(content,shelf,68,4);
        }
        if(pref("clipboard_history",false)&&!privateLearning){
            List<String> recent=clipHistory.list(SystemClock.elapsedRealtime());
            if(!recent.isEmpty()){
                LinearLayout history=Ui.row(this);Ui.weight(history,Ui.text(this,"تاریخچهٔ موقت",14,p.ink,true),2,36,2);
                Ui.weight(history,btn("پاک کردن",p.action,p.ink,()->{clipHistory.clear();renderContent();}),1,36,2);Ui.add(content,history,-2,2);
                HorizontalScrollView shelf=new HorizontalScrollView(this);LinearLayout items=Ui.row(this);shelf.addView(items);
                for(String saved:recent){
                    LinearLayout item=Ui.column(this);String label=saved.replace("\n"," ");if(label.length()>26)label=label.substring(0,26)+"…";
                    Ui.add(item,btn(label,p.key,p.ink,()->{if(clipHistory.list(SystemClock.elapsedRealtime()).contains(saved)&&!password&&!privateLearning)insertText(saved);showPanel(LETTERS);}),36,2);
                    Ui.add(item,btn("حذف",p.action,p.muted,()->{clipHistory.remove(saved);renderContent();}),30,2);
                    items.addView(item,new LinearLayout.LayoutParams(Ui.dp(this,130),-2));
                }Ui.add(content,shelf,70,3);
            }
        }
        Ui.add(content,btn("جستجو و جایگزینی در متن فعلی",p.action,p.ink,this::startFind),40,4);
        Ui.add(content,btn("بازگشت به حروف",p.action,p.ink,()->showPanel(LETTERS)),40,4);
    }
    private boolean findAllowed(){return !password&&!numeric&&!privateLearning&&!directEntry;}
    private void clearFind(){findMode=false;findReplacing=false;findNeedle=findReplacement="";findSelection=-1;}
    private void startFind(){
        if(!findAllowed())return;stopForEdit();edited();
        clearFind();findMode=true;panel=LETTERS;renderToolbar();renderContent();refreshPredictions();
    }
    private void findInput(String text){
        String old=findReplacing?findReplacement:findNeedle;
        if(old.length()+text.length()>256)return;
        if(findReplacing)findReplacement=old+text;else{findNeedle=old+text;findSelection=-1;}
        refreshPredictions();
    }
    private void findDelete(){
        String old=findReplacing?findReplacement:findNeedle;
        if(!old.isEmpty())old=old.substring(0,old.offsetByCodePoints(old.length(),-1));
        if(findReplacing)findReplacement=old;else{findNeedle=old;findSelection=-1;}refreshPredictions();
    }
    private void renderFind(){
        suggestions.removeAllViews();
        TextView a=btn("جستجو: "+(findNeedle.isEmpty()?"…":findNeedle),findReplacing?p.chip:p.accent,findReplacing?p.ink:p.accentText,()->{findReplacing=false;renderFind();});
        TextView b=btn("جایگزین: "+(findReplacement.isEmpty()?"…":findReplacement),findReplacing?p.accent:p.chip,findReplacing?p.accentText:p.ink,()->{findReplacing=true;renderFind();});
        a.setMaxLines(1);b.setMaxLines(1);a.setTextSize(13);b.setTextSize(13);Ui.weight(suggestions,a,1,36,2);Ui.weight(suggestions,b,1,36,2);
    }
    private ExtractedText findText(InputConnection ic){
        if(ic==null||!findAllowed())return null;
        ExtractedTextRequest req=new ExtractedTextRequest();req.hintMaxChars=100000;req.hintMaxLines=1000;
        try{ExtractedText e=ic.getExtractedText(req,0);return e==null||e.text==null||e.text.length()>100000||e.partialStartOffset>=0||e.startOffset<0?null:e;}catch(RuntimeException e){return null;}
    }
    private void findNext(){
        if(!findMode||findNeedle.isEmpty())return;
        InputConnection ic=getCurrentInputConnection();ExtractedText e=findText(ic);findSelection=-1;
        if(e==null){Toast.makeText(this,"این برنامه جستجوی متن را پشتیبانی نمی‌کند",Toast.LENGTH_SHORT).show();return;}
        int at=FindReplace.next(e.text.toString(),findNeedle,Math.max(e.selectionStart,e.selectionEnd));
        if(at<0){Toast.makeText(this,"یافت نشد",Toast.LENGTH_SHORT).show();return;}
        int absolute=e.startOffset+at;if(ic.setSelection(absolute,absolute+findNeedle.length()))findSelection=absolute;
    }
    private void replaceFound(){
        if(!findMode||findSelection<0||findNeedle.isEmpty())return;
        InputConnection ic=getCurrentInputConnection();ExtractedText e=findText(ic);if(e==null)return;
        int a=Math.min(e.selectionStart,e.selectionEnd),b=Math.max(e.selectionStart,e.selectionEnd);
        CharSequence selected=ic.getSelectedText(0);
        if(e.startOffset+a!=findSelection||b-a!=findNeedle.length()||selected==null||!findNeedle.contentEquals(selected)){findSelection=-1;Toast.makeText(this,"ابتدا نتیجه را دوباره پیدا کن",Toast.LENGTH_SHORT).show();return;}
        if(ic.commitText(findReplacement,1)){findSelection=-1;Toast.makeText(this,"جایگزین شد",Toast.LENGTH_SHORT).show();}
    }
    private ArrayList<String> readPins(){
        ArrayList<String> pins=new ArrayList<>();if(password||privateLearning)return pins;
        try{org.json.JSONArray a=new org.json.JSONArray(KeyboardPrefs.of(this).getString("pinned_clips","[]"));for(int i=0;i<a.length();i++)pins.add(a.getString(i));}catch(org.json.JSONException ignored){}
        return pins;
    }
    private void savePins(List<String> pins){
        if(password)return;KeyboardPrefs.of(this).edit().putString("pinned_clips",new org.json.JSONArray(pins).toString()).apply();
    }
    private String readClip(){
        if(password||privateLearning)return null;
        try{
            ClipboardManager cm=(ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
            ClipDescription desc=cm.getPrimaryClipDescription();
            if(desc!=null&&desc.getExtras()!=null&&desc.getExtras().getBoolean("android.content.extra.IS_SENSITIVE",false))return null;
            ClipData d=cm.getPrimaryClip();if(d!=null&&d.getItemCount()>0){CharSequence t=d.getItemAt(0).getText();return t==null?null:t.toString();}
        }catch(Exception ignored){}
        return null;
    }
    private void pasteNow(){
        if(password)return;stopForEdit();InputConnection ic=getCurrentInputConnection();if(ic==null)return;
        resetEmail();edited();
        if(!ic.performContextMenuAction(android.R.id.paste)){
            String clip=readClip();if(clip!=null&&!clip.isEmpty())ic.commitText(clip,1);
        }
        scheduleRefresh();
    }
    private void contextAction(int id){if(password)return;stopForEdit();InputConnection ic=getCurrentInputConnection();if(ic!=null)ic.performContextMenuAction(id);clearPending();scheduleRefresh();}
    @Override public void tap(GestureBoard.Key k){
        if(findMode){
            switch(k.value){
                case "#SPACE":findInput(" ");return;
                case "#DEL":findDelete();return;
                case "#ENTER":if(findReplacing)replaceFound();else findNext();return;
                case "#ZWNJ":findInput("‌");return;
                case "#MIC":case "#EMOJI":return;
                case "#LANG":case "#SHIFT":case "#SYM":case "#NUMPAD":case "#SYMBOLS_ONLY":case "#MORE":break;
                default:findInput(k.value);return;
            }
        }
        if("#MIC".equals(k.value)){toggleRecording();return;}
        if(recording&&"#LANG".equals(k.value)&&job!=null){
            job.language=VoiceModelPolicy.next(job.language,VoiceModels.legacyReady(this),VoiceModels.ready(this));voiceStatusText=VoiceModelPolicy.label(job.language)+" · در حال ضبط";refreshPredictions();return;
        }
        stopForEdit();
        switch(k.value){
            case "#SPACE":space();break;
            case "#DEL":delete();break;
            case "#ENTER":enter();break;
            case "#SHIFT":toggleShift();break;
            case "#SYM":showPanel(NumberLayout.next(panel,preferPad()));break;
            case "#NUMPAD":chooseNumberPage(KEYPAD);break;
            case "#SYMBOLS_ONLY":chooseNumberPage(SYMBOLS);break;
            case "#MORE":alternateSymbols=!alternateSymbols;renderContent();break;
            case "#LANG":changeLanguage();break;
            case "#EMOJI":showPanel(EMOJI);break;
            case "#ZWNJ":insertText("‌");break;
            default:insertText(k.value);break;
        }
    }
    @Override public void longPress(GestureBoard.Key k){
        if("#MIC".equals(k.value)&&!recording&&!finishing&&!findMode&&!password&&!numeric){startActivity(new Intent(this,VoiceModelsActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));return;}
        if(findMode&&"#DEL".equals(k.value)){findDelete();return;}
        if(findMode&&("#SPACE".equals(k.value)||"#LANG".equals(k.value)))return;
        if("#DEL".equals(k.value)){if(wordDeleteEnabled())deleteWords(1);else delete();return;}
        if("#SPACE".equals(k.value)||"#LANG".equals(k.value)){picker();return;}
        if(k.alternatives.length==0){tap(k);return;}
        if(k.alternatives.length==1){alternative(k.alternatives[0]);return;}
        // The native floating chooser handles all multiple-choice holds.
    }
    @Override public void beforeOptions(){stopForEdit();}
    @Override public void alternative(String value){
        if(findMode){altOpen=false;findInput(value);return;}
        stopForEdit();altOpen=false;
        if(isDiacritic(value))applyDiacritic(value);else insertText(value);
        refreshPredictions();
    }
    @Override public boolean onKeyDown(int keyCode,KeyEvent event){
        if(keyCode==KeyEvent.KEYCODE_BACK&&(popupBackConsumed||(board!=null&&board.hasOptions()))){popupBackConsumed=true;if(board!=null)board.dismissOptions();return true;}
        return super.onKeyDown(keyCode,event);
    }
    @Override public boolean onKeyUp(int keyCode,KeyEvent event){
        if(keyCode==KeyEvent.KEYCODE_BACK&&popupBackConsumed){popupBackConsumed=false;return true;}
        return super.onKeyUp(keyCode,event);
    }
    private static boolean isDiacritic(String s){
        if(s==null||s.codePointCount(0,s.length())!=1)return false;
        int cp=s.codePointAt(0),type=Character.getType(cp);
        return type==Character.NON_SPACING_MARK||type==Character.COMBINING_SPACING_MARK||type==Character.ENCLOSING_MARK;
    }
    private static String diacriticName(String mark){
        switch(mark){case "َ":return "فتحه";case "ِ":return "کسره";case "ُ":return "ضمه";case "ّ":return "تشدید";case "ْ":return "سکون";case "ً":return "تنوین فتحه";case "ٍ":return "تنوین کسره";case "ٌ":return "تنوین ضمه";default:return "علامت اعراب";}
    }
    private void applyDiacritic(String mark){
        stopForEdit();InputConnection ic=getCurrentInputConnection();if(ic==null)return;edited();
        CharSequence before=ic.getTextBeforeCursor(8,0),selected=ic.getSelectedText(0);
        if((selected==null||selected.length()==0)&&before!=null&&before.length()>=2&&before.charAt(before.length()-1)==' '&&(Character.isLetter(before.charAt(before.length()-2))||isDiacritic(String.valueOf(before.charAt(before.length()-2))))){
            if(ic.deleteSurroundingText(1,0))ic.commitText(mark+" ",1);
        }else ic.commitText(mark,1);
        scheduleRefresh();
    }
    @Override public void feedback(View v){
        if(pref("haptic",true))v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
        if(pref("sound",false)){AudioManager audio=(AudioManager)getSystemService(AUDIO_SERVICE);if(audio!=null)audio.playSoundEffect(AudioManager.FX_KEY_CLICK);}
    }
    @Override public boolean glideEnabled(){return !findMode&&panel==LETTERS&&!password&&!numeric&&glideTextField&&!emailArmed&&pref("glide",true);}
    @Override public void cursor(int delta){
        stopForEdit();finishEmail(getCurrentInputConnection());flushManualTail();edited();for(int i=0;i<Math.abs(delta);i++)sendDownUpKeyEvents(delta>0?KeyEvent.KEYCODE_DPAD_RIGHT:KeyEvent.KEYCODE_DPAD_LEFT);scheduleRefresh();
    }
    @Override public void glide(List<Lexicon.Pt> points,Map<Character,Lexicon.Pt> keyCenters,String literal){
        stopForEdit();
        if(!glideEnabled())return;
        Lexicon l=lex();if(l==null){
            // The first gesture after launching the IME must not disappear during dictionary load.
            commitGlide(Collections.singletonList(literal));return;
        }
        // Decoding on a separate worker prevents gesture ranking from blocking display. Discard stale results.
        final InputConnection gestureInput=getCurrentInputConnection();if(gestureInput==null)return;
        if(predictionTask!=null)predictionTask.cancel(false);
        final int ticket=++typedRevision,field=generation;final int selStart=lastSelStart,selEnd=lastSelEnd;final boolean upper=shift||capsLock,locked=capsLock,gestureEnglish=english;
        hintStatus="در حال تشخیص مسیر…";refreshPredictions();
        lexWorker.execute(()->{
            final List<String> ranked=l.glide(points,keyCenters,literal,3);
            main.post(()->{
                if(ticket!=typedRevision||field!=generation||gestureInput!=getCurrentInputConnection()||gestureEnglish!=english||!glideEnabled()||!isInputViewShown())return;
                if(selStart>=0&&selEnd>=0&&(lastSelStart!=selStart||lastSelEnd!=selEnd)){hintStatus="";refreshPredictions();return;}
                List<String> options=new ArrayList<>(ranked.isEmpty()?Collections.singletonList(literal):ranked);
                if(gestureEnglish&&upper)for(int i=0;i<options.size();i++)options.set(i,locked?options.get(i).toUpperCase(Locale.ROOT):options.get(i).substring(0,1).toUpperCase(Locale.ROOT)+options.get(i).substring(1));
                commitGlide(options);
            });
        });
    }
    private boolean emailAllowed(){return personal!=null&&!password&&!numeric&&!privateLearning&&(!directEntry||emailEditor)&&pref("learn",true)&&pref("email_suggest",true);}
    private String emailSnapshot(InputConnection ic){
        if(ic==null||password||numeric||privateLearning)return null;
        CharSequence selected=ic.getSelectedText(0);if(selected!=null&&selected.length()>0)return "";
        CharSequence before=ic.getTextBeforeCursor(256,0);
        return before==null?null:EmailMemory.tail(before);
    }
    private String emailTail(InputConnection ic){
        String tail=emailSnapshot(ic);return tail==null?"":tail;
    }
    private void resetEmail(){emailArmed=false;emailDraft.clear();}
    private void captureEmail(InputConnection ic){
        if(!emailArmed)return;
        if(!emailAllowed()){resetEmail();return;}
        String tail=emailSnapshot(ic);
        if(tail!=null&&!tail.isEmpty())emailDraft.observe(tail);
    }
    private void finishEmail(InputConnection ic){
        if(emailArmed&&emailAllowed())personal.rememberEmail(emailDraft.finish(emailSnapshot(ic)));
        resetEmail();
    }
    private void emailSelectionChanged(){
        if(!emailArmed)return;
        if(!emailAllowed()){resetEmail();return;}
        InputConnection ic=getCurrentInputConnection();if(ic==null)return;
        CharSequence left=ic.getTextBeforeCursor(1,0),right=ic.getTextAfterCursor(1,0);
        // A send button may clear the editor without issuing a keyboard Enter action.
        if(left!=null&&left.length()==0&&right!=null&&right.length()==0){finishEmail(ic);return;}
        // Do not replace the draft with a partial address merely because the cursor moved.
    }
    private void chooseEmail(String address,String expected,int revision,int field){
        if(!emailAllowed()||revision!=typedRevision||field!=generation||!pref("suggest",true))return;
        stopForEdit();InputConnection ic=getCurrentInputConnection();
        if(ic==null||!expected.equals(emailTail(ic))||!personal.emailSuggestions(expected).contains(address))return;
        edited();if(replaceSuffix(ic,expected,address)){resetEmail();personal.rememberEmail(address);}
        scheduleRefresh();
    }
    private boolean personalAllowed(){return personal!=null&&!password&&!numeric&&!directEntry&&!privateLearning;}
    private boolean learnAllowed(){return personalAllowed()&&pref("learn",true);}
    private List<String> contextBefore(String suffix){
        if(password||numeric||directEntry||privateLearning)return Collections.emptyList();InputConnection ic=getCurrentInputConnection();if(ic==null)return Collections.emptyList();
        CharSequence b=ic.getTextBeforeCursor(200,0);String text=b==null?"":b.toString();if(!suffix.isEmpty()&&text.endsWith(suffix))text=text.substring(0,text.length()-suffix.length());
        return LearningModel.tailWords(text);
    }
    private List<LearningModel.Event> learnPhrase(List<String> preceding,String text){
        ArrayList<LearningModel.Event> result=new ArrayList<>();
        if(!learnAllowed()||text==null||text.length()>5000)return result;
        List<String> ctx=new ArrayList<>(preceding);int count=0;
        for(String chunk:text.replace("\n"," . ").replace("\r"," . ").split("\\s+")){
            if(++count>300)break;if(chunk.isEmpty())continue;
            boolean boundary=chunk.matches(".*[.!?؟؛].*");
            if(chunk.contains("@")||chunk.contains("/")||chunk.contains("\\")||chunk.codePoints().anyMatch(Character::isDigit)){ctx.clear();continue;}
            String cleaned=chunk.replaceAll("^[\\p{P}\\p{S}&&[^'’‌]]+|[\\p{P}\\p{S}&&[^'’‌]]+$","");
            if(LearningModel.validWord(cleaned)){
                LearningModel.Event event=personal.observe(ctx,cleaned);if(event!=null)result.add(event);
                ctx.add(cleaned);if(ctx.size()>2)ctx.remove(0);
            }else ctx.clear();
            if(boundary)ctx.clear();
        }
        return result;
    }
    private void undoLearning(List<LearningModel.Event> events){if(personal!=null)for(LearningModel.Event event:events)personal.undo(event);}
    private void setPending(String inserted,String original,List<String> choices,List<String> context,List<LearningModel.Event> events){
        pendingWord=inserted;pendingOriginal=original;pendingChoices=new ArrayList<>(choices);pendingContext=new ArrayList<>(context);pendingEvents=new ArrayList<>(events);
    }
    private boolean replaceSuffix(InputConnection ic,String old,String replacement){
        CharSequence selected=ic.getSelectedText(0);
        if(selected!=null&&selected.length()>0)return false;
        CharSequence before=ic.getTextBeforeCursor(old.length(),0);
        if(before==null||!old.contentEquals(before))return false;
        ic.beginBatchEdit();try{
            if(!ic.deleteSurroundingText(old.length(),0))return false;
            if(ic.commitText(replacement,1))return true;
            ic.commitText(old,1);return false;
        }finally{ic.endBatchEdit();}
    }
    private void commitGlide(List<String> options){
        flushManualTail();InputConnection ic=getCurrentInputConnection();if(ic==null||options.isEmpty())return;
        List<String> context=contextBefore("");clearPending();altOpen=false;String best=options.get(0),insert=best+" ";
        CharSequence before=ic.getTextBeforeCursor(1,0),selected=ic.getSelectedText(0);
        if((selected==null||selected.length()==0)&&before!=null&&before.length()>0&&Character.isLetterOrDigit(before.charAt(before.length()-1)))insert=" "+insert;
        if(ic.commitText(insert,1)){
            setPending(best+" ","",options,context,learnPhrase(context,best));hintStatus="";lastSpace=0;if(shift&&!capsLock){shift=false;updateShift();}refreshPredictions();
        }
    }
    private void rememberManualTail(){
        manualTail="";manualContext=Collections.emptyList();
        if(!learnAllowed()||emailArmed)return;
        String token=prefix();
        if(LearningModel.validWord(token)){manualTail=token;manualContext=contextBefore(token);}
    }
    private void forgetManualTail(){manualTail="";manualContext=Collections.emptyList();}
    private void flushManualTail(){
        if(!manualTail.isEmpty()&&learnAllowed())rememberManualTail();
        String word=manualTail;List<String> context=manualContext;forgetManualTail();
        if(!word.isEmpty()&&learnAllowed())learnPhrase(context,word);
    }
    private void clearPending(){pendingWord="";pendingOriginal="";pendingChoices=Collections.emptyList();pendingContext=Collections.emptyList();pendingEvents=Collections.emptyList();}
    private void edited(){forgetManualTail();if(predictionTask!=null)predictionTask.cancel(false);typedRevision++;hintStatus="";clearPending();lastSpace=0;altOpen=false;if(board!=null&&board.hasOptions())board.dismissOptions();}
    private void insertText(String text){
        stopForEdit();
        InputConnection ic=getCurrentInputConnection();if(ic==null)return;
        if(emailArmed&&EmailMemory.tail(text).length()!=text.length())finishEmail(ic);
        if("@".equals(text)&&emailAllowed()){resetEmail();emailArmed=true;}
        boolean punctuation=text.length()==1&&".،,!?؟:؛".indexOf(text.charAt(0))>=0;
        String old=pendingWord,token=punctuation&&learnAllowed()&&!emailArmed?prefix():"";List<String> context=token.isEmpty()?Collections.emptyList():contextBefore(token);String tracked=manualTail;List<String> trackedContext=manualContext;edited();
        if(!old.isEmpty()&&punctuation){
            CharSequence before=ic.getTextBeforeCursor(old.length(),0);if(before!=null&&old.contentEquals(before))ic.deleteSurroundingText(1,0);
        }
        boolean committed=ic.commitText(text,1);
        if(committed)captureEmail(ic);
        // A word before explicitly typed punctuation is finalized too.
        if(committed&&punctuation&&!token.isEmpty())learnPhrase(context,token);
        if(committed&&!punctuation&&learnAllowed()&&text.length()<=4&&(text.codePoints().anyMatch(Character::isLetter)||"‌".equals(text))){
            // Do not fetch text from the editor on every key. An idle refresh or a word boundary snapshots it.
            manualTail=tracked.length()<64?tracked+text:text;manualContext=trackedContext;
        }
        if(panel==LETTERS&&english&&shift&&!capsLock&&text.codePoints().anyMatch(Character::isLetter)){shift=false;updateShift();}
        scheduleRefresh();
    }
    private String prefix(){
        if(password||numeric||directEntry||emailArmed)return "";InputConnection ic=getCurrentInputConnection();if(ic==null)return "";
        CharSequence selected=ic.getSelectedText(0);if(selected!=null&&selected.length()>0)return "";
        CharSequence text=ic.getTextBeforeCursor(64,0);if(text==null)return "";
        if(EmailMemory.tail(text).contains("@"))return "";
        java.util.regex.Matcher m=WORD_END.matcher(text);return m.find()?m.group():"";
    }
    private List<Lexicon.Correction> correctionOptions(String token,List<String> context,Lexicon l,boolean language,boolean learning){
        if(!LearningModel.languageMatches(token,language))return Collections.emptyList();
        List<Lexicon.Correction> ranked=l==null?new ArrayList<>():new ArrayList<>(l.rankedCorrections(token,8));
        if(learning){
            if(personal.keepOriginal(token))return Collections.emptyList();
            String confirmed=personal.chosenCorrection(token);
            for(String candidate:personal.nearWords(context,token,language,3)){
                boolean explicit=!confirmed.isEmpty()&&LearningModel.key(confirmed).equals(LearningModel.key(candidate));
                if(explicit)ranked.removeIf(c->LearningModel.key(c.text).equals(LearningModel.key(candidate)));
                else if(ranked.stream().anyMatch(c->LearningModel.key(c.text).equals(LearningModel.key(candidate))))continue;
                float d=Lexicon.oneEditDistance(LearningModel.key(token),LearningModel.key(candidate));
                boolean repeat=explicit&&personal.correctionCount(token)>=2;
                ranked.add(new Lexicon.Correction(candidate,d,repeat?12f:2f,explicit?-1.8f:1.8f*d-.35f));
            }
            ranked.sort(Comparator.comparingDouble(c->c.score-Math.min(1.5,personal.boost(context,c.text))-personal.touchBoost(token,c.text)));
        }
        return ranked;
    }
    private boolean autoCorrectConfident(List<Lexicon.Correction> opts,List<String> context,boolean learning){
        if(opts.isEmpty())return false;Lexicon.Correction best=opts.get(0),second=opts.size()>1?opts.get(1):null;
        float boost=0;
        if(learning)boost=(float)(Math.min(1.5,personal.boost(context,best.text))-(second==null?0:Math.min(1.5,personal.boost(context,second.text))));
        return Lexicon.confident(best,second,boost);
    }
    private void space(){
        stopForEdit();InputConnection ic=getCurrentInputConnection();if(ic==null)return;
        long now=SystemClock.uptimeMillis(),previous=lastSpace;
        // A single short snapshot before the boundary supplies both the word and its context.
        // Never run dictionary ranking or personalized prediction before committing the space.
        final boolean emailInProgress=emailArmed;finishEmail(ic);
        final boolean normal=panel==LETTERS&&!password&&!numeric&&!directEntry&&!emailInProgress;
        CharSequence before=normal?ic.getTextBeforeCursor(200,0):null;
        String left=before==null?"":before.toString();
        boolean selected=lastSelStart>=0&&lastSelEnd>=0&&lastSelStart!=lastSelEnd;
        java.util.regex.Matcher m=WORD_END.matcher(left);
        final String token=normal&&!selected&&!EmailMemory.tail(left).contains("@")&&m.find()?m.group():"";
        final List<String> context=personalAllowed()&&!token.isEmpty()?LearningModel.tailWords(left.substring(0,left.length()-token.length())):Collections.emptyList();
        edited();
        if(normal&&pref("double_space",true)&&previous>0&&now-previous<650&&token.isEmpty()&&left.length()>=2&&left.endsWith(" ")&&Character.isLetterOrDigit(left.charAt(left.length()-2))){
            if(replaceSuffix(ic," ",". ")){lastSpace=0;scheduleRefresh();autoCaps();return;}
        }
        boolean committed=ic.commitText(" ",1);
        lastSpace=now;scheduleRefresh();autoCaps();
        if(!committed||!LearningModel.validWord(token)||lexWorker==null||lexWorker.isShutdown())return;
        final boolean usePersonal=personalAllowed(),learning=learnAllowed(),language=english,correct=normal&&!privateLearning&&pref("autocorrect",true);
        final Lexicon l=lex();final int revision=typedRevision,field=generation;
        lexWorker.execute(()->{
            // A later key invalidates correction, but not learning the word just completed.
            List<String> expansions=Collections.emptyList();List<Lexicon.Correction> corrections=Collections.emptyList();String best="";
            if(revision==typedRevision){
                if(usePersonal)expansions=personal.expansions(token,true,3);
                boolean known=(l!=null&&l.contains(token))||(usePersonal&&(personal.manual(token)||(learning&&personal.count(token)>=2)));
                boolean explicitFix=learning&&!personal.chosenCorrection(token).isEmpty();
                if((!known||explicitFix)&&expansions.isEmpty())corrections=correctionOptions(token,context,l,language,learning);
                if(correct&&!known&&expansions.isEmpty()&&autoCorrectConfident(corrections,context,learning))best=corrections.get(0).text;
            }
            LearningModel.Event learned=learning?personal.observe(context,token):null;
            final List<LearningModel.Event> events=learned==null?Collections.emptyList():Collections.singletonList(learned);
            final List<String> phrases=expansions;final List<Lexicon.Correction> ranked=corrections;final String fix=best;
            main.post(()->{
                if(revision!=typedRevision||field!=generation||ic!=getCurrentInputConnection()||panel!=LETTERS||recording||finishing||altOpen||!isInputViewShown())return;
                if(!fix.isEmpty()||!phrases.isEmpty()||!ranked.isEmpty()){
                    CharSequence actualBefore=ic.getTextBeforeCursor(left.length()+1,0);
                    if(actualBefore==null||!(left+" ").contentEquals(actualBefore))return;
                }
                String inserted=token,original="";List<LearningModel.Event> actual=events;
                // Validate the actual suffix and selection. Never overwrite subsequent typing.
                if(!fix.isEmpty()&&!token.equals(fix)&&replaceSuffix(ic,token+" ",fix+" ")){
                    undoLearning(events);inserted=fix;original=token;actual=learnPhrase(context,fix);
                }
                LinkedHashSet<String> variants=new LinkedHashSet<>();
                if(!phrases.isEmpty()){variants.addAll(phrases);variants.add(inserted);}
                else if(!ranked.isEmpty()){
                    variants.add(inserted);if(!original.isEmpty())variants.add(original);
                    for(Lexicon.Correction c:ranked){variants.add(c.text);if(variants.size()>=3)break;}
                }
                if(variants.size()>1){setPending(inserted+" ",original,new ArrayList<>(variants),context,actual);predictionRequest++;showCandidates(pendingChoices,true);}
            });
        });
    }
    @Override public boolean wordDeleteEnabled(){return !findMode&&!password&&!numeric&&pref("word_delete",true);}
    @Override public void deleteWords(int count){
        if(findMode){findDelete();return;}
        if(!wordDeleteEnabled()){delete();return;}
        if(count<=0)return;
        stopForEdit();InputConnection ic=getCurrentInputConnection();if(ic==null)return;
        edited();resetEmail();
        CharSequence selected=ic.getSelectedText(0);
        if(selected!=null&&selected.length()>0){ic.commitText("",1);scheduleRefresh();return;}
        CharSequence text=ic.getTextBeforeCursor(2048,0);
        if(text!=null&&text.length()>0){
            final String before=text.toString();
            android.icu.text.BreakIterator breaks=android.icu.text.BreakIterator.getCharacterInstance(Locale.ROOT);
            breaks.setText(before);
            int length=WordDeletion.length(before,count,breaks::preceding);
            if(length>0)ic.deleteSurroundingText(length,0);
        }
        scheduleRefresh();
    }
    private void delete(){
        stopForEdit();InputConnection ic=getCurrentInputConnection();if(ic==null)return;
        String old=pendingWord,original=pendingOriginal;List<LearningModel.Event> events=pendingEvents;boolean wasManual=!manualTail.isEmpty();edited();
        // An explicit backspace must never resurrect a deleted address from the draft.
        emailDraft.clear();
        if(!original.isEmpty()&&!old.isEmpty()&&replaceSuffix(ic,old,original)){
            undoLearning(events);if(learnAllowed())personal.rememberCorrection(original,original);rememberManualTail();scheduleRefresh();return;
        }
        CharSequence selected=ic.getSelectedText(0);
        if(selected!=null&&selected.length()>0)ic.commitText("",1);
        else{
            CharSequence before=ic.getTextBeforeCursor(48,0);
            if(before!=null&&before.length()>0){
                String last=before.subSequence(before.length()-1,before.length()).toString();
                if(isDiacritic(last))ic.deleteSurroundingTextInCodePoints(1,0);
                else{
                    android.icu.text.BreakIterator breaks=android.icu.text.BreakIterator.getCharacterInstance(Locale.ROOT);breaks.setText(before.toString());int start=breaks.preceding(before.length());
                    if(start>=0)ic.deleteSurroundingText(before.length()-start,0);else ic.deleteSurroundingTextInCodePoints(1,0);
                }
            }else ic.deleteSurroundingTextInCodePoints(1,0);
        }
        captureEmail(ic);if(wasManual)rememberManualTail();scheduleRefresh();
    }
    private void enter(){
        stopForEdit();InputConnection ic=getCurrentInputConnection();EditorInfo info=getCurrentInputEditorInfo();if(ic==null)return;String token=prefix();finishEmail(ic);List<String> context=contextBefore(token);edited();
        int action=info==null?EditorInfo.IME_ACTION_NONE:info.imeOptions&EditorInfo.IME_MASK_ACTION;
        boolean committed=info!=null&&(info.imeOptions&EditorInfo.IME_FLAG_NO_ENTER_ACTION)==0&&action>EditorInfo.IME_ACTION_NONE?ic.performEditorAction(action):ic.commitText("\n",1);
        if(committed&&!token.isEmpty())learnPhrase(context,token);scheduleRefresh();autoCaps();
    }
    private void toggleShift(){
        long now=SystemClock.uptimeMillis();if(capsLock){shift=false;capsLock=false;}
        else if(now-lastShift<380){capsLock=true;shift=true;}
        else shift=!shift;lastShift=now;updateShift();
    }
    private void autoCaps(){
        if(!english||capsLock||password||!pref("auto_caps",true)||panel!=LETTERS)return;
        InputConnection ic=getCurrentInputConnection();if(ic==null)return;
        boolean newShift=(ic.getCursorCapsMode(InputType.TYPE_TEXT_FLAG_CAP_SENTENCES)&InputType.TYPE_TEXT_FLAG_CAP_SENTENCES)!=0;
        if(shift!=newShift){shift=newShift;updateShift();}
    }
    private void updateShift(){if(board!=null&&panel==LETTERS&&english)board.setEnglishShift(shift||capsLock,capsLock);}
    private static boolean hasSelection(InputConnection ic){CharSequence selected=ic.getSelectedText(0);return selected!=null&&selected.length()>0;}
    private static String predictionToken(String left){java.util.regex.Matcher m=WORD_END.matcher(left);return m.find()?m.group():"";}
    private void scheduleRefresh(){main.removeCallbacks(refresh);main.postDelayed(refresh,NumberLayout.SUGGESTION_DELAY_MS);}
    private void refreshPredictions(){
        if(suggestions==null||altOpen)return;
        if(predictionTask!=null)predictionTask.cancel(false);
        predictionRequest++;
        if(findMode){if(findAllowed()){renderFind();return;}clearFind();renderToolbar();}
        if(recording||finishing){
            displayHint(voiceStatusText.isEmpty()?"میکروفون روشن است":voiceStatusText);
            if(recording&&job!=null){
                TextView switcher=btn(VoiceModelPolicy.label(job.language),p.action,p.ink,()->{if(job!=null&&recording){job.language=VoiceModelPolicy.next(job.language,VoiceModels.legacyReady(this),VoiceModels.ready(this));refreshPredictions();}});
                suggestions.getChildAt(0).setLayoutParams(new LinearLayout.LayoutParams(0,-1,3));Ui.weight(suggestions,switcher,1,36,2);
            }return;
        }
        if(password){displayHint("ورودی خصوصی");return;}
        if(!hintStatus.isEmpty()){displayHint(hintStatus);return;}
        final boolean suggestionsEnabled=pref("suggest",true);
        final InputConnection input=getCurrentInputConnection();
        final boolean reads=suggestionsEnabled&&((panel==LETTERS&&!numeric&&!directEntry)||(panel==SYMBOLS&&emailAllowed())||(!privateLearning&&!numeric&&!directEntry&&(panel==SYMBOLS||panel==KEYPAD))||(panel==LETTERS&&emailAllowed()));
        final CharSequence snapshot=reads&&input!=null?input.getTextBeforeCursor(privateLearning?64:256,0):null;
        final String left=snapshot==null?"":snapshot.toString();
        final String shortLeft=left.substring(Math.max(0,left.length()-64));
        final boolean selected=reads&&input!=null&&((lastSelStart>=0&&lastSelEnd>=0)?lastSelStart!=lastSelEnd:hasSelection(input));
        if(!privateLearning&&!numeric&&!directEntry&&(panel==LETTERS||panel==SYMBOLS||panel==KEYPAD)&&suggestionsEnabled){
            String id=TypingTools.identifierTail(shortLeft),formatted=TypingTools.formatIdentifier(id);
            if(!formatted.isEmpty()&&!formatted.equals(id)){
                predictionRequest++;suggestions.removeAllViews();final int revision=typedRevision,field=generation;
                TextView format=btn(formatted,p.chip,p.ink,()->{
                    if(revision!=typedRevision||field!=generation||input!=getCurrentInputConnection()||password||privateLearning)return;
                    edited();replaceSuffix(input,id,formatted);scheduleRefresh();
                });format.setTextSize(14);Ui.weight(suggestions,format,1,36,2);return;
            }
        }
        if(panel==KEYPAD){numberPadTools();return;}
        if((panel==LETTERS||panel==SYMBOLS)&&emailAllowed()&&pref("suggest",true)){
            String typed=selected?"":EmailMemory.tail(left);
            if(emailArmed&&!typed.isEmpty()){InputConnection current=getCurrentInputConnection();CharSequence after=current==null?null:current.getTextAfterCursor(1,0);if(after!=null&&(after.length()==0||EmailMemory.tail(after).isEmpty()))emailDraft.observe(typed);}
            List<String> emails=personal.emailSuggestions(typed);
            if(!emails.isEmpty()){
                predictionRequest++;suggestions.removeAllViews();final int revision=typedRevision,field=generation;
                for(String address:emails){
                    TextView t=btn(address,p.chip,p.ink,()->chooseEmail(address,typed,revision,field));
                    t.setTextSize(13);t.setMaxLines(2);t.setContentDescription(address);Ui.weight(suggestions,t,1,36,2);
                }return;
            }
            if(typed.indexOf('@')>=0){predictionRequest++;displayHint(english?"Email":"ایمیل");return;}
        }
        if(panel!=LETTERS||numeric||directEntry||!pref("suggest",true)){displayHint(english?"English • Offline":"فارسی • آفلاین");return;}
        if(!pendingWord.isEmpty()){
            if(!selected&&left.endsWith(pendingWord)){showCandidates(pendingChoices,true);return;}clearPending();
        }
        if(lexWorker==null||lexWorker.isShutdown())return;
        final InputConnection ic=input;if(ic==null)return;
        final String token=selected||emailArmed||EmailMemory.tail(shortLeft).contains("@")?"":predictionToken(shortLeft);
        String contextText=left.substring(Math.max(0,left.length()-200));
        if(!token.isEmpty()&&contextText.endsWith(token))contextText=contextText.substring(0,contextText.length()-token.length());
        final List<String> context=privateLearning?Collections.emptyList():LearningModel.tailWords(contextText);
        final boolean tokenEnglish=token.isEmpty()?english:LearningModel.languageMatches(token,true);
        final Lexicon l=token.isEmpty()?lex():(tokenEnglish?enLex:faLex);
        if(!manualTail.isEmpty()&&learnAllowed()){manualTail=LearningModel.validWord(token)?token:"";manualContext=context;}
        final boolean usePersonal=personalAllowed(),learning=learnAllowed(),language=tokenEnglish;
        final int revision=typedRevision,field=generation,selStart=lastSelStart,selEnd=lastSelEnd;final long request=++predictionRequest;
        predictionTask=lexWorker.submit(()->{
            if(revision!=typedRevision||request!=predictionRequest||Thread.currentThread().isInterrupted())return;
            LinkedHashSet<String> candidates=new LinkedHashSet<>();
            if(token.isEmpty()){
                if(learning)candidates.addAll(personal.predict(context,"",language,3));
                candidates.addAll(nextWords(context,language));
            }else{
                if(usePersonal)candidates.addAll(personal.expansions(token,false,3));
                if(candidates.isEmpty())candidates.add(token);
                if(!privateLearning&&token.length()>=2&&(l==null||!l.contains(token))){
                    String converted=TypingTools.otherLayout(token,language);
                    Lexicon other=language?faLex:enLex;
                    if(!converted.isEmpty()&&other!=null&&other.contains(converted))candidates.add(converted);
                }
                if(learning){
                    String fixed=personal.chosenCorrection(token);
                    if(!fixed.isEmpty())candidates.add(Lexicon.matchCase(token,fixed));
                    if(token.length()>=3&&(l==null||!l.contains(token))&&personal.count(token)==0)candidates.addAll(personal.nearWords(context,token,language,1));
                    candidates.addAll(personal.predict(context,token,language,3));
                }
                if(l!=null){
                    candidates.addAll(l.prefixOnly(token,3));
                    if(candidates.size()<3&&LearningModel.languageMatches(token,language)&&token.length()>=3&&!l.contains(token))candidates.addAll(l.corrections(token,3));
                }
                candidates.add(token);
            }
            main.post(()->{
                if(findMode||revision!=typedRevision||field!=generation||request!=predictionRequest||ic!=getCurrentInputConnection()||panel!=LETTERS||altOpen||recording||finishing||!hintStatus.isEmpty()||!pendingWord.isEmpty()||!isInputViewShown()||selStart!=lastSelStart||selEnd!=lastSelEnd)return;
                if(candidates.isEmpty())displayHint(l==null?"واژه‌نامه در حال آماده‌سازی":"فارسی • آفلاین");
                else showCandidates(new ArrayList<>(candidates),false);
            });
        });
    }
    private List<String> nextWords(List<String> context,boolean language){
        String last=context.isEmpty()?"":LearningModel.key(context.get(context.size()-1));
        if(language){if(last.equals("thank"))return Arrays.asList("you","your","God");if(last.equals("how"))return Arrays.asList("are","is","can");if(last.equals("good"))return Arrays.asList("morning","night","luck");return Arrays.asList("I","the","you");}
        if(last.equals("سلام"))return Arrays.asList("خوبی","وقت","عزیزم");if(last.equals("خیلی"))return Arrays.asList("ممنون","خوب","خوشحالم");if(last.equals("ممنون"))return Arrays.asList("از","عزیزم","لطف");return Arrays.asList("سلام","ممنون","باشه");
    }
    private void displayHint(String message){
        suggestions.removeAllViews();TextView hint=Ui.text(this,message,13,p.muted,true);hint.setGravity(Gravity.CENTER);hint.setBackground(Ui.bg(p.chip,9,this));suggestions.addView(hint,new LinearLayout.LayoutParams(-1,-1));
    }
    private void showCandidates(List<String> options,boolean replace){
        suggestions.removeAllViews();int i=0;
        for(String w:options){
            boolean current=replace&&pendingWord.equals(w+" ");
            TextView t=btn(w,current?p.accent:p.chip,current?p.accentText:p.ink,()->chooseWord(w,replace));
            t.setMaxLines(w.length()>13?2:1);t.setEllipsize(android.text.TextUtils.TruncateAt.END);t.setTextSize(w.length()>18?12:15);t.setContentDescription(w);
            if(personalAllowed())t.setOnLongClickListener(v->{openDictionary(w);return true;});
            Ui.weight(suggestions,t,1,36,2);if(++i>=3)break;
        }
    }
    private void chooseWord(String word,boolean replace){
        if(password)return;stopForEdit();InputConnection ic=getCurrentInputConnection();if(ic==null)return;
        String old=pendingWord,token=prefix(),typed=replace?(pendingOriginal.isEmpty()?old.trim():pendingOriginal):token;List<String> context=replace?pendingContext:contextBefore(token);List<LearningModel.Event> events=pendingEvents;edited();
        boolean ok;
        if(replace&&!old.isEmpty()){ok=replaceSuffix(ic,old,word+" ");if(ok)undoLearning(events);}
        else if(!token.isEmpty())ok=replaceSuffix(ic,token,word+" ");
        else ok=ic.commitText(word+" ",1);
        if(ok){if(learnAllowed()&&(!LearningModel.key(typed).equals(LearningModel.key(word))||replace))personal.rememberCorrection(typed,word);learnPhrase(context,word);}refreshPredictions();
    }

    private boolean isPassword(EditorInfo info){
        if(info==null)return true;
        int kind=info.inputType&InputType.TYPE_MASK_CLASS,v=info.inputType&InputType.TYPE_MASK_VARIATION;
        return info.inputType==InputType.TYPE_NULL||(kind==InputType.TYPE_CLASS_TEXT&&(v==InputType.TYPE_TEXT_VARIATION_PASSWORD||v==InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD||v==InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD))||(kind==InputType.TYPE_CLASS_NUMBER&&v==InputType.TYPE_NUMBER_VARIATION_PASSWORD);
    }
    @Override public void onStartInput(EditorInfo info,boolean restarting){
        clearFind();if(!restarting){if(emailArmed&&emailAllowed())personal.rememberEmail(emailDraft.finish(null));resetEmail();}flushManualTail();cancelRecording();clearPending();typedRevision++;hintStatus="";super.onStartInput(info,restarting);password=isPassword(info);privateLearning=info!=null&&(info.imeOptions&EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING)!=0;altOpen=false;
        int kind=info==null?0:info.inputType&InputType.TYPE_MASK_CLASS;numeric=kind==InputType.TYPE_CLASS_NUMBER||kind==InputType.TYPE_CLASS_PHONE||kind==InputType.TYPE_CLASS_DATETIME;
        int variation=info==null?0:info.inputType&InputType.TYPE_MASK_VARIATION;
        directEntry=kind==InputType.TYPE_CLASS_TEXT && ((info.inputType&InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS)!=0||variation==InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS||variation==InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS||variation==InputType.TYPE_TEXT_VARIATION_URI);
        // NO_SUGGESTIONS disables automatic suggestions, not an explicit user gesture.
        // Never glide into password, email, URI or non-text editors.
        glideTextField=kind==InputType.TYPE_CLASS_TEXT&&variation!=InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS&&variation!=InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS&&variation!=InputType.TYPE_TEXT_VARIATION_URI;
        emailEditor=kind==InputType.TYPE_CLASS_TEXT&&(variation==InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS||variation==InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS);
        if(!emailAllowed())resetEmail();
        panel=numeric?KEYPAD:LETTERS;shift=false;capsLock=false;alternateSymbols=false;lastSpace=0;lastSelStart=lastSelEnd=-1;if(password||privateLearning||!pref("clipboard_history",false)){clipHistory.clear();capturedClip=false;}
    }
    @Override public void onStartInputView(EditorInfo info,boolean restarting){super.onStartInputView(info,restarting);password=isPassword(info);if(outer!=null)rebuild();autoCaps();}
    @Override public void onUpdateSelection(int oldStart,int oldEnd,int newStart,int newEnd,int candidatesStart,int candidatesEnd){
        super.onUpdateSelection(oldStart,oldEnd,newStart,newEnd,candidatesStart,candidatesEnd);
        lastSelStart=newStart;lastSelEnd=newEnd;
        // Streaming speech already updates its status; do not rebuild controls for each partial insertion.
        if(recording||finishing)return;
        if(newStart==0&&newEnd==0&&oldStart>0)emailSelectionChanged();scheduleRefresh();
    }
    @Override public void onFinishInputView(boolean finishingInput){clearFind();finishEmail(getCurrentInputConnection());flushManualTail();cancelRecording();clearPending();typedRevision++;main.removeCallbacks(refresh);if(personal!=null)personal.flush();super.onFinishInputView(finishingInput);}
    @Override public void onFinishInput(){clearFind();finishEmail(getCurrentInputConnection());flushManualTail();cancelRecording();clearPending();typedRevision++;main.removeCallbacks(refresh);if(personal!=null)personal.flush();super.onFinishInput();}
    @Override public void onWindowHidden(){clearFind();finishEmail(getCurrentInputConnection());flushManualTail();cancelRecording();clearPending();typedRevision++;main.removeCallbacks(refresh);super.onWindowHidden();}
    @Override public void onDestroy(){ClipboardManager cm=(ClipboardManager)getSystemService(CLIPBOARD_SERVICE);if(cm!=null)cm.removePrimaryClipChangedListener(clipListener);clipHistory.clear();flushManualTail();cancelRecording();main.removeCallbacksAndMessages(null);KeyboardPrefs.of(this).unregisterOnSharedPreferenceChangeListener(prefListener);typedRevision++;if(lexWorker!=null&&!lexWorker.isShutdown()){lexWorker.execute(()->{if(personal!=null)personal.flush();});lexWorker.shutdown();}else if(personal!=null)personal.flush();if(engine!=null)engine.close();super.onDestroy();}
    private void updateMic(){
        if(board!=null)board.setMicState(recording,finishing);
        android.app.Dialog dialog=getWindow();
        Window w=dialog==null?null:dialog.getWindow();
        if(w!=null){
            if(recording||finishing)w.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            else w.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }
    }
    private void resetVoice(boolean learn){
        String text=voiceDraft==null?"":voiceDraft.spoken();
        List<String> context=voiceContext;
        generation++;
        if(job!=null)job.cancel();
        if(dictationAudio!=null)dictationAudio.end();
        job=null;voiceDraft=null;voiceContext=Collections.emptyList();
        recording=false;finishing=false;voiceStatusText="";
        updateMic();
        if(learn&&!text.isEmpty())learnPhrase(context,text);
    }
    private void cancelRecording(){resetVoice(true);}
    private void stopForEdit(){
        if(recording||finishing){resetVoice(true);hintStatus="";scheduleRefresh();}
    }
    private InlineDictation.Snapshot voiceSnapshot(InputConnection ic,int beforeCount,int afterCount){
        if(ic==null)return null;
        try{
            if(android.os.Build.VERSION.SDK_INT>=31){
                SurroundingText surrounding=ic.getSurroundingText(beforeCount,afterCount,0);
                if(surrounding!=null){
                    CharSequence text=surrounding.getText();int a=surrounding.getSelectionStart(),b=surrounding.getSelectionEnd();
                    if(a>=0&&b>=a&&b<=text.length()){
                        String before=text.subSequence(0,a).toString();
                        String after=text.subSequence(b,text.length()).toString();
                        if(before.length()>beforeCount)before=before.substring(before.length()-beforeCount);
                        if(after.length()>afterCount)after=after.substring(0,afterCount);
                        return new InlineDictation.Snapshot(before,text.subSequence(a,b).toString(),after,surrounding.getOffset()<0?-1:surrounding.getOffset()+a);
                    }
                }
            }
            CharSequence before=beforeCount==0?"":ic.getTextBeforeCursor(beforeCount,0),after=ic.getTextAfterCursor(afterCount,0),selected=ic.getSelectedText(0);
            return before==null||after==null?null:new InlineDictation.Snapshot(before.toString(),selected==null?"":selected.toString(),after.toString(),-1);
        }catch(RuntimeException failure){return null;}
    }
    private InlineDictation.Outcome updateDictation(String text){
        InputConnection ic=getCurrentInputConnection();
        if(voiceDraft==null||ic==null)return InlineDictation.Outcome.FAILED;
        return voiceDraft.update(new InlineDictation.Editor(){
            public InlineDictation.Snapshot read(int before,int after){return voiceSnapshot(ic,before,after);}
            public boolean replace(int remove,String removed,String add){
                // A new update is committed immediately, not held as composing text.
                ic.beginBatchEdit();
                try{
                    if(remove>0&&!ic.deleteSurroundingText(remove,0))return false;
                    if(add.isEmpty()||ic.commitText(add,1))return true;
                    // Restore the prior recognized suffix if this editor rejected the replacement.
                    if(remove>0)ic.commitText(removed,1);
                    return false;
                }catch(RuntimeException failure){return false;}finally{ic.endBatchEdit();}
            }
        },text);
    }
    private boolean applyLiveText(String text){
        InlineDictation.Outcome outcome=updateDictation(text);
        if(outcome==InlineDictation.Outcome.MOVED||outcome==InlineDictation.Outcome.FAILED){
            resetVoice(false);
            hintStatus=outcome==InlineDictation.Outcome.MOVED?"محل تایپ تغییر کرد؛ دیکته متوقف شد":"درج متن ممکن نشد؛ دیکته متوقف شد";
            refreshPredictions();return false;
        }
        if(outcome==InlineDictation.Outcome.UPDATED){typedRevision++;clearPending();lastSpace=0;}
        return true;
    }
    private void finishRecording(){
        if(!recording)return;
        if(job!=null)job.finish();
        if(dictationAudio!=null)dictationAudio.stopChecking();
        recording=false;finishing=true;voiceStatusText="در حال تکمیل دیکته…";updateMic();refreshPredictions();
    }
    private void toggleRecording(){
        if(password||numeric||finishing)return;
        if(recording){finishRecording();return;}
        if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){
            hintStatus="مجوز میکروفون لازم است";refreshPredictions();startActivity(new Intent(this,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));return;
        }
        InputConnection ic=getCurrentInputConnection();
        if(ic==null)return;
        InlineDictation.Snapshot anchor=voiceSnapshot(ic,InlineDictation.GUARD,InlineDictation.GUARD);
        if(anchor==null){hintStatus="فیلد فعلی درج مستقیم صدا را پشتیبانی نمی‌کند";refreshPredictions();return;}
        String voiceLanguage=VoiceModelPolicy.initial(english,pref("voice_spanish",false),VoiceModels.ready(this));
        if(!VoiceModelPolicy.available(voiceLanguage,VoiceModels.legacyReady(this),VoiceModels.ready(this))){
            hintStatus="ابتدا مدل انگلیسی را دانلود کنید";refreshPredictions();
            startActivity(new Intent(this,VoiceModelsActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));return;
        }
        final VoiceWords replacements=pref("voice_word_latin",true)?PersonalStore.get(this).voiceWords():null;
        flushManualTail();edited();voiceContext=contextBefore("");voiceDraft=new InlineDictation(anchor);
        final int ticket=++generation;recording=true;finishing=false;voiceStatusText="آماده‌سازی مدل آفلاین…";updateMic();refreshPredictions();
        if(dictationAudio!=null)dictationAudio.begin(pref("pause_media",true));
        job=engine.start(voiceLanguage,pref("voice_auto_language",false),pref("voice_mixed",true)||!VoiceModels.legacyReady(this),pref("voice_punctuation",true),KeyboardPrefs.value(this,"voice_silence_seconds",0),new VoiceEngine.Listener(){
            private boolean valid(){return ticket==generation&&!password&&(recording||finishing)&&isInputViewShown();}
            public void state(String message){
                if(valid()){voiceStatusText=message;refreshPredictions();}
            }
            public void captureStopped(){
                if(valid()){
                    if(dictationAudio!=null)dictationAudio.end();
                    if(recording){recording=false;finishing=true;voiceStatusText="در حال تکمیل دیکته…";updateMic();refreshPredictions();}
                }
            }
            public void preview(String text,int seconds,int level){
                if(!valid()||!applyLiveText(replacements==null?text:replacements.apply(text)))return;
                if(!finishing){String state=String.format(Locale.ROOT,"●  %02d:%02d  •  در حال شنیدن",seconds/60,seconds%60);
                    if(!state.equals(voiceStatusText)){voiceStatusText=state;refreshPredictions();}}
            }
            public void result(String text){
                if(!valid()||!applyLiveText(replacements==null?text:replacements.apply(text)))return;
                boolean any=voiceDraft!=null&&!voiceDraft.spoken().isEmpty();
                resetVoice(true);hintStatus=any?"":"گفتاری تشخیص داده نشد";refreshPredictions();
            }
            public void error(String message){
                if(!valid())return;resetVoice(true);hintStatus=message;refreshPredictions();
            }
        });
    }
}

