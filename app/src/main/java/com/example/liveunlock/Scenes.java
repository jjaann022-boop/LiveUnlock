package com.example.liveunlock;

/**
 * The built-in wallpapers. Each is drawn for any moment p between 0 (locked) and 1 (open),
 * so the parts really move. The canvas is 100 units wide and h units tall.
 */
final class Scenes {
    static final String[] SCENES = {"Treasure chest", "Doors", "Eye", "Sunrise", "Bloom",
            "Gift", "Portal", "Curtains", "Padlock", "Letter", "Moon", "City", "Lantern"};
    static final String[] THEMES = {"Amber", "Ocean", "Violet", "Mint"};
    static final int COUNT = SCENES.length * THEMES.length;

    // background top, background bottom, main, dark, accent light
    private static final int[][] PALETTE = {
            {0xFF140C08, 0xFF3A1E10, 0xFFB5652B, 0xFF5E3014, 0xFFFFC857},
            {0xFF04101F, 0xFF0B2E4A, 0xFF2478A8, 0xFF0E3A57, 0xFF7BE8FF},
            {0xFF0E0820, 0xFF2A1650, 0xFF7048C8, 0xFF35206A, 0xFFE3A6FF},
            {0xFF03140F, 0xFF0C3328, 0xFF23916C, 0xFF0F4634, 0xFF9CFFD0}};

    static String name(int id) {
        return SCENES[id / THEMES.length] + " · " + THEMES[id % THEMES.length];
    }

    static void draw(Painter g, int id, float h, float p) {
        int[] c = PALETTE[id % THEMES.length];
        g.gradient(0, 0, 100, h, c[0], c[1]);
        stars(g, h, 0.55f);
        float y = h * 0.62f;                       // the focus sits below the lock screen clock
        float open = ease(p);
        switch (id / THEMES.length) {
            case 0: chest(g, c, y, open, p); break;
            case 1: doors(g, c, y, open); break;
            case 2: eye(g, c, y, open); break;
            case 3: sunrise(g, c, h, open); break;
            case 4: bloom(g, c, y, h, open); break;
            case 5: gift(g, c, y, open, p); break;
            case 6: portal(g, c, y, open, p); break;
            case 7: curtains(g, c, h, open); break;
            case 8: padlock(g, c, y, p); break;
            case 9: letter(g, c, y, p); break;
            case 10: moon(g, c, y, h, open); break;
            case 11: city(g, c, h, p); break;
            default: lantern(g, c, y, h, open);
        }
    }

    // ---- helpers ----

    static float clamp(float v) { return Math.max(0f, Math.min(1f, v)); }

    static float ease(float v) {
        v = clamp(v);
        return v * v * v * (v * (v * 6 - 15) + 10);
    }

    /** Progress of one step that runs from `from` to `to` inside the whole animation. */
    private static float step(float p, float from, float to) { return ease((p - from) / (to - from)); }

    private static float noise(int i) {
        double v = Math.sin(i * 91.7 + 13.3) * 43758.5453;
        return (float) (v - Math.floor(v));
    }

    static int alpha(int color, float a) {
        return (color & 0x00FFFFFF) | (Math.round(255 * clamp(a)) << 24);
    }

    static int mix(int a, int b, float k) {
        k = clamp(k);
        int out = 0;
        for (int s = 0; s <= 24; s += 8) {
            int x = (a >>> s) & 255, y = (b >>> s) & 255;
            out |= Math.round(x + (y - x) * k) << s;
        }
        return out;
    }

    private static void rect(Painter g, float l, float t, float r, float b, int color) {
        g.poly(color, l, t, r, t, r, b, l, b);
    }

    private static void disc(Painter g, float x, float y, float r, int color) {
        g.oval(x, y, r, r, color);
    }

    private static void stars(Painter g, float h, float a) {
        for (int i = 0; i < 60; i++) {
            disc(g, noise(i) * 100, noise(i + 100) * h, 0.12f + 0.25f * noise(i + 200),
                    alpha(0xFFFFFFFF, a * noise(i + 300)));
        }
    }

