// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;
import android.app.job.JobParameters;
import android.app.job.JobService;
import java.util.HashMap;

public final class UpdateJobService extends JobService {
    private final HashMap<Integer,Thread> tasks=new HashMap<>();
    @Override public boolean onStartJob(JobParameters params){
        if(!UpdateManager.automatic(this))return false;
        int id=params.getJobId();
        Thread worker=new Thread(()->{
            UpdateManager.Result result=UpdateManager.check(this);
            Thread self=Thread.currentThread();
            new android.os.Handler(getMainLooper()).post(()->{
                if(tasks.get(id)!=self)return;
                tasks.remove(id);
                if(!self.isInterrupted()&&result.error.isEmpty())UpdateManager.notifyNew(this,result.release);
                jobFinished(params,false);
            });
        },"FaBoard-update-check");
        tasks.put(id,worker);worker.start();return true;
    }
    @Override public boolean onStopJob(JobParameters params){
        Thread worker=tasks.remove(params.getJobId());if(worker!=null)worker.interrupt();
        return UpdateManager.automatic(this);
    }
    @Override public void onDestroy(){for(Thread t:tasks.values())t.interrupt();tasks.clear();super.onDestroy();}
}
