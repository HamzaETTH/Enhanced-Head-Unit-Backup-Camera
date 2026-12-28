package preview.fcam;

import android.app.Activity;
import android.app.PictureInPictureParams;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Rect;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.view.MotionEvent;
import android.view.SurfaceView;
import android.view.View;
import android.widget.Toast;

/** Inserted between the original MainActivity and Activity. The OEM still owns the video. */
public abstract class CameraBase extends Activity {
    static final String TAG = "FCamPreview";
    static final int SURFACE = 0x7f030009, SWITCH = 0x7f030006, MIRROR = 0x7f030003;
    static final int WARNING = 0x7f03000a, ICON = 0x7f030008;
    private final FeedPolicy feed = new FeedPolicy();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = this::check;
    private CameraBar bar;
    private VideoFit videoFit;
    private volatile long frameSize;
    private boolean active, automated, switching, inPip, waitingForSurface;
    private boolean installed, eligible, touching, revealOnly;
    private int switchVisibility, mirrorVisibility;
    private FeedPolicy.Result lastResult;

    // Tiny typed bridges implemented in the verified factory class.
    protected abstract boolean enhancedTwoInputs();
    protected abstract boolean enhancedReversing();
    protected abstract boolean enhancedFront();
    protected abstract void enhancedChoose(boolean front);
    protected abstract void enhancedResetSignal();

    boolean supported() {
        return "QCM6125".equals(Build.MODEL) && enhancedTwoInputs()
                && findViewById(SWITCH) instanceof android.widget.FrameLayout
                && findViewById(MIRROR) instanceof android.widget.FrameLayout
                && findViewById(SWITCH).findViewById(ICON) != null
                && findViewById(SWITCH).getVisibility() == View.VISIBLE
                && findViewById(MIRROR).getVisibility() == View.VISIBLE;
    }

    private boolean clear() {
        try {
            return !enhancedReversing();
        } catch (RuntimeException | LinkageError unavailable) {
            return false;
        }
    }

    /** Block camera routing commands if reverse is active or unreadable. */
    public final boolean allowCommand(String command) {
        return !eligible || !command.startsWith("ctl_camera=") || clear();
    }

    FcamUpdates updates() { return FcamUpdates.forApp(this); }