    private static void sparkles(Painter g, float x, float y, float spreadX, float rise, float p,
            int color) {
        for (int i = 0; i < 34; i++) {
            float k = clamp((p - 0.35f - noise(i) * 0.3f) / 0.35f);
            if (k <= 0) continue;
            float px = x + (noise(i + 40) - 0.5f) * spreadX * (0.4f + k);
            float py = y - rise * k * (0.3f + noise(i + 80));
            float a = k < 0.7f ? 1 : 1 - (k - 0.7f) / 0.45f;
            g.glow(px, py, 2.2f, alpha(color, a * 0.8f));
            disc(g, px, py, 0.3f + 0.5f * noise(i + 120), alpha(0xFFFFFFFF, a));
        }
    }

    // ---- scenes ----

    private static void chest(Painter g, int[] c, float y, float open, float p) {
        g.glow(50, y + 18, 55, alpha(c[4], 0.12f + 0.2f * open));
        g.oval(50, y + 27, 36, 5, 0x66000000);
        // light pours out from inside once the lid moves
        if (open > 0.02f) {
            g.poly(alpha(c[4], 0.18f * open), 24, y, 76, y, 96, y - 62, 4, y - 62);
            g.glow(50, y, 44 * open + 1, alpha(c[4], 0.85f * open));
        }
        // the lid hinges at the back edge: it shortens, flips and shows its inside
        float angle = open * 1.95f;
        float lift = (float) Math.cos(angle);      // 1 closed, negative when swung back
        float hinge = y - 4 * open;
        float front = hinge - 17 * lift;
        float narrow = 3 * (float) Math.sin(angle);
        int face = lift > 0 ? c[2] : c[3];
        g.poly(face, 21, hinge, 79, hinge, 79 - narrow, front, 21 + narrow, front);
        for (int i = 0; i < 4; i++) {
            float x = 27 + i * 15.3f;
            g.line(x, hinge, x + (i < 2 ? narrow : -narrow) * 0.7f, front, 2.4f,
                    lift > 0 ? c[3] : mix(c[3], 0xFF000000, 0.35f));
        }
        g.line(21 + narrow, front, 79 - narrow, front, 2.6f, c[4]);
        if (open > 0.02f) {
            g.poly(0xFF140A05, 23, y - 3, 77, y - 3, 79, y + 3, 21, y + 3);
            for (int i = 0; i < 26; i++) {
                disc(g, 26 + noise(i) * 48, y + 1 - noise(i + 9) * 4 * open, 2.1f,
                        alpha(mix(c[4], 0xFFFFFFFF, noise(i + 5) * 0.4f), open));
            }
        }
        rect(g, 21, y + 1, 79, y + 26, c[2]);
        for (int i = 1; i < 4; i++) g.line(21, y + 1 + i * 6.3f, 79, y + 1 + i * 6.3f, 0.6f, c[3]);
        for (float x : new float[] {25, 75}) rect(g, x - 2, y + 1, x + 2, y + 26, c[3]);
        g.line(21, y + 2, 79, y + 2, 2.4f, c[4]);
        g.line(21, y + 25.5f, 79, y + 25.5f, 1.6f, c[3]);
        float drop = step(p, 0, 0.2f) * 3;
        rect(g, 45.5f, y - 1 + drop, 54.5f, y + 9 + drop, c[4]);
        disc(g, 50, y + 3 + drop, 1.5f, c[3]);
        rect(g, 49.4f, y + 3 + drop, 50.6f, y + 7 + drop, c[3]);
        sparkles(g, 50, y - 2, 55, 55, p, c[4]);
    }

