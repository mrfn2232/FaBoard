// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;

import java.text.BreakIterator;
import java.util.Locale;

public final class WordDeletionTest {
    static void check(boolean ok){if(!ok)throw new AssertionError();}
    static void result(String before,int count,String expected){
        BreakIterator b=BreakIterator.getCharacterInstance(Locale.ROOT);b.setText(before);
        int n=WordDeletion.length(before,count,b::preceding);
        check(before.substring(0,before.length()-n).equals(expected));
    }
    public static void main(String[] args){
        result("hello worng",1,"hello ");
        result("سلام دنیا",1,"سلام ");
        result("سلام می‌روم",1,"سلام ");
        result("یک واژهٔ اشتباه",2,"یک ");
        result("hello world  ",1,"hello ");
        result("hello world",2,"");
        result("hello!",1,"hello");
        result("abc\n",1,"abc");
        result("  ",1,"");
        result("",1,"");
        result("hello world",0,"hello world");
        result("abc e\u0301",1,"abc ");
        result("abc 😀",1,"abc ");
        check(WordDeletion.dragCount(-.4f,0,1)==0);
        check(WordDeletion.dragCount(-.75f,0,1)==1);
        check(WordDeletion.dragCount(-1.6f,0,1)==2);
        check(WordDeletion.dragCount(-2.5f,0,1)==3);
        check(WordDeletion.dragCount(-2f,1f,1)==0);
        check(WordDeletion.dragCount(2f,0,1)==0);
        check(WordDeletion.dragCount(-100f,0,1)==12);
        System.out.println("PASS Persian ZWNJ, combining marks, English words, whitespace, punctuation, emoji and bounded drag.");
    }
}
