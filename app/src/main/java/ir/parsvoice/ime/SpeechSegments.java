// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;
/** Bounded PCM buffering for optional phrase-level language identification. */
final class SpeechSegments {
    static final int MAX=16000*10, MIN_SPEECH=16000/4, PAUSE=16000*3/5;
    private final short[] pcm=new short[MAX];
    private int size,voiced,quiet;
    boolean append(short[] data,int n){
        if(n<1||n>data.length||n>MAX-size)throw new IllegalArgumentException();
        long power=0;for(int i=0;i<n;i++){long v=data[i];power+=v*v;}
        boolean speech=power/n>180L*180L;
        if(speech){voiced+=n;quiet=0;}else quiet+=n;
        // Skip long leading silence; keep up to one chunk of pre-roll.
        if(voiced==0&&!speech){size=0;}
        System.arraycopy(data,0,pcm,size,n);size+=n;
        return size>=MAX-3200||(voiced>=MIN_SPEECH&&quiet>=PAUSE);
    }
    boolean hasSpeech(){return voiced>=MIN_SPEECH;}
    short[] take(){
        short[] result=hasSpeech()?java.util.Arrays.copyOf(pcm,size):new short[0];
        java.util.Arrays.fill(pcm,0,size,(short)0);size=voiced=quiet=0;return result;
    }
}
