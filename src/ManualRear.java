package io.github.hamzaetth.backupcamera;

import android.accessibilityservice.AccessibilityService;
import android.app.KeyguardManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.PowerManager;
import android.os.SystemClock;
import android.view.accessibility.AccessibilityNodeInfo;
import java.util.List;
import java.util.function.BooleanSupplier;

/** One manual F-Cam request, shared by the launcher and its accessibility service on the main thread. */
public final class ManualRear {
    private static final String PKG="com.microntek.frontview";
    private static final ComponentName CAMERA=new ComponentName(PKG,PKG+".MainActivity");
    private static final String SWITCH=PKG+":id/btn_view", MIRROR=PKG+":id/btn_reversal";
    private static long deadline;
    private ManualRear(){}

    static boolean targetsCamera(Intent... intents){
        for(Intent i:intents)if(CAMERA.equals(i.getComponent()))return true;
        return false;
    }

    public static void launched(Context context, BooleanSupplier clear, Intent... intents){
        cancel();
        if(targetsCamera(intents) && clear.getAsBoolean() && supportedCamera(context))
            deadline=SystemClock.elapsedRealtime()+3500;
    }

    /** The companion checks compatibility before asking for accessibility access. */
    public static boolean supported(Context context){
        if(!supportedCamera(context))return false;
        try{
            Intent camera=context.getPackageManager().getLaunchIntentForPackage(PKG);
            return camera!=null && targetsCamera(camera);
        }catch(RuntimeException ignored){return false;}
    }

    private static boolean supportedCamera(Context context){
        if(!"QCM6125".equals(Build.MODEL))return false;
        try{
            PackageInfo info=context.getPackageManager().getPackageInfo(PKG,0);
            return info.getLongVersionCode()==1 && (info.applicationInfo.flags & ApplicationInfo.FLAG_SYSTEM)!=0 &&
                "/system/app/HCTFrontView/HCTFrontView.apk".equals(info.applicationInfo.sourceDir);
        }catch(PackageManager.NameNotFoundException | RuntimeException ignored){return false;}
    }

    public static void cancel(){deadline=0;}
    public static boolean pending(){
        if(SystemClock.elapsedRealtime()>=deadline)cancel();
        return deadline!=0;
    }

    private static AccessibilityNodeInfo control(AccessibilityNodeInfo root,String id){
        List<AccessibilityNodeInfo> list=root.findAccessibilityNodeInfosByViewId(id);
        if(list.size()!=1)return null;
        AccessibilityNodeInfo n=list.get(0);
        return n.refresh() && n.getWindowId()==root.getWindowId() && PKG.contentEquals(n.getPackageName())
            && id.equals(n.getViewIdResourceName()) && n.isVisibleToUser() && n.isEnabled() && n.isClickable()?n:null;
    }

    public static void check(AccessibilityService service,BooleanSupplier clear){
        if(!pending())return;
        try{
            if(!clear.getAsBoolean() || service.getSystemService(KeyguardManager.class).isKeyguardLocked()
                || !service.getSystemService(PowerManager.class).isInteractive()){
                cancel();
                return;
            }
            AccessibilityNodeInfo root=service.getRootInActiveWindow();
            if(root==null || !PKG.equals(root.getPackageName()))return;
            AccessibilityNodeInfo button=control(root,SWITCH);
            if(button==null)return;
            // The stock two-input UI hides its mirror control on the rear feed.
            // Consume even an ambiguous request, so switching back by hand always sticks.
            boolean front=control(root,MIRROR)!=null;
            boolean timely=pending();
            cancel();
            if(front && timely && clear.getAsBoolean())
                button.performAction(AccessibilityNodeInfo.ACTION_CLICK);
        }catch(RuntimeException unavailable){cancel();}
    }
}