    private static void doors(Painter g, int[] c, float y, float open) {
        float top = y - 38, bottom = y + 34;
        for (int i = 3; i >= 1; i--) rect(g, 22 - i * 2, top - i * 2, 78 + i * 2, bottom, mix(c[3], c[0], i / 4f));
        g.gradient(22, top, 78, bottom, mix(c[0], 0xFFFFFFFF, open), mix(c[0], c[4], open));
        g.glow(50, y, 50 * open + 1, alpha(0xFFFFFFFF, 0.7f * open));
        g.poly(alpha(c[4], 0.22f * open), 22, bottom, 78, bottom, 100, bottom + 45, 0, bottom + 45);
        float width = 28 * (float) Math.cos(open * 1.35f);
        float skew = 9 * open;
        for (int side = -1; side <= 1; side += 2) {
            float hinge = 50 + side * 28, edge = hinge - side * width;
            g.poly(c[2], hinge, top, edge, top + skew, edge, bottom - skew * 0.3f, hinge, bottom);
            for (int row = 0; row < 2; row++) {
                float a = top + 6 + row * 34, b = a + 26;
                float l = hinge - side * width * 0.16f, r = hinge - side * width * 0.84f;
                g.poly(c[3], l, a + skew * 0.16f, r, a + skew * 0.84f, r, b - skew * 0.25f, l, b);
            }
            disc(g, hinge - side * width * 0.9f, y + 2, 1.7f, c[4]);
        }
        g.line(50, top, 50, bottom, 0.5f, alpha(c[4], 1 - open * 4));
    }

    private static float[] lens(float y, float half, float up, float down) {
        float[] xy = new float[164];
        for (int i = 0; i <= 40; i++) {
            float k = i / 40f, bend = (float) Math.sin(Math.PI * k);
            xy[i * 2] = 50 - half + 2 * half * k;
            xy[i * 2 + 1] = y - up * bend;
            xy[162 - i * 2] = 50 - half + 2 * half * k;
            xy[163 - i * 2] = y + down * bend;
        }
        return xy;
    }

    private static void eye(Painter g, int[] c, float y, float open) {
        g.glow(50, y, 55, alpha(c[2], 0.25f + 0.35f * open));
        float up = 21 * open, down = 17 * open;
        if (open > 0.01f) {
            float[] shape = lens(y, 40, up, down);
            g.poly(0xFFF2F4F8, shape);
            g.clip(shape);
            disc(g, 50, y, 16, c[3]);
            for (int i = 0; i < 48; i++) {
                double a = Math.PI * 2 * i / 48;
                g.line(50 + 5 * (float) Math.cos(a), y + 5 * (float) Math.sin(a),
                        50 + 15 * (float) Math.cos(a), y + 15 * (float) Math.sin(a), 0.8f,
                        mix(c[2], c[4], noise(i)));
            }
            disc(g, 50, y, 9.5f - 3.5f * open, 0xFF05060A);
            disc(g, 55, y - 5, 2.6f, 0xDDFFFFFF);
            disc(g, 45.5f, y + 4, 1.1f, 0x99FFFFFF);
            g.unclip();
        }
        for (int i = 0; i <= 40; i++) {
            if (i == 40) break;
            float k = i / 40f, n = (i + 1) / 40f;
            float a = (float) Math.sin(Math.PI * k), b = (float) Math.sin(Math.PI * n);
            float lidA = y - up * a + 7 * (1 - open) * a, lidB = y - up * b + 7 * (1 - open) * b;
            g.line(10 + 80 * k, lidA, 10 + 80 * n, lidB, 1.7f, c[4]);
            if (open > 0.05f) g.line(10 + 80 * k, y + down * a, 10 + 80 * n, y + down * b, 0.7f, alpha(c[4], open));
            if (i % 4 == 2) {
                float flip = 1 - 2 * open;
                g.line(10 + 80 * k, lidA, 10 + 80 * k + (k - 0.5f) * 7, lidA + 7 * flip, 1, c[4]);
            }
        }
    }

