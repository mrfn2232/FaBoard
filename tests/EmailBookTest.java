// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;

import java.util.*;

public final class EmailBookTest {
    private static void check(boolean ok,String what){if(!ok)throw new AssertionError(what);}
    public static void main(String[] args){
        EmailBook book=new EmailBook();
        check(EmailBook.normalizeEmail(" Mohammad.Reza@Gmail.com ").equals("mohammad.reza@gmail.com"),"normalize");
        check(EmailBook.normalizeEmail("not-an-email")==null,"reject invalid");
        check(book.learn("Mohammad.Reza@Gmail.com"),"learn");
        check(book.learn("m.r@gmail.com"),"learn short");
        check(book.learn("sara.ahmadi@yahoo.com"),"learn third");
        check(book.learn("info@parsvoice.ir"),"learn info");

        // Initials match: "m.r" must complete the address (entry #133).
        List<String> initials=book.suggest("m.r",false,3);
        check(initials.contains("mohammad.reza@gmail.com"),"initials find long: "+initials);
        check(initials.contains("m.r@gmail.com"),"initials find short: "+initials);
        check(!initials.contains("sara.ahmadi@yahoo.com"),"no false initials: "+initials);
        check(initials.get(0).equals("m.r@gmail.com"),"exact prefix ranks first: "+initials);

        // In a dedicated email field a short token like "m." or "s" is enough.
        check(book.suggest("m.",true,3).contains("mohammad.reza@gmail.com"),"email field initials");
        check(book.suggest("s.a",true,3).contains("sara.ahmadi@yahoo.com"),"email field initials 2");
        check(book.suggest("m.r",false,3).size()==2,"limit respected "+book.suggest("m.r",false,3));

        // Full-prefix match.
        check(book.suggest("mohammad",false,3).get(0).equals("mohammad.reza@gmail.com"),"prefix match");
        check(book.suggest("mohammad.r",true,3).get(0).equals("mohammad.reza@gmail.com"),"long prefix");

        // Typing continues into the domain after '@'.
        check(book.suggest("m.r@g",true,3).contains("m.r@gmail.com"),"domain prefix");
        check(book.suggest("m.r@",true,3).size()==2,"at sign");
        check(book.suggest("z.q",true,3).isEmpty(),"no match");
        check(book.suggest("m.r",false,3).isEmpty()==false,"plain field valid");
        check(book.suggest("m",false,3).isEmpty(),"single letter does not interrupt typing in plain fields");

        check(EmailBook.trailingToken("send it to m.r").equals("m.r"),"trailing token");
        check("mohammad.reza@gmail.com".equals(EmailBook.trailingEmail("mail: Mohammad.Reza@Gmail.com")),"trailing email");
        check(EmailBook.trailingEmail("hello world")==null,"no email");
        check(EmailBook.trailingToken(new StringBuilder("a@b.").append("x".repeat(120)).toString()).length()==72,"token cap");

        // Import (manual paste or text file) and ordering by use.
        EmailBook imported=new EmailBook();
        int added=imported.importText("ali@example.com, ali@example.com\nreza@test.org; bad@@x");
        check(added==2,"import unique count "+added);
        for(int i=0;i<5;i++)imported.learn("reza@test.org");
        check(imported.list().get(0).equals("reza@test.org"),"most used first");
        check(imported.size()==2,"size");
        check(imported.remove("ali@example.com"),"remove");
        check(imported.size()==1,"after remove");
        imported.clear();check(imported.size()==0,"clear");

        // Persistence round-trip.
        EmailBook decoded=EmailBook.decode(book.encode());
        check(decoded.size()==book.size(),"encode/decode size");
        check(decoded.suggest("m.r",false,3).contains("mohammad.reza@gmail.com"),"decoded suggestion");
        System.out.println("EmailBookTest PASS");
    }
}
