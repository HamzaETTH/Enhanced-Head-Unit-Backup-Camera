package preview.fcam;

import android.app.Activity;
import android.app.Dialog;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import static android.view.ViewGroup.LayoutParams.MATCH_PARENT;
import static android.view.ViewGroup.LayoutParams.WRAP_CONTENT;

/** Only camera controls float above the picture. The OEM warning layer stays intact. */
final class CameraBar {
    private static final int WHITE = 0xfff3f7f8, MINT = 0xff73ebc8, TEXT = 0xffc4ced3;
    private final Activity host;
    private final DockBar strip;
    private final FrameLayout selector;
    private final TextView source, startup, pip, unavailable, mini;
    private boolean small, blocked;
    private static final long IDLE_MS = 3000;
    private long visibleUntil;
    private boolean faded;
    private final SharedPreferences prefs;
    private Dialog dialog;

    CameraBar(Activity host, boolean supportsPip, Runnable request) {
        this.host = host;
        prefs = host.getSharedPreferences("camera_startup", Activity.MODE_PRIVATE);
        strip = new DockBar(host);
        strip.setBackground(box(0xe6151b1f, 12));
        // Move the OEM controls with their actual icons, listeners and IDs intact.
        selector = moveButton(CameraBase.SWITCH, 64);
        View icon = selector.findViewById(CameraBase.ICON);
        FrameLayout.LayoutParams iconPos = new FrameLayout.LayoutParams(dp(28), dp(28),
                Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        iconPos.topMargin = dp(4);
        icon.setLayoutParams(iconPos);
        source = label("", 15, WHITE);
        source.setGravity(Gravity.CENTER);
        source.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        FrameLayout.LayoutParams labelPos = new FrameLayout.LayoutParams(MATCH_PARENT, dp(20), Gravity.BOTTOM);
        labelPos.bottomMargin = dp(4);
        selector.addView(source, labelPos);
        startup = control("");
        startup.setPadding(dp(8), 0, dp(8), 0);
        updateStartupLabel();
        startup.setOnClickListener(v -> choices());
        strip.addView(startup, dp(116), dp(56));
        moveButton(CameraBase.MIRROR, 48).setContentDescription("Mirror front camera");
        pip = new PipButton(host);
        pip.setContentDescription("Picture-in-picture");
        pip.setBackground(press());
        pip.setOnClickListener(v -> request.run());
        if (supportsPip) strip.addView(pip, dp(48), dp(56));
        host.addContentView(strip, strip.placement());

        // The portrait resource has a fixed-size preview. Fill the actual pane instead.
        View preview = host.findViewById(CameraBase.SURFACE);
        unavailable = label("No video", 20, WHITE);
        unavailable.setGravity(Gravity.CENTER);
        unavailable.setBackgroundColor(Color.BLACK);
        unavailable.setVisibility(View.GONE);
        mini = label("", 14, WHITE);
        mini.setPadding(dp(8), dp(4), dp(8), dp(4));
        mini.setBackground(box(0xd9151b1f, 4));
        mini.setVisibility(View.GONE);
        if (preview != null) {
            ViewGroup.LayoutParams p = preview.getLayoutParams();
            p.width = p.height = MATCH_PARENT;
            preview.setLayoutParams(p);
            FrameLayout stage = (FrameLayout) preview.getParent();
            View warning = host.findViewById(CameraBase.WARNING);
            int at = stage.indexOfChild(warning);
            // Preserve the factory warning above these layers, including in PiP.
            stage.addView(unavailable, at, new FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT));
            stage.addView(mini, at + 1, new FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT,
                    Gravity.TOP | Gravity.START));
        }
    }

    private FrameLayout moveButton(int id, int width) {
        FrameLayout button = host.findViewById(id);
        ((ViewGroup)button.getParent()).removeView(button);
        button.setBackground(press());
        button.setFocusable(true);
        strip.addView(button, dp(width), dp(56));
        return button;
    }

    // Only the full-screen controls fade. Never dim the video, warnings or PiP label.
    boolean reveal() {
        visibleUntil = android.os.SystemClock.elapsedRealtime() + IDLE_MS;
        if (!faded) return false;
        faded = false;
        strip.animate().cancel();
        strip.setAlpha(1f);
        return true;
    }

    void idle(boolean canFade) {
        if (!canFade || small || blocked || (dialog != null && dialog.isShowing())
                || host.getSystemService(android.view.accessibility.AccessibilityManager.class)
                        .isTouchExplorationEnabled()) {
            reveal();
        } else if (!faded && android.os.SystemClock.elapsedRealtime() >= visibleUntil) {
            faded = true;
            strip.animate().alpha(.10f).setDuration(260).start();
        }
    }

    FeedPolicy.Mode mode() {
        try { return FeedPolicy.Mode.valueOf(prefs.getString("mode", "AUTO")); }
        catch (IllegalArgumentException badValue) { return FeedPolicy.Mode.AUTO; }
    }

    private void updateStartupLabel() {
        String caption = "Startup camera";
        String choice = name(mode());
        SpannableString label = new SpannableString(caption + "\n" + choice);
        label.setSpan(new RelativeSizeSpan(.8f), 0, caption.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        label.setSpan(new ForegroundColorSpan(TEXT), 0, caption.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        startup.setText(label);
        startup.setContentDescription(caption + ", " + choice);
    }

    private static String name(FeedPolicy.Mode mode) {
        return mode == FeedPolicy.Mode.AUTO ? "Auto" : mode == FeedPolicy.Mode.REAR ? "Rear" : "Front";
    }

    void status(boolean front, FeedPolicy.Result state) {
        reveal();
        boolean lost = state == FeedPolicy.Result.UNAVAILABLE;
        String camera = front ? "Front" : "Rear";
        mini.setText(camera);
        unavailable.setVisibility(lost ? View.VISIBLE : View.GONE);
        source.setText(camera);
        source.setTextColor(lost ? 0xffffce85 : WHITE);
        selector.setContentDescription(camera + (lost ? " camera, no video" : " camera")
                + (front ? ". Switch to rear camera" : ". Switch to front camera"));
        pip.setEnabled(state == FeedPolicy.Result.LIVE);
        pip.setAlpha(pip.isEnabled() ? 1f : .46f);
    }

    void pip(boolean value) {
        small = value;
        updateVisibility();
    }

    void warning(boolean value) {
        if (blocked == value) return;
        blocked = value;
        updateVisibility();
    }

    private void updateVisibility() {
        if (small || blocked) dismiss();
        strip.setVisibility(small || blocked ? View.GONE : View.VISIBLE);
        mini.setVisibility(small && !blocked ? View.VISIBLE : View.GONE);
    }

    void dismiss() {
        strip.cancelDrag();
        if (dialog != null) dialog.dismiss();
        dialog = null;
    }

    private void choices() {
        if (host.isFinishing() || host.isInPictureInPictureMode()) return;
        dismiss();
        dialog = new Dialog(host);
        dialog.setOnDismissListener(ignored -> reveal());
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        ScrollView scroll = new ScrollView(host);
        LinearLayout panel = new LinearLayout(host);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(20), dp(16), dp(20), dp(12));
        panel.setBackground(box(0xff151b1f, 16));
        TextView title = label("Which camera opens first?", 22, WHITE);
        title.setAccessibilityHeading(true);
        panel.addView(title);
        TextView detail = label("Auto starts with the rear camera. If there’s no signal, it switches to the front camera.", 16, TEXT);
        detail.setPadding(0, dp(8), 0, dp(12));
        panel.addView(detail);
        for (FeedPolicy.Mode option : FeedPolicy.Mode.values()) {
            boolean selected = mode() == option;
            String choice = option == FeedPolicy.Mode.AUTO ? "Auto" : name(option) + " camera";
            TextView row = control(choice);
            row.setContentDescription(choice + (selected ? ", selected" : ""));
            row.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
            row.setTextColor(selected ? MINT : WHITE);
            row.setSelected(selected);
            if (selected) {
                row.setText(String.format(java.util.Locale.ROOT, "%s   ✓", choice));
                row.setBackground(box(0xff243234, 8));
            }
            row.setOnClickListener(v -> {
                prefs.edit().putString("mode", option.name()).apply();
                updateStartupLabel();
                dismiss();
            });
            panel.addView(row, MATCH_PARENT, dp(56));
        }
        scroll.addView(panel);
        dialog.setContentView(scroll);
        dialog.setCanceledOnTouchOutside(true);
        Window window = dialog.getWindow();
        window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        int width = host.getWindow().getDecorView().getWidth();
        window.setLayout(width > dp(320) ? Math.min(width - dp(32), dp(420)) : MATCH_PARENT,
                WRAP_CONTENT);
        dialog.show();
    }

    private TextView label(String caption, int size, int color) {
        TextView view = new TextView(host);
        view.setText(caption);
        view.setTextColor(color);
        view.setTextSize(size);
        view.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        return view;
    }

    private TextView control(String text) {
        TextView view = label(text, 17, MINT);
        view.setGravity(Gravity.CENTER);
        view.setPadding(dp(12), 0, dp(12), 0);
        view.setFocusable(true);
        view.setBackground(press());
        return view;
    }

    private RippleDrawable press() {
        return new RippleDrawable(android.content.res.ColorStateList.valueOf(0x44ffffff), null,
                box(WHITE, 8));
    }

    private GradientDrawable box(int color, int radius) {
        GradientDrawable shape = new GradientDrawable();
        shape.setCornerRadius(dp(radius));
        shape.setColor(color);
        return shape;
    }

    private int dp(int size) { return Math.round(size * host.getResources().getDisplayMetrics().density); }

    private static final class PipButton extends android.widget.Button {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        PipButton(Activity context) {
            super(context);
            setPadding(0, 0, 0, 0);
            setStateListAnimator(null);
            paint.setColor(WHITE);
        }

        @Override protected void onDraw(Canvas canvas) {
            float unit = Math.min(getWidth(), getHeight()) / 48f;
            canvas.save();
            canvas.translate((getWidth() - 56*unit)/2f, (getHeight() - 56*unit)/2f);
            canvas.scale(unit, unit);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(2f);
            canvas.drawRoundRect(14, 18, 42, 38, 3, 3, paint);
            paint.setStyle(Paint.Style.FILL);
            canvas.drawRoundRect(27, 26, 39, 35, 1, 1, paint);
            canvas.restore();
        }
    }
}
