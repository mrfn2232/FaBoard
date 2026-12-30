// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;

import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONException;

/** The commit/replace/partial protocol is the TinyASR C API v10 contract. */
final class Transcript {
    private final StringBuilder stable = new StringBuilder();
    private final String language;
    private final boolean punctuate;
    private double endConfidence;
    Transcript(String language,boolean punctuate){this.language=language;this.punctuate=punctuate;}
    private JSONArray open = new JSONArray(), tail = new JSONArray();

    void apply(String json) throws JSONException {
        JSONArray events = new JSONArray(json);
        for (int i=0;i<events.length();i++) {
            JSONObject event=events.getJSONObject(i);
            switch(event.getString("type")) {
                case "commit":
                    append(stable,event.getJSONArray("words"));
                    if(punctuate&&endConfidence>=.65&&!stable.toString().trim().isEmpty()){
                        String updated=DictationText.endSentence(stable.toString(),language);stable.setLength(0);stable.append(updated);
                    }
                    endConfidence=0;open=new JSONArray(); tail=new JSONArray(); break;
                case "replace":
                    stable.setLength(0);
                    append(stable,event.getJSONArray("words"));
                    open=new JSONArray(); tail=new JSONArray(); break;
                case "eou":endConfidence=event.optDouble("p",0);break;
                case "partial":
                    open=event.optJSONArray("open");
                    tail=event.optJSONArray("tail");
                    break;
                default: break;
            }
        }
    }
    private static void append(StringBuilder out,JSONArray words) throws JSONException {
        if(words==null) return;
        for(int i=0;i<words.length();i++) {
            JSONObject word=words.getJSONObject(i);
            String text=word.getString("text");
            if(text.isEmpty()) continue;
            if(out.length()>0 && !word.optBoolean("join",false) &&
                    !Character.isWhitespace(out.charAt(out.length()-1)) &&
                    !Character.isWhitespace(text.charAt(0))) out.append(' ');
            out.append(text);
        }
    }
    String preview() throws JSONException {
        StringBuilder text=new StringBuilder(stable);
        append(text,open); append(text,tail);
        return text.toString().trim();
    }
    String finalText() { return stable.toString().trim(); }
}
