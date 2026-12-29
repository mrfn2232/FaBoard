// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;
import java.io.*;
import java.util.*;
public class LexiconTest {
    private static Map<Character,Lexicon.Pt> centers(String... rows){
        Map<Character,Lexicon.Pt> map=new HashMap<>();
        for(int r=0;r<rows.length;r++){String line=rows[r];float offset=(11-line.length())/2f;for(int i=0;i<line.length();i++)map.put(line.charAt(i),new Lexicon.Pt(offset+i+.5f,r+0.5f));}return map;
    }
    private static List<Lexicon.Pt> route(String word,Map<Character,Lexicon.Pt> centers){
        List<Lexicon.Pt> path=new ArrayList<>();char prev=0;for(char c:Lexicon.pathForm(word).toCharArray()){if(c==prev)continue;prev=c;Lexicon.Pt pt=centers.get(c);if(pt==null)throw new AssertionError("missing "+c);path.add(pt);}return Lexicon.resample(path,40);
    }
    private static void run(Lexicon l,Map<Character,Lexicon.Pt> centers,String word,boolean noisy){
        List<Lexicon.Pt> path=route(word,centers);
        if(noisy)for(int i=0;i<path.size();i++){Lexicon.Pt pt=path.get(i);path.set(i,new Lexicon.Pt(pt.x+(float)Math.sin(i*1.6)*.12f,pt.y+(float)Math.cos(i*0.9)*.12f));}
        long t=System.nanoTime();List<String> options=l.glide(path,centers,"",3);
        System.out.println(word+" "+(noisy?"noisy":"ideal")+" -> "+options+" ("+(System.nanoTime()-t)/1000000+"ms)");
        if(!options.stream().anyMatch(o->Lexicon.pathForm(o).equals(Lexicon.pathForm(word))))throw new AssertionError("Expected candidate not found: "+word);
    }
    public static void main(String[] args)throws Exception{
        Lexicon fa=new Lexicon(new FileInputStream(args[0]));Lexicon en=new Lexicon(new FileInputStream(args[1]));
        Map<Character,Lexicon.Pt> f=centers("ضصثقفغعهخحج","شسیبلاتنمکگ","ظطژزرذدپوچ");
        Map<Character,Lexicon.Pt> e=centers("qwertyuiop","asdfghjkl","zxcvbnm");
        for(String w:new String[]{"سلام","ممنون","خیلی","گوشی","فارسی"}){run(fa,f,w,false);run(fa,f,w,true);}
        for(String w:new String[]{"hello","world","keyboard","thanks","offline"}){run(en,e,w,false);run(en,e,w,true);}
        System.out.println("fa suggestions: "+fa.suggest("ممن",3));
        System.out.println("en suggestions: "+en.suggest("hel",3));
        if(!fa.contains("سلام")||!en.contains("hello"))throw new AssertionError("lexicon not loaded");
        if(!fa.suggest("ممن",3).contains("ممنون"))throw new AssertionError("suggestion mismatch");
        if(!en.suggest("hel",3).contains("hello"))throw new AssertionError("suggestion mismatch");
        System.out.println("PASS");
    }
}
