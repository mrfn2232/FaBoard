// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;

/** User-initiated, temporary interruption of media. Never changes stream volume. */
final class DictationAudioPolicy {
    interface Port {
        boolean normalAudioMode();
        boolean musicActive();
        boolean requestFocus();
        void abandonFocus();
        void pauseMedia();
    }
    private final Port port;
    private boolean active,focus,wasPlaying,pauseSent;
    DictationAudioPolicy(Port port){this.port=port;}
    /** Returns true if a delayed check for a non-cooperative player is necessary. */
    boolean begin(boolean enabled){
        end();
        if(!enabled||!port.normalAudioMode())return false;
        active=true;wasPlaying=port.musicActive();
        focus=port.requestFocus();
        if(!focus)checkPlayback();
        return focus&&wasPlaying;
    }
    void checkPlayback(){
        if(active&&wasPlaying&&!pauseSent&&port.normalAudioMode()&&port.musicActive()){
            pauseSent=true;port.pauseMedia();
        }
    }
    boolean hasFocus(){return active&&focus;}
    void end(){
        boolean release=focus;
        active=false;focus=false;wasPlaying=false;pauseSent=false;
        if(release)port.abandonFocus();
        // Do not send a global PLAY: the media key consumer may have changed.
        // A player paused by audio focus may resume after focus is abandoned.
    }
}
