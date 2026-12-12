package com.zaid.nihongo;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

public class BarView extends View {

    private float fraction = 0f;
    private int bgColor, fillColor;

    public BarView(Context c, int bgColor, int fillColor) {
        super(c);
        this.bgColor = bgColor;
        this.fillColor = fillColor;
    }

    public void setColors(int bgColor, int fillColor) {
        this.bgColor = bgColor;
        this.fillColor = fillColor;
        invalidate();
    }

    public void setFraction(float f) {
        fraction = Math.max(0f, Math.min(1f, f));
        invalidate();
    }

    @Override
    protected void onDraw(Canvas cv) {
        int w = getWidth(), h = getHeight();
        float r = h / 2f;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(bgColor);
        cv.drawRoundRect(0, 0, w, h, r, r, p);
        float fw = w * fraction;
        if (fw > 1f) {
            p.setColor(fillColor);
            cv.drawRoundRect(w - fw, 0, w, h, Math.min(r, fw / 2f), Math.min(r, fw / 2f), p);
        }
    }
}
