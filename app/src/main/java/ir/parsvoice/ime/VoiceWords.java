// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;
import java.util.*;
import java.util.regex.*;

/** Local opt-out defaults and independently saved exact-word/phrase substitutions. */
final class VoiceWords {
    static final int MAX=300, MAX_REMOVED=1500, MAX_KEY=80, MAX_PARTS=7;
    private static final Pattern TOKEN=Pattern.compile("[\\p{L}\\p{M}\\p{Nd}‌]+");
    private static final Pattern FA=Pattern.compile("[\\u0600-\\u06ff\\u0750-\\u077f\\u08a0-\\u08ff‌]{1,80}");
    private static final Pattern LATIN=Pattern.compile("[A-Za-z][A-Za-z0-9 .-]{0,59}");
    private static final Pattern DIACRITICS=Pattern.compile("[\\u064b-\\u065f\\u0670]");
    private static final Pattern JOIN=Pattern.compile("[\\s‌]+");
    private static final Pattern EDGES=Pattern.compile("^‌+|‌+$");
    private static final Map<String,String> FIRST=first();
    private static final Map<String,String> BASE=base();
    private static final Set<String> BASE_PREFIXES=prefixes(BASE.keySet());
    private final LinkedHashMap<String,String> custom=new LinkedHashMap<>();
    private final LinkedHashSet<String> removed=new LinkedHashSet<>();
    private final HashMap<String,String> active=new HashMap<>(BASE);
    private final Set<String> phrasePrefixes=new HashSet<>(BASE_PREFIXES);
    private static Set<String> prefixes(Collection<String> keys){Set<String> out=new HashSet<>();for(String k:keys)addPrefixes(out,k);return out;}
    private static void addPrefixes(Set<String> out,String k){for(int i=k.indexOf('‌');i>0;i=k.indexOf('‌',i+1))out.add(k.substring(0,i));}
    private static Map<String,String> first(){LinkedHashMap<String,String> v=new LinkedHashMap<>();v.put("یونیورسیتی","University");v.put("اکسل","Excel");v.put("میتینگ","Meeting");v.put("پروتکت","Protect");v.put("پروجکت","Project");return v;}
    private static Map<String,String> base(){
        LinkedHashMap<String,String> out=new LinkedHashMap<>(FIRST);
        for(Map.Entry<String,String> e:VoiceLexicon.entries().entrySet()){
            String k=key(e.getKey()),v=e.getValue().trim();if(valid(k,v))out.putIfAbsent(k,v);
        }return Collections.unmodifiableMap(out);
    }
    static String key(String word){if(word==null)return "";String k=word.trim().replace('ي','ی').replace('ك','ک');k=DIACRITICS.matcher(k).replaceAll("");k=JOIN.matcher(k).replaceAll("‌");return EDGES.matcher(k).replaceAll("");}
    private static boolean valid(String key,String value){return key.length()<=MAX_KEY&&FA.matcher(key).matches()&&LATIN.matcher(value).matches();}
    static VoiceWords defaults(){return new VoiceWords();}
    boolean put(String word,String latin){
        if(word==null||latin==null)return false;String k=key(word),v=latin.trim();if(!valid(k,v))return false;
        boolean same=v.equals(BASE.get(k));if(!same&&!custom.containsKey(k)&&custom.size()>=MAX)return false;
        removed.remove(k);if(same)custom.remove(k);else custom.put(k,v);active.put(k,v);addPrefixes(phrasePrefixes,k);return true;
    }
    void remove(String word){String k=key(word);if(BASE.containsKey(k)&&removed.size()<MAX_REMOVED)removed.add(k);custom.remove(k);active.remove(k);}
    Map<String,String> entries(){
        LinkedHashMap<String,String> out=new LinkedHashMap<>();for(String k:BASE.keySet())if(active.containsKey(k))out.put(k,active.get(k));for(String k:custom.keySet())out.put(k,active.get(k));return out;
    }
    static int defaultCount(){return BASE.size();}
    String apply(String input){
        if(input==null||input.isEmpty()||active.isEmpty())return input;
        Matcher m=TOKEN.matcher(input);List<Integer> starts=new ArrayList<>(),ends=new ArrayList<>();
        while(m.find()){starts.add(m.start());ends.add(m.end());}
        StringBuilder out=new StringBuilder(input.length());int cursor=0;
        for(int i=0;i<starts.size();i++){
            if(input.charAt(starts.get(i))<128)continue;
            String k=key(input.substring(starts.get(i),ends.get(i)));
            String best=active.get(k);int last=i;
            // Preserve punctuation and line breaks. Only join adjacent spoken terms separated
            // by horizontal space, and only replace an exact entry from the curated/user list.
            for(int j=i+1;j<starts.size()&&j<i+MAX_PARTS&&phrasePrefixes.contains(k);j++){
                int a=ends.get(j-1),b=starts.get(j);if(b==a||!horizontalSpace(input,a,b))break;
                k+="‌"+key(input.substring(starts.get(j),ends.get(j)));if(k.length()>MAX_KEY)break;
                String value=active.get(k);if(value!=null){best=value;last=j;}
            }
            if(best!=null){out.append(input,cursor,starts.get(i)).append(best);cursor=ends.get(last);i=last;}
        }return out.append(input,cursor,input.length()).toString();
    }
    private static boolean horizontalSpace(String s,int a,int b){for(int i=a;i<b;i++){char c=s.charAt(i);if(c!=' '&&c!='\t'&&c!='\u00a0')return false;}return true;}
    String encode(){
        StringBuilder b=new StringBuilder("V2\n");custom.forEach((k,v)->b.append("+\t").append(k).append('\t').append(v).append('\n'));for(String k:removed)b.append("-\t").append(k).append('\n');return b.toString();
    }
    static VoiceWords decode(String s){
        VoiceWords v=defaults();if(s==null)return v;
        if(s.startsWith("V1\n")){
            // V1 saved a complete list. Missing original defaults were explicitly deleted;
            // keep those deletions while making the new built-in dictionary available.
            HashSet<String> old=new HashSet<>();
            for(String row:s.split("\n")){String[] a=row.split("\t",-1);if(a.length==2&&v.put(a[0],a[1]))old.add(key(a[0]));}
            for(String k:FIRST.keySet())if(!old.contains(k))v.remove(k);
        }else if(s.startsWith("V2\n")){
            for(String row:s.split("\n")){String[] a=row.split("\t",-1);if(a.length==3&&"+".equals(a[0]))v.put(a[1],a[2]);else if(a.length==2&&"-".equals(a[0]))v.remove(a[1]);}
        }
        return v;
    }
}
