// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

final class Ui {
    static final int BG=0xfff4f6f5, INK=0xff172b27, GREEN=0xff147a68, SUB=0xff58706b,
        WHITE=Color.WHITE, SOFT=0xffe5efea, RED=0xffbd422f, BORDER=0xffd5e0dc;
    static int dp(Context c,float n){return Math.round(n*c.getResources().getDisplayMetrics().density);}
    static GradientDrawable bg(int color,float radius,Context c) {
        GradientDrawable d=new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(c,radius)); return d;
    }
    static TextView text(Context c,String value,int size,int color,boolean bold) {
        TextView t=new TextView(c);t.setText(value);t.setTextSize(TypedValue.COMPLEX_UNIT_SP,size);
        t.setTextColor(color);t.setGravity(Gravity.CENTER_VERTICAL);
        t.setTypeface(Typeface.DEFAULT,bold?Typeface.BOLD:Typeface.NORMAL);return t;
    }
    static TextView button(Context c,String value,int color,int textColor,Runnable run) {
        TextView t=text(c,value,14,textColor,true);
        t.setGravity(Gravity.CENTER); t.setBackground(bg(color,12,c));
        t.setPadding(dp(c,8),dp(c,5),dp(c,8),dp(c,5));t.setClickable(true);t.setFocusable(true);
        t.setOnClickListener(v->run.run()); return t;
    }
    static LinearLayout column(Context c){LinearLayout l=new LinearLayout(c);l.setOrientation(LinearLayout.VERTICAL);return l;}
    static LinearLayout row(Context c){LinearLayout l=new LinearLayout(c);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);l.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);return l;}
    static void add(LinearLayout parent,View v,int height,int top) {
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,height<0?height:dp(parent.getContext(),height));
        lp.topMargin=dp(parent.getContext(),top);parent.addView(v,lp);
    }
    static void weight(LinearLayout parent,View v,float weight,int height,int gap) {
        Context c=parent.getContext(); LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(c,height),weight);
        lp.leftMargin=dp(c,gap);lp.rightMargin=dp(c,gap);parent.addView(v,lp);
    }
}
