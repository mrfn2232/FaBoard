// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;
import java.util.*;
public final class RemainingFeaturesTest {
    static void check(boolean yes,String message){if(!yes)throw new AssertionError(message);}
    public static void main(String[] args){
        ClipboardHistory h=new ClipboardHistory();h.remember("sample text",1);h.remember("رمز 123456",2);h.remember("1234567890123456",3);
        check(h.list(4).equals(Collections.singletonList("sample text")),"sensitive clips excluded");
        check(h.list(ClipboardHistory.TTL+1).isEmpty(),"TTL expires");
        for(int i=0;i<15;i++)h.remember("example "+(char)('a'+i),i);
        check(h.list(20).size()==10,"bounded history");h.clear();check(h.list(21).isEmpty(),"clear");
        check(FindReplace.next("سلام دنیا سلام","سلام",4)==10,"next match");
        check(FindReplace.next("سلام دنیا سلام","سلام",14)==0,"wrap match");
        check(FindReplace.next("hello","",0)==-1,"empty search");
        check(DictationText.endSentence("آیا می‌آیی","fa").equals("آیا می‌آیی؟"),"Persian question");
        check(DictationText.endSentence("hello!","en").equals("hello!"),"preserve punctuation");
        check(DictationText.endSentence("hello","en").equals("hello."),"sentence end");
        check(DictationText.join("first","live partial").equals("first live partial"),"streaming preview before phrase boundary");
        check(DictationText.preferRevision("live partial","").equals("live partial"),"retain transcript if language replay empty");
        check(DictationText.preferRevision("live partial","corrected phrase").equals("corrected phrase"),"replace phrase when replay succeeds");
        SpeechSegments seg=new SpeechSegments();short[] voice=new short[3200];Arrays.fill(voice,(short)1200);short[] silence=new short[3200];
        for(int i=0;i<5;i++)check(!seg.append(voice,voice.length),"live segment");
        check(!seg.append(silence,silence.length),"pause1");check(!seg.append(silence,silence.length),"pause2");check(seg.append(silence,silence.length),"pause3");
        check(seg.take().length==25600,"speech segment preserved");check(!seg.hasSpeech(),"reset");
        LearningModel l=new LearningModel();check(l.rememberCorrection("gello","hello"),"first neighboring correction");check(l.rememberCorrection("gome","home"),"second neighboring correction");
        check(l.touchBoost("gappy","happy")>0,"generalized neighboring key evidence");
        check(LearningModel.decode(l.encode()).touchBoost("gappy","happy")>0,"touch learning persisted");
        check(l.forgetWord("hello"),"forget word correction");check(l.touchBoost("gappy","happy")==0,"forget evidence");
        System.out.println("PASS clipboard history, search, punctuation, segment buffering, adaptive correction");
    }
}
