package io.github.hamzaetth.backupcamera.app;

import android.app.Application;
import android.app.KeyguardManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.microntek.CarManager;
import android.os.Looper;
import android.provider.Settings;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ScrollView;
import android.widget.TextView;

import io.github.hamzaetth.backupcamera.CameraShortcut;
import io.github.hamzaetth.backupcamera.ManualRear;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.time.Duration;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowBuild;
import org.robolectric.shadows.ShadowPackageManager;

import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = {33, 34})
public class CompanionTest {
    static final String CAMERA = "com.microntek.frontview";
    Application app;
    CameraService service;

    @Before public void setup() {
        app = RuntimeEnvironment.getApplication();
        ShadowBuild.setModel("QCM6125");
        CarManager.fail = false;
        CarManager.reverse = false;
        install(CAMERA);
    }

    @After public void tearDown() {
        if (service != null) service.onDestroy();
        ManualRear.cancel();
    }

    void install(String pkg) {
        ShadowPackageManager pm = shadowOf(app.getPackageManager());
        PackageInfo info = new PackageInfo();
        info.packageName = pkg;
        info.setLongVersionCode(1);
        info.applicationInfo = new ApplicationInfo();
        info.applicationInfo.packageName = pkg;
        info.applicationInfo.flags = ApplicationInfo.FLAG_SYSTEM;
        info.applicationInfo.sourceDir = "/system/app/HCTFrontView/HCTFrontView.apk";
        pm.installPackage(info);
        ComponentName component = new ComponentName(pkg, pkg + ".MainActivity");
        pm.addActivityIfNotPresent(component);
        IntentFilter filter = new IntentFilter(Intent.ACTION_MAIN);
        filter.addCategory(Intent.CATEGORY_LAUNCHER);
        pm.addIntentFilterForActivity(component, filter);
    }

    void connect() {
        service = Robolectric.buildService(CameraService.class).create().get();
        service.onServiceConnected();
    }

    Intent shortcut() {
        return Intent.makeMainActivity(new ComponentName(app, CameraActivity.class));
    }

    ActivityController<CameraActivity> launch() {
        return Robolectric.buildActivity(CameraActivity.class, shortcut()).setup();
    }

    void expect(CameraActivity screen, int heading) {
        assertEquals(app.getString(heading), ((TextView) screen.findViewById(R.id.heading)).getText());
        assertNull(shadowOf(app).getNextStartedActivity());
        assertFalse(ManualRear.pending());
    }

    @Test public void firstRunExplainsAccessAndReturnNeedsTap() {
        ActivityController<CameraActivity> controller = launch();
        CameraActivity screen = controller.get();
        expect(screen, R.string.setup_title);
        assertTrue(screen.findViewById(R.id.disclosure).isShown());
        screen.findViewById(R.id.action).performClick();
        assertEquals(Settings.ACTION_ACCESSIBILITY_SETTINGS, shadowOf(app).getNextStartedActivity().getAction());
        controller.pause();
        connect();
        controller.resume();
        expect(screen, R.string.ready_title);
        screen.findViewById(R.id.action).performClick();
        assertTrue(screen.isFinishing());
        assertEquals(CAMERA, shadowOf(app).getNextStartedActivity().getComponent().getPackageName());
        assertTrue(ManualRear.pending());
    }

    @Test public void singleLaunchAndInterruption() {
        connect();
        assertTrue(launch().get().isFinishing());
        Intent camera = shadowOf(app).getNextStartedActivity();
        assertEquals(CAMERA, camera.getComponent().getPackageName());
        assertEquals(0, camera.getFlags() & Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT);
        assertNull(shadowOf(app).getNextStartedActivity());
        assertTrue(ManualRear.pending());
        service.onInterrupt();
        assertFalse(ManualRear.pending());
    }

    @Test public void splitLaunchUsesOnlySelectedPane() {
        connect();
        ActivityController<CameraActivity> controller =
                Robolectric.buildActivity(CameraActivity.class, shortcut());
        shadowOf(controller.get()).setInMultiWindowMode(true);
        controller.setup();
        assertTrue(controller.get().isFinishing());
        Intent camera = shadowOf(app).getNextStartedActivity();
        assertEquals(CAMERA, camera.getComponent().getPackageName());
        assertEquals(0, camera.getFlags() & (Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT
                | Intent.FLAG_ACTIVITY_NEW_TASK));
        assertNull(shadowOf(app).getNextStartedActivity());
        assertTrue(ManualRear.pending());
    }

    @Test public void launcherRequestOnlyStartsCameraBesideCaller() {
        CameraActivity host = launch().get();
        assertTrue(CameraShortcut.open(host, true, () -> true));
        Intent camera = shadowOf(app).getNextStartedActivity();
        assertEquals(CAMERA, camera.getComponent().getPackageName());
        assertNotEquals(0, camera.getFlags() & Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT);
        assertNotEquals(0, camera.getFlags() & Intent.FLAG_ACTIVITY_NEW_TASK);
        assertNull(shadowOf(app).getNextStartedActivity());
        assertTrue(ManualRear.pending());
    }

