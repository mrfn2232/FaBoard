// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.*;
import org.json.*;
import java.util.*;

/** App-private local storage; separate manual dictionary and learned word counts. */
final class PersonalStore {
    private static PersonalStore instance;
    static synchronized PersonalStore get(Context context){if(instance==null)instance=new PersonalStore(context.getApplicationContext());return instance;}
    private final SharedPreferences prefs;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final java.util.concurrent.ExecutorService writer=java.util.concurrent.Executors.newSingleThreadExecutor();
    private final Runnable saveTask=()->writer.execute(this::flush);
    private LearningModel learning;
    private EmailMemory emails;
    private boolean changed;
    private ShortcutBook shortcuts=new ShortcutBook();
    private PersonalStore(Context c){
        prefs=c.getSharedPreferences("faboard_personal",Context.MODE_PRIVATE);
        emails=EmailMemory.decode(prefs.getString("emails",""));
        learning=LearningModel.decode(prefs.getString("counts",""));
        try{
            JSONArray a=new JSONArray(prefs.getString("shortcuts","[]"));
            for(int i=0;i<a.length()&&i<300;i++){
                JSONObject s=a.getJSONObject(i);String k=s.getString("key"),p=s.getString("phrase");shortcuts.restore(k,p);
            }
        }catch(JSONException ignored){}
    }
    synchronized ArrayList<ShortcutBook.Entry> list(){return shortcuts.list();}
    synchronized boolean put(int index,String key,String phrase){boolean ok=shortcuts.put(index,key,phrase);if(ok)saveShortcuts();return ok;}
    synchronized void remove(int index){if(shortcuts.remove(index))saveShortcuts();}
    private void saveShortcuts(){
        JSONArray a=new JSONArray();for(ShortcutBook.Entry s:shortcuts.list()){JSONObject o=new JSONObject();try{o.put("key",s.key);o.put("phrase",s.phrase);a.put(o);}catch(JSONException ignored){}}
        prefs.edit().putString("shortcuts",a.toString()).apply();
    }
    synchronized List<String> expansions(String token,boolean exact,int limit){return shortcuts.expansions(token,exact,limit);}
    synchronized boolean manual(String token){return shortcuts.manual(token);}
    synchronized List<String> predict(List<String> context,String prefix,boolean english,int limit){return learning.predict(context,prefix,english,limit);}
    synchronized double boost(List<String> context,String word){return learning.contextBoost(context,word);}
    synchronized int count(String word){return learning.count(word);}
    synchronized boolean keepOriginal(String typed){return learning.keepOriginal(typed);}
    synchronized String chosenCorrection(String typed){return learning.chosenCorrection(typed);}
    synchronized int correctionCount(String typed){return learning.correctionCount(typed);}
    synchronized int correctionsCount(){return learning.correctionsCount();}
    synchronized List<String> nearWords(List<String> context,String typed,boolean english,int limit){return learning.nearWords(context,typed,english,limit);}
    synchronized void rememberCorrection(String typed,String chosen){if(learning.rememberCorrection(typed,chosen))dirty();}
    synchronized double touchBoost(String typed,String candidate){return learning.touchBoost(typed,candidate);}
    synchronized boolean forgetWord(String word){boolean ok=learning.forgetWord(word);if(ok)dirty();return ok;}
    synchronized int wordCount(){return learning.wordCount();}
    synchronized int contextCount(){return learning.pairCount()+learning.tripleCount();}
    synchronized LearningModel.Event observe(List<String> context,String word){
        LearningModel.Event event=learning.observe(context,word);
        if(event!=null)dirty();return event;
    }
    synchronized void undo(LearningModel.Event event){if(event!=null){learning.undo(event);dirty();}}
    synchronized int learnText(String text){int n=learning.learnText(text,3000);if(n>0){dirty();flush();}return n;}
    synchronized List<LearnedEntry> learnedEntries(int category){return category==LearnedEntry.EMAIL?emails.entries():learning.entries(category);}
    synchronized int emailCount(){return emails.size();}
    synchronized int deleteLearned(int category,Set<String> ids){
        if(category==LearnedEntry.EMAIL){int n=emails.deleteEntries(ids);if(n>0)prefs.edit().putString("emails",emails.encode()).apply();return n;}
        int n=learning.deleteEntries(category,ids);if(n>0){dirty();flush();}return n;
    }
    synchronized List<String> emailSuggestions(String prefix){return emails.suggest(prefix);}
    synchronized void rememberEmail(String token){if(emails.remember(token))prefs.edit().putString("emails",emails.encode()).apply();}
    synchronized void clearEmails(){emails.clear();prefs.edit().remove("emails").apply();}
    synchronized void clearLearning(){learning=new LearningModel();clearEmails();changed=true;flush();}
    synchronized VoiceWords voiceWords(){return VoiceWords.decode(prefs.getString("voice_words",null));}
    synchronized void saveVoiceWords(VoiceWords value){prefs.edit().putString("voice_words",value.encode()).apply();}
    synchronized JSONObject snapshot() throws JSONException{
        JSONObject o=new JSONObject();o.put("counts",learning.encode());o.put("emails",emails.encode());o.put("voice_words",voiceWords().encode());
        JSONArray a=new JSONArray();for(ShortcutBook.Entry entry:shortcuts.list())a.put(new JSONObject().put("key",entry.key).put("phrase",entry.phrase));o.put("shortcuts",a);return o;
    }
    synchronized void restoreSnapshot(JSONObject o)throws JSONException{
        String counts=o.getString("counts"),mail=o.getString("emails");
        if(!counts.startsWith("L1\n")||counts.length()>9000000||mail.length()>30000)throw new JSONException("Invalid backup");
        LearningModel next=LearningModel.decode(counts);EmailMemory nextEmails=EmailMemory.decode(mail);ShortcutBook nextBook=new ShortcutBook();
        JSONArray a=o.getJSONArray("shortcuts");if(a.length()>300)throw new JSONException("Too many shortcuts");
        for(int i=0;i<a.length();i++){JSONObject e=a.getJSONObject(i);String k=e.getString("key"),v=e.getString("phrase");if(!ShortcutBook.valid(k,v))throw new JSONException("Invalid shortcut");nextBook.restore(k,v);}
        String voice=o.optString("voice_words",null);if(voice!=null&&voice.length()>150000)throw new JSONException("Invalid voice words");
        if(!prefs.edit().putString("voice_words",VoiceWords.decode(voice).encode()).putString("counts",next.encode()).putString("emails",nextEmails.encode()).putString("shortcuts",a.toString()).commit())throw new JSONException("Write failed");
        learning=next;emails=nextEmails;shortcuts=nextBook;changed=false;handler.removeCallbacks(saveTask);
    }
    private void dirty(){changed=true;handler.removeCallbacks(saveTask);handler.postDelayed(saveTask,850);}
    synchronized void flush(){handler.removeCallbacks(saveTask);if(changed){changed=false;prefs.edit().putString("counts",learning.encode()).apply();}}
}

