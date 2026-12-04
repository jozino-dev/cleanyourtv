package com.gathin.tvhome;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Shader;
import android.media.ExifInterface;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Locale;

/**
 * Fork philips-oled818: tools/wallpaper_prep.py on the TV, with the numbers this TV's wallpapers were made with
 * (--size 1920x1080 --quality 92 --max-kb 900 --brightness 0.7 --gradient 0.45): turned upright by its EXIF
 * orientation, centre-cropped to 16:9 and scaled, brightness multiplied, then blended toward black from the top (0)
 * to the bottom (gradient), and saved as JPEG at the highest quality, from 92 down, that keeps it under the limit.
 */
final class WallpaperPrep {
    static final int WIDTH = 1920;
    static final int HEIGHT = 1080;
    static final float BRIGHTNESS = 0.7f;
    static final float GRADIENT = 0.45f;
    static final int QUALITY = 92;
    static final int MAX_KB = 900;

    private WallpaperPrep() {
    }

    /** Prepares the picture in bytes as the next numbered wallpaper in dir; returns the new file. */
    static File addTo(File dir, byte[] bytes) throws IOException {
        Bitmap out = prepare(bytes);
        try {
            if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("no wallpapers folder");
            File target = new File(dir, nextName(dir));
            File temp = new File(dir, target.getName() + ".part");
            byte[] jpeg = encode(out);
            try (FileOutputStream f = new FileOutputStream(temp)) {
                f.write(jpeg);
            }
            if (!temp.renameTo(target)) {
                temp.delete();
                throw new IOException("could not save " + target.getName());
            }
            return target;
        } finally {
            out.recycle();
        }
    }

    /** 01.jpg, 02.jpg ...: one past the highest number already there, so nothing is overwritten. */
    static String nextName(File dir) {
        int max = 0;
        String[] names = dir.list();
        if (names != null) {
            for (String n : names) {
                int dot = n.indexOf('.');
                if (dot <= 0) continue;
                try {
                    max = Math.max(max, Integer.parseInt(n.substring(0, dot)));
                } catch (NumberFormatException notNumbered) {
                    // a named picture does not count
                }
            }
        }
        return String.format(Locale.US, "%02d.jpg", max + 1);
    }

    static Bitmap prepare(byte[] bytes) throws IOException {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(bytes, 0, bytes.length, bounds);
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) throw new IOException("not a picture");

        int rotation = 0;
        boolean flip = false;
        try {
            int o = new ExifInterface(new ByteArrayInputStream(bytes))
                    .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            if (o == ExifInterface.ORIENTATION_ROTATE_90 || o == ExifInterface.ORIENTATION_TRANSPOSE) rotation = 90;
            else if (o == ExifInterface.ORIENTATION_ROTATE_180 || o == ExifInterface.ORIENTATION_FLIP_VERTICAL) rotation = 180;
            else if (o == ExifInterface.ORIENTATION_ROTATE_270 || o == ExifInterface.ORIENTATION_TRANSVERSE) rotation = 270;
            flip = o == ExifInterface.ORIENTATION_FLIP_HORIZONTAL || o == ExifInterface.ORIENTATION_FLIP_VERTICAL
                    || o == ExifInterface.ORIENTATION_TRANSPOSE || o == ExifInterface.ORIENTATION_TRANSVERSE;
        } catch (IOException | RuntimeException noExif) {
            // pictures without EXIF stay as they are
        }
        boolean sideways = rotation == 90 || rotation == 270;
        int w = sideways ? bounds.outHeight : bounds.outWidth;
        int h = sideways ? bounds.outWidth : bounds.outHeight;

        // Decode at the smallest power-of-two step that still covers 1920x1080 after the crop.
        int sample = 1;
        while (w / (sample * 2) >= WIDTH && h / (sample * 2) >= HEIGHT) sample *= 2;
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = sample;
        opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
        Bitmap src = BitmapFactory.decodeByteArray(bytes, 0, bytes.length, opts);
        if (src == null) throw new IOException("not a picture");
        if (rotation != 0 || flip) {
            Matrix m = new Matrix();
            if (flip) m.postScale(-1, 1);
            m.postRotate(rotation);
            Bitmap turned = Bitmap.createBitmap(src, 0, 0, src.getWidth(), src.getHeight(), m, true);
            if (turned != src) src.recycle();
            src = turned;
        }

        // ImageOps.fit, centring (0.5, 0.5): the largest 16:9 window in the middle.
        int sw = src.getWidth(), sh = src.getHeight();
        Rect crop;
        if ((long) sw * HEIGHT > (long) sh * WIDTH) {
            int cw = (int) ((long) sh * WIDTH / HEIGHT);
            crop = new Rect((sw - cw) / 2, 0, (sw - cw) / 2 + cw, sh);
        } else {
            int ch = (int) ((long) sw * HEIGHT / WIDTH);
            crop = new Rect(0, (sh - ch) / 2, sw, (sh - ch) / 2 + ch);
        }
        Bitmap out = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(out);
        Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
        // ImageEnhance.Brightness(image).enhance(b): every channel times b.
        ColorMatrix dim = new ColorMatrix();
        dim.setScale(BRIGHTNESS, BRIGHTNESS, BRIGHTNESS, 1f);
        paint.setColorFilter(new ColorMatrixColorFilter(dim));
        canvas.drawBitmap(src, crop, new Rect(0, 0, WIDTH, HEIGHT), paint);
        src.recycle();
        // Image.composite(black, image, linear_gradient * g): black from 0 at the top to g at the bottom.
        Paint shade = new Paint();
        shade.setShader(new LinearGradient(0, 0, 0, HEIGHT, 0x00000000,
                Math.round(GRADIENT * 255) << 24, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, WIDTH, HEIGHT, shade);
        return out;
    }

    /** JPEG at QUALITY, stepping down by 4 to 60 until it fits MAX_KB (the floor is kept even if larger). */
    static byte[] encode(Bitmap bitmap) {
        byte[] best = null;
        for (int q = QUALITY; q >= 60; q -= 4) {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            bitmap.compress(Bitmap.CompressFormat.JPEG, q, bytes);
            best = bytes.toByteArray();
            if (best.length <= MAX_KB * 1024) break;
        }
        return best;
    }
}
