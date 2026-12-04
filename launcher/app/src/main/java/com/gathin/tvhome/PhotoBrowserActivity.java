package com.gathin.tvhome;

import android.Manifest;
import android.app.Activity;
import android.content.ContentUris;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.util.Size;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/**
 * Fork philips-oled818: pictures on the TV and on USB sticks, as a grid the remote can move through (Android's own
 * photo picker cannot be driven with the D-pad on this TV: focus stays on its list). Reads MediaStore, which indexes
 * every mounted volume, newest first; OK returns the picture's Uri to the wallpaper picker, which prepares it.
 * Needs READ_MEDIA_IMAGES (READ_EXTERNAL_STORAGE before Android 13), asked for on first use.
 */
public class PhotoBrowserActivity extends Activity {
    private static final int COLUMNS = 5;
    private static final int MAX_PICTURES = 400;
    private static final int ASK = 11;

    private final Handler main = new Handler(Looper.getMainLooper());
    private volatile boolean closed;
    private float density;
    private GridLayout grid;
    private TextView status;

    @Override
    protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(LauncherLocale.wrap(base));   // the launcher's language
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        density = getResources().getDisplayMetrics().density;
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.BLACK);
        root.setPadding(dp(48), dp(28), dp(48), 0);
        root.addView(text(getString(R.string.wallpaper_add_photo), 34, R.font.outfit_light, 0xFFFFFFFF));
        status = text(getString(R.string.photos_hint), 14, R.font.outfit_regular, 0x99FFFFFF);
        status.setPadding(0, dp(4), 0, dp(16));
        root.addView(status);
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

        String permission = permission();
        if (checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED) {
            load();
        } else {
            requestPermissions(new String[] {permission}, ASK);
        }
    }

    private static String permission() {
        return Build.VERSION.SDK_INT >= 33 ? Manifest.permission.READ_MEDIA_IMAGES
                : Manifest.permission.READ_EXTERNAL_STORAGE;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode != ASK) return;
        if (results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) load();
        else status.setText(R.string.photos_denied);
    }

    private void load() {
        new Thread(() -> {
            List<Uri> uris = new ArrayList<>();
            Uri collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL);
            String[] projection = {MediaStore.Images.Media._ID};
            try (Cursor c = getContentResolver().query(collection, projection, null, null,
                    MediaStore.Images.Media.DATE_MODIFIED + " DESC")) {
                while (c != null && c.moveToNext() && uris.size() < MAX_PICTURES) {
                    uris.add(ContentUris.withAppendedId(collection, c.getLong(0)));
                }
            } catch (RuntimeException unreadable) {
                // nothing listed
            }
            main.post(() -> show(uris));
        }, "photos-list").start();
    }

    private void show(List<Uri> uris) {
        if (closed) return;
        if (uris.isEmpty()) {
            status.setText(R.string.photos_none);
            return;
        }
        int cellW = (getResources().getDisplayMetrics().widthPixels - dp(96) - dp(20) - dp(14) * (COLUMNS - 1)) / COLUMNS;
        int cellH = cellW * 9 / 16;
        List<ImageView> thumbs = new ArrayList<>();
        for (int i = 0; i < uris.size(); i++) {
            Uri uri = uris.get(i);
            FrameLayout c = new FrameLayout(this);
            c.setFocusable(true);
            c.setClickable(true);
            c.setForeground(getDrawable(R.drawable.thumb_frame));
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = cellW;
            lp.height = cellH;
            lp.setMargins(0, 0, i % COLUMNS == COLUMNS - 1 ? 0 : dp(14), dp(14));
            c.setLayoutParams(lp);
            c.setOnFocusChangeListener((v, f) -> v.animate().scaleX(f ? 1.06f : 1f).scaleY(f ? 1.06f : 1f)
                    .setDuration(120).start());
            ImageView iv = new ImageView(this);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setClipToOutline(true);
            GradientDrawable shape = new GradientDrawable();
            shape.setCornerRadius(dp(12));
            shape.setColor(0x14FFFFFF);
            iv.setBackground(shape);
            c.addView(iv, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT));
            c.setOnClickListener(v -> {
                setResult(RESULT_OK, new Intent().setData(uri));
                finish();
            });
            grid.addView(c);
            thumbs.add(iv);
        }
        grid.getChildAt(0).requestFocus();
        Size size = new Size(cellW, cellH);
        new Thread(() -> {
            for (int i = 0; i < uris.size() && !closed; i++) {
                Bitmap b = null;
                try {
                    if (Build.VERSION.SDK_INT >= 29) b = getContentResolver().loadThumbnail(uris.get(i), size, null);
                } catch (Exception skipped) {
                    b = null;
                }
                ImageView iv = thumbs.get(i);
                Bitmap done = b;
                if (done != null) main.post(() -> iv.setImageBitmap(done));
            }
        }, "photos-thumbs").start();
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
        t.setGravity(Gravity.START);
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
