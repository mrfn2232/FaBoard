// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.os.Handler;
import android.os.SystemClock;
import android.view.KeyEvent;

/** Audio focus and a conservative media-button fallback for visible, user-started dictation. */
final class DictationAudio {
    private final AudioManager audio;
    private final Handler main;
    private final Runnable interrupted;
    private final DictationAudioPolicy policy;
    private AudioFocusRequest request;
    private int generation;
    private final Runnable verify=()->checkPlayback();

    DictationAudio(Context context,Handler handler,Runnable onInterrupted){
        audio=(AudioManager)context.getSystemService(Context.AUDIO_SERVICE);
        main=handler;interrupted=onInterrupted;
        policy=new DictationAudioPolicy(new DictationAudioPolicy.Port(){
            public boolean normalAudioMode(){
                try{return audio!=null&&audio.getMode()==AudioManager.MODE_NORMAL;}catch(RuntimeException failure){return false;}
            }
            public boolean musicActive(){
                try{return audio!=null&&audio.isMusicActive();}catch(RuntimeException failure){return false;}
            }
            public boolean requestFocus(){return acquireFocus();}
            public void abandonFocus(){releaseFocus();}
            public void pauseMedia(){
                try{
                    // Explicit PAUSE, not PLAY_PAUSE, so already paused media is never started.
                    long start=SystemClock.uptimeMillis();
                    audio.dispatchMediaKeyEvent(new KeyEvent(start,start,KeyEvent.ACTION_DOWN,KeyEvent.KEYCODE_MEDIA_PAUSE,0));
                    audio.dispatchMediaKeyEvent(new KeyEvent(start,SystemClock.uptimeMillis(),KeyEvent.ACTION_UP,KeyEvent.KEYCODE_MEDIA_PAUSE,0));
                }catch(RuntimeException denied){/* Dictation remains available. */}
            }
        });
    }
    void begin(boolean enabled){
        end();
        if(policy.begin(enabled))main.postDelayed(verify,350);
    }
    private void checkPlayback(){policy.checkPlayback();}
    void stopChecking(){main.removeCallbacks(verify);}
    void end(){
        generation++;
        main.removeCallbacks(verify);
        policy.end();
    }
    private boolean acquireFocus(){
        if(audio==null)return false;
        final int ticket=generation;
        try{
            AudioFocusRequest candidate=new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
                .setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANT)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
                .setAcceptsDelayedFocusGain(false)
                .setOnAudioFocusChangeListener(change->{
                    if(ticket!=generation||!policy.hasFocus())return;
                    if(change==AudioManager.AUDIOFOCUS_LOSS||change==AudioManager.AUDIOFOCUS_LOSS_TRANSIENT||
                            change==AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK){
                        // A higher-priority request (e.g. a call) must not trigger a new media pause.
                        end();interrupted.run();
                    }
                },main).build();
            if(audio.requestAudioFocus(candidate)==AudioManager.AUDIOFOCUS_REQUEST_GRANTED){request=candidate;return true;}
            // Release the failed request object/listener without claiming focus.
            try{audio.abandonAudioFocusRequest(candidate);}catch(RuntimeException ignored){}
        }catch(RuntimeException denied){/* New Android versions may reject focus while an IME is showing. */}
        return false;
    }
    private void releaseFocus(){
        AudioFocusRequest previous=request;request=null;
        if(previous!=null)try{audio.abandonAudioFocusRequest(previous);}catch(RuntimeException ignored){}
    }
}
