// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;
final class DictationText {
    static String join(String a,String b){
        a=a==null?"":a.trim();b=b==null?"":b.trim();if(a.isEmpty())return b;if(b.isEmpty())return a;return a+" "+b;
    }
    static String preferRevision(String live,String revision){return revision==null||revision.trim().isEmpty()?live:revision;}
    /** Only add punctuation at a confident end-of-turn; preserve engine punctuation. */
    static String endSentence(String text,String lang){
        if(text==null||text.trim().isEmpty())return "";
        String t=text.trim();char c=t.charAt(t.length()-1);
        if(".!?؟،,:؛;…".indexOf(c)>=0)return t;
        String core=t.trim().toLowerCase(java.util.Locale.ROOT);
        boolean question="fa".equals(lang)?core.matches("^(آیا|چرا|چطور|چگونه|کجا|چه کسی|چند|کی)\\s+.*"):core.matches("^(why|where|when|how|what|who|which|is|are|can|could|do|does|did|will|would)\\s+.*");
        return t+(question?("fa".equals(lang)?"؟":"?"):".");
    }
}
