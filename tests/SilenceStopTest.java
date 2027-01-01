package ir.parsvoice.ime;
import java.util.Arrays;
final class SilenceStopTest {
    static void check(boolean v,String m){if(!v)throw new AssertionError(m);}
    public static void main(String[] args){
        short[] quiet=new short[16000],loud=new short[16000];Arrays.fill(loud,(short)1000);
        SilenceStop s=new SilenceStop(5);
        for(int i=0;i<4;i++)check(!s.observe(quiet,quiet.length),"premature stop");
        check(!s.observe(loud,loud.length),"speech resets timer");
        for(int i=0;i<4;i++)check(!s.observe(quiet,quiet.length),"quiet after reset");
        check(s.observe(quiet,quiet.length),"stop at five seconds");
        SilenceStop off=new SilenceStop(0);
        for(int i=0;i<40;i++)check(!off.observe(quiet,quiet.length),"manual mode");
        check(!SilenceStop.validSeconds(3)&&SilenceStop.validSeconds(30),"options");
        System.out.println("PASS silence stop");
    }
}