    private static void sunrise(Painter g, int[] c, float h, float open) {
        g.gradient(0, 0, 100, h, mix(c[0], c[2], open), mix(c[1], c[4], open));
        stars(g, h * 0.6f, 0.9f * (1 - open));
        float horizon = h * 0.72f, sun = horizon + 16 - 44 * open;
        g.glow(50, sun, 30 + 45 * open, alpha(0xFFFFE9A8, 0.25f + 0.6f * open));
        for (int i = 0; i < 14; i++) {
            double a = Math.PI * 2 * i / 14 + open * 0.6;
            g.line(50 + 18 * (float) Math.cos(a), sun + 18 * (float) Math.sin(a),
                    50 + (22 + 14 * open) * (float) Math.cos(a),
                    sun + (22 + 14 * open) * (float) Math.sin(a), 1.2f, alpha(0xFFFFF1C1, open));
        }
        disc(g, 50, sun, 14, mix(c[2], 0xFFFFF4CC, open));
        g.poly(mix(c[0], c[2], 0.5f * open), 0, horizon + 4, 24, horizon - 17, 47, horizon + 3,
                70, horizon - 11, 100, horizon + 5, 100, h, 0, h);
        g.poly(mix(c[0], c[3], 0.7f * open), 0, horizon + 13, 36, horizon - 2, 66, horizon + 16,
                84, horizon + 7, 100, horizon + 14, 100, h, 0, h);
    }

    private static void petal(Painter g, float x, float y, double angle, float length, float width,
            int color) {
        float[] xy = new float[48];
        float dx = (float) Math.cos(angle), dy = (float) Math.sin(angle);
        for (int i = 0; i < 24; i++) {
            double t = Math.PI * 2 * i / 24;
            float along = length * (0.5f - 0.5f * (float) Math.cos(t));
            float across = width * (float) Math.sin(t)
                    * (0.65f + 0.35f * (float) Math.sin(Math.PI * along / length));
            xy[i * 2] = x + dx * along - dy * across;
            xy[i * 2 + 1] = y + dy * along + dx * across;
        }
        g.poly(color, xy);
    }

    private static void bloom(Painter g, int[] c, float y, float h, float open) {
        g.line(50, y + 4, 47, h, 1.8f, 0xFF2E6B45);
        petal(g, 48, y + 38, -2.6, 22, 6, 0xFF2E7D4F);
        petal(g, 48, y + 30, -0.55, 22, 6, 0xFF38915C);
        g.glow(50, y, 48, alpha(c[4], 0.12f + 0.4f * open));
        for (int layer = 0; layer < 3; layer++) {
            int petals = 9 - layer * 2;
            float length = 16 + (30 - layer * 8) * open;
            for (int i = 0; i < petals; i++) {
                double spread = -Math.PI / 2 + (i - (petals - 1) / 2.0)
                        * (0.12 + (Math.PI * 2 / petals - 0.12) * open);
                petal(g, 50, y + 5 * (1 - open), spread + layer * 0.35 * open, length,
                        2.5f + (7 - layer) * (0.35f + 0.65f * open),
                        mix(c[2], c[4], layer * 0.36f + (i % 2) * 0.1f));
            }
        }
        disc(g, 50, y, 6 * open, 0xFFFFD45E);
        for (int i = 0; i < 18; i++) {
            disc(g, 50 + (noise(i) - 0.5f) * 8 * open, y + (noise(i + 7) - 0.5f) * 8 * open,
                    0.6f * open, 0xFFB36B12);
        }
    }

    private static void gift(Painter g, int[] c, float y, float open, float p) {
        g.glow(50, y, 55, alpha(c[4], 0.12f + 0.3f * open));
        g.oval(50, y + 29, 32, 4.5f, 0x66000000);
        if (open > 0.02f) g.glow(50, y, 40 * open + 1, alpha(0xFFFFFFFF, 0.8f * open));
        rect(g, 25, y, 75, y + 28, c[2]);
        rect(g, 62, y, 75, y + 28, c[3]);
        rect(g, 45, y, 55, y + 28, c[4]);
        sparkles(g, 50, y, 75, 65, p, c[4]);
        float up = 36 * open, tilt = 0.38f * open;
        float cx = 50 + 17 * open, cy = y - 4 - up;
        float cos = (float) Math.cos(tilt), sin = (float) Math.sin(tilt);
        float[][] parts = {{-28, -5, 28, 5}, {-5, -5, 5, 5}};
        for (int i = 0; i < 2; i++) {
            float[] r = parts[i];
            float[] xy = {r[0], r[1], r[2], r[1], r[2], r[3], r[0], r[3]};
            for (int k = 0; k < 8; k += 2) {
                float px = xy[k], py = xy[k + 1];
                xy[k] = cx + px * cos - py * sin;
                xy[k + 1] = cy + px * sin + py * cos;
            }
            g.poly(i == 0 ? mix(c[2], 0xFFFFFFFF, 0.15f) : c[4], xy);
        }
        float bx = cx + 6 * sin, by = cy - 6 * cos;
        for (int side = -1; side <= 1; side += 2) {
            petal(g, bx, by, -Math.PI / 2 + side * 1.05 + tilt, 14, 4.5f, c[4]);
        }
        disc(g, bx, by, 2.6f, mix(c[4], 0xFF000000, 0.2f));
    }

