// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;

public final class OtpTextTest {
    private static void eq(String got,String want,String what){if(want==null?got!=null:!want.equals(got))throw new AssertionError(what+": got "+got+" want "+want);}
    public static void main(String[] args){
        eq(OtpText.extract("123456"),"123456","whole digits");
        eq(OtpText.extract(" 123-456 "),"123456","dashed");
        eq(OtpText.extract("کد تایید شما: 83721 است"),"83721","persian keyword");
        eq(OtpText.extract("رمز یکبار مصرف 4421"),"4421","persian otp");
        eq(OtpText.extract("Your verification code is 482913."),"482913","english keyword");
        eq(OtpText.extract("OTP: A7B9C2"),null,"mixed letters not in keyword pattern");
        eq(OtpText.extract("hello 123456 world"),null,"code buried in text without keyword");
        eq(OtpText.extract(""),null,"empty");
        eq(OtpText.extract(null),null,"null");
        eq(OtpText.extract("12"),null,"too short");
        System.out.println("OtpTextTest PASS");
    }
}
