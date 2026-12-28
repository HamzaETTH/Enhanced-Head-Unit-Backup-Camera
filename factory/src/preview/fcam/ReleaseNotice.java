package preview.fcam;

import android.app.*;
import android.os.*;
import android.content.SharedPreferences;
import android.widget.TextView;
import java.lang.ref.WeakReference;

/** Never interrupt a call, video or navigation. Only change the label in settings. */
public final class ReleaseNotice implements Application.ActivityLifecycleCallbacks {
    private static final String BUILD="1.1.2";
    private static final long DAY=86400000L;
    private static final Handler MAIN=new Handler(Looper.getMainLooper());
    private static volatile String active="";
    private static WeakReference<TextView> target=new WeakReference<>(null);
    private boolean running;
    private long retry;
    public static void watch(Application app) {
        if(app.getApplicationInfo().processName.equals(Application.getProcessName()))
            app.registerActivityLifecycleCallbacks(new ReleaseNotice());
    }
    public static void mark(TextView v) {
        target=new WeakReference<>(v);
        if(!active.isEmpty() && v.isEnabled()){
            v.setText("↑ "+active);
            v.setTextColor(0xff7cedb0);
        }
    }
    public void onActivityResumed(Activity a) {
        if(running || SystemClock.elapsedRealtime()<retry || a.getClass().getName().startsWith("io.github.hamzaetth.insights."))return;
        running=true;
        retry=SystemClock.elapsedRealtime()+900000;
        Application app=a.getApplication();
        new Thread(()->{
            try {
                SharedPreferences p=app.getSharedPreferences("release_hint",0);
                long age=System.currentTimeMillis()-p.getLong("checked",0);
                if(BUILD.equals(p.getString("build","")) && age>=0 && age<DAY){
                    publish(p.getString("label",""));return;
                }
                FcamUpdates.forApp(app).check(result->save(p,result==FcamUpdates.FAILED?null:result.url==null?"":result.message));
            }catch(Exception ignored){publish(null);}
        },"Release check").start();
    }
    private void save(SharedPreferences p,String s){
        if(s!=null)p.edit().putString("build",BUILD).putLong("checked",System.currentTimeMillis()).putString("label",s).apply();
        publish(s);
    }
    private void publish(String s) {
        MAIN.post(()->{
            running=false;
            if(s==null)return;
            active=s;
            TextView v=target.get();
            if(v!=null && v.isAttachedToWindow())mark(v);
        });
    }
    public void onActivityCreated(Activity a,Bundle b){}
    public void onActivityStarted(Activity a){}
    public void onActivityPaused(Activity a){}
    public void onActivityStopped(Activity a){}
    public void onActivityDestroyed(Activity a){}
    public void onActivitySaveInstanceState(Activity a,Bundle out){}
}
