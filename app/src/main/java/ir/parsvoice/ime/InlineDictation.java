// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;

/**
 * Live, committed dictation. A revision may only change its own verified suffix;
 * nothing is kept in an editor's disposable composing region.
 */
final class InlineDictation {
    static final int GUARD=32;
    enum Outcome { UNCHANGED, UPDATED, MOVED, FAILED }
    static final class Snapshot {
        final String before, selected, after;
        final int cursorStart;
        Snapshot(String before,String selected,String after,int cursorStart){
            this.before=before;this.selected=selected==null?"":selected;this.after=after;this.cursorStart=cursorStart;
        }
    }
    interface Editor {
        Snapshot read(int beforeCount,int afterCount);
        boolean replace(int remove,String removed,String add);
    }
    private final String left,right,selection;
    private final int start;
    private String inserted="",spoken="";
    InlineDictation(Snapshot anchor){
        if(anchor==null||anchor.before==null||anchor.after==null)throw new IllegalArgumentException("Missing editor context");
        left=anchor.before;right=anchor.after;selection=anchor.selected;start=anchor.cursorStart;
    }
    String spoken(){return spoken;}
    Outcome update(Editor editor,String recognized){
        String text=recognized==null?"":recognized.trim();
        Snapshot current=editor.read(left.length()+inserted.length(),GUARD);
        if(current==null||current.before==null||current.after==null)return Outcome.FAILED;
        // Read the same local context and check the absolute position whenever offered by Android.
        if(!current.before.endsWith(left+inserted)||!right.equals(current.after)||
           !current.selected.equals(inserted.isEmpty()?selection:"")||
           (start>=0&&current.cursorStart>=0&&current.cursorStart!=start+inserted.length()))return Outcome.MOVED;
        // An empty transient hypothesis must never erase words already displayed.
        if(text.isEmpty())return Outcome.UNCHANGED;
        boolean space=selection.isEmpty()&&!left.isEmpty()&&!Character.isWhitespace(left.charAt(left.length()-1))
                &&Character.isLetterOrDigit(text.codePointAt(0));
        boolean trailing=!right.isEmpty()&&Character.isLetterOrDigit(right.codePointAt(0));
        String desired=(space?" ":"")+text+(trailing?" ":"");
        if(desired.equals(inserted))return Outcome.UNCHANGED;
        int common=0;
        while(common<inserted.length()&&common<desired.length()){
            int a=inserted.codePointAt(common),b=desired.codePointAt(common);
            if(a!=b)break;common+=Character.charCount(a);
        }
        String removed=inserted.substring(common),added=desired.substring(common);
        if(!editor.replace(removed.length(),removed,added))return Outcome.FAILED;
        inserted=desired;spoken=text;
        return Outcome.UPDATED;
    }
}