    private void install() {
        installed = true;
        eligible = supported();
        if (!eligible) return;
        boolean pip = getPackageManager().hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE);
        bar = new CameraBar(this, pip, this::floatVideo, updates());
        videoFit = new VideoFit(this);
        videoFit.attach(findViewById(SURFACE));
        Log.i(TAG, "two inputs, PiP feature=" + pip);
    }

    /** True runs the original resume path once per visible session. */
    public final boolean startViewer() {
        if (!installed) install();
        if (!eligible) return true;
        if (isFinishing() || !clear()) {
            if (!isFinishing()) finish();
            return false;
        }
        // PiP entry, expansion and focus changes must not reset the selected input.
        if (active) return false;
        active = true;
        touching = revealOnly = false;
        bar.reveal();
        switching = false;
        lastResult = null;
        FeedPolicy.Mode mode = bar.mode();
        boolean front = feed.begin(mode, now());
        enhancedChoose(front);
        findViewById(MIRROR).setVisibility(front ? View.VISIBLE : View.GONE);
        waitingForSurface = true;
        bar.status(front, FeedPolicy.Result.WAIT);
        Log.i(TAG, "start " + mode + " " + (front ? "front" : "rear"));
        handler.post(tick);
        return true;
    }

    /** Called before the OEM onStop and exit paths, including PiP dismissal. */
    public final void stopViewer() {
        active = false;
        handler.removeCallbacks(tick);
        feed.stop();
        if (bar != null) {
            bar.dismiss();
            bar.reveal();
        }
        if (inPip) showPip(false);
    }

    /** Called by the original switch and mirror listeners before any routing. */
    public final boolean permitTap(boolean changeInput) {
        if (!eligible) return true;
        if (!active || !clear() || isFinishing() || inPip) return false;
        if (!changeInput) return true;
        boolean next = !enhancedFront();
        if (!automated) feed.manual(next, now());
        switching = true;
        lastResult = null;
        bar.status(next, FeedPolicy.Result.WAIT);
        Log.i(TAG, (automated ? "auto " : "manual ") + (next ? "front" : "rear"));
        return true;
    }

    public final void rearSignal(boolean present) {
        if (active) feed.rearSignal(present, now());
    }

    private static long now() { return SystemClock.elapsedRealtime(); }

    @Override public boolean dispatchTouchEvent(MotionEvent event) {
        if (active && !inPip && bar != null) {
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                // The first touch wakes faded controls without changing inputs.
                revealOnly = bar.reveal();
                touching = true;
            }
            boolean consume = revealOnly;
            if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                touching = revealOnly = false;
                bar.reveal();
            }
            if (consume) return true;
        }
        return super.dispatchTouchEvent(event);
    }

    @Override public void onMultiWindowModeChanged(boolean multi, Configuration config) {
        super.onMultiWindowModeChanged(multi, config);
        if (bar != null) bar.reveal();
    }

    // Native callbacks may arrive on a producer thread. Never retain the buffer or index.
    public static void frame(View surface, int width, int height) {
        Context context = surface.getContext();
        while (context instanceof ContextWrapper && !(context instanceof CameraBase)) {
            Context base = ((ContextWrapper) context).getBaseContext();
            if (base == context) return;
            context = base;
        }
        if (!(context instanceof CameraBase)) return;
        CameraBase host = (CameraBase)context;
        if (width <= 0 || height <= 0) host.feed.clearFrames();
        else {
            // Publish a consistent width/height pair. The UI tick owns all layout work.
            long size = ((long)width << 32) | height;
            if (host.frameSize != size) host.frameSize = size;
            host.feed.frame(now(), width, height);
        }
    }

    boolean surfaceReady() {
        View video = findViewById(SURFACE);
        return video instanceof SurfaceView && video.isShown()
                && ((SurfaceView)video).getHolder().getSurface().isValid();
    }

    private void check() {
        if (!active || isFinishing()) return;
        if (!clear()) {
            Log.i(TAG, "yielding to factory camera");
            stopViewer();
            finish();
            return;
        }
        videoFit.update(frameSize);
        View warning = findViewById(WARNING);
        boolean blocked = warning != null && warning.isShown();
        bar.warning(blocked);
        if (!surfaceReady() || blocked) {
            if (!waitingForSurface) {
                waitingForSurface = true;
                feed.clearFrames();
                lastResult = null;
                bar.status(enhancedFront(), FeedPolicy.Result.UNAVAILABLE);
            }
        } else {
            if (waitingForSurface) {
                waitingForSurface = false;
                feed.surfaceReady(now());
            }
            FeedPolicy.Result result = feed.evaluate(now());
            if (result == FeedPolicy.Result.TRY_FRONT) {
                if (!inPip && !enhancedFront() && clear()) {
                    automated = true;
                    try { findViewById(SWITCH).performClick(); }
                    finally { automated = false; }
                }
            } else if (result != lastResult) {
                lastResult = result;
                if (result == FeedPolicy.Result.LIVE && switching) {
                    // Clear a stale no-signal image only after fresh frames on the new input.
                    switching = false;
                    enhancedResetSignal();
                }
                bar.status(enhancedFront(), result);
                Log.i(TAG, (enhancedFront() ? "front " : "rear ") + result);
            }
        }
        if (active) {
            bar.idle(!touching && !inPip
                    && !waitingForSurface && lastResult == FeedPolicy.Result.LIVE);
            handler.postDelayed(tick, 180);
        }
    }

    private void floatVideo() {
        if (!active || isFinishing() || inPip || !clear() || !surfaceReady() || !feed.live(now())) return;
        View warning = findViewById(WARNING);
        if (warning != null && warning.isShown()) return;
        View video = findViewById(SURFACE);
        Rect bounds = new Rect();
        if (!video.getGlobalVisibleRect(bounds)) return;
        PictureInPictureParams params = new PictureInPictureParams.Builder()
                .setAspectRatio(videoFit.pipAspect())
                .setSourceRectHint(bounds).setAutoEnterEnabled(false).build();
        try {
            if (enterPictureInPictureMode(params)) return;
        } catch (RuntimeException denied) {
            Log.w(TAG, "PiP request denied");
        }
        Toast.makeText(this, "Picture-in-picture unavailable", Toast.LENGTH_SHORT).show();
    }

    @Override public void onPictureInPictureModeChanged(boolean pip, Configuration config) {
        super.onPictureInPictureModeChanged(pip, config);
        showPip(pip);
    }

    private void showPip(boolean pip) {
        if (bar == null || inPip == pip) return;
        touching = revealOnly = false;
        bar.reveal();
        inPip = pip;
        View selector = findViewById(SWITCH), mirror = findViewById(MIRROR);
        if (pip) {
            switchVisibility = selector.getVisibility();
            mirrorVisibility = mirror.getVisibility();
        }
        selector.setVisibility(pip ? View.GONE : switchVisibility);
        mirror.setVisibility(pip ? View.GONE : mirrorVisibility);
        bar.pip(pip);
    }
}
