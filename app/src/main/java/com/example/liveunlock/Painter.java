package com.example.liveunlock;

/** The few drawing operations the scenes need. Colors are ARGB; polygons are x,y pairs. */
interface Painter {
    void gradient(float left, float top, float right, float bottom, int topColor, int bottomColor);
    void poly(int color, float... xy);
    void oval(float cx, float cy, float rx, float ry, int color);
    void glow(float cx, float cy, float radius, int color);
    void line(float x1, float y1, float x2, float y2, float width, int color);
    void ring(float cx, float cy, float radius, float startDeg, float sweepDeg, float width, int color);
    void clip(float... xy);
    void unclip();
}
