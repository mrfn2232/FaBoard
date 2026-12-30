// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;

import java.util.function.IntUnaryOperator;

/** Cursor-local deletion only. No editor text is stored. */
final class WordDeletion {
    static final int MAX_WORDS=12;
    static final int HOLD_MS=500, REPEAT_MS=320;
    static int dragCount(float dx,float dy,float unit){
        if(!(unit>0)||dx>=0||Math.abs(dy)>unit*.8f)return 0;
        float distance=-dx/unit;
        if(distance<.7f)return 0;
        return Math.min(MAX_WORDS,1+(int)((distance-.7f)/.85f));
    }
    private static boolean horizontalSpace(int cp){
        return cp=='\t'||Character.getType(cp)==Character.SPACE_SEPARATOR;
    }
    private static boolean word(int cp){
        int type=Character.getType(cp);
        return Character.isLetterOrDigit(cp)||cp=='_'||cp=='\''||cp==0x2019||cp==0x200c||type==Character.NON_SPACING_MARK||type==Character.COMBINING_SPACING_MARK||type==Character.ENCLOSING_MARK;
    }
    static int length(String before,int count,IntUnaryOperator previousGrapheme){
        int pos=before.length(),limit=Math.min(Math.max(0,count),MAX_WORDS);
        for(int n=0;n<limit&&pos>0;n++){
            int end=pos;
            while(pos>0&&horizontalSpace(before.codePointBefore(pos)))pos-=Character.charCount(before.codePointBefore(pos));
            if(pos==0)break;
            if(word(before.codePointBefore(pos))){
                while(pos>0&&word(before.codePointBefore(pos)))pos-=Character.charCount(before.codePointBefore(pos));
            }else if(pos==end){
                // Preserve emoji and other grapheme clusters; one punctuation/newline at a time.
                int preceding=previousGrapheme.applyAsInt(pos);
                pos=preceding>=0&&preceding<pos?preceding:pos-Character.charCount(before.codePointBefore(pos));
            }
        }
        return before.length()-pos;
    }
}
