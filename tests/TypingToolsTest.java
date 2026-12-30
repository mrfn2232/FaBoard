// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;
public final class TypingToolsTest {
    public static void main(String[] args){
        if(!TypingTools.otherLayout("sghl",true).equals("سلام"))throw new AssertionError("layout");
        if(!TypingTools.otherLayout("سلام",false).equals("sghl"))throw new AssertionError("reverse");
        if(!TypingTools.formatIdentifier("۰۹۱۲۱۲۳۴۵۶۷").equals("0912 123 4567"))throw new AssertionError("phone");
        if(!TypingTools.formatIdentifier("1234567890123456").equals("1234-5678-9012-3456"))throw new AssertionError("card");
        if(!TypingTools.formatIdentifier("IR123456789012345678901234").equals("IR1234 5678 9012 3456 7890 1234"))throw new AssertionError("iban");
        if(!TypingTools.identifierTail("word 1234567890123456").equals("1234567890123456"))throw new AssertionError("suffix");
        System.out.println("Typing tools passed");
    }
}
