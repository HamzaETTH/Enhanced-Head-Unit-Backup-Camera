package preview.fcam;

import android.content.Context;
import android.graphics.Color;
import android.util.Rational;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;

/** Only the native video surface is fitted. The warning and controls keep the whole pane. */
final class VideoFit extends FrameLayout {
    private static final Rational WIDE = new Rational(16,9);
    private Rational aspect = WIDE;
    private long lastSize;

    VideoFit(Context context) {
        super(context);
        setBackgroundColor(Color.BLACK);
    }

    void attach(View video) {
        FrameLayout stage = (FrameLayout)video.getParent();
        int index = stage.indexOfChild(video);
        stage.removeViewAt(index);
        addView(video,new LayoutParams(LayoutParams.WRAP_CONTENT,LayoutParams.WRAP_CONTENT,Gravity.CENTER));
        stage.addView(this,index,new LayoutParams(LayoutParams.MATCH_PARENT,LayoutParams.MATCH_PARENT));
    }

    // The vendor sends single fields for some CVBS modes. Their buffer shape does
    // not describe the full picture. Keep the reference unit's widescreen framing.
    static Rational pictureAspect(int w, int h) {
        if (w <= 0 || h <= 0 || ((w == 960 || w == 1920) && (h == 240 || h == 288)))
            return WIDE;
        return new Rational(w,h);
    }

    void update(long size) {
        if (size == 0 || size == lastSize) return;
        lastSize = size;
        Rational next = pictureAspect((int)(size >>> 32), (int)size);
        if (!next.equals(aspect)) {
            aspect = next;
            requestLayout();
        }
    }

    Rational pipAspect() {
        double ratio = aspect.doubleValue();
        return ratio >= 1/2.39 && ratio <= 2.39 ? aspect : WIDE;
    }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        int w = MeasureSpec.getSize(widthSpec), h = MeasureSpec.getSize(heightSpec);
        setMeasuredDimension(w,h);
        if (getChildCount() == 0) return;
        double ratio = aspect.doubleValue();
        int width = Math.min(w, (int)Math.round(h*ratio));
        int height = Math.min(h, (int)Math.round(w/ratio));
        getChildAt(0).measure(MeasureSpec.makeMeasureSpec(width,MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(height,MeasureSpec.EXACTLY));
    }
}
