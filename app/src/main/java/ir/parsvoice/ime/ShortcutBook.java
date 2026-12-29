// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;
import java.util.*;

/** User-supplied single-word shortcuts; phrase insertion is always an explicit tap. */
final class ShortcutBook {
    static final class Entry {
        final String key,phrase;
        Entry(String k,String p){key=k;phrase=p;}
    }
    private final ArrayList<Entry> entries=new ArrayList<>();
    static boolean valid(String key,String phrase){
        return key!=null&&phrase!=null&&LearningModel.validWord(key.trim())&&key.trim().length()<=40&&phrase.trim().length()>0&&phrase.trim().length()<=500;
    }
    ArrayList<Entry> list(){return new ArrayList<>(entries);}
    void restore(String key,String phrase){
        if(valid(key,phrase)&&entries.size()<300)entries.add(new Entry(key.trim(),phrase.trim()));
    }
    boolean put(int index,String key,String phrase){
        if(!valid(key,phrase))return false;key=key.trim();phrase=phrase.trim();
        for(int i=0;i<entries.size();i++){Entry e=entries.get(i);if(i!=index&&LearningModel.key(e.key).equals(LearningModel.key(key))&&e.phrase.equals(phrase))return false;}
        if(index>=0&&index<entries.size())entries.set(index,new Entry(key,phrase));
        else if(entries.size()<300)entries.add(0,new Entry(key,phrase));else return false;
        return true;
    }
    boolean remove(int index){if(index<0||index>=entries.size())return false;entries.remove(index);return true;}
    List<String> expansions(String token,boolean exact,int limit){
        String p=LearningModel.key(token);if(p.isEmpty()||limit<1||(!exact&&p.length()<2))return Collections.emptyList();
        LinkedHashSet<String> out=new LinkedHashSet<>();
        for(Entry e:entries)if(LearningModel.key(e.key).equals(p)){out.add(e.phrase);if(out.size()>=limit)return new ArrayList<>(out);}
        if(!exact)for(Entry e:entries)if(LearningModel.key(e.key).startsWith(p)){out.add(e.phrase);if(out.size()>=limit)break;}
        return new ArrayList<>(out);
    }
    boolean manual(String token){
        String k=LearningModel.key(token);
        for(Entry e:entries)if(LearningModel.key(e.key).equals(k)||LearningModel.validWord(e.phrase)&&LearningModel.key(e.phrase).equals(k))return true;
        return false;
    }
}
