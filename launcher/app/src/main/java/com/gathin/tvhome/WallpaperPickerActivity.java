package com.gathin.tvhome;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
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
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

/**
 * Fork philips-oled818: the "Wallpaper" tile. A grid of the theme's wallpapers as small previews; OK on one keeps that
 * picture on Home (the same wallpaper_choice Launcher settings writes), OK on "Rotate automatically" gives the choice
 * back to the theme. Two more cells add a wallpaper: Bing's picture of the day (one of the last eight) or a picture
 * from the TV or a USB stick through Android's photo picker (no storage permission needed). Both are prepared as
 * tools/wallpaper_prep.py would (WallpaperPrep). Holding OK on a picture offers to remove it.
 * Previews are decoded at 1/8 size in RGB_565 on a background thread.
 */
public class WallpaperPickerActivity extends Activity {
    private static final int COLUMNS = 5;
    private static final int PICK_PHOTO = 7;

    private final Handler main = new Handler(Looper.getMainLooper());
    private volatile boolean closed;
    private volatile int generation;
    private float density;
    private SharedPreferences choices;
    private File wallpapers;
    private GridLayout grid;
    private int cellW;
    private int cellH;
    private boolean working;

    @Override
    protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(LauncherLocale.wrap(base));   // the launcher's language
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        density = getResources().getDisplayMetrics().density;
        choices = getSharedPreferences(Config.SETTINGS_NAME, MODE_PRIVATE);
        File dir = Config.dir(this);
        wallpapers = dir == null ? null : new File(dir, "wallpapers");

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.BLACK);
        root.setPadding(dp(48), dp(28), dp(48), 0);
        root.addView(text(getString(R.string.wallpaper_tile), 34, R.font.outfit_light, 0xFFFFFFFF));
        TextView hint = text(getString(R.string.wallpaper_picker_hint), 14, R.font.outfit_regular, 0x99FFFFFF);
        hint.setPadding(0, dp(4), 0, dp(16));
        root.addView(hint);

        // The grid's own padding leaves room for a focused cell, scaled up 6 %; the scroll view keeps clipping, or the
        // rows scrolled away would draw over the title.
        ScrollView scroll = new ScrollView(this);
        scroll.setClipToPadding(false);
        scroll.setPadding(0, dp(4), 0, dp(24));
        grid = new GridLayout(this);
        grid.setColumnCount(COLUMNS);
        grid.setClipChildren(false);
        grid.setClipToPadding(false);
        grid.setPadding(dp(10), dp(8), dp(10), 0);
        scroll.addView(grid);
        root.addView(scroll, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);

        cellW = (getResources().getDisplayMetrics().widthPixels - dp(96) - dp(20) - dp(14) * (COLUMNS - 1)) / COLUMNS;
        cellH = cellW * 9 / 16;
        build(null);
    }

    /** (Re)builds the grid and focuses the picture called focusName, else the current pick, else the first cell. */
    private void build(String focusName) {
        int gen = ++generation;
        grid.removeAllViews();
        String current = choices.getString(Config.WALLPAPER_CHOICE_KEY, null);
        List<File> images = new ArrayList<>(WallpaperRotation.images(wallpapers));

        View auto = actionCell(getString(R.string.wallpaper_auto), 0);
        auto.setOnClickListener(v -> choose(null));
        auto.setSelected(current == null);
        View focus = auto;
        View bing = actionCell("+  " + getString(R.string.wallpaper_add_bing), 1);
        bing.setOnClickListener(v -> askBing());
        View photo = actionCell("+  " + getString(R.string.wallpaper_add_photo), 2);
        photo.setOnClickListener(v -> pickPhoto());

        List<ImageView> thumbs = new ArrayList<>();
        for (int i = 0; i < images.size(); i++) {
            File image = images.get(i);
            FrameLayout c = cell(i + 3);
            ImageView iv = new ImageView(this);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setClipToOutline(true);
            GradientDrawable shape = new GradientDrawable();
            shape.setCornerRadius(dp(12));
            shape.setColor(0x14FFFFFF);
            iv.setBackground(shape);
            c.addView(iv, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT));
            c.setOnClickListener(v -> choose(image.getName()));
            c.setOnLongClickListener(v -> {
                askRemove(image);
                return true;
            });
            boolean chosen = image.getName().equals(current);
            c.setSelected(chosen);
            if (image.getName().equals(focusName) || (focusName == null && chosen)) focus = c;
            grid.addView(c);
            thumbs.add(iv);
        }
        focus.requestFocus();

        new Thread(() -> {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inSampleSize = 8;
            o.inPreferredConfig = Bitmap.Config.RGB_565;
            for (int i = 0; i < images.size() && !closed && gen == generation; i++) {
                Bitmap b = BitmapFactory.decodeFile(images.get(i).getPath(), o);
                ImageView iv = thumbs.get(i);
                if (b != null) main.post(() -> iv.setImageBitmap(b));
            }
        }, "wallpaper-thumbs").start();
    }

    private void choose(String name) {
        SharedPreferences.Editor e = choices.edit();
        if (name == null) e.remove(Config.WALLPAPER_CHOICE_KEY);
        else e.putString(Config.WALLPAPER_CHOICE_KEY, name);
        bump(e);
        finish();
    }

    /** Saves and moves the settings revision: Home rebuilds on resume with the new wallpaper list or pick. */
    private void bump(SharedPreferences.Editor e) {
        e.putLong(Config.SETTINGS_REVISION_KEY, choices.getLong(Config.SETTINGS_REVISION_KEY, 0) + 1).apply();
    }

    // ---- remove ---------------------------------------------------------------------------------------------------

    private void askRemove(File image) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.wallpaper_remove_title)
                .setMessage(R.string.wallpaper_remove_message)
                .setPositiveButton(R.string.places_remove, (d, w) -> {
                    if (!image.delete()) {
                        Toast.makeText(this, R.string.wallpaper_failed, Toast.LENGTH_LONG).show();
                        return;
                    }
                    SharedPreferences.Editor e = choices.edit();
                    if (image.getName().equals(choices.getString(Config.WALLPAPER_CHOICE_KEY, null))) {
                        e.remove(Config.WALLPAPER_CHOICE_KEY);   // the kept picture is gone: back to rotation
                    }
                    bump(e);
                    build(null);
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    // ---- add: Bing's picture of the day ---------------------------------------------------------------------------

    private void askBing() {
        if (working) return;
        working = true;
        Toast.makeText(this, R.string.wallpaper_loading, Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            List<String> labels = new ArrayList<>();
            List<String> urls = new ArrayList<>();
            boolean failed = false;
            try {
                JSONObject json = new JSONObject(Weather.get(
                        "https://www.bing.com/HPImageArchive.aspx?format=js&idx=0&n=8&mkt=sk-SK"));
                JSONArray images = json.getJSONArray("images");
                for (int i = 0; i < images.length(); i++) {
                    JSONObject img = images.getJSONObject(i);
                    String date = img.optString("startdate", "");
                    // "copyright" is the description ("Cheetah female and cub, Samburu, Kenya (© credit)"); some
                    // markets send only "Info" as the title.
                    String title = img.optString("copyright", "");
                    int credit = title.indexOf(" (©");
                    if (credit > 0) title = title.substring(0, credit);
                    if (title.isEmpty()) title = img.optString("title", "");
                    String day = date.length() == 8
                            ? Integer.parseInt(date.substring(6)) + ". " + Integer.parseInt(date.substring(4, 6)) + ".  "
                            : "";
                    labels.add(day + title);
                    urls.add("https://www.bing.com" + img.getString("urlbase") + "_1920x1080.jpg");
                }
            } catch (Exception e) {
                failed = true;
            }
            boolean offline = failed || urls.isEmpty();
            main.post(() -> {
                working = false;
                if (closed) return;
                if (offline) {
                    Toast.makeText(this, R.string.wallpaper_offline, Toast.LENGTH_LONG).show();
                    return;
                }
                new AlertDialog.Builder(this)
                        .setTitle(R.string.wallpaper_add_bing)
                        .setItems(labels.toArray(new String[0]), (d, which) -> addFrom(urls.get(which), null))
                        .setNegativeButton(android.R.string.cancel, null)
                        .show();
            });
        }, "bing-list").start();
    }

    // ---- add: a picture on the TV or a USB stick ------------------------------------------------------------------

    /** Our own D-pad grid of the pictures on the TV and USB sticks: Android's photo picker needs a touch screen. */
    private void pickPhoto() {
        try {
            startActivityForResult(new Intent(this, PhotoBrowserActivity.class), PICK_PHOTO);
        } catch (ActivityNotFoundException | SecurityException none) {
            Toast.makeText(this, R.string.not_available, Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_PHOTO && resultCode == RESULT_OK && data != null && data.getData() != null) {
            addFrom(null, data.getData());
        }
    }

    /** Reads the picture (a URL or a content Uri), prepares it and adds it as the next numbered wallpaper. */
    private void addFrom(String url, Uri uri) {
        if (working || wallpapers == null) return;
        working = true;
        Toast.makeText(this, R.string.wallpaper_preparing, Toast.LENGTH_LONG).show();
        new Thread(() -> {
            File added = null;
            try {
                byte[] bytes = url != null ? download(url) : read(uri);
                added = WallpaperPrep.addTo(wallpapers, bytes);
            } catch (Exception | OutOfMemoryError e) {
                added = null;
            }
            File done = added;
            main.post(() -> {
                working = false;
                if (closed) return;
                if (done == null) {
                    Toast.makeText(this, R.string.wallpaper_failed, Toast.LENGTH_LONG).show();
                    return;
                }
                bump(choices.edit());
                Toast.makeText(this, R.string.wallpaper_added, Toast.LENGTH_SHORT).show();
                build(done.getName());
            });
        }, "wallpaper-add").start();
    }

    private static byte[] download(String address) throws Exception {
        HttpURLConnection http = (HttpURLConnection) new URL(address).openConnection();
        http.setConnectTimeout(10000);
        http.setReadTimeout(20000);
        http.setRequestProperty("User-Agent", "tvhome");
        try (InputStream in = http.getInputStream()) {
            if (http.getResponseCode() != 200) throw new IllegalStateException("HTTP " + http.getResponseCode());
            return readAll(in);
        } finally {
            http.disconnect();
        }
    }

    private byte[] read(Uri uri) throws Exception {
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            if (in == null) throw new IllegalStateException("no stream");
            return readAll(in);
        }
    }

    /** At most 40 MB: a bigger file is no photo this screen should decode on a TV. */
    private static byte[] readAll(InputStream in) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[65536];
        for (int n; (n = in.read(buf)) > 0; ) {
            out.write(buf, 0, n);
            if (out.size() > 40 * 1024 * 1024) throw new IllegalStateException("too large");
        }
        return out.toByteArray();
    }

    // ---- cells ----------------------------------------------------------------------------------------------------

    private FrameLayout actionCell(String label, int index) {
        FrameLayout c = cell(index);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(12));
        bg.setColor(0x26FFFFFF);
        c.setBackground(bg);
        TextView t = text(label, 15, R.font.outfit_medium, 0xFFFFFFFF);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(10), 0, dp(10), 0);
        t.setAutoSizeTextTypeUniformWithConfiguration(10, 15, 1, TypedValue.COMPLEX_UNIT_SP);
        c.addView(t, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
        grid.addView(c);
        return c;
    }

    private FrameLayout cell(int index) {
        FrameLayout c = new FrameLayout(this);
        c.setFocusable(true);
        c.setClickable(true);
        c.setForeground(getDrawable(R.drawable.thumb_frame));
        GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
        lp.width = cellW;
        lp.height = cellH;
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
