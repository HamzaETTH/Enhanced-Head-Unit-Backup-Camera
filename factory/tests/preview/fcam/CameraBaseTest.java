package preview.fcam;

import android.app.Dialog;
import android.app.PictureInPictureParams;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.Rational;
import android.view.Gravity;
import android.os.Bundle;
import android.os.Looper;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.Duration;
import java.util.function.Consumer;
import java.util.zip.ZipFile;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowDialog;

import static android.view.ViewGroup.LayoutParams.MATCH_PARENT;
import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=33, manifest=Config.NONE, qualifiers="w1280dp-h640dp-land-mdpi")
public class CameraBaseTest {
    public static class FakeCamera extends CameraBase {
        boolean front, reverse, unreadable, available=true, permitPip=true, surface=true;
        boolean split;
        Consumer<FcamUpdates.Result> response;
        @Override FcamUpdates updates() {
            return new FcamUpdates("1.1-preview8") {
                @Override void check(Consumer<Result> done) { response = done; }
            };
        }
        @Override public boolean isInMultiWindowMode() { return split; }
        int taps, requests, resets, mirrors;
        View video, input, mirror, warning;
        ImageView icon;
        @Override public void onCreate(Bundle bundle) {
            super.onCreate(bundle);
            FrameLayout stage = new FrameLayout(this);
            setContentView(stage);
            video = new View(this) {
                final Paint pen = new Paint(Paint.ANTI_ALIAS_FLAG);
                @Override protected void onDraw(Canvas canvas) {
                    // A synthetic alignment target. A stretched viewport would turn the circle into an oval.
                    int w = getWidth(), h = getHeight();
                    canvas.drawColor(0xff263d48);
                    pen.setStyle(Paint.Style.STROKE);
                    pen.setStrokeWidth(2);
                    pen.setColor(0xff4f707d);
                    for (int i=1;i<8;i++) canvas.drawLine(w*i/8f,0,w*i/8f,h,pen);
                    for (int i=1;i<6;i++) canvas.drawLine(0,h*i/6f,w,h*i/6f,pen);
                    pen.setColor(0xffd4e8ed);
                    canvas.drawRect(2,2,w-2,h-2,pen);
                    canvas.drawCircle(w/2f,h/2f,h*.35f,pen);
                }
            };
            video.setId(SURFACE);
            stage.addView(video,MATCH_PARENT,MATCH_PARENT);
            warning = add(stage, WARNING);
            warning.setVisibility(View.INVISIBLE);
            input = button(stage, SWITCH);
            mirror = button(stage, MIRROR);
            icon = (ImageView)((FrameLayout)input).getChildAt(0);
            icon.setId(ICON);
            setIcon((ImageView)((FrameLayout)mirror).getChildAt(0), "ico_switch");
            mirror.setOnClickListener(v -> { if (permitTap(false)) mirrors++; });
            input.setOnClickListener(v -> {
                if (!permitTap(true)) return;
                enhancedChoose(!front);
                taps++;
                mirror.setVisibility(front ? View.VISIBLE : View.GONE);
            });
        }
        FrameLayout button(FrameLayout stage, int id) {
            FrameLayout frame = new FrameLayout(this);
            frame.setId(id);
            frame.addView(new ImageView(this), new FrameLayout.LayoutParams(32,32,Gravity.CENTER));
            stage.addView(frame,50,40);
            return frame;
        }
        // The reference APK is an optional local input for the Android screenshot tests.
        void setIcon(ImageView view, String name) {
            String apk = System.getProperty("fcam.factoryApk");
            if (apk == null) return;
            try (ZipFile z = new ZipFile(apk);
                 InputStream stream = z.getInputStream(z.getEntry("res/drawable-nodpi-v4/"+name+".png"))) {
                Bitmap bitmap = BitmapFactory.decodeStream(stream);
                assertNotNull(bitmap);
                view.setImageBitmap(bitmap);
            } catch (IOException e) {
                throw new AssertionError(e);
            }
        }
        View add(FrameLayout stage, int id) {
            View v = new View(this);
            v.setId(id);
            stage.addView(v, MATCH_PARENT, MATCH_PARENT);
            return v;
        }
        @Override boolean supported() { return available; }
        @Override protected boolean enhancedTwoInputs() { return true; }
        @Override protected boolean enhancedReversing() {
            if (unreadable) throw new IllegalStateException();
            return reverse;
        }
        @Override protected boolean enhancedFront() { return front; }
        @Override protected void enhancedChoose(boolean newFront) {
            front = newFront;
            setIcon(icon,front ? "ico_fc" : "ico_bc");
        }
        @Override protected void enhancedResetSignal() { resets++; }
        @Override boolean surfaceReady() { return surface; }
        @Override public boolean enterPictureInPictureMode(PictureInPictureParams params) {
            requests++;
            return permitPip;
        }
    }

