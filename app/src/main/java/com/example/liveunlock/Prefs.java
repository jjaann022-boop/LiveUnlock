package com.example.liveunlock;

import android.content.Context;
import android.content.SharedPreferences;

final class Prefs {
    enum N {
        MODE(0), SCENE(0), TRANSITION(1), DURATION(1400), DELAY(0), PHOTO_VERSION(0);

        final int fallback;
        N(int fallback) { this.fallback = fallback; }
    }

    static SharedPreferences of(Context c) {
        return c.getSharedPreferences("settings", Context.MODE_PRIVATE);
    }
    static int get(Context c, N n) { return of(c).getInt(n.name(), n.fallback); }
    static void set(Context c, N n, int v) { of(c).edit().putInt(n.name(), v).apply(); }
}
