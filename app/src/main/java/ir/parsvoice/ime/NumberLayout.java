// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;

/** Persistent numeric-page preference and independent keypad digit script. */
final class NumberLayout {
    static final int LETTERS=0,SYMBOLS=1,KEYPAD=4;
    static int enter(boolean preferPad){return preferPad?KEYPAD:SYMBOLS;}
    static int next(int current,boolean preferPad){
        return current==SYMBOLS||current==KEYPAD?LETTERS:enter(preferPad);
    }
    static boolean remember(int page,boolean preferPad,boolean numericEditor){
        return numericEditor?preferPad:page==KEYPAD||page!=SYMBOLS&&preferPad;
    }
    static boolean persian(boolean userChoice,boolean numericEditor){return userChoice&&!numericEditor;}
    static String digit(int n,boolean fa){return String.valueOf((char)((fa?'۰':'0')+n));}
    static String decimal(boolean fa){return fa?"٫":".";}
}
