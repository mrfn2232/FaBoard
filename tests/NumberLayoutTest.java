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
        System.out.println("PASS persisted number mode, reverse switch, numeric-editor independence, digit scripts and decimal.");
    }
}
