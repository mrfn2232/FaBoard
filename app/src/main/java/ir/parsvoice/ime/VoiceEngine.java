// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;

import android.content.Context;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;
import android.os.Handler;
import android.os.Looper;
import java.io.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.zip.GZIPInputStream;

final class VoiceEngine {
    interface Listener {
        void state(String message);
        void preview(String text, int seconds, int level);
        void captureStopped();
        void result(String text);
        void error(String message);
    }
    static final class Job {
        volatile boolean stop, cancel;
        volatile String language;
        void finish() { stop=true; }
        void cancel() { cancel=true; stop=true; }
    }
    private final Context context;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final Handler main=new Handler(Looper.getMainLooper());
    private long model,lid;
    private boolean paragraphLoaded;
    private String loadedKind="";
    private Job current;
    private volatile boolean closed;
    VoiceEngine(Context context) { this.context=context.getApplicationContext(); }
    Job start(String lang,boolean autoLanguage,boolean mixed,boolean punctuation,boolean paragraph,int silenceSeconds, Listener listener) {
        if(closed) throw new IllegalStateException("Engine closed");
        if(current!=null) current.cancel();
        Job job=new Job(); job.language=lang;current=job;
        worker.execute(()->record(job,lang,autoLanguage,mixed,punctuation,paragraph,silenceSeconds,listener));
        return job;
    }
    void close() {
        closed=true;
        if(current!=null) current.cancel();
        worker.execute(()->{if(model!=0){NativeAsr.freeModel(model);model=0;}if(lid!=0){NativeAsr.freeLid(lid);lid=0;}});
        worker.shutdown();
    }
    private void post(Job job,Runnable action) {
        main.post(()->{if(!closed && !job.cancel && current==job) action.run();});
    }
    private File unpack(String asset,String name) throws IOException {
        File dir=new File(context.getNoBackupFilesDir(),"tinyasr-v1");
        if(!dir.isDirectory() && !dir.mkdirs()) throw new IOException("Cannot create model directory");
        File file=new File(dir,name);
        if(file.isFile() && file.length()>0) return file;
        File part=new File(dir,name+".part");
        try(InputStream in=new GZIPInputStream(context.getAssets().open(asset));
            FileOutputStream out=new FileOutputStream(part)) {
            byte[] bytes=new byte[65536]; int n;
            while((n=in.read(bytes))!=-1) out.write(bytes,0,n);
            out.getFD().sync();
        } catch(IOException e) { part.delete(); throw e; }
        if(!part.renameTo(file)) {part.delete();throw new IOException("Cannot install model");}
        return file;
    }
    private boolean ensureModel(String language,boolean mixed) throws IOException {
        String kind=VoiceModelPolicy.model(language,mixed);
        if(model!=0&&loadedKind.equals(kind))return true;
        if(model!=0){NativeAsr.freeModel(model);model=0;}
        paragraphLoaded=false;loadedKind="";
        File vad=unpack("silero_vad.onnx.gz","silero_vad.onnx");
        try{
            File asr=kind.equals(VoiceModelPolicy.MIXED)?unpack("fa-v2.tzf.gz","fa-v2-c2e03f26.tzf"):
                kind.equals(VoiceModelPolicy.SPANISH)?VoiceModels.spanish(context):unpack("en-fa.tzf.gz","en-fa.tzf");
            if(!asr.isFile())throw new IOException("مدل زبان را از تنظیمات دانلود کنید");
            model=NativeAsr.load(asr.getAbsolutePath(),vad.getAbsolutePath(),2);
            if(model==0)throw new IOException("مدل آماده نشد");
            loadedKind=kind;return true;
        }catch(IOException|RuntimeException optionalFailure){
            if(!kind.equals(VoiceModelPolicy.MIXED))throw optionalFailure;
            ensureModel(language,false);return false;
        }
    }
    private boolean configureParagraph(boolean enabled){
        if(enabled==paragraphLoaded)return true;
        try{
            File file=enabled?unpack("tinypar.tpar.gz","tinypar-v5.tpar"):null;
            boolean ok=NativeAsr.setParagraphModel(model,file==null?null:file.getAbsolutePath());
            if(ok)paragraphLoaded=enabled;
            return ok;
        }catch(Exception|LinkageError e){return false;}
    }
    private boolean ensureLid(){
        if(lid!=0)return true;
        try{
            File m=unpack("tinylid.bin.gz","tinylid.bin"),v=unpack("silero_vad.onnx.gz","silero_vad.onnx");
            lid=NativeAsr.loadLid(java.nio.file.Files.readAllBytes(m.toPath()),java.nio.file.Files.readAllBytes(v.toPath()));return lid!=0;
        }catch(Exception|LinkageError e){return false;}
    }
    private String transcribeSegment(short[] data,String detected,boolean punctuation){
        if(data.length==0)return "";
        long s=0;
        try{
            s=NativeAsr.start(model,detected);Transcript transcript=new Transcript(detected,punctuation);
            for(int i=0;i<data.length;i+=3200){int n=Math.min(3200,data.length-i);short[] chunk=java.util.Arrays.copyOfRange(data,i,i+n);
                try{transcript.apply(NativeAsr.push(s,chunk,n));}finally{java.util.Arrays.fill(chunk,(short)0);}}
            transcript.apply(NativeAsr.finish(s));return transcript.finalText();
        }catch(org.json.JSONException e){throw new IllegalStateException(e);}
        finally{if(s!=0)NativeAsr.freeSession(s);java.util.Arrays.fill(data,(short)0);}
    }
    private void record(Job job,String lang,boolean autoLanguage,boolean mixed,boolean punctuation,boolean paragraph,int silenceSeconds,Listener listener) {
        AudioRecord audio=null;
        long session=0;
        try {
            if(job.stop) {post(job,()->listener.result(""));return;}
            post(job,()->listener.state("آماده‌سازی مدل آفلاین…"));
            if(!ensureModel(lang,mixed))post(job,()->listener.state("مدل ترکیبی در دسترس نیست؛ مدل قبلی فعال است"));
            if(job.stop) {post(job,()->listener.result(""));return;}
            boolean detectionReady=VoiceModelPolicy.detect(autoLanguage,mixed,"fa")&&ensureLid();
            boolean detect=detectionReady&&!"es".equals(lang);
            // Full-text paragraphing is useful for a continuous single-language session;
            // avoid re-running it on every short language-identification phrase.
            if(!configureParagraph(paragraph&&!detect))post(job,()->listener.state("پاراگراف‌بندی در دسترس نیست؛ دیکته ادامه دارد"));
            SilenceStop silence=new SilenceStop(silenceSeconds);
            // Always run streaming ASR, even with automatic language detection.
            session=NativeAsr.start(model,lang);
            if(autoLanguage&&!mixed&&!"es".equals(lang)&&!detect)post(job,()->listener.state("مدل تشخیص زبان در دسترس نیست؛ زبان انتخابی فعال است"));
            int min=AudioRecord.getMinBufferSize(16000,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT);
            if(min<=0) throw new IOException("میکروفون ۱۶ کیلوهرتز در دسترس نیست");
            audio=new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION,16000,
                    AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT,Math.max(min*2,16000*2*8));
            if(audio.getState()!=AudioRecord.STATE_INITIALIZED) throw new IOException("میکروفون آماده نشد");
            audio.startRecording();
            if(audio.getRecordingState()!=AudioRecord.RECORDSTATE_RECORDING) throw new IOException("امکان ضبط صدا وجود ندارد");
            post(job,()->listener.state("در حال شنیدن…"));
            short[] samples=new short[3200];
            long total=0;
            Transcript transcript=new Transcript(lang,punctuation);
            SpeechSegments segments=detect?new SpeechSegments():null;String completed="";String activeLanguage=lang,lastRequested=lang;
            // Five-minute guard: prevents abandoned microphone sessions and unbounded text.
            while(!job.stop && total<16000L*300L) {
                int count=audio.read(samples,0,samples.length,AudioRecord.READ_BLOCKING);
                if(count<0) throw new IOException("خطای خواندن میکروفون: "+count);
                if(count==0) continue;
                total+=count;
                int peak=0;
                for(int i=0;i<count;i++) peak=Math.max(peak,Math.abs((int)samples[i]));
                if(job.cancel) break;
                String requested=job.language;
                if(!requested.equals(lastRequested)){
                    // The manual FA/EN toggle takes effect immediately, including in auto mode.
                    transcript.apply(NativeAsr.finish(session));completed=DictationText.join(completed,transcript.finalText());
                    if(detect)java.util.Arrays.fill(segments.take(),(short)0);
                    NativeAsr.freeSession(session);session=0;
                    if(!ensureModel(requested,mixed))post(job,()->listener.state("مدل ترکیبی در دسترس نیست؛ مدل قبلی فعال است"));
                    detect=detectionReady&&!"es".equals(requested);
                    segments=detect?new SpeechSegments():null;
                    configureParagraph(paragraph&&!detect);
                    session=NativeAsr.start(model,requested);
                    activeLanguage=requested;lastRequested=requested;transcript=new Transcript(activeLanguage,punctuation);
                }
                transcript.apply(NativeAsr.push(session,samples,count));
                final int seconds=(int)(total/16000L), level=Math.min(100,(int)(Math.sqrt(peak/32768.0)*100));
                final String live=DictationText.join(completed,transcript.preview());
                // Show partial words immediately; language classification must never gate this update.
                post(job,()->listener.preview(live,seconds,level));
                boolean autoStop=silence.observe(samples,count);
                if(detect&&segments.append(samples,count)){
                    short[] phrase=segments.take();
                    transcript.apply(NativeAsr.finish(session));
                    String stable=transcript.finalText(),chosen=stable,next=activeLanguage;
                    NativeAsr.freeSession(session);session=0;
                    try{
                        if(phrase.length>0&&!job.cancel){
                            String detected=NativeAsr.detectLanguage(lid,phrase,activeLanguage);
                            if(!detected.isEmpty()&&!detected.equals(activeLanguage)){
                                // Only re-decode when the detector confidently found another language.
                                String revised=transcribeSegment(phrase,detected,punctuation);
                                chosen=DictationText.preferRevision(stable,revised);if(!revised.isEmpty())next=detected;
                            }
                        }
                    }catch(RuntimeException|LinkageError optionalDetectionFailure){chosen=stable;}finally{java.util.Arrays.fill(phrase,(short)0);}
                    completed=DictationText.join(completed,chosen);
                    final String corrected=completed;post(job,()->listener.preview(corrected,seconds,level));
                    activeLanguage=next;session=NativeAsr.start(model,activeLanguage);
                    transcript=new Transcript(activeLanguage,punctuation);
                }
                if(autoStop){job.finish();break;}
            }
            audio.stop(); audio.release(); audio=null;
            post(job,listener::captureStopped);
            if(!job.cancel) {
                post(job,()->listener.state("در حال نهایی‌سازی متن…"));
                transcript.apply(NativeAsr.finish(session));
                String stable=transcript.finalText(),chosen=stable;
                if(detect){
                    short[] phrase=segments.take();
                    try{
                        if(phrase.length>0){
                            String detected=NativeAsr.detectLanguage(lid,phrase,activeLanguage);
                            if(!detected.isEmpty()&&!detected.equals(activeLanguage)){
                                NativeAsr.freeSession(session);session=0;
                                chosen=DictationText.preferRevision(stable,transcribeSegment(phrase,detected,punctuation));
                            }
                        }
                    }catch(RuntimeException|LinkageError optionalDetectionFailure){chosen=stable;}finally{java.util.Arrays.fill(phrase,(short)0);}
                }
                final String text=DictationText.join(completed,chosen);
                post(job,()->listener.result(text));
            }
        } catch(Exception|LinkageError e) {
            String msg=e instanceof SecurityException ? "مجوز میکروفون را در برنامه فعال کنید." :
                    (e.getMessage()==null?"خطا در تشخیص گفتار":e.getMessage());
            post(job,()->listener.error(msg));
        } finally {
            if(audio!=null) {
                try{audio.stop();}catch(Exception ignored){}
                audio.release();
            }
            if(session!=0) NativeAsr.freeSession(session);
        }
    }
}
