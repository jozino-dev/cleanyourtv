package com.gathin.tvhome;

import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.service.dreams.DreamService;
import android.text.format.DateFormat;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * Fork philips-oled818: screensaver that plays the launcher's own wallpapers as a slideshow, for an OLED panel.
 *
 * A new picture every 30 s, in a shuffled order that shows each one before any repeats (SlideshowOrder). The
 * picture slowly zooms in towards a random point while it shows and cross-fades into the next. The time, the date
 * and the weather of the first forecast place (as on Home: condition and feels-like) sit in a corner, white with a
 * dark shadow, and move to another corner with every picture, so nothing stays in one place long enough to burn in.
 * The weather is read from Open-Meteo when the screensaver starts and every 30 minutes; it is hidden while it cannot
 * be read or the last reading is older than two hours.
 */
public class SlideshowDream extends DreamService {

    private static final long SLIDE_MS = 30_000L;
    private static final long FADE_MS = 2_000L;
    /** How far the picture zooms in over its turn: 1.0 to 1.12, slow enough to look like a still that breathes. */
    private static final float ZOOM = 1.12f;
    private static final long WEATHER_MS = 30 * 60_000L;
    private static final long WEATHER_RETRY_MS = 3 * 60_000L;
    private static final long WEATHER_STALE_MS = 2 * 60 * 60_000L;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Random random = new Random();
    private SlideshowOrder<File> order;
    private ImageView[] slides;
    private int front = -1;
    private final Bitmap[] bitmaps = new Bitmap[2];
    private final ObjectAnimator[] zooms = new ObjectAnimator[2];
    private LinearLayout info;
    private TextView time, date, sky, feels;
    private View weatherRow;
    private ImageView weatherIcon;
    private int corner = -1;
    private int screenW, screenH;
    private int generation;
    private boolean running;
    private ForkPrefs.Place place;
    private long weatherAt;
    private DateTimeFormatter dateFormat;
    private Locale locale;

    private final Runnable slideTick = new Runnable() {
        @Override
        public void run() {
            showNext();
            handler.postDelayed(this, SLIDE_MS);
        }
    };

    private final Runnable clockTick = new Runnable() {
        @Override
        public void run() {
            updateClock();
            long now = System.currentTimeMillis();
            handler.postDelayed(this, 60_000L - now % 60_000L + 50);
        }
    };

