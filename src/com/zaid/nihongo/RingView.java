package com.zaid.nihongo;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

public class RingView extends View {

    private float fraction = 0f;
    private int trackColor, fillColor;
    private float stroke;

    public RingView(Context c, int trackColor, int fillColor, float strokeDp) {
        super(c);
        this.trackColor = trackColor;
        this.fillColor = fillColor;
        this.stroke = strokeDp * c.getResources().getDisplayMetrics().density;
    }

    public void setFraction(float f) {
        fraction = Math.max(0f, Math.min(1f, f));
        invalidate();
    }

    @Override
    protected void onDraw(Canvas cv) {
        float pad = stroke / 2f + 1f;
        RectF box = new RectF(pad, pad, getWidth() - pad, getHeight() - pad);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(stroke);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(trackColor);
        cv.drawArc(box, 0, 360, false, p);
        p.setColor(fillColor);
        cv.drawArc(box, -90, 360 * fraction, false, p);
    }
}
