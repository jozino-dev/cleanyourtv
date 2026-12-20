package com.gathin.tvhome;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Locale;

/**
 * Current weather for one place, from Open-Meteo (DWD ICON model, no account, no key). Fork-only (philips-oled818).
 *
 * Nothing shows until the TV has a validated internet connection and a reading has arrived; when the connection
 * drops, or the last reading is older than two hours, the line is hidden again. It reads only while Home is on screen
 * (start/stop from onResume/onPause), every 30 minutes, or 3 minutes after a failure. No service, no wake-ups.
 * WeatherActivity uses the static helpers below for its full forecast.
 */
final class Weather {
    interface Listener {
        /** The line and its icon to show, or a null line to hide it. Always called on the main thread. */
        void onWeather(String line, int icon);
    }

    private static final long REFRESH_MS = 30 * 60_000L;
    private static final long RETRY_MS = 3 * 60_000L;
    private static final long STALE_MS = 2 * 60 * 60_000L;

    /** Home's own context, wrapped in the launcher's language, for the condition words. */
    private final Context context;
    private final ConnectivityManager cm;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final String url;
    private final Listener listener;
    private final String feelsFormat;
    private ConnectivityManager.NetworkCallback callback;
    private boolean started;
    private volatile boolean online;
    private long readAt; // elapsedRealtime of the last good reading, 0 for none
    private String line;
    private int icon;
    private boolean fetching;

    private final Runnable refresh = this::refresh;

    private Weather(Context context, double lat, double lon, Listener listener) {
        this.context = context;
        this.cm = context.getSystemService(ConnectivityManager.class);
        this.listener = listener;
        this.feelsFormat = context.getString(R.string.weather_feels);
        this.url = String.format(Locale.US, "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f"
                + "&current=temperature_2m,apparent_temperature,weather_code,is_day"
                + "&daily=temperature_2m_max,temperature_2m_min&forecast_days=1&timezone=auto&models=icon_seamless",
                lat, lon);
    }

    /** Null when the place's coordinates are empty or not numbers. */
    static Weather create(Context context, String lat, String lon, Listener listener) {
        if (lat == null || lon == null || lat.trim().isEmpty() || lon.trim().isEmpty()) return null;
        try {
            return new Weather(context, Double.parseDouble(lat.trim()), Double.parseDouble(lon.trim()), listener);
        } catch (NumberFormatException bad) {
            return null;
        }
    }

    void start() {
        if (started || cm == null) return;
        started = true;
        callback = new ConnectivityManager.NetworkCallback() {
            @Override
            public void onCapabilitiesChanged(Network network, NetworkCapabilities caps) {
                boolean now = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
                main.post(() -> setOnline(now));
            }

            @Override
            public void onLost(Network network) {
                main.post(() -> setOnline(false));
            }
        };
        try {
            cm.registerDefaultNetworkCallback(callback);
        } catch (RuntimeException refused) {
            callback = null;
        }
        publish();
    }

    void stop() {
        if (!started) return;
        started = false;
        main.removeCallbacks(refresh);
        if (callback != null) {
            try {
                cm.unregisterNetworkCallback(callback);
            } catch (RuntimeException ignored) {
                // already gone
            }
            callback = null;
        }
    }

    private void setOnline(boolean now) {
        if (!started) return;
        boolean was = online;
        online = now;
        if (!now) {
            main.removeCallbacks(refresh);
        } else if (!was || readAt == 0 || SystemClock.elapsedRealtime() - readAt >= REFRESH_MS) {
            main.removeCallbacks(refresh);
            main.post(refresh);
        }
        publish();
    }

    private void publish() {
        boolean fresh = readAt != 0 && SystemClock.elapsedRealtime() - readAt < STALE_MS;
        listener.onWeather(online && fresh ? line : null, icon);
    }

    private void refresh() {
        if (!started || !online || fetching) return;
        fetching = true;
        new Thread(() -> {
            String result = null;
            int resultIcon = 0;
            try {
                JSONObject json = new JSONObject(get(url));
                result = format(json);
                JSONObject now = json.getJSONObject("current");
                resultIcon = icon(now.optInt("weather_code", -1), now.optInt("is_day", 1) == 1);
            } catch (Exception failed) {
                // no network, a timeout or a reply we cannot read: keep the old line while it is fresh
            }
            String done = result;
            int doneIcon = resultIcon;
            main.post(() -> {
                fetching = false;
                if (done != null) {
                    line = done;
                    icon = doneIcon;
                    readAt = SystemClock.elapsedRealtime();
                }
                publish();
                if (started && online) main.postDelayed(refresh, done != null ? REFRESH_MS : RETRY_MS);
            });
        }, "weather").start();
    }

