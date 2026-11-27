package com.example.liveunlock;

import android.app.Activity;
import android.app.WallpaperManager;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.transition.TransitionManager;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import com.example.liveunlock.Prefs.N;

public class MainActivity extends Activity {
    private static final int PAGE = 0xFF0F1115, CARD = 0xFF1A1D24, CHIP = 0xFF272B35;
    private static final int ACCENT = 0xFF6C63FF, MUTED = 0xFF9AA0AE, WHITE = 0xFFFFFFFF;
    private static final int PICK_CLOSED = 1, PICK_OPEN = 2;

    private ArtView preview;
    private LinearLayout gallery, photos;
    private ImageView closedThumb, openThumb;
    private final List<FrameLayout> cells = new ArrayList<>();
    private TextView galleryTab, photosTab;
    private float dp;
    private volatile boolean closing;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        dp = getResources().getDisplayMetrics().density;
        getWindow().setStatusBarColor(PAGE);
        getWindow().setNavigationBarColor(PAGE);

        LinearLayout page = column();
        page.setBackgroundColor(PAGE);
        page.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        page.setFitsSystemWindows(true);

        TextView title = label(getString(R.string.app_name), 22, WHITE);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setPadding(px(20), px(10), px(20), px(8));
        page.addView(title);

        FrameLayout holder = new FrameLayout(this);
        preview = new ArtView(this);
        preview.setBackground(round(0xFF000000, 22));
        preview.setClipToOutline(true);
        holder.addView(preview, new FrameLayout.LayoutParams(px(145), -1, Gravity.CENTER));
        page.addView(holder, margins(-1, px(310), 0, 0, 0, 10));

        LinearLayout tabs = new LinearLayout(this);
        tabs.setBackground(round(CHIP, 14));
        tabs.setPadding(px(4), px(4), px(4), px(4));
        galleryTab = button(Scenes.COUNT + " wallpapers", CHIP);
        photosTab = button("My photos", CHIP);
        galleryTab.setOnClickListener(v -> chooseMode(0));
        photosTab.setOnClickListener(v -> chooseMode(1));
        tabs.addView(galleryTab, new LinearLayout.LayoutParams(0, px(40), 1));
        tabs.addView(photosTab, new LinearLayout.LayoutParams(0, px(40), 1));
        page.addView(tabs, margins(-1, -2, 16, 0, 16, 0));

        LinearLayout form = column();
        form.setPadding(px(16), 0, px(16), px(12));
        gallery = column();
        photos = column();
        form.addView(gallery);
        form.addView(photos);
        buildPhotos();
        LinearLayout timing = card(form, "Motion");
        slider(timing, "Opening time", N.DURATION, 500, 3500, " ms");
        slider(timing, "Delay after unlock", N.DELAY, 0, 1000, " ms");
        buildGallery();
        ScrollView scroll = new ScrollView(this);
        scroll.addView(form);
        page.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        TextView apply = button("Apply", ACCENT);
        apply.setTextSize(18);
        apply.setOnClickListener(v -> applyWallpaper());
        page.addView(apply, margins(-1, px(54), 16, 8, 16, 12));

