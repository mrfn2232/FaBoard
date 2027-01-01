// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;

import java.util.*;
import java.util.regex.*;

/** Bounded address-only memory. Never stores surrounding text. */
final class EmailMemory {
    private static final int LIMIT=100;
    private static final Pattern TOKEN=Pattern.compile("[A-Za-z0-9.!#$%&'*+/=?^_`{|}~@-]+\\z");
    private static final Pattern EMAIL=Pattern.compile("[A-Za-z0-9!#$%&'*+/=?^_`{|}~-]+(?:\\.[A-Za-z0-9!#$%&'*+/=?^_`{|}~-]+)*@[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?(?:\\.[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?)*\\.[A-Za-z]{2,63}");
    private final LinkedHashSet<String> addresses=new LinkedHashSet<>();
    static String tail(CharSequence text){if(text==null)return "";Matcher m=TOKEN.matcher(text);return m.find()?m.group():"";}
    static boolean isAddress(String value){return value!=null&&value.length()<=254&&value.indexOf('@')<=64&&EMAIL.matcher(value).matches();}
    static String completed(String value){
        if(value==null)return "";
        while(value.endsWith(".")||value.endsWith("!")||value.endsWith("?"))value=value.substring(0,value.length()-1);
        return isAddress(value)?value:"";
    }
    /** Last complete manually entered token, held only in RAM until a field boundary. */
    static final class Draft {
        private String candidate="";
        void observe(String tail){if(tail!=null)candidate=completed(tail);}
        String finish(String tail){
            String result=tail==null||tail.isEmpty()?candidate:completed(tail);
            clear();return result;
        }
        void clear(){candidate="";}
    }
    boolean remember(String value){
        String address=completed(value);if(address.isEmpty())return false;
        if(addresses.contains(address))return false;
        addresses.add(address);while(addresses.size()>LIMIT)addresses.remove(addresses.iterator().next());return true;
    }
    List<String> suggest(String prefix){
        if(prefix==null||prefix.length()<2)return Collections.emptyList();
        String normalized=prefix.toLowerCase(Locale.ROOT);
        ArrayList<String> out=new ArrayList<>(),all=new ArrayList<>(addresses);
        for(int i=all.size()-1;i>=0&&out.size()<3;i--){String address=all.get(i);if(address.toLowerCase(Locale.ROOT).startsWith(normalized)&&!address.equals(prefix))out.add(address);}
        return out;
    }
    List<LearnedEntry> entries(){ArrayList<LearnedEntry> out=new ArrayList<>();for(String address:addresses)out.add(new LearnedEntry(address,address,"",0));return out;}
    int deleteEntries(Set<String> ids){int before=addresses.size();addresses.removeAll(ids);return before-addresses.size();}
    int size(){return addresses.size();}
    String encode(){return String.join("\n",addresses);}
    static EmailMemory decode(String text){EmailMemory memory=new EmailMemory();for(String value:text.split("\n"))memory.remember(value);return memory;}
    void clear(){addresses.clear();}
}
