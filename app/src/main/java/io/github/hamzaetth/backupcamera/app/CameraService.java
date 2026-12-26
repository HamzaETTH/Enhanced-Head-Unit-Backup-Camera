package io.github.hamzaetth.backupcamera.app;

import android.accessibilityservice.AccessibilityService;
import android.app.Activity;
import android.app.KeyguardManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.view.accessibility.AccessibilityEvent;

import io.github.hamzaetth.backupcamera.CameraShortcut;
import io.github.hamzaetth.backupcamera.ManualRear;

/** Activity and service share the main looper. Only a shortcut starts the short polling window. */
public final class CameraService extends AccessibilityService {
    private static CameraService connected;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable check = this::checkWindow;
    private final BroadcastReceiver sleep = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            cancel();
        }
    };

    @Override protected void onServiceConnected() {
        super.onServiceConnected();
        if (connected == this) return;
        registerReceiver(sleep, new IntentFilter(Intent.ACTION_SCREEN_OFF), RECEIVER_NOT_EXPORTED);
        connected = this;
    }

    static boolean ready() {
        return connected != null;
    }

    static boolean open(Activity host, boolean withWaze) {
        CameraService service = connected;
        if (service == null) return false;
        service.cancel();
        if (!CameraShortcut.open(host, withWaze, service::clear)) return false;
        if (ManualRear.pending()) service.handler.postDelayed(service.check, 250);
        return true;
    }

    private boolean clear() {
        return connected == this && getSystemService(PowerManager.class).isInteractive()
                && !getSystemService(KeyguardManager.class).isKeyguardLocked()
                && ReverseState.current() == ReverseState.CLEAR;
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent event) {
        if (connected == this && ManualRear.pending()) checkWindow();
    }

    private void checkWindow() {
        if (connected != this) return;
        ManualRear.check(this, this::clear);
        if (!ManualRear.pending()) {
            handler.removeCallbacks(check);
        } else if (!handler.hasCallbacks(check)) {
            handler.postDelayed(check, 250);
        }
    }

    private void cancel() {
        handler.removeCallbacks(check);
        if (connected == this) ManualRear.cancel();
    }

    @Override public void onInterrupt() {
        cancel();
    }

    private void disconnect() {
        if (connected != this) return;
        cancel();
        connected = null;
        unregisterReceiver(sleep);
    }

    @Override public boolean onUnbind(Intent intent) {
        disconnect();
        return super.onUnbind(intent);
    }

    @Override public void onDestroy() {
        disconnect();
        super.onDestroy();
    }
}
