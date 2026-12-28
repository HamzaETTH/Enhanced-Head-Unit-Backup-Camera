package preview.fcam;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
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
    final Guides guides;
    java.util.function.IntConsumer onPaneWidth;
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
        guides = new Guides(context);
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

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        if (onPaneWidth != null) onPaneWidth.accept(MeasureSpec.getSize(widthSpec) + 2*inset);
        super.onMeasure(widthSpec,heightSpec);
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
        guides.showTarget(-1);
        setTranslationX(0);
        setTranslationY(0);
    }

    @Override protected void onDetachedFromWindow() {
        cancelDrag();
        super.onDetachedFromWindow();
    }

    /** A non-interactive layer behind the bar, visible only past the drag threshold. */
    final class Guides extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path outline = new Path();
        private final DashPathEffect dash;
        private int target = -1;

        Guides(Context context) {
            super(context);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            setVisibility(INVISIBLE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            dash = new DashPathEffect(new float[]{8*density, 6*density}, 0);
        }

        void showTarget(int next) {
            if (target == next) return;
            target = next;
            setVisibility(next < 0 ? INVISIBLE : VISIBLE);
            invalidate();
        }

        @Override protected void onDraw(Canvas canvas) {
            if (target < 0) return;
            float width = DockBar.this.getWidth(), height = DockBar.this.getHeight();
            if (width <= 0 || height <= 0) return;
            // Keep all three slots distinct even when a split pane is narrower than three bars.
            float scale = Math.min(1f, Math.min((getWidth()-2*inset-32*density)/(3*width),
                    (getHeight()-2*vertical-16*density)/(2*height)));
            if (scale <= 0) return;
            width *= scale;
            height *= scale;
            float travel = getWidth()-2*inset-width;
            for (int i=0; i<6; i++) {
                boolean selected = i == target;
                float x = inset + (i%3)*travel/2;
                float y = i<3 ? vertical : getHeight()-vertical-height;
                float pad = selected ? 4*density : 0;
                float radius = 12*density*scale + pad;
                outline.rewind();
                outline.addRoundRect(x-pad, y-pad, x+width+pad, y+height+pad, radius, radius,
                        Path.Direction.CW);
                paint.setStyle(Paint.Style.FILL);
                paint.setPathEffect(null);
                // Leave the picture clear inside each outline, even on the selected target.
                paint.setColor(selected ? 0x1473ebc8 : 0x0c151b1f);
                canvas.drawPath(outline, paint);
                // A dark edge keeps the dashes legible against bright camera footage.
                paint.setStyle(Paint.Style.STROKE);
                paint.setPathEffect(dash);
                paint.setStrokeWidth((selected ? 5f : 3.5f)*density);
                paint.setColor(0xa0151b1f);
                canvas.drawPath(outline, paint);
                paint.setStrokeWidth((selected ? 3f : 1.75f)*density);
                paint.setColor(selected ? 0xff73ebc8 : 0xebf3f7f8);
                canvas.drawPath(outline, paint);
            }
        }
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
        int column = travelX == 0 ? position % 3 : Math.round(2*x/travelX);
        int row = travelY == 0 ? position / 3 : Math.round(y/travelY);
        int target = 3*row + column;
        if (action == MotionEvent.ACTION_UP) {
            position = target;
            cancelDrag();
            setLayoutParams(placement());
            prefs.edit().putInt(KEY, position).apply();
        } else {
            guides.showTarget(target);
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
