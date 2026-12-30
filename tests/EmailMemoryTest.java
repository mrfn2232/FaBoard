// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;

public final class EmailMemoryTest {
    static void check(boolean condition){if(!condition)throw new AssertionError();}
    public static void main(String[] args){
        EmailMemory memory=new EmailMemory();
        check(!memory.remember("a@b"));
        check(!memory.remember("@example.com"));
        check(!memory.remember("a@-example.com"));
        check(!memory.remember("a..b@example.com"));
        check(memory.remember("mary@example.org"));
        check(memory.remember("marie+work@example.com."));
        check(!memory.remember("mary@example.org"));
        check(memory.suggest("m").isEmpty());
        check(memory.suggest("MA").size()==2);
        check(memory.suggest("mary@").get(0).equals("mary@example.org"));
        check(EmailMemory.tail("تماس mary@example.org").equals("mary@example.org"));
        check(EmailMemory.tail("mary@example.org ").isEmpty());
        check(EmailMemory.decode(memory.encode()).suggest("ma").equals(memory.suggest("ma")));
        check(EmailMemory.tail("mary@example.org\n").isEmpty());
        EmailMemory.Draft draft=new EmailMemory.Draft();
        draft.observe("m.r.user@example.com");
        check(draft.finish("").equals("m.r.user@example.com"));
        check(draft.finish(null).isEmpty());
        draft.observe("mary@example.org");draft.observe("mary@example.");
        check(draft.finish("").isEmpty());
        draft.observe("mary@example.org");draft.clear();
        check(draft.finish("").isEmpty());
        draft.observe("mary@example.org");check(draft.finish("mary@example.net").equals("mary@example.net"));
        memory.remember("m.r.user@example.com");check(memory.suggest("m.").contains("m.r.user@example.com"));
        memory.clear();check(memory.suggest("ma").isEmpty());
        for(int i=0;i<110;i++)memory.remember("user"+i+"@example.org");
        check(memory.encode().split("\n").length==100);
        System.out.println("PASS valid addresses, two-character matching, case-insensitivity, serialization, clearing and bound.");
    }
}
