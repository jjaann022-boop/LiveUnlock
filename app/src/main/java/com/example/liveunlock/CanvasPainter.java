package com.example.liveunlock;

import android.graphics.*;

/** Draws the scenes on an Android canvas. */
final class CanvasPainter implements Painter {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    Canvas canvas;

    private Paint fill(int color) {
        paint.setShader(null);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(color);
        return paint;
    }

    private Paint stroke(int color, float width) {
        fill(color);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(width);
        return paint;
    }

    private Path path(float[] xy) {
        path.rewind();
        path.moveTo(xy[0], xy[1]);
        for (int i = 2; i < xy.length; i += 2) path.lineTo(xy[i], xy[i + 1]);
        path.close();
        return path;
    }

    @Override public void gradient(float l, float t, float r, float b, int top, int bottom) {
        fill(0xFFFFFFFF).setShader(new LinearGradient(0, t, 0, b, top, bottom, Shader.TileMode.CLAMP));
        canvas.drawRect(l, t, r, b, paint);
        paint.setShader(null);
    }

    @Override public void poly(int color, float... xy) { canvas.drawPath(path(xy), fill(color)); }

    @Override public void oval(float cx, float cy, float rx, float ry, int color) {
        if (rx > 0 && ry > 0) canvas.drawOval(cx - rx, cy - ry, cx + rx, cy + ry, fill(color));
    }

    @Override public void glow(float cx, float cy, float radius, int color) {
        if (radius <= 0) return;
        fill(0xFFFFFFFF).setShader(new RadialGradient(cx, cy, radius, color, color & 0x00FFFFFF,
                Shader.TileMode.CLAMP));
        canvas.drawCircle(cx, cy, radius, paint);
        paint.setShader(null);
    }

    @Override public void line(float x1, float y1, float x2, float y2, float width, int color) {
        canvas.drawLine(x1, y1, x2, y2, stroke(color, width));
    }

    @Override public void ring(float cx, float cy, float r, float start, float sweep, float width,
            int color) {
        canvas.drawArc(cx - r, cy - r, cx + r, cy + r, start, sweep, false, stroke(color, width));
    }

    @Override public void clip(float... xy) {
        canvas.save();
        canvas.clipPath(path(xy));
    }

    @Override public void unclip() { canvas.restore(); }
}
