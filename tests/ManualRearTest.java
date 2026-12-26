package io.github.hamzaetth.backupcamera;
import android.accessibilityservice.AccessibilityService;
import android.app.Application;
import android.content.*;
import android.content.pm.*;
import android.view.accessibility.*;
import java.time.Duration;
import java.util.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import org.robolectric.shadows.*;
import static org.robolectric.Shadows.shadowOf;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=34,manifest=Config.NONE,shadows={ManualRearTest.Nodes.class,ManualRearTest.Service.class})
public class ManualRearTest {
    static final String PKG="com.microntek.frontview";
    final Intent cam=Intent.makeMainActivity(new ComponentName(PKG,PKG+".MainActivity"));
    final Intent other=Intent.makeMainActivity(new ComponentName("example.other","example.other.Main"));
    static AccessibilityNodeInfo root,button,mirror;
    static boolean duplicate;
    Application app;
    Stub service;
    public static class Stub extends AccessibilityService{
        public void onAccessibilityEvent(AccessibilityEvent e){}
        public void onInterrupt(){}
    }
    @Implements(AccessibilityService.class)
    public static class Service extends ShadowAccessibilityService{
        @Implementation public AccessibilityNodeInfo getRootInActiveWindow(){return root;}
    }
    @Implements(AccessibilityNodeInfo.class)
    public static class Nodes extends ShadowAccessibilityNodeInfo{
        @Implementation public List<AccessibilityNodeInfo> findAccessibilityNodeInfosByViewId(String id){
            if(id.equals(PKG+":id/btn_view"))return duplicate?Arrays.asList(button,button):Collections.singletonList(button);
            if(id.equals(PKG+":id/btn_reversal") && mirror!=null)return Collections.singletonList(mirror);
            return Collections.emptyList();
        }
    }
    static AccessibilityNodeInfo node(String id){
        AccessibilityNodeInfo n=AccessibilityNodeInfo.obtain();
        n.setPackageName(PKG);n.setViewIdResourceName(PKG+":id/"+id);
        n.setEnabled(true);n.setClickable(true);n.setVisibleToUser(true);
        shadowOf(n).setRefreshReturnValue(true);return n;
    }
    @Before public void setUp(){
        app=RuntimeEnvironment.getApplication();
        service=Robolectric.buildService(Stub.class).create().get();
        ShadowBuild.setModel("QCM6125");
        PackageInfo p=new PackageInfo();p.packageName=PKG;p.setLongVersionCode(1);
        p.applicationInfo=new ApplicationInfo();p.applicationInfo.packageName=PKG;
        p.applicationInfo.flags=ApplicationInfo.FLAG_SYSTEM;
        p.applicationInfo.sourceDir="/system/app/HCTFrontView/HCTFrontView.apk";
        shadowOf(app.getPackageManager()).installPackage(p);
        duplicate=false;
        root=node("root");button=node("btn_view");mirror=node("btn_reversal");
    }
    @After public void tearDown(){ManualRear.cancel();}
    void arm(Intent... intents){ManualRear.launched(app,()->true,intents);assertTrue(ManualRear.pending());}
    void tick(){ManualRear.check(service,()->true);}
    void untouched(){assertTrue(shadowOf(button).getPerformedActions().isEmpty());}
    @Test public void oneClickOnly(){
        tick();untouched();arm(cam);tick();tick();
        assertEquals(Arrays.asList(AccessibilityNodeInfo.ACTION_CLICK),shadowOf(button).getPerformedActions());
        assertTrue(shadowOf(mirror).getPerformedActions().isEmpty());
        assertFalse(ManualRear.pending());
    }
    @Test public void eitherPairSideAndOnlyStockActivity(){
        arm(cam,other);arm(other,cam);
        ManualRear.launched(app,()->true,other);assertFalse(ManualRear.pending());
        ManualRear.launched(app,()->true,new Intent().setClassName(PKG,PKG+".Other"));assertFalse(ManualRear.pending());
        ShadowBuild.setModel("other");ManualRear.launched(app,()->true,cam);assertFalse(ManualRear.pending());
    }
    @Test public void alreadyRear(){
        arm(cam);mirror=null;tick();mirror=node("btn_reversal");tick();untouched();
        arm(cam);mirror.setVisibleToUser(false);tick();untouched();assertFalse(ManualRear.pending());
    }
    @Test public void invalidControls(){
        arm(cam);duplicate=true;tick();untouched();
        duplicate=false;mirror.setEnabled(false);tick();untouched();
        arm(cam);mirror=node("btn_reversal");shadowOf(mirror).setRefreshReturnValue(false);tick();untouched();
    }
    @Test public void wrongWindowAndTimeout(){
        arm(cam);root.setPackageName("com.microntek.backview");tick();untouched();
        ShadowSystemClock.advanceBy(Duration.ofMillis(3501));root.setPackageName(PKG);tick();untouched();
        assertFalse(ManualRear.pending());
    }
    @Test public void cancelOnReverseSleepOrLossOfState(){
        arm(cam);ManualRear.cancel();tick();untouched();
        ManualRear.launched(app,()->false,cam);tick();untouched();
        arm(cam);ManualRear.check(service,()->false);tick();untouched();
        arm(cam);boolean[] first={true};ManualRear.check(service,()->{boolean v=first[0];first[0]=false;return v;});
        tick();untouched();assertFalse(ManualRear.pending());
    }
}