    FakeCamera host;

    @Before public void setUp() {
        feature(true);
        host = Robolectric.buildActivity(FakeCamera.class).setup().get();
    }
    void feature(boolean available) {
        shadowOf(RuntimeEnvironment.getApplication().getPackageManager())
                .setSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE, available);
    }
    @After public void close() { host.stopViewer(); }

    void waitMs(long ms) { shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms)); }

    void feedVideo() {
        waitMs(450);
        for (int i = 0; i < 22; i++) {
            CameraBase.frame(host.video, 1280, 720);
            waitMs(40);
        }
    }

    static View named(View v, String label) {
        if (label.contentEquals(String.valueOf(v.getContentDescription())) ||
                (v instanceof TextView && label.contentEquals(((TextView)v).getText()))) return v;
        if (v instanceof ViewGroup) {
            ViewGroup group = (ViewGroup)v;
            for (int i=0; i<group.getChildCount(); i++) {
                View found = named(group.getChildAt(i),label);
                if (found != null) return found;
            }
        }
        return null;
    }
    View named(String label) { return named(host.getWindow().getDecorView(),label); }

    void stream(long ms) {
        for (long t=0; t<ms; t+=40) {
            CameraBase.frame(host.video,1280,720);
            waitMs(40);
        }
    }

    View bar() { return (View)named("Startup camera, Auto").getParent(); }

    void assertButtons(float value) {
        assertEquals(value,bar().getAlpha(),.01f);
        assertSame(bar(),host.input.getParent());
        assertSame(bar(),host.mirror.getParent());
        assertEquals(1f,host.input.getAlpha(),0f);
        assertEquals(1f,host.mirror.getAlpha(),0f);
        assertEquals(1f,host.video.getAlpha(),0f);
        assertEquals(1f,host.warning.getAlpha(),0f);
    }

    @Test public void idleOnlyFadesButtonsAndFirstTouchOnlyReveals() {
        host.startViewer();
        stream(3000);
        assertButtons(1f);
        stream(2000);
        assertButtons(.10f);
        MotionEvent down = MotionEvent.obtain(0,0,MotionEvent.ACTION_DOWN,36,320,0);
        assertTrue(host.dispatchTouchEvent(down));
        assertButtons(1f);
        stream(4000);
        assertButtons(1f);
        down.setAction(MotionEvent.ACTION_UP);
        assertTrue(host.dispatchTouchEvent(down));
        down.recycle();
        assertEquals(0,host.taps);
        stream(3700);
        assertButtons(.10f);
        host.stopViewer();
        assertButtons(1f);
    }

    @Test public void splitAndFullScreenRestartIdleTimerWhenChangingModes() {
        host.startViewer();
        stream(5000);
        assertButtons(.10f);
        host.split = true;
        host.onMultiWindowModeChanged(true,new Configuration());
        stream(2800);
        assertButtons(1f);
        stream(900);
        assertButtons(.10f);
        host.split = false;
        host.onMultiWindowModeChanged(false,new Configuration());
        stream(2800);
        assertButtons(1f);
        stream(900);
        assertButtons(.10f);
    }

    @Test @Config(qualifiers="w400dp-h640dp-port-mdpi")
    public void splitFirstTapRevealsSecondTapSwitches() {
        host.split = true;
        host.startViewer();
        stream(5000);
        assertButtons(.10f);
        for (int i = 0; i < 2; i++) {
            int[] xy = new int[2];
            host.input.getLocationInWindow(xy);
            float x = xy[0] + host.input.getWidth()/2f, y = xy[1] + host.input.getHeight()/2f;
            long time = android.os.SystemClock.uptimeMillis();
            MotionEvent event = MotionEvent.obtain(time,time,MotionEvent.ACTION_DOWN,x,y,0);
            assertTrue(host.dispatchTouchEvent(event));
            assertButtons(1f);
            event.setAction(MotionEvent.ACTION_UP);
            assertTrue(host.dispatchTouchEvent(event));
            event.recycle();
            waitMs(40);
            assertEquals(i,host.taps);
            assertEquals(i == 1,host.front);
        }
        stream(5000);
        assertButtons(.10f);
    }

    @Test public void splitPipAndSignalLossKeepVideoAndWarningsOpaque() {
        host.split = true;
        host.startViewer();
        stream(5000);
        assertButtons(.10f);
        host.onPictureInPictureModeChanged(true,new Configuration());
        stream(4400);
        assertButtons(1f);
        assertFalse(bar().isShown());
        host.onPictureInPictureModeChanged(false,new Configuration());
        assertButtons(1f);
        stream(4400);
        assertButtons(.10f);
        waitMs(850);
        assertButtons(1f);
        assertTrue(named("No video").isShown());
        assertEquals(1f,named("No video").getAlpha(),0f);
    }

    @Test public void dialogDoesNotFadeAndWarningsCancelFade() {
        host.startViewer();
        feedVideo();
        named("Startup camera, Auto").performClick();
        stream(4600);
        assertButtons(1f);
        ShadowDialog.getLatestDialog().dismiss();
        stream(4000);
        assertButtons(.10f);
        host.warning.setVisibility(View.VISIBLE);
        waitMs(400);
        assertButtons(1f);
        assertFalse(bar().isShown());
    }

    @Test public void rearFirstWithoutDoubleStart() {
        assertTrue(host.startViewer());
        assertFalse(host.front);
        assertEquals(View.GONE,host.mirror.getVisibility());
        feedVideo();
        assertTrue(named("Picture-in-picture").isEnabled());
        assertFalse(host.startViewer());
        waitMs(4600);
        assertFalse(host.front);
        assertEquals(0,host.taps);
    }

    @Test public void onlyOneAutomaticFallback() {
        host.startViewer();
        waitMs(3600);
        assertTrue(host.front);
        assertEquals(1,host.taps);
        feedVideo();
        assertEquals(1,host.resets);
        waitMs(6000);
        assertEquals(1,host.taps);
    }

    @Test public void lostFramesAreCoveredInPipAndRecoverWithoutSwitching() {
        host.startViewer();
        feedVideo();
        host.onPictureInPictureModeChanged(true, new Configuration());
        waitMs(750);
        assertTrue(named("No video").isShown());
        assertEquals(0,host.taps);
        feedVideo();
        assertFalse(named("No video").isShown());
        assertEquals(0,host.taps);
    }

    @Test public void invalidSurfaceDoesNotCauseFrontFallback() {
        host.surface = false;
        host.startViewer();
        waitMs(4700);
        assertEquals(0,host.taps);
        host.surface = true;
        feedVideo();
        waitMs(2500);
        assertEquals(0,host.taps);
    }

    @Test public void earlyRearSignalLossSurvivesSurfaceCreation() {
        host.startViewer();
        host.rearSignal(false);
        feedVideo();
        assertFalse(named("Picture-in-picture").isEnabled());
        waitMs(2450);
        assertEquals(1,host.taps);
    }

    @Test public void factoryWarningBlocksControlsAndProbing() {
        host.startViewer();
        host.warning.setVisibility(View.VISIBLE);
        waitMs(4400);
        assertFalse(named("Startup camera, Auto").isShown());
        assertTrue(host.warning.isShown());
        assertEquals(0,host.taps);
        host.warning.setVisibility(View.INVISIBLE);
        feedVideo();
        assertTrue(named("Startup camera, Auto").isShown());
    }

    @Test public void manualTapBeforeFirstTickWins() {
        host.startViewer();
        host.input.performClick();
        waitMs(4400);
        assertEquals(1,host.taps);
        assertTrue(host.front);
    }

    @Test public void noAutomaticRetryAfterStop() {
        host.startViewer();
        waitMs(500);
        host.stopViewer();
        waitMs(4400);
        assertEquals(0,host.taps);
        assertFalse(host.permitTap(true));
    }

    @Test public void manualSelectionSurvivesFocusChange() {
        host.startViewer();
        host.input.performClick();
        assertTrue(host.front);
        assertFalse(host.startViewer());
        waitMs(4800);
        assertEquals(1,host.taps);
    }

    @Test public void activeReversePreventsStartAndRouting() {
        host.reverse = true;
        assertFalse(host.startViewer());
        assertTrue(host.isFinishing());
        assertFalse(host.allowCommand("ctl_camera=start_back"));
        assertFalse(host.allowCommand("ctl_camera=stop"));
    }

    @Test public void missingStateReleasesAndDisarmsSwitch() {
        host.startViewer();
        host.unreadable = true;
        assertFalse(host.permitTap(true));
        waitMs(220);
        assertTrue(host.isFinishing());
        assertFalse(host.allowCommand("ctl_camera=start_front"));
        waitMs(4200);
        assertEquals(0,host.taps);
    }

    @Test public void noFeatureNoButton() {
        feature(false);
        host.startViewer();
        assertNull(named("Picture-in-picture"));
    }

    @Test public void noLiveFeedNoPip() {
        host.startViewer();
        named("Picture-in-picture").performClick();
        assertEquals(0, host.requests);
    }

    @Test public void pipRestoreAndReverse() {
        host.startViewer();
        feedVideo();
        View pip = named("Picture-in-picture");
        pip.performClick();
        assertEquals(1,host.requests);
        Configuration config = new Configuration();
        host.onPictureInPictureModeChanged(true, config);
        assertEquals(View.GONE,host.input.getVisibility());
        assertFalse(pip.isShown());
        host.onPictureInPictureModeChanged(false, config);
        assertEquals(View.VISIBLE,host.input.getVisibility());
        assertEquals(View.GONE,host.mirror.getVisibility());
        host.onPictureInPictureModeChanged(true, config);
        host.reverse = true;
        waitMs(220);
        assertTrue(host.isFinishing());
        assertEquals(0,host.taps);
    }

    @Test public void deniedPipAndFactoryWarning() {
        host.startViewer();
        feedVideo();
        host.warning.setVisibility(View.VISIBLE);
        View pip = named("Picture-in-picture");
        pip.performClick();
        assertEquals(0,host.requests);
        host.warning.setVisibility(View.GONE);
        host.permitPip = false;
        pip.performClick();
        assertEquals(1,host.requests);
        assertTrue(host.input.isShown());
    }

    @Test public void unsupportedLayoutKeepsFactoryFlow() {
        host.available = false;
        assertTrue(host.startViewer());
        assertNull(named("Startup camera, Auto"));
        assertTrue(host.permitTap(true));
    }

    @Test public void settingsTakeEffectOnNextStart() {
        host.startViewer();
        named("Startup camera, Auto").performClick();
        Dialog dialog = ShadowDialog.getLatestDialog();
        assertNotNull(named(dialog.getWindow().getDecorView(),"Which camera opens first?"));
        assertNotNull(named(dialog.getWindow().getDecorView(),"Rear camera"));
        assertNotNull(named(dialog.getWindow().getDecorView(),"Auto, selected"));
        named(dialog.getWindow().getDecorView(),"Front camera").performClick();
        assertFalse(host.front);
        assertFalse(dialog.isShowing());
        assertNotNull(named("Startup camera, Front"));
        host.stopViewer();
        assertTrue(host.startViewer());
        assertTrue(host.front);
        waitMs(5000);
        assertEquals(0,host.taps);
    }

    @Test public void updatesOnlyOpenBrowserOnDownloadAndAllowRetry() {
        host.startViewer();
        feedVideo();
        named("Startup camera, Auto").performClick();
        View dialog = ShadowDialog.getLatestDialog().getWindow().getDecorView();
        assertNotNull(named(dialog,"F-Cam 1.1-preview8   ·   Made by HamzaETTH"));
        assertNull(host.response);
        View check = named(dialog,"Check for updates");
        check.performClick();
        assertFalse(check.isEnabled());
        host.response.accept(FcamUpdates.FAILED);
        assertNotNull(named(dialog,"Couldn’t check GitHub. Try again."));
        assertTrue(check.isEnabled());
        check.performClick();
        host.response.accept(FcamUpdates.CURRENT);
        assertNotNull(named(dialog,"No newer F-Cam APK on GitHub."));
        check.performClick();
        String url = "https://github.com/HamzaETTH/Enhanced-Head-Unit-Backup-Camera/releases/download/fcam-v9/FCam-1.1-preview9.apk";
        host.response.accept(new FcamUpdates.Result("F-Cam 1.1-preview9 is available.",url));
        assertNull(shadowOf(host).getNextStartedActivity());
        named(dialog,"Download APK from GitHub").performClick();
        Intent opened = shadowOf(host).getNextStartedActivity();
        assertEquals(Intent.ACTION_VIEW,opened.getAction());
        assertTrue(opened.hasCategory(Intent.CATEGORY_BROWSABLE));
        assertEquals(url,opened.getDataString());
        assertEquals(0,host.taps);
        assertFalse(host.front);
    }

    @Test public void lateUpdateDoesNotReopenSettingsOrLaunchBrowser() {
        host.startViewer();
        feedVideo();
        named("Startup camera, Auto").performClick();
        Dialog original = ShadowDialog.getLatestDialog();
        named(original.getWindow().getDecorView(),"Check for updates").performClick();
        host.onPictureInPictureModeChanged(true,new Configuration());
        host.response.accept(FcamUpdates.CURRENT);
        assertFalse(original.isShowing());
        assertNull(named(original.getWindow().getDecorView(),FcamUpdates.CURRENT.message));
        assertNull(shadowOf(host).getNextStartedActivity());
    }

    private void pointer(View root, int action, float x, float y) {
        MotionEvent event = MotionEvent.obtain(100,110,action,x,y,0);
        root.dispatchTouchEvent(event);
        event.recycle();
    }

    private void tap(View root, View button) {
        float x = bar().getLeft()+button.getLeft()+button.getWidth()/2f;
        float y = bar().getTop()+button.getTop()+button.getHeight()/2f;
        pointer(root,MotionEvent.ACTION_DOWN,x,y);
        pointer(root,MotionEvent.ACTION_UP,x,y);
        waitMs(40);
    }

    private void drag(View root, View button, int x, int y, boolean cancel) {
        float startX = bar().getLeft()+button.getLeft()+button.getWidth()/2f;
        float startY = bar().getTop()+button.getTop()+button.getHeight()/2f;
        pointer(root,MotionEvent.ACTION_DOWN,startX,startY);
        assertFalse(((DockBar)bar()).guides.isShown());
        pointer(root,MotionEvent.ACTION_MOVE,(startX+x)/2,(startY+y)/2);
        pointer(root,MotionEvent.ACTION_MOVE,x,y);
        assertTrue(((DockBar)bar()).guides.isShown());
        pointer(root,cancel ? MotionEvent.ACTION_CANCEL : MotionEvent.ACTION_UP,x,y);
        assertFalse(((DockBar)bar()).guides.isShown());
        waitMs(40);
    }

    @Test public void guidesRequireRealDragAndDisappearOnInterruptions() {
        host.startViewer();
        feedVideo();
        View root = layout(1280,640);
        DockBar strip = (DockBar)bar();
        assertFalse(strip.guides.isShown());
        assertFalse(strip.guides.isClickable());
        int grip = strip.getLeft()+12;
        pointer(root,MotionEvent.ACTION_DOWN,grip,40);
        pointer(root,MotionEvent.ACTION_MOVE,grip+1,41);
        assertFalse(strip.guides.isShown());
        pointer(root,MotionEvent.ACTION_MOVE,grip+40,180);
        assertTrue(strip.guides.isShown());
        host.onPictureInPictureModeChanged(true,new Configuration());
        assertFalse(strip.guides.isShown());
        assertEquals(0f,strip.getTranslationY(),0f);
        host.onPictureInPictureModeChanged(false,new Configuration());
        layout(1280,640);
        pointer(root,MotionEvent.ACTION_DOWN,grip,40);
        pointer(root,MotionEvent.ACTION_MOVE,grip,200);
        assertTrue(strip.guides.isShown());
        host.warning.setVisibility(View.VISIBLE);
        waitMs(220);
        assertFalse(strip.guides.isShown());
        assertEquals(0,host.taps);
    }

    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE)
    public void renderAllSixTargetsAndFollowTheNearestWhileDragging() throws IOException {
        host.startViewer();
        feedVideo();
        View root = layout(1280,640);
        DockBar strip = (DockBar)bar();
        pointer(root,MotionEvent.ACTION_DOWN,640,44);
        for (int i=0;i<6;i++) {
            int x = new int[]{160,640,1120}[i%3];
            pointer(root,MotionEvent.ACTION_MOVE,x,i<3 ? 210 : 430);
            Bitmap guides = Bitmap.createBitmap(1280,640,Bitmap.Config.ARGB_8888);
            strip.guides.draw(new Canvas(guides));
            for (int j=0;j<6;j++) {
                int color = guides.getPixel(new int[]{140,640,1140}[j%3],j<3 ? 44 : 596);
                assertEquals(i==j ? 20 : 12, Color.alpha(color));
                assertEquals(i==j,Color.green(color)>150);
            }
            if (i==4) draw(root,1280,640,"drag-");
            guides.recycle();
        }
        pointer(root,MotionEvent.ACTION_UP,1120,430);
        layout(1280,640);
        assertFalse(strip.guides.isShown());
        assertEquals(1272,strip.getRight());
        assertEquals(624,strip.getBottom());
        assertNull(ShadowDialog.getLatestDialog());
    }

    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Config(qualifiers="w400dp-h320dp-land-mdpi")
    public void compactDragTargetsDoNotOverlap() throws IOException {
        host.startViewer();
        feedVideo();
        View root = layout(400,320);
        pointer(root,MotionEvent.ACTION_DOWN,200,44);
        pointer(root,MotionEvent.ACTION_MOVE,240,146);
        DockBar strip = (DockBar)bar();
        assertTrue(strip.guides.isShown());
        draw(root,400,320,"drag-");
        Bitmap guides = Bitmap.createBitmap(400,320,Bitmap.Config.ARGB_8888);
        strip.guides.draw(new Canvas(guides));
        for (int y : new int[]{28,292}) {
            for (int x : new int[]{65,200,335}) assertTrue(Color.alpha(guides.getPixel(x,y))>0);
            for (int x : new int[]{133,267}) assertEquals(0,Color.alpha(guides.getPixel(x,y)));
        }
        guides.recycle();
        pointer(root,MotionEvent.ACTION_CANCEL,240,146);
        assertFalse(strip.guides.isShown());
    }

    @Test public void dragFromButtonsSnapsToExactlySixPlacesWithoutTapping() {
        host.startViewer();
        feedVideo();
        int width = 1280, height = 640;
        View root = layout(width,height);
        assertEquals((width-bar().getWidth())/2,bar().getLeft());
        assertEquals(16,bar().getTop());
        View[] children = {host.input,named("Startup camera, Auto"),named("Picture-in-picture")};
        for (int pos=0;pos<6;pos++) {
            int col = pos%3;
            int x = new int[]{20,640,1260}[col];
            int y = pos<3 ? 20 : 620;
            drag(root,children[col],x,y,false);
            layout(width,height);
            int span = width - bar().getWidth();
            assertEquals(new int[]{8,span/2,span-8}[col],bar().getLeft());
            assertEquals(pos<3 ? 16 : height-16-bar().getHeight(),bar().getTop());
            assertEquals(0f,bar().getTranslationX(),0f);
            assertEquals(0f,bar().getTranslationY(),0f);
            assertEquals(0,host.taps);
            assertEquals(0,host.requests);
            assertNull(ShadowDialog.getLatestDialog());
        }
        drag(root,host.input,10,10,true);
        layout(400,320);
        assertEquals(392,bar().getRight());
        assertEquals(304,bar().getBottom());
        assertEquals(0,host.taps);
        host.stopViewer();
        host = Robolectric.buildActivity(FakeCamera.class).setup().get();
        host.startViewer();
        layout(width,height);
        assertEquals(width-8,bar().getRight());
        assertEquals(height-16,bar().getBottom());
    }

    @Test public void oneBarUsesOriginalSwitchAndMirrorWithoutOverlap() {
        host.startViewer();
        feedVideo();
        View root = layout(320,320);
        assertSame(bar(),host.input.getParent());
        assertSame(host.input,host.icon.getParent());
        assertSame(host.input,named("Rear camera. Switch to front camera"));
        tap(root,host.input);
        assertTrue(host.front);
        assertEquals(1,host.taps);
        layout(320,320);
        assertTrue(host.mirror.isShown());
        assertSame(host.input,named("Front camera. Switch to rear camera"));
        assertSame(bar(),host.mirror.getParent());
        assertTrue(named("Picture-in-picture").getRight() <= bar().getWidth());
        assertTrue(bar().getLeft() >= 0 && bar().getRight() <= 320);
        tap(root,host.mirror);
        assertEquals(1,host.mirrors);
        assertEquals(1,host.taps);
        tap(root,host.input);
        assertFalse(host.front);
        assertEquals(2,host.taps);
        assertFalse(host.mirror.isShown());
    }

    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE)
    public void landscapeControlLayout() throws IOException { render(1280,640); }

    private void assertPicture(int w, int h, int pictureW, int pictureH) {
        layout(w,h);
        assertEquals(pictureW,host.video.getWidth());
        assertEquals(pictureH,host.video.getHeight());
        assertEquals((w-pictureW)/2,host.video.getLeft());
        assertEquals((h-pictureH)/2,host.video.getTop());
        assertEquals(w,host.warning.getWidth());
        assertEquals(h,host.warning.getHeight());
        assertEquals(1f,host.video.getScaleX(),0f);
        assertEquals(1f,host.video.getScaleY(),0f);
    }

    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE)
    public void dividerFitsTheEntireImageAndKeepsTheBarInThePane() throws IOException {
        host.startViewer();
        feedVideo();
        assertPicture(1280,720,1280,720);
        host.split = true;
        host.onMultiWindowModeChanged(true,new Configuration());
        assertPicture(640,720,640,360);
        View root = layout(640,720);
        assertTrue(bar().getBottom() <= host.video.getTop());
        draw(root,640,720,"split-");
        stream(4000);
        assertButtons(.10f);
        draw(layout(640,720),640,720,"split-idle-");
        assertPicture(480,640,480,270);
        assertPicture(400,640,400,225);
        assertPicture(1000,360,640,360);
        host.split = false;
        host.onMultiWindowModeChanged(false,new Configuration());
        assertPicture(1280,720,1280,720);
        assertEquals(0,host.taps);
    }

    @Test public void changedFrameSizeRefitsAndMissingSignalKeepsLastAspect() {
        host.startViewer();
        feedVideo();
        assertPicture(640,720,640,360);
        CameraBase.frame(host.video,640,480);
        waitMs(200);
        assertPicture(640,720,640,480);
        CameraBase.frame(host.video,0,0);
        waitMs(200);
        assertPicture(640,720,640,480);
        CameraBase.frame(host.video,1920,1080);
        waitMs(200);
        assertPicture(640,720,640,360);
        assertEquals(new Rational(16,9),VideoFit.pictureAspect(960,240));
        assertEquals(new Rational(16,9),VideoFit.pictureAspect(1920,288));
        assertEquals(new Rational(4,3),VideoFit.pictureAspect(640,480));
    }

    @Test public void compactButtonsStayTappableAcrossDividerChanges() {
        host.startViewer();
        host.split = true;
        feedVideo();
        for (int w : new int[]{640,400,320,256,320,640}) {
            View root = layout(w,640);
            tap(root,host.input);
            assertTrue(host.front);
            layout(w,640);
            assertTrue(bar().getLeft() >= 0 && bar().getRight() <= w);
            int right = 0;
            for (View v : new View[]{host.input,named("Startup camera, Auto"),host.mirror,named("Picture-in-picture")}) {
                assertTrue(v.getWidth()>=48 && v.getHeight()>=48);
                assertTrue(v.getLeft()>=right && v.getRight()<=bar().getWidth());
                right = v.getRight();
            }
            tap(root,host.mirror);
            tap(root,host.input);
            assertFalse(host.front);
            feedVideo();
            layout(w,640);
            tap(root,named("Startup camera, Auto"));
            assertTrue(ShadowDialog.getLatestDialog().isShowing());
            ShadowDialog.getLatestDialog().dismiss();
            waitMs(50);
            tap(root,named("Picture-in-picture"));
        }
        assertEquals(12,host.taps);
        assertEquals(6,host.mirrors);
        assertEquals(6,host.requests);
    }

    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Config(qualifiers="w400dp-h320dp-land-mdpi")
    public void compactControlLayout() throws IOException { render(400,320); }

    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Config(qualifiers="w1004dp-h565dp-land-xhdpi")
    public void highDensityControlLayout() throws IOException { render(2008,1130); }

    private ViewGroup layout(int w, int h) {
        ViewGroup root = host.findViewById(android.R.id.content);
        root.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.EXACTLY));
        root.layout(0,0,w,h);
        return root;
    }

    private void render(int w, int h) throws IOException {
        host.startViewer();
        feedVideo();
        ViewGroup root = layout(w,h);
        int density = Math.round(host.getResources().getDisplayMetrics().density);
        View pip = named("Picture-in-picture"), settings = named("Startup camera, Auto");
        assertTrue(pip.getWidth() >= 48*density && pip.getHeight() >= 48*density);
        assertTrue(settings.getWidth() >= 48*density && settings.getHeight() >= 48*density);
        assertTrue(settings.getRight() <= pip.getLeft());
        View strip = (View) pip.getParent();
        assertTrue(strip.getRight() <= w && strip.getLeft() >= 0);
        assertSame(strip,host.input.getParent());
        assertTrue(host.input.getRight() <= settings.getLeft());
        assertEquals(2, ((TextView)settings).getLineCount());
        draw(root,w,h,"bar-");
        draw(strip,strip.getWidth(),strip.getHeight(),"rear-");
        settings.performClick();
        View panel = ShadowDialog.getLatestDialog().findViewById(android.R.id.content);
        int width = Math.min(w-32*density,420*density);
        panel.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.AT_MOST));
        panel.layout(0,0,width,panel.getMeasuredHeight());
        assertTrue(named(panel,"Front camera").getBottom() <= panel.getHeight());
        View check = named(panel,"Check for updates");
        assertTrue(check.getHeight() >= 48*density);
        assertTrue(check.getWidth() <= width);
        draw(panel,width,panel.getHeight(),"settings-");
        ScrollView scroll = (ScrollView)check.getParent().getParent();
        assertTrue(check.getBottom() <= scroll.getHeight());
        check.performClick();
        host.response.accept(new FcamUpdates.Result("F-Cam 1.1-preview9 is available.",
                "https://github.com/HamzaETTH/Enhanced-Head-Unit-Backup-Camera/releases/download/fcam-v9/FCam-1.1-preview9.apk"));
        panel.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.AT_MOST));
        panel.layout(0,0,width,panel.getMeasuredHeight());
        assertTrue(check.getBottom() <= scroll.getHeight());
        assertTrue(check.getTop() >= scroll.getScrollY());
        assertTrue(check.getBottom() - scroll.getScrollY() <= scroll.getHeight());
        draw(panel,width,panel.getHeight(),"update-");
        ShadowDialog.getLatestDialog().dismiss();
        host.input.performClick();
        feedVideo();
        layout(w,h);
        assertTrue(host.mirror.isShown());
        assertTrue(host.mirror.getLeft() >= settings.getRight());
        assertTrue(host.mirror.getRight() <= pip.getLeft());
        assertTrue(pip.getRight() <= strip.getWidth());
        draw(strip,strip.getWidth(),strip.getHeight(),"front-");
    }

    void draw(View view, int w, int h, String name) throws IOException {
        Bitmap image = Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(image);
        canvas.drawColor(Color.rgb(44,55,63));
        view.draw(canvas);
        File out = new File("build/previews",name+w+".png");
        out.getParentFile().mkdirs();
        try (FileOutputStream file = new FileOutputStream(out)) {
            assertTrue(image.compress(Bitmap.CompressFormat.PNG,100,file));
        }
    }
}
