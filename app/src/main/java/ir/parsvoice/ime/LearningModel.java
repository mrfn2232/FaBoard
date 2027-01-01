// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;

import java.util.*;
import java.util.regex.Pattern;

/** Small, bounded, locally learned word/bi-gram/tri-gram statistics. No messages are retained. */
final class LearningModel {
    private static final int MAX_WORDS=8000,MAX_PAIRS=18000,MAX_TRIPLES=16000,MAX_FIXES=2500;
    private static final Pattern TOKEN=Pattern.compile("[\\p{L}\\p{M}‌'’]{1,40}");
    private static final Pattern EDGE=Pattern.compile("^[\\p{P}\\p{S}&&[^'’‌]]+|[\\p{P}\\p{S}&&[^'’‌]]+$");
    private final LinkedHashMap<String,Stat> words=new LinkedHashMap<>(),fixes=new LinkedHashMap<>();
    private final LinkedHashMap<String,Double> touchCache=new LinkedHashMap<>();
    private final LinkedHashMap<String,Integer> pairs=new LinkedHashMap<>(),triples=new LinkedHashMap<>();
    private static final class Stat {String display;int count;Stat(String d,int c){display=d;count=c;}}
    static final class Event {
        final LearningModel owner;final String word,pair,triple;
        Event(LearningModel owner,String w,String p,String t){this.owner=owner;word=w;pair=p;triple=t;}
    }
    static boolean validWord(String token){
        if(token==null||!TOKEN.matcher(token).matches())return false;
        boolean arabic=false,latin=false;
        for(int i=0;i<token.length();){
            int cp=token.codePointAt(i);i+=Character.charCount(cp);
            if(!Character.isLetter(cp))continue;
            Character.UnicodeScript script=Character.UnicodeScript.of(cp);
            if(script==Character.UnicodeScript.ARABIC)arabic=true;
            else if(script==Character.UnicodeScript.LATIN)latin=true;
            else return false;
        }
        return arabic!=latin;
    }
    static boolean languageMatches(String token,boolean english){
        if(!validWord(token))return false;
        for(int i=0;i<token.length();i++){char c=token.charAt(i);if(Character.isLetter(c))return (Character.UnicodeScript.of(c)==Character.UnicodeScript.LATIN)==english;}
        return false;
    }
    static String key(String v){return v==null?"":Lexicon.normalize(v).replace("’","");}
    static List<String> tailWords(String input){
        if(input==null||input.isEmpty())return Collections.emptyList();
        String v=input;
        int edge=-1;for(char end:new char[]{'.','!','?','؟','\n','\r','؛'})edge=Math.max(edge,v.lastIndexOf(end));
        if(edge>=0)v=v.substring(edge+1);
        ArrayList<String> result=new ArrayList<>();
        for(String chunk:v.trim().split("\\s+")){
            if(chunk.isEmpty())continue;
            if(chunk.contains("@")||chunk.contains("/")||chunk.contains("\\")||chunk.codePoints().anyMatch(Character::isDigit)){result.clear();continue;}
            String cleaned=EDGE.matcher(chunk).replaceAll("");
            if(validWord(cleaned)){result.add(cleaned);if(result.size()>2)result.remove(0);}else if(!cleaned.isEmpty())result.clear();
        }
        return result;
    }
    private static String last(List<String> ctx,int back){return ctx.size()>back?key(ctx.get(ctx.size()-1-back)):"";}
    private static String pair(String a,String b){return a.isEmpty()||b.isEmpty()?"":a+"\t"+b;}
    private static String triple(String a,String b,String c){return a.isEmpty()||b.isEmpty()||c.isEmpty()?"":a+"\t"+b+"\t"+c;}
    private static int get(Map<String,Integer> map,String k){return k.isEmpty()?0:map.getOrDefault(k,0);}
    private static void change(LinkedHashMap<String,Integer> map,String k,int delta,int max){
        if(k.isEmpty())return;int n=Math.max(0,Math.min(65535,map.getOrDefault(k,0)+delta));map.remove(k);if(n>0)map.put(k,n);
        trim(map,max);
    }
    private static <T> void trim(LinkedHashMap<String,T> map,int max){while(map.size()>max){Iterator<String> it=map.keySet().iterator();if(it.hasNext()){it.next();it.remove();}else break;}}
    synchronized Event observe(List<String> preceding,String word){
        if(!validWord(word))return null;String w=key(word);if(w.isEmpty())return null;
        String p1=last(preceding,0),p2=last(preceding,1);
        String pair=pair(p1,w),triple=triple(p2,p1,w);
        Stat previous=words.remove(w);words.put(w,new Stat(word,Math.min(65535,previous==null?1:previous.count+1)));trim(words,MAX_WORDS);
        change(pairs,pair,1,MAX_PAIRS);change(triples,triple,1,MAX_TRIPLES);return new Event(this,w,pair,triple);
    }
    synchronized void undo(Event event){
        if(event==null||event.owner!=this)return;
        Stat s=words.get(event.word);if(s!=null){s.count--;if(s.count<=0)words.remove(event.word);}
        change(pairs,event.pair,-1,MAX_PAIRS);change(triples,event.triple,-1,MAX_TRIPLES);
    }
    /** Only explicit user choices are remembered as corrections. A self-mapping means keep the original. */
    synchronized boolean rememberCorrection(String typed,String chosen){
        if(!validWord(typed)||!validWord(chosen))return false;
        String a=key(typed),b=key(chosen);
        if(a.length()<3||b.length()<2||a.length()>24||b.length()>24)return false;
        boolean same=a.equals(b);
        if(!same&&(b.startsWith(a)||Lexicon.oneEditDistance(a,b)>1.13f))return false;
        Stat prev=fixes.remove(a);
        int count=prev!=null&&key(prev.display).equals(b)?Math.min(65535,prev.count+1):1;
        fixes.put(a,new Stat(chosen,count));trim(fixes,MAX_FIXES);touchCache.clear();return true;
    }
    synchronized String chosenCorrection(String typed){
        Stat f=fixes.get(key(typed));
        return f==null||key(typed).equals(key(f.display))?"":f.display;
    }
    synchronized boolean keepOriginal(String typed){
        Stat f=fixes.get(key(typed));return f!=null&&key(typed).equals(key(f.display));
    }
    synchronized int correctionCount(String typed){Stat f=fixes.get(key(typed));return f==null?0:f.count;}
    synchronized int correctionsCount(){return fixes.size();}
    /** Look only for single-edit neighbors among previously learned words; never autocorrect on this evidence alone. */
    synchronized List<String> nearWords(List<String> preceding,String typed,boolean english,int limit){
        String t=key(typed);if(!languageMatches(typed,english)||t.length()<3||t.length()>24||limit<=0||keepOriginal(typed))return Collections.emptyList();
        LinkedHashSet<String> out=new LinkedHashSet<>();
        String fix=chosenCorrection(typed);if(!fix.isEmpty()&&languageMatches(fix,english))out.add(Lexicon.matchCase(typed,fix));
        ArrayList<Map.Entry<String,Double>> ranked=new ArrayList<>();
        for(Map.Entry<String,Stat> e:words.entrySet()){
            String k=e.getKey();Stat st=e.getValue();
            if(k.equals(t)||k.startsWith(t)||Math.abs(k.length()-t.length())>1||!languageMatches(st.display,english))continue;
            float d=Lexicon.oneEditDistance(t,k);if(d<=0||d>1.13f)continue;
            double score=3*contextBoost(preceding,k)+Math.log1p(st.count)-2.5*d;
            ranked.add(new AbstractMap.SimpleImmutableEntry<>(Lexicon.matchCase(typed,st.display),score));
        }
        ranked.sort((a,b)->Double.compare(b.getValue(),a.getValue()));
        for(Map.Entry<String,Double> e:ranked){if(out.size()>=limit)break;out.add(e.getKey());}
        return new ArrayList<>(out);
    }
    synchronized int count(String word){Stat s=words.get(key(word));return s==null?0:s.count;}
    synchronized double touchBoost(String typed,String candidate){
        String a=key(typed),b=key(candidate);if(a.length()!=b.length()||a.length()<3)return 0;
        int diff=-1;for(int i=0;i<a.length();i++)if(a.charAt(i)!=b.charAt(i)){if(diff>=0)return 0;diff=i;}
        if(diff<0||Lexicon.oneEditDistance(a,b)>.63f)return 0;
        char from=a.charAt(diff),to=b.charAt(diff);String cacheKey=a+"\t"+to;Double cached=touchCache.get(cacheKey);if(cached!=null)return cached;int evidence=0,examples=0;
        for(Map.Entry<String,Stat> e:fixes.entrySet()){
            String x=e.getKey(),y=key(e.getValue().display);if(x.length()!=y.length()||x.equals(a))continue;
            int d=-1;for(int i=0;i<x.length();i++)if(x.charAt(i)!=y.charAt(i)){if(d>=0){d=-2;break;}d=i;}
            if(d>=0&&x.charAt(d)==from&&y.charAt(d)==to){examples++;evidence+=Math.min(3,e.getValue().count);}
        }
        double score=examples>=2?Math.min(.45,.06*evidence):0;touchCache.put(cacheKey,score);trim(touchCache,256);return score;
    }
    synchronized boolean forgetWord(String word){
        String w=key(word);return !w.isEmpty()&&forgetWords(Collections.singleton(w));
    }
    private boolean forgetWords(Set<String> keys){
        boolean changed=words.keySet().removeAll(keys);
        changed|=fixes.entrySet().removeIf(e->keys.contains(e.getKey())||keys.contains(key(e.getValue().display)));
        changed|=pairs.keySet().removeIf(k->containsComponent(k,keys));
        changed|=triples.keySet().removeIf(k->containsComponent(k,keys));
        if(changed)touchCache.clear();return changed;
    }
    private static boolean containsComponent(String row,Set<String> keys){
        for(String component:row.split("\t"))if(keys.contains(component))return true;
        return false;
    }
    synchronized List<LearnedEntry> entries(int category){
        ArrayList<LearnedEntry> result=new ArrayList<>();
        if(category==LearnedEntry.WORD)for(Map.Entry<String,Stat> e:words.entrySet())
            result.add(new LearnedEntry(e.getKey(),e.getValue().display,"",e.getValue().count));
        else if(category==LearnedEntry.CONTEXT){
            for(Map.Entry<String,Integer> e:pairs.entrySet())result.add(new LearnedEntry("b:"+e.getKey(),contextDisplay(e.getKey()),"دو واژه",e.getValue()));
            for(Map.Entry<String,Integer> e:triples.entrySet())result.add(new LearnedEntry("t:"+e.getKey(),contextDisplay(e.getKey()),"سه واژه",e.getValue()));
        }else if(category==LearnedEntry.CORRECTION)for(Map.Entry<String,Stat> e:fixes.entrySet()){
            String chosen=e.getValue().display,typed=e.getKey();
            result.add(new LearnedEntry(typed,typed,key(chosen).equals(typed)?"حفظ واژهٔ اصلی":"اصلاح به: "+chosen,e.getValue().count));
        }
        return result;
    }
    private String contextDisplay(String k){
        ArrayList<String> display=new ArrayList<>();
        for(String part:k.split("\t")){Stat s=words.get(part);display.add(s==null?part:s.display);}
        return String.join(" ",display);
    }
    synchronized int deleteEntries(int category,Set<String> ids){
        if(ids.isEmpty())return 0;
        int n=0;
        if(category==LearnedEntry.WORD){
            Set<String> existing=new HashSet<>();for(String id:ids)if(words.containsKey(id))existing.add(id);
            n=existing.size();if(n>0)forgetWords(existing);
        }else if(category==LearnedEntry.CONTEXT){
            for(String id:ids){
                if(id.startsWith("b:")&&pairs.remove(id.substring(2))!=null)n++;
                else if(id.startsWith("t:")&&triples.remove(id.substring(2))!=null)n++;
            }
        }else if(category==LearnedEntry.CORRECTION){
            for(String id:ids)if(fixes.remove(id)!=null)n++;
            if(n>0)touchCache.clear();
        }
        return n;
    }
    synchronized int wordCount(){return words.size();}
    synchronized int pairCount(){return pairs.size();}
    synchronized int tripleCount(){return triples.size();}
    synchronized double contextBoost(List<String> preceding,String word){
        String w=key(word),p1=last(preceding,0),p2=last(preceding,1);
        int b=get(pairs,pair(p1,w)),t=get(triples,triple(p2,p1,w));
        return Math.log1p(b)*0.45+Math.log1p(t)*0.90+Math.log1p(count(word))*0.07;
    }
    synchronized List<String> predict(List<String> preceding,String prefix,boolean english,int limit){
        String p=key(prefix),p1=last(preceding,0),p2=last(preceding,1);
        ArrayList<Map.Entry<String,Double>> candidates=new ArrayList<>();
        for(Map.Entry<String,Stat> e:words.entrySet()){
            String w=e.getKey();Stat s=e.getValue();if(!w.startsWith(p)||!languageMatches(s.display,english))continue;
            if(!p.isEmpty()&&w.equals(p))continue;
            int pair=get(pairs,pair(p1,w)),tri=get(triples,triple(p2,p1,w));
            if(p.isEmpty()&&pair==0&&tri==0)continue; // no generic history exposure on an empty editor
            if(!p.isEmpty()&&pair==0&&tri==0&&s.count<2&&p.length()<2)continue;
            double score=6*Math.log1p(pair)+13*Math.log1p(tri)+0.8*Math.log1p(s.count)-0.02*w.length();
            candidates.add(new AbstractMap.SimpleImmutableEntry<>(s.display,score));
        }
        candidates.sort((a,b)->Double.compare(b.getValue(),a.getValue()));List<String> out=new ArrayList<>();
        for(Map.Entry<String,Double> e:candidates){if(!out.contains(e.getKey()))out.add(e.getKey());if(out.size()>=limit)break;}return out;
    }
    synchronized int learnText(String input,int cap){
        if(input==null)return 0;
        int n=0;ArrayList<String> ctx=new ArrayList<>();
        for(String chunk:input.replace("\n"," . ").replace("\r"," . ").split("\\s+")){
            if(n>=cap)break;
            if(chunk.isEmpty())continue;
            if(chunk.contains("@")||chunk.contains("/")||chunk.contains("\\")||chunk.codePoints().anyMatch(Character::isDigit)){ctx.clear();continue;}
            boolean boundary=chunk.matches(".*[.!?؟؛\\n\\r].*");
            String cleaned=EDGE.matcher(chunk.trim()).replaceAll("");
            if(validWord(cleaned)){
                if(observe(ctx,cleaned)!=null)n++;
                ctx.add(cleaned);if(ctx.size()>2)ctx.remove(0);
            }else ctx.clear();
            if(boundary)ctx.clear();
        }
        return n;
    }
    synchronized String encode(){
        StringBuilder b=new StringBuilder("L1\n");
        for(Map.Entry<String,Stat> e:words.entrySet())b.append("w\t").append(e.getKey()).append('\t').append(e.getValue().display).append('\t').append(e.getValue().count).append('\n');
        for(Map.Entry<String,Stat> e:fixes.entrySet())b.append("c\t").append(e.getKey()).append('\t').append(e.getValue().display).append('\t').append(e.getValue().count).append('\n');
        for(Map.Entry<String,Integer> e:pairs.entrySet())b.append("b\t").append(e.getKey()).append('\t').append(e.getValue()).append('\n');
        for(Map.Entry<String,Integer> e:triples.entrySet())b.append("t\t").append(e.getKey()).append('\t').append(e.getValue()).append('\n');
        return b.toString();
    }
    static LearningModel decode(String input){
        LearningModel l=new LearningModel();if(input==null||!input.startsWith("L1\n"))return l;
        for(String row:input.split("\n")){
            String[] a=row.split("\t",-1);
            try{
                int n=Integer.parseInt(a[a.length-1]);if(n<=0||n>65535)continue;
                if(a.length==4&&a[0].equals("w")&&validWord(a[2])&&key(a[2]).equals(a[1])){l.words.put(a[1],new Stat(a[2],n));trim(l.words,MAX_WORDS);}
                else if(a.length==4&&a[0].equals("c")&&validWord(a[1])&&validWord(a[2])){l.fixes.put(a[1],new Stat(a[2],n));trim(l.fixes,MAX_FIXES);}
                else if(a.length==4&&a[0].equals("b")&&!a[1].isEmpty()&&!a[2].isEmpty()){l.pairs.put(a[1]+"\t"+a[2],n);trim(l.pairs,MAX_PAIRS);}
                else if(a.length==5&&a[0].equals("t")&&!a[1].isEmpty()&&!a[2].isEmpty()&&!a[3].isEmpty()){l.triples.put(a[1]+"\t"+a[2]+"\t"+a[3],n);trim(l.triples,MAX_TRIPLES);}
            }catch(Exception ignored){}
        }
        return l;
    }
}