    private final Runnable weatherTick = this::readWeather;

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(LauncherLocale.wrap(base));   // the launcher's language, as ClockDream
    }

    @Override
    public void onAttachedToWindow() {
        super.onAttachedToWindow();
        setInteractive(false);   // any key wakes the TV back to where it was
        setFullscreen(true);
        setScreenBright(true);
        setContentView(R.layout.dream_slideshow);
        slides = new ImageView[]{findViewById(R.id.slideA), findViewById(R.id.slideB)};
        info = findViewById(R.id.slideInfo);
        time = findViewById(R.id.slideTime);
        date = findViewById(R.id.slideDate);
        sky = findViewById(R.id.slideSky);
        feels = findViewById(R.id.slideFeels);
        weatherRow = findViewById(R.id.slideWeather);
        weatherIcon = findViewById(R.id.slideWeatherIcon);
        for (TextView t : new TextView[]{time, date, sky, feels}) t.setShadowLayer(7f, 0f, 2f, 0xD9000000);
        weatherIcon.setAlpha(0.95f);

        locale = getResources().getConfiguration().getLocales().get(0);
        dateFormat = DateTimeFormatter.ofPattern("EEEE, d.M.yyyy", locale);
        DisplayMetrics dm = getResources().getDisplayMetrics();
        screenW = dm.widthPixels;
        screenH = dm.heightPixels;

        File dir = Config.dir(this);
        List<File> images = WallpaperRotation.images(dir == null ? null : new File(dir, "wallpapers"));
        order = new SlideshowOrder<>(images, random);

        List<ForkPrefs.Place> places = ForkPrefs.places(this);
        place = places.isEmpty() || !ForkPrefs.weather(this) ? null : places.get(0);
    }

    @Override
    public void onDreamingStarted() {
        super.onDreamingStarted();
        running = true;
        info.setAlpha(0f);
        updateClock();
        handler.post(slideTick);
        handler.post(clockTick);
        if (place != null) handler.post(weatherTick);
    }

    @Override
    public void onDreamingStopped() {
        stopAll();
        super.onDreamingStopped();
    }

    @Override
    public void onDetachedFromWindow() {
        stopAll();
        for (int i = 0; i < bitmaps.length; i++) {
            if (bitmaps[i] != null) {
                slides[i].setImageDrawable(null);
                bitmaps[i].recycle();
                bitmaps[i] = null;
            }
        }
        super.onDetachedFromWindow();
    }

    private void stopAll() {
        running = false;
        generation++;   // a decode or weather read still running must not touch a stopped screensaver
        handler.removeCallbacksAndMessages(null);
        if (slides != null) for (ImageView v : slides) v.animate().cancel();
        for (ObjectAnimator zoom : zooms) if (zoom != null) zoom.cancel();
        if (info != null) info.animate().cancel();
    }

    private void showNext() {
        File file = order.next();
        if (file == null) {
            moveInfo();   // no pictures: still move the text around the black screen
            return;
        }
        int gen = generation;
        int w = screenW, h = screenH;
        new Thread(() -> {
            Bitmap bmp = ClockScene.decode(file, w, h);
            handler.post(() -> {
                if (!running || gen != generation) {
                    if (bmp != null) bmp.recycle();
                    return;
                }
                if (bmp != null) present(bmp);
                moveInfo();
            });
        }, "slideshow").start();
    }

    /** Put the picture on the view behind, zoom it in slowly and fade it in over the one showing. */
    private void present(Bitmap bmp) {
        int next = front < 0 ? 0 : 1 - front;
        ImageView view = slides[next];
        Bitmap old = bitmaps[next];
        Drawable drawable = new BitmapDrawable(getResources(), bmp);
        view.animate().cancel();
        view.setImageDrawable(drawable);
        bitmaps[next] = bmp;
        if (old != null) old.recycle();
        view.setScaleX(1f);
        view.setScaleY(1f);
        view.setPivotX(screenW * (0.25f + 0.5f * random.nextFloat()));
        view.setPivotY(screenH * (0.25f + 0.5f * random.nextFloat()));
        view.setAlpha(0f);
        view.bringToFront();
        info.bringToFront();
        view.animate().alpha(1f).setDuration(real(FADE_MS)).start();
        // The zoom runs from the start of the fade in past the end of the next fade (the next picture can come a
        // little late while it decodes), so the picture never stands still.
        if (zooms[next] != null) zooms[next].cancel();
        zooms[next] = ObjectAnimator.ofPropertyValuesHolder(view,
                PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, ZOOM),
                PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, ZOOM));
        zooms[next].setDuration(real(SLIDE_MS + 3 * FADE_MS));
        zooms[next].setInterpolator(new LinearInterpolator());
        zooms[next].start();
        front = next;
    }

    /**
     * Animator time for {@code ms} of real time. Android shortens every animation by the "Animator duration scale"
     * developer setting (0.6 on the 65OLED818), which ended the 34 s zoom after 20 s and left the picture still for
     * the rest of its turn. At 0 (animations off) the zoom jumps to its end and the picture stays still.
     */
    private long real(long ms) {
        float scale = Settings.Global.getFloat(getContentResolver(), Settings.Global.ANIMATOR_DURATION_SCALE, 1f);
        return scale > 0f ? (long) (ms / scale) : ms;
    }

    /** Fade the text out, place it in another corner and fade it back in. */
    private void moveInfo() {
        boolean first = corner < 0;
        corner = SlideshowOrder.nextCorner(corner, random);
        Runnable apply = () -> {
            FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) info.getLayoutParams();
            boolean right = corner == 1 || corner == 2;
            boolean bottom = corner == 2 || corner == 3;
            lp.gravity = (right ? Gravity.END : Gravity.START) | (bottom ? Gravity.BOTTOM : Gravity.TOP);
            info.setLayoutParams(lp);
            info.setGravity(right ? Gravity.END : Gravity.START);
            info.animate().alpha(1f).setDuration(real(1200)).start();
        };
        if (first) {
            apply.run();
        } else {
            info.animate().alpha(0f).setDuration(real(800)).withEndAction(apply).start();
        }
    }

    private void updateClock() {
        LocalDateTime now = LocalDateTime.now();
        time.setText(now.format(DateTimeFormatter.ofPattern(DateFormat.is24HourFormat(this) ? "H:mm" : "h:mm",
                locale)));
        date.setText(capitalize(now.format(dateFormat)));
    }

    private void readWeather() {
        if (!running || place == null) return;
        int gen = generation;
        double lat = place.lat, lon = place.lon;
        new Thread(() -> {
            Weather.Now now = null;
            try {
                now = Weather.current(lat, lon);
            } catch (Exception failed) {
                // no network or an unreadable reply: keep the last reading while it is fresh
            }
            Weather.Now result = now;
            handler.post(() -> {
                if (!running || gen != generation) return;
                if (result != null) {
                    weatherAt = SystemClock.elapsedRealtime();
                    weatherIcon.setImageResource(Weather.icon(result.code, result.day));
                    String condition = capitalize(Weather.sky(this, result.code));
                    sky.setText(condition.isEmpty() ? result.temp + " °C" : result.temp + " °C  " + condition);
                    feels.setText(capitalize(String.format(getString(R.string.weather_feels), result.feels + " °C")));
                }
                boolean fresh = weatherAt != 0 && SystemClock.elapsedRealtime() - weatherAt < WEATHER_STALE_MS;
                weatherRow.setVisibility(fresh ? View.VISIBLE : View.GONE);
                feels.setVisibility(fresh ? View.VISIBLE : View.GONE);
                handler.postDelayed(weatherTick, result != null ? WEATHER_MS : WEATHER_RETRY_MS);
            });
        }, "slideshow-weather").start();
    }

    private String capitalize(String s) {
        return s.isEmpty() ? s : s.substring(0, 1).toUpperCase(locale) + s.substring(1);
    }
}
