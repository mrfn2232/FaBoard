// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;

import java.util.LinkedHashSet;
import java.util.Arrays;
/** Key policy shared by touch and accessible long presses. */
final class KeyAlternatives {
    static boolean popup(String key,int count){return count>1||(".".equals(key)&&count>0);}
    static String[] options(String key,String hint){
        LinkedHashSet<String> values=new LinkedHashSet<>();
        if(hint!=null&&!hint.isEmpty())values.add(hint);
        String more=extra(key);
        if(!more.isEmpty())values.addAll(Arrays.asList(more.split(" ")));
        return values.toArray(new String[0]);
    }
    static String[] period(boolean english){
        String[] options=options(".",null);
        if(english){options[0]="?";options[1]="؟";}
        return options;
    }
    static boolean defaultPeriod(String key){return ".".equals(key);}
    static String extra(String c){
        switch(c){
            case "ا":return "آ";
            case "ی":return "ئ ي ى";
            case "ه":return "ة هٔ ۀ";
            case "و":return "ؤ";
            case "ک":return "ك";
            case "a":return "á à ä â ã å æ";
            case "e":return "é è ë ê";
            case "i":return "í ì ï î";
            case "o":return "ó ò ö ô õ ø œ";
            case "u":return "ú ù ü û";
            case "n":return "ñ";
            case "c":return "ç";
            case "s":return "ß";
            case ".":return "؟ ? ! ، ؛ : - … َ ِ ُ ّ ْ ً ٍ ٌ ٰ ٓ ٔ ٕ ٫";
            case ",":return "; :";
            case "،":return "؛ :";
            case "0":case "۰":return "°";
            default:return "";
        }
    }
}