    private static void portal(Painter g, int[] c, float y, float open, float p) {
        g.glow(50, y, 62, alpha(c[2], 0.3f + 0.4f * open));
        float r = 5 + 29 * open;
        disc(g, 50, y, r, mix(c[3], 0xFF02030A, open));
        g.glow(50, y, r, alpha(c[4], 0.75f));
        for (int i = 0; i < 90; i++) {
            float k = noise(i);
            double a = noise(i + 33) * Math.PI * 2 + p * 5 * (1.2f - k);
            disc(g, 50 + r * k * (float) Math.cos(a), y + r * k * (float) Math.sin(a),
                    0.25f + 0.45f * noise(i + 66), alpha(0xFFFFFFFF, open));
        }
        for (int i = 0; i < 4; i++) {
            float rr = r + 2 + i * (1.5f + 3 * open);
            for (int part = 0; part < 3; part++) {
                float start = part * 120 + (i % 2 == 0 ? 1 : -1) * (p * 260 + i * 37);
                g.ring(50, y, rr, start, 35 + 70 * open, 1.8f - i * 0.3f,
                        alpha(i % 2 == 0 ? c[4] : c[2], 1 - i * 0.18f));
            }
        }
    }

    private static void curtains(Painter g, int[] c, float h, float open) {
        g.gradient(0, 0, 100, h, c[1], mix(c[1], c[2], 0.6f));
        stars(g, h, open);
        float y = h * 0.6f;
        g.glow(50, y, 45, alpha(c[4], 0.65f * open));
        float[] crescent = new float[164];
        for (int i = 0; i <= 40; i++) {
            double a = -Math.PI / 2 + Math.PI * i / 40;
            crescent[i * 2] = 50 - 15 * (float) Math.cos(a);
            crescent[i * 2 + 1] = y + 15 * (float) Math.sin(a);
            crescent[162 - i * 2] = 50 - 6 * (float) Math.cos(a);
            crescent[163 - i * 2] = y + 15 * (float) Math.sin(a);
        }
        g.poly(alpha(0xFFFFF6D5, open), crescent);
        g.poly(c[3], 0, h * 0.84f, 100, h * 0.84f, 100, h, 0, h);
        for (int side = -1; side <= 1; side += 2) {
            for (int fold = 0; fold < 7; fold++) {
                float[] xy = new float[84];
                for (int i = 0; i <= 20; i++) {
                    float k = i / 20f;
                    // pulled back most where the tie holds it
                    float pinch = (float) Math.exp(-Math.pow((k - 0.62f) * 3.2f, 2));
                    float width = 51 * (1 - open * (0.62f + 0.3f * pinch));
                    float edge = side < 0 ? 0 : 100;
                    xy[i * 2] = edge - side * width * fold / 7f;
                    xy[i * 2 + 1] = h * k;
                    xy[82 - i * 2] = edge - side * width * (fold + 1.04f) / 7f;
                    xy[83 - i * 2] = h * k;
                }
                g.poly(mix(c[2], fold % 2 == 0 ? 0xFF000000 : 0xFFFFFFFF, fold % 2 == 0 ? 0.4f : 0.08f), xy);
            }
        }
        rect(g, 0, 0, 100, 9, c[3]);
        for (int i = 0; i < 6; i++) disc(g, 8 + i * 17, 9, 9, c[3]);
    }

