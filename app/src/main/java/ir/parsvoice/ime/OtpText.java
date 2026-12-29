// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;

import java.util.regex.*;

/** Recognizes a one-time code in text that MySMS copied to the clipboard or sent to the keyboard. */
final class OtpText {
    private static final Pattern WHOLE_CODE=Pattern.compile("^\\s*([0-9]{4,8}|[A-Z0-9]{5,8}|[0-9]{3}[- ][0-9]{3,4})\\s*$");
    private static final Pattern KEYWORD_CODE=Pattern.compile(
        "(?:کد|رمز|code|otp|passcode|verification|auth)\\s*(?:یک[\\s\\u200c]*بار[\\s\\u200c]*مصرف)?[^0-9\\n]{0,24}?([0-9]{4,8}|[0-9]{3}[- ][0-9]{3,4})",
        Pattern.CASE_INSENSITIVE);

    static String extract(String text){
        if(text==null)return null;
        String s=text.trim();
        if(s.isEmpty()||s.length()>4000)return null;
        Matcher whole=WHOLE_CODE.matcher(s);
        if(whole.matches()){
            String code=whole.group(1).replace("-","").replace(" ","");
            if(code.length()>=4&&code.length()<=8&&(hasDigit(code)))return code;
        }
        Matcher m=KEYWORD_CODE.matcher(s);
        while(m.find()){
            String code=m.group(1).replace("-","").replace(" ","");
            if(code.length()>=4&&code.length()<=8&&hasDigit(code))return code;
        }
        return null;
    }

    private static boolean hasDigit(String s){
        for(int i=0;i<s.length();i++)if(Character.isDigit(s.charAt(i)))return true;
        return false;
    }
}
