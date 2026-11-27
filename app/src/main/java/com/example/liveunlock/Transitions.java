package com.example.liveunlock;

import android.graphics.*;

/** Moves from the "closed" picture to the "open" picture. Computed on the phone. */
final class Transitions {
    static final String[] NAMES = {"Soft fade", "Zoom through", "Circle reveal", "Split doors",
            "Lift lid", "Liquid reveal", "Wipe up", "Blinds", "Mosaic", "Light flash",
            "Ripple", "Swirl"};

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Rect source = new Rect();
    private final RectF target = new RectF();
    private final Path path = new Path();

    /** Fills w x h with the picture without stretching it (center crop). */
    private void picture(Canvas c, Bitmap b, int w, int h, int alpha) {
        float scale = Math.max((float) w / b.getWidth(), (float) h / b.getHeight());
        int sw = Math.round(w / scale), sh = Math.round(h / scale);
        int left = (b.getWidth() - sw) / 2, top = (b.getHeight() - sh) / 2;
        source.set(left, top, left + sw, top + sh);
        target.set(0, 0, w, h);
        paint.setAlpha(Math.max(0, Math.min(255, alpha)));
        c.drawBitmap(b, source, target, paint);
        paint.setAlpha(255);
    }

    private static float noise(int i) {
        double v = Math.sin(i * 91.7 + 13.3) * 43758.5453;
        return (float) (v - Math.floor(v));
    }

