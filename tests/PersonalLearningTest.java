// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;
import java.io.*;
import java.util.*;

public class PersonalLearningTest {
    private static void require(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    private static void correction(Lexicon l,String typo,String expected){
        long start=System.nanoTime();List<Lexicon.Correction> r=l.rankedCorrections(typo,5);
        ArrayList<String> result=new ArrayList<>();for(Lexicon.Correction c:r)result.add(c.text+"("+String.format(Locale.ROOT,"%.2f",c.distance)+")");
        boolean automatic=!r.isEmpty()&&Lexicon.confident(r.get(0),r.size()>1?r.get(1):null,0);
        System.out.println(typo+" -> "+result+" automatic="+automatic+" time="+(System.nanoTime()-start)/1000000+"ms");
        require(r.stream().limit(3).anyMatch(c->Lexicon.normalize(c.text).equals(Lexicon.normalize(expected))),"Expected correction not among top 3: "+expected);
    }
    public static void main(String[] args)throws Exception{
        Lexicon fa=new Lexicon(new FileInputStream(args[0])),en=new Lexicon(new FileInputStream(args[1]));
        correction(fa,"هصوص","خصوص");correction(fa,"سلاام","سلام");correction(fa,"ممنوون","ممنون");
        correction(en,"teh","the");correction(en,"helllo","hello");
        LearningModel l=new LearningModel();
        int imported=l.learnText("من خانه رفتم. من خانه رفتم. من خانه رفتم. من خانه ماندم. سلام رضا جان. سلام رضا جان. I like tea. I like tea.",3000);
        require(imported>10,"imported text not learned");
        System.out.println("خانه context: "+l.predict(Arrays.asList("من","خانه"),"",false,3));
        require(l.predict(Arrays.asList("من","خانه"),"",false,3).get(0).equals("رفتم"),"trigram ranking");
        require(l.predict(Arrays.asList("سلام","رضا"),"",false,3).get(0).equals("جان"),"Persian contextual prediction");
        require(l.predict(Arrays.asList("I","like"),"",true,3).get(0).equals("tea"),"English contextual prediction");
        require(l.predict(Arrays.asList("سلام","رضا"),"ج",false,3).contains("جان"),"prefix personalization");
        int before=l.count("رفتم");LearningModel.Event e=l.observe(Arrays.asList("من","خانه"),"رفتم");require(l.count("رفتم")==before+1,"learn event");
        l.undo(e);require(l.count("رفتم")==before,"undo event");
        LearningModel round=LearningModel.decode(l.encode());require(round.count("رفتم")==before,"persistence");
        require(round.predict(Arrays.asList("من","خانه"),"",false,3).get(0).equals("رفتم"),"context persistence");
        require(round.observe(Collections.emptyList(),"12345")==null,"numeric block");
        require(round.observe(Collections.emptyList(),"name@example.com")==null,"email block");
        require(round.predict(Collections.emptyList(),"",false,3).isEmpty(),"blank-field privacy");
        require(LearningModel.tailWords("سلام! من خانه ").equals(Arrays.asList("من","خانه")),"tail context");
        require(LearningModel.tailWords("سلام خانه." ).isEmpty(),"sentence break");
        require(Lexicon.normalize("سَلام").equals(Lexicon.normalize("سلام")),"diacritics normalization");
        require(fa.rankedCorrections("سلام",5).isEmpty(),"known words should stay unchanged");
        ShortcutBook book=new ShortcutBook();
        require(book.put(-1,"خانه","خیابان قرآن، آدرس نمونه"),"manual shortcut add");
        require(book.put(-1,"خانه","نشانی دوم"),"several phrases per shortcut");
        require(book.expansions("خانه",true,3).size()==2,"exact shortcut alternatives");
        require(book.expansions("خا",false,3).contains("خیابان قرآن، آدرس نمونه"),"shortcut prefix expansion");
        require(!book.put(-1,"خانه","نشانی دوم"),"duplicate blocked");
        require(book.put(0,"خانه","نشانی ویرایش‌شده"),"edit shortcut");
        require(book.manual("خانه"),"manual word protection");
        require(book.remove(0)&&book.expansions("خانه",true,3).size()==1,"remove shortcut");
        System.out.println("PASS personal learning, context, correction, persistence, undo, normalization and personal shortcuts.");
    }
}
