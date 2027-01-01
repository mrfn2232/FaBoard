package ir.parsvoice.ime;
public final class FastTouchTest {
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    public static void main(String[] args){
        FastTouch t=new FastTouch();int registered=0;
        // A second finger arrives before the first finger has lifted. A late release
        // of the old finger must never cancel or double-commit the new owner's key.
        for(int i=0;i<1000;i++){
            int old=2*i,newer=old+1;t.begin(old);check(t.owns(old),"first");registered++;
            t.clear();t.begin(newer);check(!t.owns(old),"stale up");check(t.owns(newer),"new finger owns");registered++;t.clear();check(!t.owns(newer),"released");
        }
        check(registered==2000,"rollover count");
        float u=40;for(int dx=-20;dx<=20;dx++)for(int dy=-20;dy<=20;dy++)check(!FastTouch.spaceDrag(dx,dy,u),"normal jitter");
        check(!FastTouch.spaceDrag(8,40,u),"vertical drift");check(!FastTouch.spaceDrag(31,35,u),"diagonal drift");
        check(FastTouch.spaceDrag(35,0,u),"right cursor movement");check(FastTouch.spaceDrag(-39,5,u),"left cursor movement");
        check(FastTouch.glideRelease(25,0,u,true),"fast two-key swipe");
        check(!FastTouch.glideRelease(25,0,u,false),"same key is still a tap");
        check(!FastTouch.glideRelease(5,5,u,true),"small adjacent-key jitter");
        System.out.println("FastTouchTest PASS: 2000 rollover taps; space jitter and intentional horizontal drag");
    }
}
