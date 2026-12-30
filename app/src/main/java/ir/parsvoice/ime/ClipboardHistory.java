// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;
import java.util.*;
import java.util.regex.Pattern;

/** In-memory only, bounded, short-lived history. Opt-in; conservative filtering. */
final class ClipboardHistory {
    static final long TTL=15*60*1000L;
    private static final int MAX=10;
    static final Pattern SENSITIVE=Pattern.compile("(?iu)(?:password|passcode|otp|verification code|one.time|رمز|کد تایید|کد تأیید|کد یکبار|کد یک‌بار|کارت بانکی|شبا|[\\p{Nd}][\\p{Nd} .+()-]{3,})");
    private final LinkedHashMap<String,Long> clips=new LinkedHashMap<>();
    static boolean safe(String value){
        return value!=null&&value.length()>=2&&value.length()<=1000&&!SENSITIVE.matcher(value).find()
            &&value.codePoints().anyMatch(Character::isLetter);
    }
    void remember(String value,long now){
        purge(now);if(!safe(value))return;clips.remove(value);clips.put(value,now);
        while(clips.size()>MAX)clips.remove(clips.keySet().iterator().next());
    }
    List<String> list(long now){purge(now);List<String> list=new ArrayList<>(clips.keySet());Collections.reverse(list);return list;}
    void remove(String value){clips.remove(value);}
    void clear(){clips.clear();}
    private void purge(long now){clips.entrySet().removeIf(e->now-e.getValue()>=TTL||now<e.getValue());}
}
