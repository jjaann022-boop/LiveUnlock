package com.example.liveunlock;

import android.app.KeyguardManager;
import android.content.*;
import android.graphics.Canvas;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.service.wallpaper.WallpaperService;
import android.view.SurfaceHolder;
import com.example.liveunlock.Prefs.N;

/**
 * The live wallpaper. The system runs it, so the app never has to be open. It shows the
 * closed state while the phone is locked and plays the opening once it is unlocked.
 * It only draws while something is moving.
 */
public class LiveService extends WallpaperService {
    @Override public Engine onCreateEngine() { return new Opening(); }

    private class Opening extends Engine implements SharedPreferences.OnSharedPreferenceChangeListener {
        private final Handler handler = new Handler(Looper.getMainLooper());
        private Art art;
        private float progress;
        private long startedAt;
        private int width, height;
        private boolean visible, running;

        private final Runnable frame = new Runnable() {
            @Override public void run() {
                long duration = Prefs.get(LiveService.this, N.DURATION);
                long passed = SystemClock.uptimeMillis() - startedAt;
                if (isPreview()) {
                    // the wallpaper picker repeats: closed, opening, open
                    long loop = passed % (duration + 2400);
                    progress = Math.max(0, Math.min(1, (loop - 900f) / duration));
                } else {
                    progress = Math.max(0, Math.min(1, passed / (float) duration));
                }
                paint();
                running = visible && (isPreview() || progress < 1);
                if (running) handler.postDelayed(this, 16);
            }
        };

        /** The unlock message can arrive late, so the lock state is also checked directly. */
        private final Runnable watchLock = new Runnable() {
            @Override public void run() {
                if (!visible) return;
                if (locked()) handler.postDelayed(this, 100);
                else open();
            }
        };

        private final BroadcastReceiver events = new BroadcastReceiver() {
            @Override public void onReceive(Context c, Intent i) {
                if (Intent.ACTION_SCREEN_OFF.equals(i.getAction())) {
                    close();                 // so the next wake starts closed
                } else if (visible) {
                    open();
                }
            }
        };

        @Override public void onCreate(SurfaceHolder holder) {
            super.onCreate(holder);
            art = new Art(LiveService.this);
            IntentFilter filter = new IntentFilter(Intent.ACTION_SCREEN_OFF);
            filter.addAction(Intent.ACTION_USER_PRESENT);
            registerReceiver(events, filter);
            Prefs.of(LiveService.this).registerOnSharedPreferenceChangeListener(this);
        }

        @Override public void onDestroy() {
            handler.removeCallbacksAndMessages(null);
            unregisterReceiver(events);
            Prefs.of(LiveService.this).unregisterOnSharedPreferenceChangeListener(this);
            super.onDestroy();
        }

        @Override public void onSharedPreferenceChanged(SharedPreferences p, String key) {
            art.reload();
            paint();
        }

        private void halt() {
            handler.removeCallbacksAndMessages(null);
            running = false;
        }

        private boolean locked() {
            return getSystemService(KeyguardManager.class).isKeyguardLocked();
        }

        private void close() {
            halt();
            progress = 0;
            paint();
        }

        private void open() {
            handler.removeCallbacks(watchLock);
            // already open, or the opening is under way
            if (progress >= 1 || running) return;
            long duration = Prefs.get(LiveService.this, N.DURATION);
            // after being hidden halfway, carry on from the same place
            long done = (long) (progress * duration);
            long delay = progress == 0 ? Prefs.get(LiveService.this, N.DELAY) : 0;
            startedAt = SystemClock.uptimeMillis() - done + delay;
            running = true;
            handler.postDelayed(frame, delay);
        }

        @Override public void onVisibilityChanged(boolean nowVisible) {
            visible = nowVisible;
            halt();
            if (!visible) return;
            art.reload();
            if (isPreview()) {
                startedAt = SystemClock.uptimeMillis();
                handler.post(frame);
            } else if (locked()) {
                progress = 0;
                paint();
                handler.post(watchLock);
            } else {
                paint();
                open();
            }
        }

        @Override public void onSurfaceChanged(SurfaceHolder holder, int format, int w, int h) {
            super.onSurfaceChanged(holder, format, w, h);
            width = w;
            height = h;
            paint();
        }

        @Override public void onSurfaceDestroyed(SurfaceHolder holder) {
            visible = false;
            width = 0;
            halt();
            super.onSurfaceDestroyed(holder);
        }

        private void paint() {
            if (width == 0) return;
            SurfaceHolder holder = getSurfaceHolder();
            if (!holder.getSurface().isValid()) return;
            Canvas canvas = null;
            try {
                canvas = holder.lockHardwareCanvas();
                if (canvas != null) art.draw(canvas, width, height, progress);
            } finally {
                if (canvas != null) holder.unlockCanvasAndPost(canvas);
            }
        }
    }
}
