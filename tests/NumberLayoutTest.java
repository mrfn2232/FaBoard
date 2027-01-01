// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;
public final class NumberLayoutTest {
    private static void eq(Object a,Object b){if(!a.equals(b))throw new AssertionError(a+" != "+b);}
    public static void main(String[] args){
        boolean saved=false;
        eq(NumberLayout.next(NumberLayout.LETTERS,saved),NumberLayout.SYMBOLS);
        saved=NumberLayout.remember(NumberLayout.KEYPAD,saved,false);
        eq(saved,true);
        eq(NumberLayout.next(NumberLayout.KEYPAD,saved),NumberLayout.LETTERS);
        eq(NumberLayout.enter(saved),NumberLayout.KEYPAD);
        eq(NumberLayout.remember(NumberLayout.SYMBOLS,saved,true),true);
        saved=NumberLayout.remember(NumberLayout.SYMBOLS,saved,false);
        eq(saved,false);eq(NumberLayout.enter(saved),NumberLayout.SYMBOLS);
        for(int n=0;n<10;n++){eq(NumberLayout.digit(n,false),String.valueOf(n));eq(NumberLayout.digit(n,true),""+"۰۱۲۳۴۵۶۷۸۹".charAt(n));}
        eq(NumberLayout.decimal(false),".");eq(NumberLayout.decimal(true),"٫");
        eq(NumberLayout.persian(true,true),false);eq(NumberLayout.persian(true,false),true);
        float[] w=NumberLayout.bottomWeights();
        eq(w.length,7);
        if(Math.abs(w[0]+w[1]+w[2]-w[4]-w[5]-w[6])>.0001f)throw new AssertionError("zero must align below eight");
        if(!(NumberLayout.spaceWeight(false,false)<2.75f&&NumberLayout.periodWeight(true)>.87f))throw new AssertionError("bottom row proportions");
        for(int width:new int[]{240,280,320,360,393,480,720}){
            int count=NumberLayout.quickEmojiCount(width,18);
            if(count>8||count<0||(count+1)*29>width-96)throw new AssertionError("toolbar overflow at "+width);
        }
        eq(NumberLayout.quickEmojiCount(393,18),8);
        eq(NumberLayout.quickEmojiCount(393,0),0);
        System.out.println("PASS persisted number mode, reverse switch, numeric-editor independence, digit scripts and decimal.");
    }
}
