// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;

/** Geometry for the native long-press symbol panel; coordinates in physical pixels. */
final class AlternativeGrid {
    final int x,y,width,height,columns,rows,pad,cellW,cellH,count;
    private AlternativeGrid(int x,int y,int width,int height,int columns,int rows,int pad,int cellW,int cellH,int count){
        this.x=x;this.y=y;this.width=width;this.height=height;this.columns=columns;this.rows=rows;this.pad=pad;this.cellW=cellW;this.cellH=cellH;this.count=count;
    }
    static AlternativeGrid create(int boardW,int boardH,int anchorCenter,int anchorTop,int itemCount,float density){
        return create(boardW,boardH,anchorCenter,anchorTop,anchorTop,itemCount,density);
    }
    static AlternativeGrid create(int boardW,int boardH,int anchorCenter,int anchorTop,int anchorBottom,int itemCount,float density){
        if(boardW<=0||boardH<=0||itemCount<=0)throw new IllegalArgumentException("Invalid popup size");
        int margin=Math.max(1,Math.round(5*density)),pad=Math.max(1,Math.round(5*density)),gap=Math.max(1,Math.round(5*density));
        int avail=Math.max(1,boardW-2*margin-2*pad);
        int cols=Math.min(itemCount,Math.max(1,Math.min(9,avail/Math.max(1,Math.round(39*density)))));
        int rows=(itemCount+cols-1)/cols;
        int cellW=Math.max(1,Math.min(Math.round(49*density),avail/cols));
        int spaceAbove=Math.max(0,anchorTop-gap-margin-2*pad);
        int spaceBelow=Math.max(0,boardH-anchorBottom-gap-margin-2*pad);
        int desired=Math.round(46*density);
        // Top-row alternatives appear below if a full-size panel cannot fit above.
        boolean below=spaceAbove<desired*rows&&spaceBelow>spaceAbove;
        int room=below?spaceBelow:spaceAbove;
        int cellH=Math.max(1,Math.min(desired,Math.max(1,room)/rows));
        int w=cols*cellW+2*pad,h=rows*cellH+2*pad;
        int left=Math.max(margin,Math.min(anchorCenter-w/2,boardW-margin-w));
        int top=Math.max(margin,Math.min(below?anchorBottom+gap:anchorTop-gap-h,boardH-margin-h));
        return new AlternativeGrid(left,top,w,h,cols,rows,pad,cellW,cellH,itemCount);
    }
    int indexAt(float px,float py){
        float lx=px-x-pad,ly=py-y-pad;
        if(lx<0||ly<0||lx>=columns*cellW||ly>=rows*cellH)return -1;
        int i=(int)(ly/cellH)*columns+(int)(lx/cellW);return i<count?i:-1;
    }
    int cellLeft(int i){return pad+(i%columns)*cellW;}
    int cellTop(int i){return pad+(i/columns)*cellH;}
}
