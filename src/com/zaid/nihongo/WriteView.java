package com.zaid.nihongo;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.graphics.PointF;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewParent;

import java.util.ArrayList;
import java.util.List;

/** Shows KanjiVG stroke order, or takes finger writing. Model coordinates are 0..109. */
public class WriteView extends View {

    public static final int MODE_ANIMATE = 0;
    public static final int MODE_DRAW = 1;
    public static final int MODE_MODEL = 2;
    public static final int MODE_MINE = 3;
    public static final int MODE_NUMBERED = 4;

    private static final long STROKE_MS = 420;

    private List<Path> model = new ArrayList<Path>();
    private final List<List<PointF>> mine = new ArrayList<List<PointF>>();
    private int mode = MODE_DRAW;
    private int gridColor = 0xFFE7DCC9, inkColor = 0xFF17324D, guideColor = 0x1A17324D, brushColor = 0xFF1F4E79;
    private float reveal = 0f;
    private long animStart = 0;
    private boolean animating = false;
    private boolean guide = true;
    private int numberBg = 0xFF1F4E79, numberFg = 0xFFFFFFFF;

    public WriteView(Context c) {
        super(c);
    }

    public void setColors(int grid, int ink, int guide, int brush) {
        this.gridColor = grid;
        this.inkColor = ink;
        this.guideColor = guide;
        this.brushColor = brush;
    }

    public void setNumberColors(int bg, int fg) {
        numberBg = bg;
        numberFg = fg;
    }

    public void setModel(List<Path> paths) {
        model = paths == null ? new ArrayList<Path>() : paths;
        reveal = model.size();
        animating = false;
        invalidate();
    }

    public void setMode(int m) {
        mode = m;
        invalidate();
    }

    public void setGuide(boolean on) {
        guide = on;
        invalidate();
    }

    public void setMine(List<List<PointF>> strokes) {
        mine.clear();
        if (strokes != null) mine.addAll(strokes);
        invalidate();
    }

    public List<List<PointF>> getMine() { return mine; }

    public boolean hasDrawing() {
        for (List<PointF> s : mine) if (s.size() > 1) return true;
        return false;
    }

    public void clearDrawing() {
        mine.clear();
        invalidate();
    }

    public void play() {
        reveal = 0f;
        animStart = System.currentTimeMillis();
        animating = true;
        invalidate();
    }

    /** The square the drawing lives in, in this view's own pixels. Used by draw and touch alike. */
    private RectF box() {
        int w = getWidth(), h = getHeight();
        float size = Math.min(w, h);
        float pad = size * 0.06f;
        float side = size - pad * 2;
        float left = (w - side) / 2f, top = (h - side) / 2f;
        return new RectF(left, top, left + side, top + side);
    }

    @Override
    protected void onDraw(Canvas cv) {
        RectF box = box();
        float side = box.width();
        float scale = side / 109f;

        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        if (mode == MODE_DRAW || mode == MODE_ANIMATE) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(1f, side * 0.006f));
            p.setColor(gridColor);
            p.setPathEffect(new DashPathEffect(new float[]{side * 0.03f, side * 0.03f}, 0));
            cv.drawRect(box, p);
            cv.drawLine(box.centerX(), box.top, box.centerX(), box.bottom, p);
            cv.drawLine(box.left, box.centerY(), box.right, box.centerY(), p);
            p.setPathEffect(null);
        }

        cv.save();
        cv.translate(box.left, box.top);
        cv.scale(scale, scale);

        if (mode == MODE_DRAW && guide) {
            Paint g = new Paint(Paint.ANTI_ALIAS_FLAG);
            g.setStyle(Paint.Style.STROKE);
            g.setStrokeWidth(4.5f);
            g.setStrokeCap(Paint.Cap.ROUND);
            g.setColor(guideColor);
            for (Path path : model) cv.drawPath(path, g);
        }

        if (mode == MODE_ANIMATE || mode == MODE_MODEL || mode == MODE_NUMBERED) {
            if (animating) {
                long now = System.currentTimeMillis();
                reveal = (now - animStart) / (float) STROKE_MS;
                if (reveal >= model.size()) {
                    reveal = model.size();
                    animating = false;
                }
            }
            Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG);
            ink.setStyle(Paint.Style.STROKE);
            ink.setStrokeWidth(4.5f);
            ink.setStrokeCap(Paint.Cap.ROUND);
            ink.setStrokeJoin(Paint.Join.ROUND);
            ink.setColor(inkColor);
            int full = (int) Math.floor(reveal);
            for (int i = 0; i < model.size() && i < full; i++) cv.drawPath(model.get(i), ink);
            if (full < model.size() && animating) {
                float frac = reveal - full;
                PathMeasure pm = new PathMeasure(model.get(full), false);
                Path part = new Path();
                pm.getSegment(0, pm.getLength() * frac, part, true);
                cv.drawPath(part, ink);
            }
            if (animating) postInvalidateOnAnimation();
        }

        if (mode == MODE_NUMBERED) {
            Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
            dot.setStyle(Paint.Style.FILL);
            dot.setColor(numberBg);
            Paint num = new Paint(Paint.ANTI_ALIAS_FLAG);
            num.setColor(numberFg);
            num.setTextAlign(Paint.Align.CENTER);
            num.setTextSize(7.5f);
            num.setFakeBoldText(true);
            for (int i = 0; i < model.size(); i++) {
                PathMeasure pm = new PathMeasure(model.get(i), false);
                float[] pos = new float[2];
                pm.getPosTan(0f, pos, null);
                cv.drawCircle(pos[0], pos[1], 6.4f, dot);
                float baseline = pos[1] - (num.descent() + num.ascent()) / 2f;
                cv.drawText(String.valueOf(i + 1), pos[0], baseline, num);
            }
        }

        if (mode == MODE_DRAW || mode == MODE_MINE) {
            Paint b = new Paint(Paint.ANTI_ALIAS_FLAG);
            b.setStyle(Paint.Style.STROKE);
            b.setStrokeWidth(4.2f);
            b.setStrokeCap(Paint.Cap.ROUND);
            b.setStrokeJoin(Paint.Join.ROUND);
            b.setColor(brushColor);
            for (List<PointF> stroke : mine) {
                if (stroke.size() < 2) continue;
                Path path = new Path();
                path.moveTo(stroke.get(0).x * 109f, stroke.get(0).y * 109f);
                for (int i = 1; i < stroke.size(); i++) {
                    path.lineTo(stroke.get(i).x * 109f, stroke.get(i).y * 109f);
                }
                cv.drawPath(path, b);
            }
        }
        cv.restore();
    }

    private void lockParents(boolean lock) {
        ViewParent p = getParent();
        while (p != null) {
            p.requestDisallowInterceptTouchEvent(lock);
            p = p.getParent();
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (mode != MODE_DRAW) return false;
        RectF box = box();
        float side = Math.max(1f, box.width());

        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                lockParents(true);
                mine.add(new ArrayList<PointF>());
                // fall through
            case MotionEvent.ACTION_MOVE: {
                if (mine.isEmpty()) mine.add(new ArrayList<PointF>());
                // coordinates local to this view, normalised inside the square
                float nx = (e.getX() - box.left) / side;
                float ny = (e.getY() - box.top) / side;
                mine.get(mine.size() - 1).add(new PointF(nx, ny));
                invalidate();
                return true;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                lockParents(false);
                invalidate();
                return true;
        }
        return super.onTouchEvent(e);
    }
}
