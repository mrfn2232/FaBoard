// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;
import java.util.*;
import java.util.regex.*;

/** Local user-controlled exact-word substitutions for recognized Persian text. */
final class VoiceWords {
    static final int MAX=300;
    private final LinkedHashMap<String,String> map=new LinkedHashMap<>();
    private static final Pattern TOKEN=Pattern.compile("[\\p{L}\\p{M}\\p{Nd}‌]+");
    private static final Pattern FA=Pattern.compile("[\\p{IsArabic}‌]{1,40}");
    private static final Pattern LATIN=Pattern.compile("[A-Za-z][A-Za-z0-9.-]{0,59}");
    static String key(String word){return word.trim().replace('ي','ی').replace('ك','ک');}
    static VoiceWords defaults(){VoiceWords v=new VoiceWords();v.put("یونیورسیتی","University");v.put("اکسل","Excel");v.put("میتینگ","Meeting");v.put("پروتکت","Protect");v.put("پروجکت","Project");return v;}
    boolean put(String word,String latin){if(word==null||latin==null)return false;String k=key(word),value=latin.trim();if(!FA.matcher(k).matches()||!LATIN.matcher(value).matches()||(!map.containsKey(k)&&map.size()>=MAX))return false;map.put(k,value);return true;}
    void remove(String word){map.remove(key(word));}
    Map<String,String> entries(){return new LinkedHashMap<>(map);}
    String apply(String input){
        if(input==null||input.isEmpty()||map.isEmpty())return input;
        Matcher m=TOKEN.matcher(input);StringBuffer b=new StringBuffer();
        while(m.find()){String value=map.get(key(m.group()));if(value!=null)m.appendReplacement(b,Matcher.quoteReplacement(value));}
        m.appendTail(b);return b.toString();
    }
    String encode(){StringBuilder b=new StringBuilder("V1\n");map.forEach((k,v)->b.append(k).append('\t').append(v).append('\n'));return b.toString();}
    static VoiceWords decode(String s){if(s==null||!s.startsWith("V1\n"))return defaults();VoiceWords m=new VoiceWords();for(String row:s.split("\n")){String[] a=row.split("\t",-1);if(a.length==2)m.put(a[0],a[1]);}return m;}
}