    private static void padlock(Painter g, int[] c, float y, float p) {
        float turn = step(p, 0, 0.4f), rise = step(p, 0.35f, 0.65f), swing = step(p, 0.6f, 1);
        g.glow(50, y + 6, 58, alpha(c[4], 0.1f + 0.45f * rise));
        for (int i = 0; i < 3; i++) {
            float k = clamp(p * 1.8f - 0.65f - i * 0.18f);
            if (k > 0 && k < 1) g.ring(50, y + 8, 22 + 45 * k, 0, 360, 1.5f, alpha(c[4], 1 - k));
        }
        // the shackle lifts, then swings around its right leg
        float lift = 9 * rise, wide = 15 * (float) Math.cos(Math.PI * swing);
        float legX = 65, topY = y - 15 - lift;
        int steel = mix(0xFFD6DAE4, c[4], 0.25f);
        for (int i = 0; i < 24; i++) {
            double a = Math.PI * i / 24, b = Math.PI * (i + 1) / 24;
            g.line(legX - wide + wide * (float) Math.cos(a), topY - 15 * (float) Math.sin(a),
                    legX - wide + wide * (float) Math.cos(b), topY - 15 * (float) Math.sin(b), 6, steel);
        }
        g.line(legX, topY, legX, y + 4, 6, steel);
        g.line(legX - 2 * wide, topY, legX - 2 * wide, y + 2 - lift, 6, steel);
        rect(g, 25, y - 3, 75, y + 34, c[2]);
        disc(g, 29, y - 3, 4, c[2]);
        disc(g, 71, y - 3, 4, c[2]);
        rect(g, 29, y - 7, 71, y, c[2]);
        rect(g, 25, y + 27, 75, y + 34, c[3]);
        disc(g, 50, y + 11, 10, c[3]);
        double a = Math.PI / 2 + turn * Math.PI / 2;
        g.line(50, y + 11, 50 + 9 * (float) Math.cos(a), y + 11 + 9 * (float) Math.sin(a), 3, c[4]);
        disc(g, 50, y + 11, 4, c[4]);
    }

    private static void letter(Painter g, int[] c, float y, float p) {
        float flap = step(p, 0, 0.5f), slide = step(p, 0.4f, 1);
        g.glow(50, y, 55, alpha(c[4], 0.12f + 0.3f * slide));
        int paper = mix(c[2], 0xFFFFFFFF, 0.35f);
        float tip = y - 24 * (float) Math.cos(Math.PI * flap);
        rect(g, 18, y, 82, y + 38, c[3]);
        if (flap >= 0.5f) g.poly(mix(paper, 0xFF000000, 0.3f), 18, y, 82, y, 50, tip);
        float top = y + 5 - 40 * slide;
        rect(g, 23, top, 77, top + 31, 0xFFFDFBF4);
        for (int i = 0; i < 4; i++) {
            g.line(30, top + 14 + i * 4, i == 3 ? 55 : 70, top + 14 + i * 4, 0.9f, 0xFFB9B4A8);
        }
        petal(g, 50, top + 10, -Math.PI / 2 - 0.75, 6, 2.6f, c[2]);
        petal(g, 50, top + 10, -Math.PI / 2 + 0.75, 6, 2.6f, c[2]);
        g.poly(paper, 18, y, 50, y + 22, 18, y + 38);
        g.poly(paper, 82, y, 50, y + 22, 82, y + 38);
        g.poly(mix(paper, 0xFFFFFFFF, 0.15f), 18, y + 38, 50, y + 17, 82, y + 38);
        if (flap < 0.5f) {
            g.poly(mix(paper, 0xFFFFFFFF, 0.25f), 18, y, 82, y, 50, tip);
            disc(g, 50, tip - 2, 4.5f, c[4]);
        }
        sparkles(g, 50, y - 10, 80, 40, p, c[4]);
    }

