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
    private boolean changed;
    private final ShortcutBook shortcuts=new ShortcutBook();
    private final EmailBook emails;
    private PersonalStore(Context c){
        prefs=c.getSharedPreferences("faboard_personal",Context.MODE_PRIVATE);
        learning=LearningModel.decode(prefs.getString("counts",""));
        emails=EmailBook.decode(prefs.getString("emails",""));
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
    synchronized int wordCount(){return learning.wordCount();}
    synchronized int contextCount(){return learning.pairCount()+learning.tripleCount();}
    synchronized LearningModel.Event observe(List<String> context,String word){
        LearningModel.Event event=learning.observe(context,word);
        if(event!=null)dirty();return event;
    }
    synchronized void undo(LearningModel.Event event){if(event!=null){learning.undo(event);dirty();}}
    synchronized int learnText(String text){int n=learning.learnText(text,3000);if(n>0){dirty();flush();}return n;}
    synchronized void clearLearning(){learning=new LearningModel();changed=true;flush();}
    // Email suggestions: learned locally from typing and/or imported by hand.
    synchronized List<String> emailSuggestions(String token,boolean emailField,int limit){return emails.suggest(token,emailField,limit);}
    synchronized boolean learnEmail(String raw){boolean ok=emails.learn(raw);if(ok)dirty();return ok;}
    synchronized List<String> emailList(){return emails.list();}
    synchronized int importEmails(String text){int added=emails.importText(text);dirty();flush();return added;}
    synchronized boolean removeEmail(String raw){boolean ok=emails.remove(raw);if(ok){dirty();flush();}return ok;}
    synchronized void clearEmails(){emails.clear();dirty();flush();}
    private void dirty(){changed=true;handler.removeCallbacks(saveTask);handler.postDelayed(saveTask,850);}
    synchronized void flush(){handler.removeCallbacks(saveTask);if(changed){changed=false;prefs.edit().putString("counts",learning.encode()).putString("emails",emails.encode()).apply();}}
}
