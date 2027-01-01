// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;

/** Persistent numeric-page preference and independent keypad digit script. */
final class NumberLayout {
    static final int LETTERS=0,SYMBOLS=1,KEYPAD=4;
    static final int SUGGESTION_DELAY_MS=65;
    // The full-width toolbar reserves 10dp root padding, 86dp for the two tools,
    // and at least 29dp per visible emoji or all-emojis button (including margins).
    static int quickEmojiCount(float keyboardDp,int available){return Math.max(0,Math.min(Math.min(8,available),(int)((keyboardDp-96)/29)-1));}
    static float spaceWeight(boolean english,boolean compact){return compact?2.45f:2.05f;}
    static float periodWeight(boolean english){return english?1.18f:0.91f;}
    // Equal sums left and right of zero, with three keys on each side.
    static float[] bottomWeights(){return new float[]{1.0f,.80f,.65f,1.55f,.65f,.60f,1.20f};}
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