    /** The current reading the slideshow screensaver shows: WMO code, day or night, and feels-like °C. */
    static final class Now {
        final int code;
        final boolean day;
        final long temp;
        final long feels;

        Now(int code, boolean day, long temp, long feels) {
            this.code = code;
            this.day = day;
            this.temp = temp;
            this.feels = feels;
        }
    }

    /** One blocking read of the current weather; call off the main thread. Throws on any failure. */
    static Now current(double lat, double lon) throws Exception {
        JSONObject now = new JSONObject(get(String.format(Locale.US,
                "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f"
                        + "&current=temperature_2m,apparent_temperature,weather_code,is_day&timezone=auto&models=icon_seamless",
                lat, lon))).getJSONObject("current");
        return new Now(now.optInt("weather_code", -1), now.optInt("is_day", 1) == 1,
                Math.round(now.getDouble("temperature_2m")), Math.round(now.getDouble("apparent_temperature")));
    }

    static String get(String address) throws Exception {
        HttpURLConnection http = (HttpURLConnection) new URL(address).openConnection();
        http.setConnectTimeout(8000);
        http.setReadTimeout(8000);
        http.setRequestProperty("User-Agent", "tvhome");
        try (InputStream in = http.getInputStream(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            if (http.getResponseCode() != 200) throw new IllegalStateException("HTTP " + http.getResponseCode());
            byte[] buf = new byte[4096];
            for (int n; (n = in.read(buf)) > 0; ) out.write(buf, 0, n);
            return out.toString("UTF-8");
        } finally {
            http.disconnect();
        }
    }

    private String format(JSONObject json) throws Exception {
        JSONObject now = json.getJSONObject("current");
        JSONObject daily = json.getJSONObject("daily");
        long temp = Math.round(now.getDouble("temperature_2m"));
        long feels = Math.round(now.getDouble("apparent_temperature"));
        long max = Math.round(daily.getJSONArray("temperature_2m_max").getDouble(0));
        long min = Math.round(daily.getJSONArray("temperature_2m_min").getDouble(0));
        String sky = sky(context, now.optInt("weather_code", -1));
        return temp + " °C  " + (sky.isEmpty() ? "" : sky + "  ") + "·  " + String.format(feelsFormat, feels + " °C")
                + "  ·  " + max + "° / " + min + "°";
    }

    /** WMO weather codes as Open-Meteo reports them, in the launcher's language; "" for an unknown code. */
    static String sky(Context ctx, int code) {
        int res = skyRes(code);
        return res == 0 ? "" : ctx.getString(res);
    }

    static int skyRes(int code) {
        switch (code) {
            case 0: return R.string.sky_clear;
            case 1: return R.string.sky_mainly_clear;
            case 2: return R.string.sky_partly;
            case 3: return R.string.sky_overcast;
            case 45: case 48: return R.string.sky_fog;
            case 51: case 53: case 55: return R.string.sky_drizzle;
            case 56: case 57: return R.string.sky_freezing_drizzle;
            case 61: return R.string.sky_light_rain;
            case 63: return R.string.sky_rain;
            case 65: return R.string.sky_heavy_rain;
            case 66: case 67: return R.string.sky_freezing_rain;
            case 71: return R.string.sky_light_snow;
            case 73: return R.string.sky_snow;
            case 75: return R.string.sky_heavy_snow;
            case 77: return R.string.sky_snow_grains;
            case 80: case 81: return R.string.sky_showers;
            case 82: return R.string.sky_heavy_showers;
            case 85: case 86: return R.string.sky_snow_showers;
            case 95: return R.string.sky_storm;
            case 96: case 99: return R.string.sky_storm_hail;
            default: return 0;
        }
    }

    /** The icon for a WMO code, by day or night. */
    static int icon(int code, boolean day) {
        if (code == 0 || code == 1) return day ? R.drawable.ic_wx_sun : R.drawable.ic_wx_moon;
        if (code == 2) return day ? R.drawable.ic_wx_partly_day : R.drawable.ic_wx_partly_night;
        if (code == 45 || code == 48) return R.drawable.ic_wx_fog;
        if ((code >= 51 && code <= 67) || (code >= 80 && code <= 82)) return R.drawable.ic_wx_rain;
        if ((code >= 71 && code <= 77) || code == 85 || code == 86) return R.drawable.ic_wx_snow;
        if (code >= 95) return R.drawable.ic_wx_storm;
        return R.drawable.ic_wx_cloud;
    }
}
