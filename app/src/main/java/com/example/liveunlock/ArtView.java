package com.example.liveunlock;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.view.View;
import android.view.animation.LinearInterpolator;
import com.example.liveunlock.Prefs.N;

/** The preview inside the app. Tap it to watch the opening again. */
class ArtView extends View {
    private final Art art;
    private ValueAnimator animator;
    private float progress;

    ArtView(Context c) {
        super(c);
        art = new Art(c);
        setOnClickListener(v -> play());
    }

    void play() {
        art.reload();
        if (animator != null) animator.cancel();
        progress = 0;
        animator = ValueAnimator.ofFloat(0, 1);
        animator.setStartDelay(500);
        animator.setDuration(Prefs.get(getContext(), N.DURATION));
        animator.setInterpolator(new LinearInterpolator());
        animator.addUpdateListener(a -> {
            progress = (float) a.getAnimatedValue();
            invalidate();
        });
        animator.start();
        invalidate();
    }

    @Override protected void onDraw(Canvas c) { art.draw(c, getWidth(), getHeight(), progress); }

    @Override protected void onDetachedFromWindow() {
        if (animator != null) animator.cancel();
        super.onDetachedFromWindow();
    }
}
