// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;

final class KeyboardPrefs {
    static SharedPreferences of(Context c){return c.getSharedPreferences("prefs",Context.MODE_PRIVATE);}
    static boolean flag(Context c,String key,boolean fallback){return of(c).getBoolean(key,fallback);}
    static int value(Context c,String key,int fallback){return of(c).getInt(key,fallback);}
    static final class Palette {
        final int canvas,key,action,accent,accentText,ink,muted,border,pressed,trail,error,chip;
        Palette(int... v){canvas=v[0];key=v[1];action=v[2];accent=v[3];accentText=v[4];ink=v[5];muted=v[6];border=v[7];pressed=v[8];trail=v[9];error=v[10];chip=v[11];}
    }
    static Palette palette(Context c){
        String theme=of(c).getString("theme","auto"),color=of(c).getString("color","green");
        boolean dark="dark".equals(theme)||("auto".equals(theme)&&(c.getResources().getConfiguration().uiMode&Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES);
        if("black".equals(color))return new Palette(0xff101114,0xff242529,0xff35373c,0xffe0e3ea,0xff1a1b20,0xfff5f6fa,0xffa5a8b1,0xff41434a,0xff5b5d66,0xffd7dce6,0xfff3a49c,0xff1a1b1f);
        if("white".equals(color))return new Palette(0xffedf0f4,0xffffffff,0xffdce1e8,0xff343b4b,0xffffffff,0xff232935,0xff667181,0xffcbd1d9,0xffc3cbd6,0xff43526a,0xffac322b,0xfff9fafc);
        if("blue".equals(color)){
            if(dark)return new Palette(0xff101d31,0xff22344b,0xff304766,0xff95c4ff,0xff102940,0xfff0f6ff,0xffa9c3e0,0xff405a78,0xff4d7197,0xffacd7ff,0xfff8aa9f,0xff182a41);
            return new Palette(0xffe5eefb,0xfffbfdff,0xffd1e2fa,0xff255da7,0xffffffff,0xff203751,0xff567293,0xffc4d6ee,0xffafcef2,0xff327dcb,0xffa7312a,0xfff1f6ff);
        }
        if(dark)return new Palette(0xff172622,0xff293d37,0xff344e45,0xff9cdabe,0xff10362b,0xfff0f8f4,0xff9eb7aa,0xff3b5048,0xff507969,0xffa7eacb,0xfff4a49a,0xff203630);
        return new Palette(0xffe5efea,0xfffbfdfb,0xffd0e2d8,0xff16735e,0xffffffff,0xff18332c,0xff56756a,0xffc6d9ce,0xffb0d9c4,0xff24876d,0xffa7312a,0xfff1f7f3);
    }
}
