package com.tear360.objectifquotidien;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

public class RingProgressView extends View {
    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint progressPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF arc = new RectF();
    private int progress = 0;
    private int max = 1;

    public RingProgressView(Context c) { super(c); init(); }
    public RingProgressView(Context c, AttributeSet a) { super(c, a); init(); }
    public RingProgressView(Context c, AttributeSet a, int s) { super(c, a, s); init(); }

    private void init() {
        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setStrokeCap(Paint.Cap.ROUND);
        trackPaint.setColor(0xFF6B7D92);
        progressPaint.setStyle(Paint.Style.STROKE);
        progressPaint.setStrokeCap(Paint.Cap.ROUND);
        progressPaint.setColor(0xFF8FC0FF);
    }

    public void setProgress(int done, int total) {
        this.max = Math.max(1, total);
        this.progress = Math.max(0, Math.min(done, total));
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float stroke = dp(8);
        trackPaint.setStrokeWidth(stroke);
        progressPaint.setStrokeWidth(stroke);
        float pad = stroke / 2f + dp(2);
        arc.set(pad, pad, getWidth() - pad, getHeight() - pad);
        canvas.drawArc(arc, -90, 360, false, trackPaint);
        if (max > 0 && progress > 0) {
            float sweep = 360f * progress / (float) max;
            canvas.drawArc(arc, -90, sweep, false, progressPaint);
        }
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }
}
