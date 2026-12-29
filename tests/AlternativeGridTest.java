// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;

/** Position, hit-testing and responsive-layout tests for the native diacritics popup. */
public final class AlternativeGridTest {
    private static void check(boolean ok,String what){if(!ok)throw new AssertionError(what);}
    private static void test(int w,int h,int anchorX,int anchorTop,float density,int n){
        AlternativeGrid g=AlternativeGrid.create(w,h,anchorX,anchorTop,n,density);
        check(g.x>=0&&g.y>=0&&g.x+g.width<=w&&g.y+g.height<=h,"inside keyboard");
        check(g.y+g.height<anchorTop,"above pressed key");
        for(int i=0;i<n;i++){
            float x=g.x+g.cellLeft(i)+g.cellW/2f,y=g.y+g.cellTop(i)+g.cellH/2f;
            check(g.indexAt(x,y)==i,"hit cell "+i+" expected "+i);
        }
        check(g.indexAt(g.x-1,g.y)==-1,"outside the panel");
        check(g.indexAt(anchorX,anchorTop+4)==-1,"original key does not select a symbol");
        if(g.rows*g.columns>n){int i=n;check(g.indexAt(g.x+g.cellLeft(i)+g.cellW/2f,g.y+g.cellTop(i)+g.cellH/2f)==-1,"unused cell");}
        System.out.printf("%d x %d, dpi %.1f: %d cols / %d rows, cell %d x %d, anchor %d,%d : PASS%n",w,h,density,g.columns,g.rows,g.cellW,g.cellH,anchorX,anchorTop);
    }
    public static void main(String[] args){
        test(1080,700,850,575,2.75f,18);
        test(393,248,320,199,1f,18);
        test(268,248,215,199,1f,18);
        test(360,196,290,150,1f,18);
        test(720,200,570,160,1f,18);
        test(393,248,15,199,1f,18);
        test(393,248,385,199,1f,18);
    }
}
