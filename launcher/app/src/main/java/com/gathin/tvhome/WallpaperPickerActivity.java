package com.gathin.tvhome;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Fork philips-oled818: the "Wallpaper" tile. A grid of the theme's wallpapers as small previews; OK on one keeps that
 * picture on Home (the same wallpaper_choice Launcher settings writes), OK on "Rotate automatically" gives the choice
 * back to the theme. Previews are decoded at 1/8 size in RGB_565 on a background thread.
 */
public class WallpaperPickerActivity extends Activity {
    private static final int COLUMNS = 5;

    private final Handler main = new Handler(Looper.getMainLooper());
    private volatile boolean closed;
    private float density;

    @Override
    protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(LauncherLocale.wrap(base));   // the launcher's language
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        density = getResources().getDisplayMetrics().density;
        SharedPreferences choices = getSharedPreferences(Config.SETTINGS_NAME, MODE_PRIVATE);
        String current = choices.getString(Config.WALLPAPER_CHOICE_KEY, null);
        File dir = Config.dir(this);
        List<File> images = new ArrayList<>(WallpaperRotation.images(dir == null ? null : new File(dir, "wallpapers")));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.BLACK);
        root.setPadding(dp(48), dp(28), dp(48), 0);
        TextView title = text(getString(R.string.wallpaper_tile), 34, R.font.outfit_light, 0xFFFFFFFF);
        root.addView(title);
        TextView hint = text(getString(R.string.wallpaper_picker_hint), 14, R.font.outfit_regular, 0x99FFFFFF);
        hint.setPadding(0, dp(4), 0, dp(16));
        root.addView(hint);

        // The grid's own padding leaves room for a focused cell, scaled up 6 %; the scroll view keeps clipping, or the
        // rows scrolled away would draw over the title.
        ScrollView scroll = new ScrollView(this);
        scroll.setClipToPadding(false);
        scroll.setPadding(0, dp(4), 0, dp(24));
        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(COLUMNS);
        grid.setClipChildren(false);
        grid.setClipToPadding(false);
        grid.setPadding(dp(10), dp(8), dp(10), 0);
        scroll.addView(grid);
        root.addView(scroll, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);

        int cellW = (getResources().getDisplayMetrics().widthPixels - dp(96) - dp(20) - dp(14) * (COLUMNS - 1)) / COLUMNS;
        int cellH = cellW * 9 / 16;

        // First cell: back to the theme's rotation.
        FrameLayout auto = cell(cellW, cellH, 0);
        GradientDrawable autoBg = new GradientDrawable();
        autoBg.setCornerRadius(dp(12));
        autoBg.setColor(0x26FFFFFF);
        auto.setBackground(autoBg);
        TextView autoText = text(getString(R.string.wallpaper_auto), 15, R.font.outfit_medium, 0xFFFFFFFF);
        autoText.setGravity(Gravity.CENTER);
        autoText.setPadding(dp(10), 0, dp(10), 0);
        autoText.setAutoSizeTextTypeUniformWithConfiguration(10, 15, 1, TypedValue.COMPLEX_UNIT_SP);
        auto.addView(autoText, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
        auto.setOnClickListener(v -> choose(choices, null));
        auto.setSelected(current == null);
        grid.addView(auto);
        View focus = auto;

        List<ImageView> thumbs = new ArrayList<>();
        for (int i = 0; i < images.size(); i++) {
            File image = images.get(i);
            FrameLayout c = cell(cellW, cellH, i + 1);
            ImageView iv = new ImageView(this);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setClipToOutline(true);
            GradientDrawable shape = new GradientDrawable();
            shape.setCornerRadius(dp(12));
            shape.setColor(0x14FFFFFF);
            iv.setBackground(shape);
            c.addView(iv, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT));
            c.setOnClickListener(v -> choose(choices, image.getName()));
            boolean chosen = image.getName().equals(current);
            c.setSelected(chosen);
            if (chosen) focus = c;
            grid.addView(c);
            thumbs.add(iv);
        }
        focus.requestFocus();

        new Thread(() -> {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inSampleSize = 8;
            o.inPreferredConfig = Bitmap.Config.RGB_565;
            for (int i = 0; i < images.size() && !closed; i++) {
                Bitmap b = BitmapFactory.decodeFile(images.get(i).getPath(), o);
                ImageView iv = thumbs.get(i);
                if (b != null) main.post(() -> iv.setImageBitmap(b));
            }
        }, "wallpaper-thumbs").start();
    }

    private void choose(SharedPreferences choices, String name) {
        SharedPreferences.Editor e = choices.edit();
        if (name == null) e.remove(Config.WALLPAPER_CHOICE_KEY);
        else e.putString(Config.WALLPAPER_CHOICE_KEY, name);
        // Home rebuilds on resume when the settings revision moved (MainActivity#onResume).
        e.putLong(Config.SETTINGS_REVISION_KEY, choices.getLong(Config.SETTINGS_REVISION_KEY, 0) + 1).apply();
        finish();
    }

    private FrameLayout cell(int w, int h, int index) {
        FrameLayout c = new FrameLayout(this);
        c.setFocusable(true);
        c.setClickable(true);
        c.setForeground(getDrawable(R.drawable.thumb_frame));
        GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
        lp.width = w;
        lp.height = h;
        lp.setMargins(0, 0, index % COLUMNS == COLUMNS - 1 ? 0 : dp(14), dp(14));
        c.setLayoutParams(lp);
        c.setOnFocusChangeListener((v, f) -> v.animate().scaleX(f ? 1.06f : 1f).scaleY(f ? 1.06f : 1f)
                .setDuration(120).start());
        return c;
    }

    private TextView text(String s, float sp, int font, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        try {
            t.setTypeface(getResources().getFont(font));
        } catch (RuntimeException missing) {
            t.setTypeface(Typeface.DEFAULT);
        }
        t.setTextColor(color);
        t.setIncludeFontPadding(false);
        return t;
    }

    private int dp(int v) {
        return Math.round(v * density);
    }

    @Override
    protected void onDestroy() {
        closed = true;
        main.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
