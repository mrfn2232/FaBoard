// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;

public final class DictationAudioPolicyTest {
    static final class Fake implements DictationAudioPolicy.Port {
        boolean normal=true,playing=true,granted=true;
        int requests,releases,pauses;
        public boolean normalAudioMode(){return normal;}
        public boolean musicActive(){return playing;}
        public boolean requestFocus(){requests++;return granted;}
        public void abandonFocus(){releases++;}
        public void pauseMedia(){pauses++;}
    }
    static void check(boolean test,String description){if(!test)throw new AssertionError(description);}
    public static void main(String[] args){
        Fake f=new Fake();DictationAudioPolicy p=new DictationAudioPolicy(f);
        check(p.begin(true),"playing, granted: delayed check");check(p.hasFocus(),"focus held");
        f.playing=false;p.checkPlayback();check(f.pauses==0,"focus-aware player stopped without media button");
        p.end();p.end();check(f.releases==1,"release exactly once");p.checkPlayback();check(f.pauses==0,"no action after end");
        f.playing=true;f.granted=false;check(!p.begin(true),"denied: immediate fallback");check(f.pauses==1,"pause fallback sent");
        p.checkPlayback();check(f.pauses==1,"pause at most once");p.end();check(f.releases==1,"do not release ungranted focus");
        f.granted=true;f.playing=true;p.begin(true);p.checkPlayback();p.checkPlayback();check(f.pauses==2,"uncooperative player gets one pause");
        p.end();check(f.releases==2,"release granted focus after fallback");
        f.normal=false;int requested=f.requests;check(!p.begin(true),"no focus interference with call modes");check(f.requests==requested&&f.pauses==2,"no call media control");
        f.normal=true;check(!p.begin(false),"disabled");check(f.requests==requested,"disabled takes no focus");
        f.playing=false;check(!p.begin(true),"silence: no media check");f.playing=true;p.checkPlayback();check(f.pauses==2,"never target a new player");
        p.end();check(f.releases==3,"silent session released");
        f.playing=true;p.begin(true);p.end();p.checkPlayback();check(f.pauses==2,"cancel before delayed check never pauses");
        p.begin(true);f.normal=false;p.checkPlayback();check(f.pauses==2,"delayed check avoids active call");p.end();
        System.out.println("PASS: transient focus lifecycle, fallback once, quiet/disabled/call modes, late-check cancellation, repeated sessions.");
    }
}