    void draw(Canvas c, Bitmap from, Bitmap to, int style, int w, int h, float p) {
        float e = Scenes.ease(p);
        if (p <= 0) { picture(c, from, w, h, 255); return; }
        if (p >= 1) { picture(c, to, w, h, 255); return; }
        float cx = w / 2f, cy = h * 0.66f;
        float far = (float) Math.hypot(w, h);
        switch (style) {
            case 1:      // the old picture grows past the viewer while the new one settles in
                c.save();
                c.scale(1.18f - 0.18f * e, 1.18f - 0.18f * e, cx, h / 2f);
                picture(c, to, w, h, 255);
                c.restore();
                c.save();
                c.scale(1 + 0.45f * e, 1 + 0.45f * e, cx, h / 2f);
                picture(c, from, w, h, Math.round(255 * (1 - Scenes.ease(p * 1.15f))));
                c.restore();
                return;
            case 2:
            case 5:
            case 10:
                picture(c, from, w, h, 255);
                path.rewind();
                if (style == 2) {
                    path.addCircle(cx, cy, far * e, Path.Direction.CW);
                } else if (style == 5) {          // wobbling blob plus drops running ahead of it
                    for (int i = 0; i <= 90; i++) {
                        double a = Math.PI * 2 * i / 90;
                        float r = far * e * (1 + (1 - e) * (0.16f * (float) Math.sin(a * 5 + p * 9)
                                + 0.09f * (float) Math.sin(a * 9 - p * 13)));
                        float x = cx + r * (float) Math.cos(a), y = cy + r * (float) Math.sin(a);
                        if (i == 0) path.moveTo(x, y);
                        else path.lineTo(x, y);
                    }
                    path.close();
                    for (int i = 0; i < 14; i++) {
                        double a = noise(i) * Math.PI * 2;
                        float r = far * e * (1.1f + 0.25f * noise(i + 20));
                        path.addCircle(cx + r * (float) Math.cos(a), cy + r * (float) Math.sin(a),
                                w * 0.09f * noise(i + 40) * (float) Math.sin(Math.PI * p),
                                Path.Direction.CW);
                    }
                } else {                          // rings that widen until they join
                    path.setFillType(Path.FillType.EVEN_ODD);
                    float gap = far / 7f;
                    for (int i = 0; i < 8; i++) {
                        float outer = i * gap + gap * Math.min(1, e * 1.7f - i * 0.08f);
                        if (outer <= i * gap) continue;
                        path.addCircle(cx, cy, outer, Path.Direction.CW);
                        if (i > 0) path.addCircle(cx, cy, i * gap, Path.Direction.CW);
                    }
                }
                c.save();
                c.clipPath(path);
                picture(c, to, w, h, 255);
                c.restore();
                path.setFillType(Path.FillType.WINDING);
                return;
            case 3:      // two halves slide apart
                picture(c, to, w, h, 255);
                for (int side = 0; side < 2; side++) {
                    c.save();
                    c.translate((side == 0 ? -1 : 1) * cx * e, 0);
                    c.clipRect(side == 0 ? 0 : cx, 0, side == 0 ? cx : w, h);
                    picture(c, from, w, h, 255);
                    c.restore();
                }
                return;
            case 4: {    // the lower part of the old picture stays while its top swings up
                picture(c, to, w, h, Math.round(255 * Scenes.ease(p * 1.4f)));
                float hinge = h * 0.62f;
                int rest = Math.round(255 * (1 - Scenes.ease((p - 0.55f) / 0.45f)));
                c.save();
                c.clipRect(0, hinge, w, h);
                picture(c, from, w, h, rest);
                c.restore();
                c.save();
                float lid = (float) Math.cos(Scenes.ease(p / 0.8f) * Math.PI / 2);
                c.scale(1, Math.max(0.001f, lid), 0, hinge);
                c.clipRect(0, 0, w, hinge);
                picture(c, from, w, h, rest);
                c.restore();
                return;
            }
            case 6: {    // a soft edge climbs the screen
                picture(c, from, w, h, 255);
                float edge = h * (1.15f - 1.3f * e);
                for (int i = 0; i < 12; i++) {
                    c.save();
                    c.clipRect(0, edge + h * 0.012f * i, w, h);
                    picture(c, to, w, h, i == 11 ? 255 : 50);
                    c.restore();
                }
                return;
            }
            case 7:
            case 8: {
                picture(c, from, w, h, 255);
                path.rewind();
                if (style == 7) {
                    float tall = h / 10f;
                    for (int i = 0; i < 10; i++) {
                        float open = Scenes.ease(p * 1.5f - (9 - i) * 0.055f);
                        path.addRect(0, i * tall, w, i * tall + tall * open + 0.5f * open,
                                Path.Direction.CW);
                    }
                } else {
                    int cols = 10;
                    float size = (float) w / cols;
                    int rows = (int) Math.ceil(h / size);
                    for (int i = 0; i < cols * rows; i++) {
                        float open = Scenes.ease((p - noise(i) * 0.65f) / 0.35f);
                        if (open <= 0) continue;
                        float x = (i % cols + 0.5f) * size, y = (i / cols + 0.5f) * size;
                        float half = size * 0.51f * open;
                        path.addRect(x - half, y - half, x + half, y + half, Path.Direction.CW);
                    }
                }
                c.save();
                c.clipPath(path);
                picture(c, to, w, h, 255);
                c.restore();
                return;
            }
            case 9: {    // swap hidden inside a burst of light
                picture(c, p < 0.5f ? from : to, w, h, 255);
                float flash = (float) Math.pow(Math.sin(Math.PI * p), 2);
                paint.setShader(new RadialGradient(cx, cy, far * (0.2f + flash),
                        Color.argb(Math.round(255 * flash), 255, 255, 255),
                        Color.argb(Math.round(255 * flash * flash * flash), 255, 255, 255),
                        Shader.TileMode.CLAMP));
                c.drawRect(0, 0, w, h, paint);
                paint.setShader(null);
                return;
            }
            case 11:     // the old picture spins away into the sensor
                picture(c, to, w, h, 255);
                c.save();
                c.rotate(150 * e, cx, cy);
                c.scale(1 - e, 1 - e, cx, cy);
                picture(c, from, w, h, Math.round(255 * (1 - e * e)));
                c.restore();
                return;
            default:
                picture(c, from, w, h, 255);
                picture(c, to, w, h, Math.round(255 * e));
        }
    }
}
