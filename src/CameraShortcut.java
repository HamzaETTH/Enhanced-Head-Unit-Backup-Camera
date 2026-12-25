package io.github.hamzaetth.backupcamera;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import java.util.function.BooleanSupplier;

/** Invoke only from a user action in a foreground activity. */
public final class CameraShortcut {
    private CameraShortcut() {}

    public static boolean open(Activity host, boolean withWaze, BooleanSupplier clear) {
        ManualRear.cancel();
        if (!clear.getAsBoolean()) return false;
        PackageManager pm = host.getPackageManager();
        Intent camera = pm.getLaunchIntentForPackage("com.microntek.frontview");
        if (camera == null || !ManualRear.targetsCamera(camera)) return false;
        camera.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            if (withWaze) {
                Intent map = pm.getLaunchIntentForPackage("com.waze");
                if (map == null) return false;
                map.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                camera.addFlags(Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT);
                host.startActivities(new Intent[]{map, camera});
            } else {
                host.startActivity(camera);
            }
            ManualRear.launched(host, clear, camera);
            return true;
        } catch (RuntimeException unavailable) {
            ManualRear.cancel();
            return false;
        }
    }
}
