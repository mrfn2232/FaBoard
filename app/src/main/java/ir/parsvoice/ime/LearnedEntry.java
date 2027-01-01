// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;
import java.util.*;

/** Immutable, local-only view of one learned statistic. ID is the exact storage key. */
final class LearnedEntry {
    static final int WORD=0,CONTEXT=1,CORRECTION=2,EMAIL=3;
    final String id,label,detail; final int count;
    private final String searchable;
    LearnedEntry(String id,String label,String detail,int count){
        this.id=id;this.label=label;this.detail=detail;this.count=count;
        searchable=Lexicon.normalize(label+" "+detail+" "+id.replace('\t',' '));
    }
    static List<LearnedEntry> sorted(List<LearnedEntry> rows){
        rows.sort(Comparator.comparingInt((LearnedEntry e)->e.count).reversed().thenComparing(e->e.label,String.CASE_INSENSITIVE_ORDER));
        return rows;
    }
    static List<LearnedEntry> filter(List<LearnedEntry> rows,String query){
        String q=Lexicon.normalize(query==null?"":query.trim());
        if(q.isEmpty())return new ArrayList<>(rows);
        List<LearnedEntry> result=new ArrayList<>();
        for(LearnedEntry e:rows)if(e.searchable.contains(q))result.add(e);
        return result;
    }
}
