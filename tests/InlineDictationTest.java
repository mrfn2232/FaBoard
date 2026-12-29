// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;

public final class InlineDictationTest {
    static final class FakeEditor implements InlineDictation.Editor {
        String text; int a,b; boolean fail,unknownPosition;
        FakeEditor(String text,int a,int b){this.text=text;this.a=a;this.b=b;}
        public InlineDictation.Snapshot read(int before,int after){
            return new InlineDictation.Snapshot(text.substring(Math.max(0,a-before),a),
                    text.substring(a,b),text.substring(b,Math.min(text.length(),b+after)),unknownPosition?-1:a);
        }
        public boolean replace(int remove,String removed,String add){
            if(fail)return false;
            if(!text.substring(a-remove,a).equals(removed))throw new AssertionError("Would erase unverified text");
            text=text.substring(0,a-remove)+add+text.substring(b);a=a-remove+add.length();b=a;return true;
        }
    }
    private static void eq(Object actual,Object expected){if(!actual.equals(expected))throw new AssertionError(actual+" != "+expected);}
    static InlineDictation start(FakeEditor e){return new InlineDictation(e.read(InlineDictation.GUARD,InlineDictation.GUARD));}
    public static void main(String[] args){
        FakeEditor e=new FakeEditor("سلام",4,4);InlineDictation d=start(e);
        eq(d.update(e,"حالت"),InlineDictation.Outcome.UPDATED);eq(e.text,"سلام حالت");
        eq(d.update(e,"حالت خو"),InlineDictation.Outcome.UPDATED);eq(e.text,"سلام حالت خو");
        eq(d.update(e,"حالت خوبه؟"),InlineDictation.Outcome.UPDATED);eq(e.text,"سلام حالت خوبه؟");
        eq(d.update(e,"حالت خوب است؟"),InlineDictation.Outcome.UPDATED);eq(e.text,"سلام حالت خوب است؟");
        eq(d.update(e,""),InlineDictation.Outcome.UNCHANGED);eq(e.text,"سلام حالت خوب است؟");
        eq(d.update(e,"حالت خوب است؟"),InlineDictation.Outcome.UNCHANGED);eq(d.spoken(),"حالت خوب است؟");
        d=null;eq(e.text,"سلام حالت خوب است؟"); // lifecycle stops: no composing text to lose.
        e=new FakeEditor("قبل |بعد",5,5);d=start(e);d.update(e,"متن");eq(e.text,"قبل | متن بعد");
        d.update(e,"متن جدید");eq(e.text,"قبل | متن جدید بعد");
        e.a=e.b=0;eq(d.update(e,"متن تغییر کرده"),InlineDictation.Outcome.MOVED);eq(e.text,"قبل | متن جدید بعد");
        e=new FakeEditor("hello original world",6,14);d=start(e);
        d.update(e,"new");eq(e.text,"hello new world");d.update(e,"newer");eq(e.text,"hello newer world");
        e=new FakeEditor("",0,0);d=start(e);d.update(e,"😀 الف");d.update(e,"😃 آ");eq(e.text,"😃 آ");
        e.fail=true;eq(d.update(e,"سلام"),InlineDictation.Outcome.FAILED);eq(e.text,"😃 آ");
        e=new FakeEditor("پیشوند ",7,7);e.unknownPosition=true;d=start(e);d.update(e,"سلام");
        e.text="پیشوند سلاX";e.a=e.b=e.text.length();eq(d.update(e,"سلام دنیا"),InlineDictation.Outcome.MOVED);eq(e.text,"پیشوند سلاX");
        System.out.println("PASS live inserts, incremental revision, no duplicate, empty hypothesis, interruption, middle text, cursor guard, selected replacement, Unicode, failure, external edits.");
    }
}
