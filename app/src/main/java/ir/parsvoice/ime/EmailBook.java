// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;

import java.util.*;

/**
 * On-device memory of email addresses the user has typed.
 * Suggests the rest of an address from a plain prefix ("m.re") or from the initials of the
 * address parts ("m.r" -> "mohammad.reza@example.com" or "m.r@gmail.com").
 * Nothing leaves the device.
 */
final class EmailBook {
    private static final int MAX_ENTRIES=300;
    private static final int MAX_TOKEN=72;
    private static final java.util.regex.Pattern EMAIL=
        java.util.regex.Pattern.compile("^[a-z0-9._%+\\-]+@[a-z0-9\\-]+(?:\\.[a-z0-9\\-]+)+$");
    private static final java.util.regex.Pattern TRAILING_TOKEN=
        java.util.regex.Pattern.compile("[A-Za-z0-9._%+\\-@]+$");
    private static final java.util.regex.Pattern TOKEN_SPLIT=
        java.util.regex.Pattern.compile("[^A-Za-z0-9._%+\\-@]+");

    private final LinkedHashMap<String,Integer> counts=new LinkedHashMap<>();

    /** Lower-case, trim and validate an address; returns null when it is not a plausible email. */
    static String normalizeEmail(String raw){
        if(raw==null)return null;
        String s=raw.trim();
        int start=0,end=s.length();
        while(start<end&&"<>()[]{}「」\"'`,;:".indexOf(s.charAt(start))>=0)start++;
        while(end>start&&"<>()[]{}「」\"'`,;:.".indexOf(s.charAt(end-1))>=0)end--;
        s=s.substring(start,end).toLowerCase(Locale.ROOT);
        if(s.length()<6||s.length()>254)return null;
        return EMAIL.matcher(s).matches()?s:null;
    }

    /** The run of email-like characters typed at the end of the text, or "". */
    static String trailingToken(CharSequence text){
        if(text==null||text.length()==0)return "";
        java.util.regex.Matcher m=TRAILING_TOKEN.matcher(text);
        if(!m.find())return "";
        String token=m.group();
        return token.length()>MAX_TOKEN?token.substring(token.length()-MAX_TOKEN):token;
    }

    /** A complete address at the end of the text, normalized, or null. */
    static String trailingEmail(CharSequence text){
        String token=trailingToken(text);
        return token.isEmpty()?null:normalizeEmail(token);
    }

    /** Whether a suggestion request for this token makes sense (avoids interrupting ordinary typing). */
    static boolean trigger(String token,boolean emailField){
        if(token==null||token.isEmpty()||token.length()>64)return false;
        boolean letter=false;for(int i=0;i<token.length();i++)if(Character.isLetter(token.charAt(i))){letter=true;break;}
        if(!letter)return false;
        if(emailField)return true;
        if(token.indexOf('@')>=0)return true;
        if(token.indexOf('.')>=0)return token.length()>=3;
        return token.length()>=4;
    }

    synchronized boolean learn(String raw){
        String email=normalizeEmail(raw);
        if(email==null)return false;
        Integer old=counts.get(email);
        if(old==null){
            if(counts.size()>=MAX_ENTRIES){
                String victim=null;int least=Integer.MAX_VALUE;
                for(Map.Entry<String,Integer> e:counts.entrySet())if(e.getValue()<least){least=e.getValue();victim=e.getKey();}
                if(victim!=null)counts.remove(victim);
            }
            counts.put(email,1);
        }else counts.put(email,Math.min(9999,old+1));
        return true;
    }

    /** Learn every valid address found in a pasted/imported block of text. Returns the count newly added. */
    synchronized int importText(String text){
        if(text==null)return 0;int added=0;
        for(String part:TOKEN_SPLIT.split(text)){
            if(part.isEmpty())continue;
            String email=normalizeEmail(part);
            if(email!=null&&!counts.containsKey(email))added++;
            learn(part);
        }
        return added;
    }

    synchronized boolean remove(String raw){
        String email=normalizeEmail(raw);
        return email!=null&&counts.remove(email)!=null;
    }

    synchronized void clear(){counts.clear();}

    synchronized int size(){return counts.size();}

    /** Saved addresses, most used first. */
    synchronized List<String> list(){
        List<String> out=new ArrayList<>(counts.keySet());
        Collections.sort(out,new Comparator<String>(){
            public int compare(String a,String b){
                int ca=counts.containsKey(a)?counts.get(a):0,cb=counts.containsKey(b)?counts.get(b):0;
                if(ca!=cb)return cb-ca;return a.compareTo(b);
            }
        });
        return out;
    }

