// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;
import java.util.Arrays;
public final class KeyAlternativesTest {
    static void require(boolean ok){if(!ok)throw new AssertionError();}
    public static void main(String[] args){
        require(Arrays.equals(KeyAlternatives.options("ا",null),new String[]{"آ"}));
        for(String k:new String[]{"ا","و","ک","۰","n","c","s","ض","ف"}){
            String[] alt=KeyAlternatives.options(k,("ض".equals(k)||"ف".equals(k))?"۱":null);
            require(alt.length==1&&!KeyAlternatives.popup(k,alt.length));
        }
        require(KeyAlternatives.options("ب",null).length==0);
        require(KeyAlternatives.popup("ی",KeyAlternatives.options("ی",null).length));
        require(KeyAlternatives.popup("a",KeyAlternatives.options("a","1").length));
        require(KeyAlternatives.options(".",null).length>=18&&KeyAlternatives.popup(".",18));
        require(KeyAlternatives.period(false)[0].equals("؟"));
        require(KeyAlternatives.period(true)[0].equals("?"));
        require(KeyAlternatives.defaultPeriod(".")&&!KeyAlternatives.defaultPeriod("ا"));
        require(KeyAlternatives.popup(".",1));
        AlternativeGrid below=AlternativeGrid.create(393,210,35,2,48,7,1f);
        require(below.y>48&&below.y+below.height<=210);
        require(below.cellH>=40);
        AlternativeGrid above=AlternativeGrid.create(393,250,210,195,240,18,1f);
        require(above.y+above.height<195&&above.rows==2);
        System.out.println("PASS single alternative policy, Persian Alef, digit holds, multiple-choice popup, top-row and period geometry.");
    }
}

