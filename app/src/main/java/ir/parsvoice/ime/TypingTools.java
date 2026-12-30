// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;

import java.util.Locale;
import java.util.regex.*;

/** Stateless, offline suggestions. Never persists identifiers. */
final class TypingTools {
    private static final String EN="qwertyuiopasdfghjklzxcvbnm";
    private static final String FA="ضصثقفغعهخحشسیبلاتنمظطزرذدپ";
    static String otherLayout(String value,boolean english){
        if(value==null||value.length()<2||value.length()>40)return "";
        String from=english?EN:FA,to=english?FA:EN;
        StringBuilder out=new StringBuilder();
        for(char c:value.toLowerCase(Locale.ROOT).toCharArray()){
            int i=from.indexOf(c);if(i<0)return "";out.append(to.charAt(i));
        }
        return out.toString();
    }
    private static final Pattern ID=Pattern.compile("(?:^|[^\\p{L}\\p{N}+])((?:IR|ir|\\+98)?[0-9۰-۹٠-٩]{10,26})$");
    static String identifierTail(String before){
        if(before==null)return "";Matcher m=ID.matcher(before);return m.find()?m.group(1):"";
    }
    static String formatIdentifier(String token){
        if(token==null||token.isEmpty())return "";
        StringBuilder b=new StringBuilder();
        for(char c:token.toCharArray()){
            int n=Character.digit(c,10);
            if(n>=0)b.append(n);else b.append(c);
        }
        String t=b.toString();
        if(t.matches("(?i)IR[0-9]{24}"))return "IR"+group(t.substring(2),4," ");
        if(t.matches("[0-9]{16}"))return group(t,4,"-");
        if(t.matches("09[0-9]{9}"))return t.substring(0,4)+" "+t.substring(4,7)+" "+t.substring(7);
        if(t.matches("\\+989[0-9]{9}"))return "+98 "+t.substring(3,6)+" "+t.substring(6,9)+" "+t.substring(9);
        return "";
    }
    private static String group(String s,int size,String delimiter){
        StringBuilder out=new StringBuilder();
        for(int i=0;i<s.length();i+=size){if(i>0)out.append(delimiter);out.append(s,i,Math.min(i+size,s.length()));}
        return out.toString();
    }
}
