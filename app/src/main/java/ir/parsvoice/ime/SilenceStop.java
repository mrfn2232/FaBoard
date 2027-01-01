// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;

/** Opt-in, sample-count based quiet timer. No wall-clock jitter or stored audio. */
final class SilenceStop {
    static boolean validSeconds(int seconds){return seconds==0||seconds==5||seconds==8||seconds==15||seconds==30;}
    private final long limit;
    private long quiet;
    SilenceStop(int seconds){limit=validSeconds(seconds)?seconds*16000L:0;}
    boolean observe(short[] pcm,int count){
        if(limit==0||count<=0||count>pcm.length)return false;
        long power=0;for(int i=0;i<count;i++){long s=pcm[i];power+=s*s;}
        if(power/count>180L*180L)quiet=0;else quiet+=count;
        return quiet>=limit;
    }
}
