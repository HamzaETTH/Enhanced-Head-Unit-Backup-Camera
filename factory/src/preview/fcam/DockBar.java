package preview.fcam;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

/** Drag anywhere on the bar. Only a row and column survive release or resize. */
final class DockBar extends LinearLayout {
    private static final String KEY = "bar_position";
    private static final int[] COLUMNS = {Gravity.LEFT, Gravity.CENTER_HORIZONTAL, Gravity.RIGHT};
    private final SharedPreferences prefs;
    private final int slop, inset, vertical;
    private final Paint dots = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float density;
    private int position;
    private boolean tracking, dragging;
    private float downX, downY;

    DockBar(Context context) {
        super(context);
        prefs = context.getSharedPreferences("camera_position", Context.MODE_PRIVATE);
        position = prefs.getInt(KEY, 1);
        if (position < 0 || position > 5) position = 1;
        slop = ViewConfiguration.get(context).getScaledTouchSlop();
        density = getResources().getDisplayMetrics().density;
        inset = Math.round(8 * density);
        vertical = Math.round(16 * density);
        dots.setColor(0xffa3b2b7);
        setWillNotDraw(false);
        setGravity(Gravity.CENTER_VERTICAL);
        setPadding(Math.round(20*density), 0, Math.round(4*density), 0);
        // Empty space (including the grip) accepts drags without adding a blank button.
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    FrameLayout.LayoutParams placement() {
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(
                LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT,
                COLUMNS[position % 3] | (position < 3 ? Gravity.TOP : Gravity.BOTTOM));
        p.setMargins(inset, vertical, inset, vertical);
        return p;
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        for (int row = -1; row <= 1; row++) {
            float y = getHeight()/2f + row*6*density;
            canvas.drawCircle(9*density, y, 1.45f*density, dots);
            canvas.drawCircle(15*density, y, 1.45f*density, dots);
        }
    }

    void cancelDrag() {
        tracking = dragging = false;
        setTranslationX(0);
        setTranslationY(0);
    }

    @Override public boolean dispatchTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            cancelDrag();
            downX = event.getRawX();
            downY = event.getRawY();
            tracking = true;
            super.dispatchTouchEvent(event);
            return true;
        }
        if (!tracking) return true;
        if (action == MotionEvent.ACTION_CANCEL || action == MotionEvent.ACTION_POINTER_DOWN) {
            if (!dragging) cancelChild(event);
            cancelDrag();
            return true;
        }
        float dx = event.getRawX() - downX, dy = event.getRawY() - downY;
        if (!dragging && dx*dx + dy*dy > slop*slop) {
            // Cancel the pressed camera, settings or PiP button before moving it.
            cancelChild(event);
            dragging = true;
        }
        if (!dragging) {
            if (action == MotionEvent.ACTION_UP) tracking = false;
            return super.dispatchTouchEvent(event);
        }
        View parent = (View) getParent();
        int travelX = Math.max(0, parent.getWidth() - getWidth() - 2*inset);
        int travelY = Math.max(0, parent.getHeight() - getHeight() - 2*vertical);
        float x = Math.max(0, Math.min(travelX, getLeft() - inset + dx));
        float y = Math.max(0, Math.min(travelY, getTop() - vertical + dy));
        if (action == MotionEvent.ACTION_UP) {
            int column = travelX == 0 ? position % 3 : Math.round(2*x/travelX);
            int row = travelY == 0 ? position / 3 : Math.round(y/travelY);
            position = 3*row + column;
            cancelDrag();
            setLayoutParams(placement());
            prefs.edit().putInt(KEY, position).apply();
        } else {
            setTranslationX(inset + x - getLeft());
            setTranslationY(vertical + y - getTop());
        }
        return true;
    }

    private void cancelChild(MotionEvent event) {
        MotionEvent cancel = MotionEvent.obtain(event);
        cancel.setAction(MotionEvent.ACTION_CANCEL);
        super.dispatchTouchEvent(cancel);
        cancel.recycle();
    }
}
