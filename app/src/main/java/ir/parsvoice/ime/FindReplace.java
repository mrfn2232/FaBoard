// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;
/** Stateless matching and safe UTF-16 position calculation. Literal and case-sensitive. */
final class FindReplace {
    static int next(String text,String needle,int cursor){
        if(text==null||needle==null||needle.isEmpty()||text.length()>100000)return -1;
        int n=text.indexOf(needle,Math.max(0,Math.min(text.length(),cursor)));
        return n>=0?n:text.indexOf(needle);
    }
}
