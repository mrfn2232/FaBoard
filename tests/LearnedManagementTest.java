package ir.parsvoice.ime;
import java.util.*;
final class LearnedManagementTest {
    static void check(boolean v,String m){if(!v)throw new AssertionError(m);}
    public static void main(String[] args){
        LearningModel m=new LearningModel();
        m.learnText("من خانه رفتم. من خانه رفتم. من خانه ماندم. سلام دوست.",3000);
        m.rememberCorrection("teh","the");m.rememberCorrection("helllo","hello");
        List<LearnedEntry> words=LearnedEntry.sorted(m.entries(LearnedEntry.WORD));
        check(words.get(0).count==3,"frequency order");
        check(LearnedEntry.filter(words,"خانه").size()==1,"search");
        int pairs=m.pairCount(),triples=m.tripleCount();
        check(m.deleteEntries(LearnedEntry.CONTEXT,Set.of("b:خانه\tرفتم"))==1,"pair delete");
        check(m.pairCount()==pairs-1&&m.tripleCount()==triples&&m.count("رفتم")==2,"independent context");
        check(m.deleteEntries(LearnedEntry.CORRECTION,Set.of("teh"))==1,"correction deletion");
        check(m.entries(LearnedEntry.CORRECTION).size()==1,"other correction preserved");
        check(m.deleteEntries(LearnedEntry.WORD,Set.of("خانه","ماندم"))==2,"bulk word removal");
        for(LearnedEntry e:m.entries(LearnedEntry.CONTEXT))check(!e.id.contains("خانه")&&!e.id.contains("ماندم"),"cascade");
        LearningModel round=LearningModel.decode(m.encode());
        check(round.count("خانه")==0&&round.count("رفتم")==2&&round.entries(LearnedEntry.CORRECTION).size()==1,"persistence");
        EmailMemory mail=new EmailMemory();mail.remember("a@sample.com");mail.remember("b@sample.com");mail.remember("c@sample.com");
        check(mail.entries().size()==3&&mail.deleteEntries(Set.of("a@sample.com","c@sample.com"))==2,"email delete");
        check(EmailMemory.decode(mail.encode()).entries().get(0).id.equals("b@sample.com"),"email persistence");
        check(LearnedEntry.filter(m.entries(LearnedEntry.WORD),"سَلام").size()==1,"normalized search");
        System.out.println("PASS learned management");
    }
}
