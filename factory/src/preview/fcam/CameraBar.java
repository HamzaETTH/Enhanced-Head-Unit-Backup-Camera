package preview.fcam;

import android.app.Activity;
import android.app.Dialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.view.Gravity;
import android.view.View;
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
    private int paneWidth;
    private static final long IDLE_MS = 3000;
    private long visibleUntil;
    private boolean faded;
    private final SharedPreferences prefs;
    private final FcamUpdates updates;
    private Dialog dialog;

    CameraBar(Activity host, boolean supportsPip, Runnable request, FcamUpdates updates) {
        this.host = host;
        this.updates = updates;
        prefs = host.getSharedPreferences("camera_startup", Activity.MODE_PRIVATE);
        strip = new DockBar(host);
        strip.setBackground(box(0xe6151b1f, 12));
        // Move the OEM controls with their actual icons, listeners and IDs intact.
        selector = moveButton(CameraBase.SWITCH, 56);
        View icon = selector.findViewById(CameraBase.ICON);
        FrameLayout.LayoutParams iconPos = new FrameLayout.LayoutParams(dp(24), dp(24),
                Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        iconPos.topMargin = dp(2);
        icon.setLayoutParams(iconPos);
        source = label("", 14, WHITE);
        source.setGravity(Gravity.CENTER);
        source.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        FrameLayout.LayoutParams labelPos = new FrameLayout.LayoutParams(MATCH_PARENT, dp(20), Gravity.BOTTOM);
        labelPos.bottomMargin = dp(2);
        selector.addView(source, labelPos);
        startup = control("");
        startup.setPadding(dp(4), 0, dp(4), 0);
        updateStartupLabel();
        startup.setOnClickListener(v -> choices());
        strip.addView(startup, dp(108), dp(48));
        moveButton(CameraBase.MIRROR, 48).setContentDescription("Mirror front camera");
        pip = new PipButton(host);
        pip.setContentDescription("Picture-in-picture");
        pip.setBackground(press());
        pip.setOnClickListener(v -> request.run());
        if (supportsPip) strip.addView(pip, dp(48), dp(48));
        strip.onPaneWidth = this::resize;
        host.addContentView(strip.guides, new FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT));
        host.addContentView(strip, strip.placement());

        // Control positions use the entire window, including any black bars.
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
        strip.addView(button, dp(width), dp(48));
        return button;
    }

    private void resize(int width) {
        if (width <= 0 || width == paneWidth) return;
        paneWidth = width;
        strip.cancelDrag();
        int settingWidth = dp(width < dp(276) ? 48 : width < dp(480) ? 80 : 108);
        ViewGroup.LayoutParams p = startup.getLayoutParams();
        if (p.width != settingWidth) {
            p.width = settingWidth;
            updateStartupLabel();
        }
        if (dialog != null) sizeDialog(dialog.getWindow());
    }

    // Fade only the controls in full screen and split screen. Leave video and warnings alone.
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
        String caption = paneWidth > 0 && paneWidth < dp(480) ? "Startup" : "Startup camera";
        String choice = name(mode());
        SpannableString label = new SpannableString(caption + "\n" + choice);
        label.setSpan(new RelativeSizeSpan(.8f), 0, caption.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        label.setSpan(new ForegroundColorSpan(TEXT), 0, caption.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        startup.setText(paneWidth > 0 && paneWidth < dp(276) ? choice : label);
        startup.setContentDescription("Startup camera, " + choice);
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
        scroll.setBackground(box(0xff151b1f, 16));
        scroll.setClipToOutline(true);
        boolean compact = ((View)strip.getParent()).getHeight() < dp(400);
        LinearLayout panel = new LinearLayout(host);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(20), dp(compact ? 8 : 16), dp(20), dp(compact ? 8 : 12));
        TextView title = label("Which camera opens first?", compact ? 20 : 22, WHITE);
        title.setAccessibilityHeading(true);
        panel.addView(title);
        TextView detail = label("Auto starts with the rear camera. If there’s no signal, it switches to the front camera.", compact ? 15 : 16, TEXT);
        detail.setPadding(0, dp(compact ? 4 : 8), 0, dp(compact ? 4 : 12));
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
            row.setMinHeight(dp(compact ? 48 : 56));
            panel.addView(row, MATCH_PARENT, WRAP_CONTENT);
        }
        addUpdates(panel,scroll,dialog,compact);
        scroll.addView(panel);
        dialog.setContentView(scroll);
        dialog.setCanceledOnTouchOutside(true);
        Window window = dialog.getWindow();
        window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        sizeDialog(window);
        dialog.show();
    }

    // The factory resource table stays byte-for-byte intact. Preview labels are in code.
    @android.annotation.SuppressLint("SetTextI18n")
    private void addUpdates(LinearLayout panel, ScrollView scroll, Dialog owner, boolean compact) {
        View divider = new View(host);
        divider.setBackgroundColor(0xff364247);
        panel.addView(divider,MATCH_PARENT,dp(1));
        String version = updates.installed == null ? "F-Cam" : "F-Cam " + updates.installed;
        TextView about = label(version + "   ·   Made by HamzaETTH",14,TEXT);
        about.setGravity(Gravity.CENTER);
        about.setPadding(0,dp(compact ? 8 : 12),0,dp(compact ? 4 : 8));
        panel.addView(about,MATCH_PARENT,WRAP_CONTENT);
        TextView status = label("",15,WHITE);
        status.setGravity(Gravity.CENTER);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        status.setPadding(0,dp(compact ? 8 : 0),0,dp(compact ? 4 : 8));
        status.setVisibility(View.GONE);
        panel.addView(status,MATCH_PARENT,WRAP_CONTENT);
        TextView action = control("Check for updates");
        action.setMinHeight(dp(48));
        action.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x4473ebc8),
                box(0xff243234,8),null));
        action.setOnClickListener(v -> {
            action.setEnabled(false);
            action.setText("Checking GitHub…");
            about.setVisibility(View.VISIBLE);
            status.setVisibility(View.GONE);
            updates.check(result -> {
                // Never act on a response after the dialog was dismissed, replaced or hidden.
                if (dialog != owner || !owner.isShowing() || host.isFinishing() || host.isDestroyed()) return;
                // On a short display, reuse the version line so the button stays under the finger.
                if (compact) about.setVisibility(View.GONE);
                status.setText(result.message);
                status.setVisibility(View.VISIBLE);
                action.setEnabled(true);
                action.setText(result.url == null ? "Check for updates" : "Download APK from GitHub");
                if (result.url != null) {
                    action.setOnClickListener(button -> {
                        try {
                            host.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(result.url))
                                    .addCategory(Intent.CATEGORY_BROWSABLE));
                        } catch (ActivityNotFoundException | SecurityException unavailable) {
                            status.setText("No browser available to open GitHub.");
                        }
                    });
                }
                scroll.post(() -> scroll.fullScroll(View.FOCUS_DOWN));
            });
        });
        ReleaseNotice.mark(action);
        panel.addView(action,MATCH_PARENT,WRAP_CONTENT);
        TextView privacy=control("Diagnostics & privacy");
        privacy.setMinHeight(dp(48));
        privacy.setOnClickListener(v -> {
            owner.dismiss();
            io.github.hamzaetth.insights.InsightsHost.show(host);
        });
        panel.addView(privacy,MATCH_PARENT,WRAP_CONTENT);
    }

    private void sizeDialog(Window window) {
        int width = paneWidth > 0 ? paneWidth : host.getWindow().getDecorView().getWidth();
        window.setLayout(width > dp(320) ? Math.min(width - dp(32), dp(420)) : MATCH_PARENT,
                WRAP_CONTENT);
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
