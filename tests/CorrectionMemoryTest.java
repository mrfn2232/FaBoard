// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;
import java.util.*;
public final class CorrectionMemoryTest {
    private static void check(boolean ok,String m){if(!ok)throw new AssertionError(m);}
    public static void main(String[] args){
        List<String> ctx=Arrays.asList("جناب","مهندس");
        LearningModel m=new LearningModel();
        m.observe(ctx,"فرهنگ");
        check(m.predict(Collections.emptyList(),"فر",false,3).contains("فرهنگ"),"single-use remembered prefix");
        check(m.nearWords(ctx,"فرهنگگ",false,3).contains("فرهنگ"),"custom one-edit recalled");
        check(m.rememberCorrection("هصوص","خصوص"),"explicit user correction");
        check(m.chosenCorrection("هصوص").equals("خصوص"),"correction lookup");
        check(m.nearWords(Collections.emptyList(),"هصوص",false,3).get(0).equals("خصوص"),"explicit first");
        check(m.correctionCount("هصوص")==1,"single confirmation");
        m.rememberCorrection("هصوص","خصوص");
        check(m.correctionCount("هصوص")==2,"repeat confirmation");
        check(m.rememberCorrection("teh","the"),"English transposition");
        check(!m.rememberCorrection("فر","فرهنگ"),"completion is not typo");
        check(!m.rememberCorrection("خانه","خیابان قرآن"),"personal phrase excluded");
        check(!m.rememberCorrection("1234","1235"),"digits excluded");
        check(!m.rememberCorrection("abc@example.com","abc"),"email excluded");
        LearningModel round=LearningModel.decode(m.encode());
        check(round.chosenCorrection("هصوص").equals("خصوص")&&round.correctionCount("هصوص")==2,"persistent correction and count");
        check(round.chosenCorrection("teh").equals("the"),"English persistence");
        check(round.rememberCorrection("هصوص","هصوص")&&round.keepOriginal("هصوص"),"undo keeps original");
        check(round.chosenCorrection("هصوص").isEmpty()&&round.nearWords(ctx,"هصوص",false,3).isEmpty(),"no recurring unwanted correction");
        check(LearningModel.decode(round.encode()).keepOriginal("هصوص"),"undo persistence");
        check(round.predict(Collections.emptyList(),"",false,3).isEmpty(),"no unrelated blank-editor exposure");
        LearningModel old=LearningModel.decode("L1\nw\tسلام\tسلام\t3\n");
        check(old.count("سلام")==3&&old.correctionsCount()==0,"old memory compatibility");
        System.out.println("PASS learned personal typo suggestions, explicit correction, confirmation count, rejection, privacy filters and previous-version migration.");
    }
}
