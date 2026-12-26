package io.github.hamzaetth.backupcamera.app;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import io.github.hamzaetth.backupcamera.ManualRear;

/** Returning from Settings or resizing the window never triggers another launch. */
public final class CameraActivity extends Activity {
    private boolean freshTap;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        freshTap = state == null && fromLauncher(getIntent());
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        freshTap = fromLauncher(intent);
    }

    private boolean fromLauncher(Intent intent) {
        return Intent.ACTION_MAIN.equals(intent.getAction())
                && intent.hasCategory(Intent.CATEGORY_LAUNCHER)
                && (intent.getFlags() & Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) == 0;
    }

    @Override protected void onResume() {
        super.onResume();
        boolean launch = freshTap;
        freshTap = false;
        update(launch);
    }

    private void update(boolean launch) {
        ManualRear.cancel();
        if (!ManualRear.supported(this)) {
            show(R.string.unsupported_title, R.string.unsupported, R.string.close, this::finish);
            return;
        }
        ReverseState state = ReverseState.current();
        if (state == ReverseState.ACTIVE) {
            show(R.string.reverse_title, R.string.reverse, R.string.close, this::finish);
        } else if (state == ReverseState.UNKNOWN) {
            show(R.string.unknown_title, R.string.unknown, R.string.retry, () -> update(true));
        } else if (!CameraService.ready()) {
            show(R.string.setup_title, R.string.setup, R.string.settings, this::settings);
        } else if (!launch) {
            show(R.string.ready_title, R.string.ready, R.string.open, () -> update(true));
        } else if (CameraService.open(this)) {
            finish();
        } else {
            show(R.string.failed_title, R.string.failed, R.string.retry, () -> update(true));
        }
    }

    private void settings() {
        try {
            startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
        } catch (RuntimeException unavailable) {
            show(R.string.setup_title, R.string.no_settings, R.string.close, this::finish);
        }
    }

    private void show(int title, int body, int label, Runnable action) {
        setContentView(R.layout.setup);
        ((TextView) findViewById(R.id.heading)).setText(title);
        ((TextView) findViewById(R.id.message)).setText(body);
        findViewById(R.id.disclosure).setVisibility(title == R.string.setup_title ? View.VISIBLE : View.GONE);
        Button button = findViewById(R.id.action);
        button.setText(label);
        button.setOnClickListener(v -> action.run());
    }
}
