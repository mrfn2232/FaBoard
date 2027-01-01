// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;

/** Pointer ownership and deliberate horizontal space gestures. */
final class FastTouch {
    private int owner=-1;
    int active(){return owner;}
    void begin(int id){owner=id;}
    boolean owns(int id){return owner>=0&&owner==id;}
    void clear(){owner=-1;}
    static boolean glideRelease(float dx,float dy,float unit,boolean differentLetter){
        return differentLetter&&Math.hypot(dx,dy)>=unit*.50f;
    }
    static boolean spaceDrag(float dx,float dy,float unit){
        return Math.abs(dx)>=unit*.72f&&Math.abs(dx)>Math.abs(dy)*1.35f;
    }
}
