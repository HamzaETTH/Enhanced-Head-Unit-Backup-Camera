package preview.fcam;

import android.app.Dialog;
import android.app.PictureInPictureParams;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.view.Gravity;
import android.os.Bundle;
import android.os.Looper;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.Duration;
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
        @Override public boolean isInMultiWindowMode() { return split; }
        int taps, requests, resets, mirrors;
        View video, input, mirror, warning;
        ImageView icon;
        @Override public void onCreate(Bundle bundle) {
            super.onCreate(bundle);
            FrameLayout stage = new FrameLayout(this);
            setContentView(stage);
            video = add(stage, SURFACE);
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

    @Test public void splitPipAndSignalLossKeepFullOpacity() {
        host.startViewer();
        stream(5000);
        host.split = true;
        host.onMultiWindowModeChanged(true,new Configuration());
        stream(4400);
        assertButtons(1f);
        host.split = false;
        host.onMultiWindowModeChanged(false,new Configuration());
        stream(4400);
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
        pointer(root,MotionEvent.ACTION_MOVE,(startX+x)/2,(startY+y)/2);
        pointer(root,MotionEvent.ACTION_MOVE,x,y);
        pointer(root,cancel ? MotionEvent.ACTION_CANCEL : MotionEvent.ACTION_UP,x,y);
        waitMs(40);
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
        draw(panel,width,panel.getHeight(),"settings-");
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
