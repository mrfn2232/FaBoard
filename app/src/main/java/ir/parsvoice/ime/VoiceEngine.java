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
        void finish() { stop=true; }
        void cancel() { cancel=true; stop=true; }
    }
    private final Context context;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final Handler main=new Handler(Looper.getMainLooper());
    private long model;
    private Job current;
    private volatile boolean closed;
    VoiceEngine(Context context) { this.context=context.getApplicationContext(); }
    Job start(String lang, Listener listener) {
        if(closed) throw new IllegalStateException("Engine closed");
        if(current!=null) current.cancel();
        Job job=new Job(); current=job;
        worker.execute(()->record(job,lang,listener));
        return job;
    }
    void close() {
        closed=true;
        if(current!=null) current.cancel();
        worker.execute(()->{if(model!=0){NativeAsr.freeModel(model);model=0;}});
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
    private void ensureModel() throws IOException {
        if(model!=0) return;
        File asr=unpack("en-fa.tzf.gz","en-fa.tzf");
        File vad=unpack("silero_vad.onnx.gz","silero_vad.onnx");
        model=NativeAsr.load(asr.getAbsolutePath(),vad.getAbsolutePath(),2);
    }
    private void record(Job job,String lang,Listener listener) {
        AudioRecord audio=null;
        long session=0;
        try {
            if(job.stop) {post(job,()->listener.result(""));return;}
            post(job,()->listener.state("آماده‌سازی مدل آفلاین…"));
            ensureModel();
            if(job.stop) {post(job,()->listener.result(""));return;}
            session=NativeAsr.start(model,lang);
            int min=AudioRecord.getMinBufferSize(16000,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT);
            if(min<=0) throw new IOException("میکروفون ۱۶ کیلوهرتز در دسترس نیست");
            audio=new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION,16000,
                    AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT,Math.max(min*2,12800));
            if(audio.getState()!=AudioRecord.STATE_INITIALIZED) throw new IOException("میکروفون آماده نشد");
            audio.startRecording();
            if(audio.getRecordingState()!=AudioRecord.RECORDSTATE_RECORDING) throw new IOException("امکان ضبط صدا وجود ندارد");
            post(job,()->listener.state("در حال شنیدن…"));
            short[] samples=new short[3200];
            long total=0;
            Transcript transcript=new Transcript();
            // Five-minute guard: prevents abandoned microphone sessions and unbounded text.
            while(!job.stop && total<16000L*300L) {
                int count=audio.read(samples,0,samples.length,AudioRecord.READ_BLOCKING);
                if(count<0) throw new IOException("خطای خواندن میکروفون: "+count);
                if(count==0) continue;
                total+=count;
                int peak=0;
                for(int i=0;i<count;i++) peak=Math.max(peak,Math.abs((int)samples[i]));
                if(job.cancel) break;
                transcript.apply(NativeAsr.push(session,samples,count));
                String now=transcript.preview();
                int seconds=(int)(total/16000L), level=Math.min(100,(int)(Math.sqrt(peak/32768.0)*100));
                post(job,()->listener.preview(now,seconds,level));
            }
            audio.stop(); audio.release(); audio=null;
            post(job,listener::captureStopped);
            if(!job.cancel) {
                post(job,()->listener.state("در حال نهایی‌سازی متن…"));
                transcript.apply(NativeAsr.finish(session));
                final String text=transcript.finalText();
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