    /** Best matching addresses for what has been typed so far. */
    synchronized List<String> suggest(String token,boolean emailField,int limit){
        if(limit<=0||!trigger(token,emailField))return Collections.emptyList();
        final String typed=token.toLowerCase(Locale.ROOT);
        final List<Scored> scored=new ArrayList<>();
        for(Map.Entry<String,Integer> e:counts.entrySet()){
            String email=e.getKey();int base=score(typed,email);
            if(base<=0)continue;
            double total=base+Math.min(40,e.getValue()*4)-Math.min(25,email.length()*0.5);
            scored.add(new Scored(email,total));
        }
        Collections.sort(scored,new Comparator<Scored>(){
            public int compare(Scored a,Scored b){
                int c=Double.compare(b.score,a.score);return c!=0?c:a.email.compareTo(b.email);
            }
        });
        List<String> out=new ArrayList<>();
        for(Scored s:scored){out.add(s.email);if(out.size()>=limit)break;}
        return out;
    }

    private static final class Scored {
        final String email;final double score;
        Scored(String email,double score){this.email=email;this.score=score;}
    }

    /** 0 means no match. Higher is a better match. */
    static int score(String token,String email){
        if(token.isEmpty()||email==null||email.indexOf('@')<=0)return 0;
        String local=email.substring(0,email.indexOf('@'));
        if(email.startsWith(token))return 1000;
        if(token.indexOf('@')<0&&local.startsWith(token))return 950;
        List<String> parts=parts(token);
        List<String> segs=segments(email);
        if(!parts.isEmpty()&&parts.size()<=segs.size()){
            boolean ok=true;
            for(int i=0;i<parts.size();i++)if(!segs.get(i).startsWith(parts.get(i))){ok=false;break;}
            if(ok)return 900;
        }
        String compact=compact(token);
        if(compact.length()>=2){
            String localInitials=initials(local);
            if(localInitials.startsWith(compact))return 850;
            if(local.length()>0&&local.charAt(0)==compact.charAt(0)&&isSubsequence(compact,local))return 720;
        }
        return 0;
    }

    private static List<String> parts(String token){
        List<String> out=new ArrayList<>();StringBuilder b=new StringBuilder();
        for(int i=0;i<token.length();i++){
            char c=token.charAt(i);
            if(c=='.'||c=='_'||c=='+'||c=='-'||c=='@'){if(b.length()>0){out.add(b.toString());b.setLength(0);}}
            else b.append(c);
        }
        if(b.length()>0)out.add(b.toString());
        return out;
    }

    /** Local-part segments followed by domain labels, in typing order. */
    private static List<String> segments(String email){
        List<String> out=new ArrayList<>();
        int at=email.indexOf('@');
        addSegments(email.substring(0,at),out);
        addSegments(email.substring(at+1),out);
        return out;
    }

    private static void addSegments(String text,List<String> out){
        StringBuilder b=new StringBuilder();
        for(int i=0;i<text.length();i++){
            char c=text.charAt(i);
            if(c=='.'||c=='_'||c=='+'||c=='-'){if(b.length()>0){out.add(b.toString());b.setLength(0);}}
            else b.append(c);
        }
        if(b.length()>0)out.add(b.toString());
    }

    private static String initials(String local){
        StringBuilder out=new StringBuilder();
        for(String part:parts(local))if(!part.isEmpty())out.append(part.charAt(0));
        return out.toString();
    }

    private static String compact(String token){
        StringBuilder out=new StringBuilder();
        for(int i=0;i<token.length();i++){
            char c=token.charAt(i);
            if(Character.isLetterOrDigit(c))out.append(c);
        }
        return out.toString();
    }

    private static boolean isSubsequence(String needle,String haystack){
        int i=0;
        for(int j=0;j<haystack.length()&&i<needle.length();j++)if(haystack.charAt(j)==needle.charAt(i))i++;
        return i==needle.length();
    }

    synchronized String encode(){
        StringBuilder out=new StringBuilder();
        for(Map.Entry<String,Integer> e:counts.entrySet()){
            if(out.length()>0)out.append('\n');out.append(e.getValue()).append('\t').append(e.getKey());
        }
        return out.toString();
    }

    static EmailBook decode(String data){
        EmailBook book=new EmailBook();
        if(data==null||data.isEmpty())return book;
        for(String line:data.split("\n")){
            int tab=line.indexOf('\t');
            if(tab<=0)continue;
            int count;
            try{count=Integer.parseInt(line.substring(0,tab));}catch(NumberFormatException e){continue;}
            String email=normalizeEmail(line.substring(tab+1));
            if(email==null)continue;
            if(book.counts.size()<MAX_ENTRIES||book.counts.containsKey(email))book.counts.put(email,Math.max(1,count));
        }
        return book;
    }
}