        setContentView(page);
        showMode();
        preview.post(preview::play);
    }

    @Override protected void onDestroy() {
        closing = true;
        super.onDestroy();
    }

    private void chooseMode(int mode) {
        Prefs.set(this, N.MODE, mode);
        TransitionManager.beginDelayedTransition((android.view.ViewGroup) gallery.getParent());
        showMode();
        preview.play();
    }

    private void showMode() {
        boolean mine = Prefs.get(this, N.MODE) == 1;
        gallery.setVisibility(mine ? View.GONE : View.VISIBLE);
        photos.setVisibility(mine ? View.VISIBLE : View.GONE);
        galleryTab.setBackground(round(mine ? CHIP : ACCENT, 11));
        photosTab.setBackground(round(mine ? ACCENT : CHIP, 11));
    }

    private void applyWallpaper() {
        if (Prefs.get(this, N.MODE) == 1 && !Art.hasPhotos(this)) {
            toast(R.string.need_photos);
            return;
        }
        toast(R.string.choose_both);
        Intent direct = new Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER)
                .putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                        new ComponentName(this, LiveService.class));
        try {
            startActivity(direct);
        } catch (ActivityNotFoundException | SecurityException first) {
            try {
                startActivity(new Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER));
            } catch (ActivityNotFoundException | SecurityException second) {
                toast(R.string.no_chooser);
            }
        }
    }

    // ---- the ready-made wallpapers ----

    private void buildGallery() {
        LinearLayout card = card(gallery, "Tap one to preview its opening");
        List<ImageView> images = new ArrayList<>();
        LinearLayout line = null;
        for (int i = 0; i < Scenes.COUNT; i++) {
            if (i % 4 == 0) {
                line = new LinearLayout(this);
                card.addView(line);
            }
            final int id = i;
            FrameLayout cell = new FrameLayout(this);
            cell.setPadding(px(3), px(3), px(3), px(3));
            ImageView image = new ImageView(this);
            image.setBackground(round(CHIP, 10));
            image.setClipToOutline(true);
            image.setScaleType(ImageView.ScaleType.CENTER_CROP);
            cell.addView(image, new FrameLayout.LayoutParams(-1, px(120)));
            cell.setContentDescription(Scenes.name(i));
            cell.setBackground(Prefs.get(this, N.SCENE) == i ? round(ACCENT, 12) : null);
            cell.setOnClickListener(v -> {
                Prefs.set(this, N.SCENE, id);
                for (FrameLayout other : cells) other.setBackground(null);
                cell.setBackground(round(ACCENT, 12));
                preview.play();
            });
            cells.add(cell);
            images.add(image);
            line.addView(cell, new LinearLayout.LayoutParams(0, -2, 1));
        }
        // thumbnails are drawn off the main thread so the screen opens at once
        new Thread(() -> {
            CanvasPainter painter = new CanvasPainter();
            for (int i = 0; i < images.size() && !closing; i++) {
                Bitmap b = Bitmap.createBitmap(150, 300, Bitmap.Config.ARGB_8888);
                Art.scene(painter, new Canvas(b), i, 150, 300, 0.8f);
                ImageView target = images.get(i);
                target.post(() -> target.setImageBitmap(b));
            }
        }).start();
    }

    // ---- the user's own two pictures ----

    private void buildPhotos() {
        LinearLayout pick = card(photos, "Your two pictures");
        LinearLayout both = new LinearLayout(this);
        closedThumb = slot(both, "1. Locked", PICK_CLOSED);
        openThumb = slot(both, "2. Unlocked", PICK_OPEN);
        pick.addView(both);
        pick.addView(label("Pictures with the same framing give the smoothest change.", 13, MUTED));
        showPhotos();

        LinearLayout styles = card(photos, "Transition");
        TextView[] chips = new TextView[Transitions.NAMES.length];
        LinearLayout line = null;
        for (int i = 0; i < chips.length; i++) {
            if (i % 3 == 0) {
                line = new LinearLayout(this);
                styles.addView(line);
            }
            final int index = i;
            TextView chip = button(Transitions.NAMES[i],
                    Prefs.get(this, N.TRANSITION) == i ? ACCENT : CHIP);
            chip.setOnClickListener(v -> {
                Prefs.set(this, N.TRANSITION, index);
                for (int k = 0; k < chips.length; k++) {
                    chips[k].setBackground(round(k == index ? ACCENT : CHIP, 14));
                }
                preview.play();
            });
            chips[i] = chip;
            LinearLayout.LayoutParams p = margins(0, px(46), 3, 3, 3, 3);
            p.weight = 1;
            line.addView(chip, p);
        }
    }

    private ImageView slot(LinearLayout parent, String name, int request) {
        LinearLayout box = column();
        ImageView image = new ImageView(this);
        image.setBackground(round(CHIP, 14));
        image.setClipToOutline(true);
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        box.addView(image, new LinearLayout.LayoutParams(-1, px(170)));
        TextView choose = button(name, CHIP);
        box.addView(choose, margins(-1, px(42), 0, 6, 0, 6));
        View.OnClickListener open = v -> {
            Intent pick = new Intent(Intent.ACTION_OPEN_DOCUMENT)
                    .addCategory(Intent.CATEGORY_OPENABLE).setType("image/*");
            startActivityForResult(pick, request);
        };
        image.setOnClickListener(open);
        choose.setOnClickListener(open);
        LinearLayout.LayoutParams p = margins(0, -2, 4, 0, 4, 0);
        p.weight = 1;
        parent.addView(box, p);
        return image;
    }

    private void showPhotos() {
        for (int i = 0; i < 2; i++) {
            File file = Art.photo(this, i == 1);
            BitmapFactory.Options small = new BitmapFactory.Options();
            small.inSampleSize = 4;
            (i == 0 ? closedThumb : openThumb).setImageBitmap(
                    file.exists() ? BitmapFactory.decodeFile(file.getPath(), small) : null);
        }
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (result != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        boolean isOpen = request == PICK_OPEN;
        new Thread(() -> {
            boolean saved = save(uri, Art.photo(this, isOpen));
            runOnUiThread(() -> {
                if (!saved) {
                    toast(R.string.photo_failed);
                    return;
                }
                Prefs.set(this, N.PHOTO_VERSION, Prefs.get(this, N.PHOTO_VERSION) + 1);
                showPhotos();
                preview.play();
            });
        }).start();
    }

    /** Keeps a screen-sized private copy, turned the right way up. */
    private boolean save(Uri uri, File into) {
        try {
            Bitmap b = ImageDecoder.decodeBitmap(
                    ImageDecoder.createSource(getContentResolver(), uri), (decoder, info, source) -> {
                        int w = info.getSize().getWidth(), h = info.getSize().getHeight();
                        float scale = Math.min(1f, 2340f / Math.max(w, h));
                        decoder.setTargetSize(Math.max(1, Math.round(w * scale)),
                                Math.max(1, Math.round(h * scale)));
                        decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                    });
            File temp = new File(into.getPath() + ".tmp");
            try (FileOutputStream out = new FileOutputStream(temp)) {
                b.compress(Bitmap.CompressFormat.JPEG, 94, out);
            }
            return temp.renameTo(into);
        } catch (IOException | RuntimeException e) {
            return false;
        }
    }

    // ---- building blocks ----

    private int px(float v) { return Math.round(v * dp); }

    private void toast(int text) { Toast.makeText(this, text, Toast.LENGTH_LONG).show(); }

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private LinearLayout.LayoutParams margins(int w, int h, int l, int t, int r, int b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.setMargins(px(l), px(t), px(r), px(b));
        return p;
    }

    private GradientDrawable round(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(px(radius));
        return d;
    }

    private TextView label(String s, int sp, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        return t;
    }

    private TextView button(String s, int color) {
        TextView t = label(s, 14, WHITE);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setGravity(Gravity.CENTER);
        t.setBackground(round(color, 14));
        t.setClickable(true);
        t.setFocusable(true);
        return t;
    }

    private LinearLayout card(LinearLayout parent, String heading) {
        LinearLayout card = column();
        card.setBackground(round(CARD, 20));
        card.setPadding(px(12), px(12), px(12), px(12));
        TextView h = label(heading, 13, MUTED);
        h.setPadding(px(4), 0, 0, px(8));
        card.addView(h);
        parent.addView(card, margins(-1, -2, 0, 10, 0, 0));
        return card;
    }

    private void slider(LinearLayout card, String name, N key, int min, int max, String unit) {
        TextView value = label(name + "  " + Prefs.get(this, key) + unit, 15, WHITE);
        value.setPadding(px(4), px(8), 0, px(4));
        card.addView(value);
        SeekBar bar = new SeekBar(this);
        bar.setMax(max - min);
        bar.setProgress(Prefs.get(this, key) - min);
        bar.setProgressTintList(ColorStateList.valueOf(ACCENT));
        bar.setThumbTintList(ColorStateList.valueOf(ACCENT));
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int v, boolean user) {
                if (!user) return;
                Prefs.set(MainActivity.this, key, v + min);
                value.setText(name + "  " + (v + min) + unit);
            }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) { preview.play(); }
        });
        card.addView(bar);
    }
}
