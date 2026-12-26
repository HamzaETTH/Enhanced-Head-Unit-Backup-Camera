package io.github.hamzaetth.backupcamera;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import java.util.function.BooleanSupplier;

/** Invoke only from a user action in a foreground activity. */
public final class CameraShortcut {
    private CameraShortcut() {}

    public static boolean open(Activity host, BooleanSupplier clear) {
        return open(host, false, clear);
    }

    /** A launcher may request F-Cam beside itself. The only app started here is F-Cam. */
    public static boolean open(Activity host, boolean adjacent, BooleanSupplier clear) {
        ManualRear.cancel();
        try {
            PackageManager pm = host.getPackageManager();
            Intent camera = pm.getLaunchIntentForPackage("com.microntek.frontview");
            if (camera == null || !ManualRear.targetsCamera(camera)) return false;
            if (adjacent) {
                camera.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT);
            } else if (host.isInMultiWindowMode()) {
                // The host already occupies the selected pane. Do not target the other pane.
                camera.removeFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT);
            }
            if (!clear.getAsBoolean()) return false;
            host.startActivity(camera);
            ManualRear.launched(host, clear, camera);
            return true;
        } catch (RuntimeException unavailable) {
            ManualRear.cancel();
            return false;
        }
    }
}
