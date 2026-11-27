package com.example.liveunlock;

import android.content.Context;
import android.graphics.*;
import java.io.File;
import com.example.liveunlock.Prefs.N;

/** Whatever the user chose, drawn at any moment. Shared by the wallpaper and the preview. */
final class Art {
    private final Context context;
    private final CanvasPainter painter = new CanvasPainter();
    private final Transitions transitions = new Transitions();
    private Bitmap closed, open;
    private int loadedVersion = -1;
    private int mode, scene, style;

    Art(Context context) {
        this.context = context;
        reload();
    }

    static File photo(Context c, boolean isOpen) {
        return new File(c.getFilesDir(), isOpen ? "open.jpg" : "closed.jpg");
    }

    static boolean hasPhotos(Context c) {
        return photo(c, false).exists() && photo(c, true).exists();
    }

    void reload() {
        mode = Prefs.get(context, N.MODE);
        scene = Math.max(0, Math.min(Scenes.COUNT - 1, Prefs.get(context, N.SCENE)));
        style = Prefs.get(context, N.TRANSITION);
        int version = Prefs.get(context, N.PHOTO_VERSION);
        if (mode == 1 && version != loadedVersion) {
            closed = BitmapFactory.decodeFile(photo(context, false).getPath());
            open = BitmapFactory.decodeFile(photo(context, true).getPath());
            loadedVersion = version;
        }
    }

    void draw(Canvas c, int w, int h, float p) {
        c.drawColor(Color.BLACK);
        if (mode == 1 && closed != null && open != null) {
            transitions.draw(c, closed, open, style, w, h, p);
        } else {
            scene(painter, c, scene, w, h, p);
        }
    }

    static void scene(CanvasPainter painter, Canvas c, int id, int w, int h, float p) {
        c.save();
        c.scale(w / 100f, w / 100f);
        painter.canvas = c;
        Scenes.draw(painter, id, h * 100f / w, p);
        c.restore();
    }
}