    private static void moon(Painter g, int[] c, float y, float h, float open) {
        stars(g, h, open);
        g.glow(50, y, 25 + 40 * open, alpha(c[4], 0.15f + 0.5f * open));
        disc(g, 50, y, 24, mix(c[0], c[3], 0.55f));
        // the lit part: a half circle plus a curve that moves from thin crescent to full
        float[] xy = new float[164];
        float k = 1 - 1.97f * (0.015f + 0.985f * open);
        for (int i = 0; i <= 40; i++) {
            double a = -Math.PI / 2 + Math.PI * i / 40;
            float cos = 24 * (float) Math.cos(a), sin = 24 * (float) Math.sin(a);
            xy[i * 2] = 50 + cos;
            xy[i * 2 + 1] = y + sin;
            xy[162 - i * 2] = 50 + cos * k;
            xy[163 - i * 2] = y + sin;
        }
        g.poly(mix(0xFFFFF7DE, c[4], 0.2f), xy);
        g.clip(xy);
        float[][] craters = {{-8, -9, 5}, {7, 4, 6.5f}, {-4, 12, 3}, {13, -10, 2.6f}, {-14, 3, 2.2f}};
        for (float[] r : craters) disc(g, 50 + r[0], y + r[1], r[2], 0x26000000);
        g.unclip();
        g.poly(c[0], 0, h * 0.86f, 30, h * 0.81f, 62, h * 0.87f, 100, h * 0.82f, 100, h, 0, h);
    }

    private static void city(Painter g, int[] c, float h, float p) {
        float lit = ease(p);
        g.glow(50, h * 0.82f, 75, alpha(c[2], 0.15f + 0.5f * lit));
        disc(g, 76, h * 0.43f, 7, mix(c[3], 0xFFFFF5D6, lit));
        for (int row = 0; row < 2; row++) {
            for (int i = 0; i < 8; i++) {
                int n = row * 20 + i;
                float left = i * 13.5f - 4 + row * 5, width = 10 + 4 * noise(n);
                float top = h * (0.56f + row * 0.12f) + noise(n + 3) * h * 0.13f;
                rect(g, left, top, left + width, h, row == 0 ? mix(c[1], c[3], 0.6f) : c[0]);
                int w = 0;
                for (float wy = top + 3; wy < h - 3; wy += 4.6f) {
                    for (float wx = left + 1.8f; wx < left + width - 2; wx += 3.4f) {
                        float when = noise(n * 50 + w++);
                        float on = when > 0.75f ? 0 : step(p, when, when + 0.22f);
                        rect(g, wx, wy, wx + 1.7f, wy + 2.3f,
                                mix(0x22FFFFFF, row == 0 ? c[4] : 0xFFFFE3A0, on));
                    }
                }
            }
        }
    }

    private static void lantern(Painter g, int[] c, float y, float h, float open) {
        float sway = (float) Math.sin(open * Math.PI * 3) * 2.5f * (1 - open);
        float x = 50 + sway;
        g.glow(x, y, 20 + 58 * open, alpha(c[4], 0.7f * open));
        g.line(50, 0, x, y - 27, 0.8f, c[3]);
        g.ring(x, y - 25, 4, 180, 180, 1.4f, c[2]);
        g.poly(c[3], x - 10, y - 24, x + 10, y - 24, x + 19, y - 15, x - 19, y - 15);
        g.poly(mix(c[0], mix(c[4], 0xFFFFFFFF, 0.25f), open), x - 17, y - 15, x + 17, y - 15,
                x + 13, y + 22, x - 13, y + 22);
        if (open > 0.05f) {
            g.glow(x, y + 6, 17, alpha(0xFFFFFFFF, open));
            petal(g, x, y + 15, -Math.PI / 2 + sway * 0.03, 22 * open, 5 * open, 0xFFFFA63D);
            petal(g, x, y + 15, -Math.PI / 2 - sway * 0.03, 13 * open, 3 * open, 0xFFFFF0A8);
        }
        for (float k : new float[] {-1, -0.34f, 0.34f, 1}) {
            g.line(x + 17 * k, y - 15, x + 13 * k, y + 22, 1.5f, c[2]);
        }
        rect(g, x - 16, y + 22, x + 16, y + 27, c[3]);
        disc(g, x, y + 30, 3, c[2]);
        for (int i = 0; i < 24; i++) {
            float a = open * clamp(noise(i) + open - 0.5f);
            disc(g, noise(i + 20) * 100, y + 35 - noise(i + 50) * 75 - open * 8, 0.6f, alpha(c[4], a));
        }
    }
}