    @Test public void oneLauncherEntryOnly() {
        Intent launcher = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                .setPackage(app.getPackageName());
        assertEquals(1, app.getPackageManager().queryIntentActivities(launcher, 0).size());
        assertEquals(shortcut().getComponent(),
                app.getPackageManager().getLaunchIntentForPackage(app.getPackageName()).getComponent());
    }

    @Test public void incompatibleModelNeverRequestsAccess() {
        ShadowBuild.setModel("other");
        CameraActivity screen = launch().get();
        expect(screen, R.string.unsupported_title);
        assertEquals(app.getString(R.string.close), ((Button) screen.findViewById(R.id.action)).getText());
    }

    @Test public void unknownOrActiveReverseNeverLaunches() {
        connect();
        CarManager.reverse = null;
        CameraActivity screen = launch().get();
        expect(screen, R.string.unknown_title);
        CarManager.reverse = true;
        screen.findViewById(R.id.action).performClick();
        expect(screen, R.string.reverse_title);
    }

    @Test public void readErrorInvalidatesEarlierClearState() {
        assertEquals(ReverseState.CLEAR, ReverseState.current());
        CarManager.fail = true;
        assertEquals(ReverseState.UNKNOWN, ReverseState.current());
        CarManager.fail = false;
        CarManager.reverse = true;
        assertEquals(ReverseState.ACTIVE, ReverseState.current());
    }

    @Test public void secondTapWithUnknownStateCancelsFirstRequest() {
        connect();
        launch();
        assertNotNull(shadowOf(app).getNextStartedActivity());
        assertTrue(ManualRear.pending());
        CarManager.fail = true;
        expect(launch().get(), R.string.unknown_title);
    }

    @Test public void ordinaryInstalledCameraCannotRequestAccess() {
        ShadowPackageManager pm = shadowOf(app.getPackageManager());
        PackageInfo copy = new PackageInfo();
        copy.packageName = CAMERA;
        copy.setLongVersionCode(1);
        copy.applicationInfo = new ApplicationInfo();
        copy.applicationInfo.packageName = CAMERA;
        copy.applicationInfo.sourceDir = "/data/app/copy/base.apk";
        pm.installPackage(copy);
        expect(launch().get(), R.string.unsupported_title);
    }

    @Test public void pollingCancelsWhenReverseStartsWithoutWindowEvents() {
        connect();
        launch();
        assertTrue(ManualRear.pending());
        CarManager.reverse = true;
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(251));
        assertFalse(ManualRear.pending());
    }

    @Test public void sleepAndDisconnectCancelPendingRequests() {
        connect();
        launch();
        assertTrue(ManualRear.pending());
        app.sendBroadcast(new Intent(Intent.ACTION_SCREEN_OFF));
        shadowOf(Looper.getMainLooper()).idle();
        assertFalse(ManualRear.pending());
        launch();
        assertTrue(ManualRear.pending());
        service.onUnbind(new Intent());
        assertFalse(CameraService.ready());
        assertFalse(ManualRear.pending());
    }

    @Test public void lockedScreenCannotLaunch() {
        connect();
        shadowOf(app.getSystemService(KeyguardManager.class)).setKeyguardLocked(true);
        expect(launch().get(), R.string.failed_title);
    }

    @Test public void historyDoesNotReopenCamera() {
        connect();
        Intent old = shortcut().addFlags(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY);
        expect(Robolectric.buildActivity(CameraActivity.class, old).setup().get(), R.string.ready_title);
    }

    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Config(sdk = 33, qualifiers = "w1280dp-h640dp-land-mdpi")
    public void wideSetup() throws IOException {
        render(1280, 640, false);
    }

    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Config(sdk = 33, qualifiers = "w536dp-h400dp-land-mdpi")
    public void splitSetup() throws IOException {
        render(536, 400, false);
    }

    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Config(sdk = 33, qualifiers = "w400dp-h320dp-land-mdpi")
    public void reverseWarning() throws IOException {
        android.microntek.CarManager.reverse = true;
        render(400, 320, true);
    }

    private void render(int width, int height, boolean reverse) throws IOException {
        CameraActivity screen = launch().get();
        expect(screen, reverse ? R.string.reverse_title : R.string.setup_title);
        ViewGroup content = screen.findViewById(android.R.id.content);
        ScrollView scroll = (ScrollView) content.getChildAt(0);
        scroll.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
        scroll.layout(0, 0, width, height);
        TextView button = scroll.findViewById(R.id.action);
        assertTrue(button.getHeight() >= 64);
        assertTrue(button.getRight() <= width);
        assertTrue(button.getBottom() <= scroll.getChildAt(0).getHeight());
        assertTrue(button.isClickable());
        assertEquals(1, button.getLineCount());
        assertTrue(scroll.getChildAt(0).getHeight() <= height);
        Bitmap image = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(image);
        canvas.drawColor(screen.getColor(R.color.background));
        scroll.draw(canvas);
        File target = new File("build/previews", width + ".png");
        target.getParentFile().mkdirs();
        try (FileOutputStream file = new FileOutputStream(target)) {
            assertTrue(image.compress(Bitmap.CompressFormat.PNG, 100, file));
        }
    }
}
