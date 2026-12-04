package com.gathin.tvhome;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Fork philips-oled818: the forecast behind the weather line on Home. Places along the top (config.xml
 * weather_places, "Name|latitude|longitude"), Left/Right moves between them and the focused one loads; under that
 * the weather now, the next 24 hours in 3-hour steps and the next 7 days. Open-Meteo, DWD ICON model. Read once when
 * a place is shown; nothing runs once the screen is closed.
 */
public class WeatherActivity extends Activity {
    private static final class Place {
        final String name;
        final double lat;
        final double lon;

        Place(String name, double lat, double lon) {
            this.name = name;
            this.lat = lat;
            this.lon = lon;
        }
    }

    private final Handler main = new Handler(Looper.getMainLooper());
    private final List<Place> places = new ArrayList<>();
    private final List<TextView> tabs = new ArrayList<>();
    private int shown = -1;
    private int request;
    private float density;
    private Typeface light;
    private Typeface regular;
    private Typeface medium;

    private LinearLayout content;
    private TextView status;
    private ImageView nowIcon;
    private TextView nowTemp;
    private TextView nowSky;
    private TextView nowFeels;
    private TextView nowDetails;
    private TextView nowSun;
    private LinearLayout hours;
    private LinearLayout days;
    private TextView footer;

    @Override
    protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(LauncherLocale.wrap(base));   // the launcher's language
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        density = getResources().getDisplayMetrics().density;
        light = font(R.font.outfit_light);
        regular = font(R.font.outfit_regular);
        medium = font(R.font.outfit_medium);
        readPlaces();

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.BLACK);
        root.setPadding(dp(48), dp(26), dp(48), dp(16));

        LinearLayout tabRow = new LinearLayout(this);
        tabRow.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < places.size(); i++) {
            TextView tab = text(places.get(i).name, 15, medium, 0);
            tab.setTextColor(getColorStateList(R.color.chip_text));
            tab.setBackgroundResource(R.drawable.chip_bg);
            tab.setPadding(dp(14), dp(6), dp(14), dp(6));
            tab.setFocusable(true);
            tab.setClickable(true);
            int index = i;
            tab.setOnClickListener(v -> {
                main.removeCallbacksAndMessages(null);
                load(index, true);
            });
            tab.setOnFocusChangeListener((v, focused) -> {
                if (focused) {
                    main.removeCallbacksAndMessages(null);
                    main.postDelayed(() -> load(index), 250);
                }
            });
            tab.setOnKeyListener((v, keyCode, event) -> event.getAction() == KeyEvent.ACTION_DOWN
                    && (keyCode == KeyEvent.KEYCODE_DPAD_UP || keyCode == KeyEvent.KEYCODE_DPAD_DOWN
                    || (keyCode == KeyEvent.KEYCODE_DPAD_LEFT && index == 0)
                    || (keyCode == KeyEvent.KEYCODE_DPAD_RIGHT && index == places.size() - 1)));
            LinearLayout.LayoutParams lp = wrap();
            lp.setMarginEnd(dp(6));
            tabRow.addView(tab, lp);
            tabs.add(tab);
        }
        // Scrolls sideways once the places no longer fit (they are edited in Launcher settings).
        android.widget.HorizontalScrollView tabScroll = new android.widget.HorizontalScrollView(this);
        tabScroll.setHorizontalScrollBarEnabled(false);
        tabScroll.setClipToPadding(false);
        tabScroll.addView(tabRow);
        root.addView(tabScroll);

        status = text("", 18, regular, 0xA6FFFFFF);
        status.setPadding(0, dp(40), 0, 0);
        root.addView(status);

        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setVisibility(View.GONE);
        root.addView(content, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        // Now
        LinearLayout now = new LinearLayout(this);
        now.setOrientation(LinearLayout.HORIZONTAL);
        now.setGravity(Gravity.CENTER_VERTICAL);
        now.setPadding(0, dp(14), 0, dp(10));
        nowIcon = new ImageView(this);
        now.addView(nowIcon, new LinearLayout.LayoutParams(dp(72), dp(72)));
        nowTemp = text("", 56, light, 0xFFFFFFFF);
        nowTemp.setPadding(dp(14), 0, dp(20), 0);
        now.addView(nowTemp);
        LinearLayout nowText = new LinearLayout(this);
        nowText.setOrientation(LinearLayout.VERTICAL);
        nowSky = text("", 22, regular, 0xFFFFFFFF);
        nowFeels = text("", 15, regular, 0xD9FFFFFF);
        nowFeels.setPadding(0, dp(4), 0, dp(4));
        nowDetails = text("", 13, regular, 0x99FFFFFF);
        nowText.addView(nowSky);
        nowText.addView(nowFeels);
        nowText.addView(nowDetails);
        now.addView(nowText, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        nowSun = text("", 13, regular, 0x99FFFFFF);
        nowSun.setGravity(Gravity.END);
        now.addView(nowSun);
        content.addView(now);

        content.addView(label(getString(R.string.wx_next_24)));
        hours = row();
        content.addView(hours, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(104)));
        content.addView(label(getString(R.string.wx_next_days)));
        days = row();
        content.addView(days, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(128)));

        footer = text("", 11, regular, 0x66FFFFFF);
        footer.setPadding(0, dp(8), 0, 0);
        root.addView(footer);

        setContentView(root);
        if (tabs.isEmpty()) {
            status.setText(R.string.wx_no_places);
        } else {
            tabs.get(0).requestFocus();
            load(0);
        }
    }

    /** The places edited in Launcher settings (ForkPrefs), config.xml's weather_places until then. */
    private void readPlaces() {
        for (ForkPrefs.Place p : ForkPrefs.places(this)) places.add(new Place(p.name, p.lat, p.lon));
    }

    private void load(int index) {
        load(index, false);
    }

    /** force: read again even if this place is on screen ("Refresh now", OK on the focused place). */
    private void load(int index, boolean force) {
        if (index == shown && !force) return;
        shown = index;
        for (int i = 0; i < tabs.size(); i++) tabs.get(i).setAlpha(i == index ? 1f : 0.55f);
        int id = ++request;
        Place place = places.get(index);
        status.setText(getString(R.string.wx_loading, place.name));
        status.setVisibility(View.VISIBLE);
        content.setVisibility(View.GONE);
        String url = String.format(Locale.US, "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f"
                + "&current=temperature_2m,apparent_temperature,weather_code,is_day,relative_humidity_2m,"
                + "wind_speed_10m,precipitation"
                + "&hourly=temperature_2m,weather_code,is_day,precipitation"
                + "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_sum,sunrise,sunset"
                + "&forecast_days=7&timezone=auto&models=icon_seamless", place.lat, place.lon);
        new Thread(() -> {
            JSONObject json = null;
            try {
                json = new JSONObject(Weather.get(url));
            } catch (Exception failed) {
                // shown below
            }
            JSONObject done = json;
            main.post(() -> {
                if (id != request || isFinishing()) return;
                if (done == null) {
                    status.setText(R.string.wx_failed);
                    return;
                }
                try {
                    bind(done);
                    status.setVisibility(View.GONE);
                    content.setVisibility(View.VISIBLE);
                } catch (Exception bad) {
                    status.setText(R.string.wx_bad_reply);
                }
            });
        }, "weather-detail").start();
    }

    private void bind(JSONObject json) throws Exception {
        Locale locale = Locale.getDefault();
        JSONObject now = json.getJSONObject("current");
        int code = now.optInt("weather_code", -1);
        nowIcon.setImageResource(Weather.icon(code, now.optInt("is_day", 1) == 1));
        nowTemp.setText(Math.round(now.getDouble("temperature_2m")) + "°");
        nowSky.setText(Weather.sky(this, code));
        nowFeels.setText(getString(R.string.wx_feels, (int) Math.round(now.getDouble("apparent_temperature"))));
        nowDetails.setText(String.format(locale, getString(R.string.wx_details),
                now.optInt("relative_humidity_2m"), Math.round(now.optDouble("wind_speed_10m", 0)),
                now.optDouble("precipitation", 0)));

        JSONObject daily = json.getJSONObject("daily");
        JSONArray rise = daily.getJSONArray("sunrise");
        JSONArray set = daily.getJSONArray("sunset");
        nowSun.setText(getString(R.string.wx_sun, clock(rise.getString(0)), clock(set.getString(0))));

        // 24 hours in 3-hour steps, from the hour that is now
        hours.removeAllViews();
        JSONObject hourly = json.getJSONObject("hourly");
        JSONArray times = hourly.getJSONArray("time");
        String nowHour = now.getString("time").substring(0, 13);
        int start = 0;
        while (start < times.length() && times.getString(start).substring(0, 13).compareTo(nowHour) < 0) start++;
        for (int k = 0; k < 8; k++) {
            int i = start + k * 3;
            if (i >= times.length()) break;
            double rain = hourly.getJSONArray("precipitation").optDouble(i, 0);
            hours.addView(card(k == 0 ? getString(R.string.wx_now) : clock(times.getString(i)), null,
                    Weather.icon(hourly.getJSONArray("weather_code").optInt(i, -1),
                            hourly.getJSONArray("is_day").optInt(i, 1) == 1),
                    Math.round(hourly.getJSONArray("temperature_2m").optDouble(i, 0)) + "°",
                    rain >= 0.1 ? String.format(locale, "%.1f mm", rain) : "", 32), weight(k < 7));
        }

        // 7 days
        days.removeAllViews();
        JSONArray dates = daily.getJSONArray("time");
        for (int i = 0; i < dates.length() && i < 7; i++) {
            if (daily.getJSONArray("temperature_2m_max").isNull(i)) break;
            LocalDate date = LocalDate.parse(dates.getString(i));
            String name = i == 0 ? getString(R.string.wx_today) : i == 1 ? getString(R.string.wx_tomorrow)
                    : date.getDayOfWeek().getDisplayName(TextStyle.FULL, locale);
            double rain = daily.getJSONArray("precipitation_sum").optDouble(i, 0);
            days.addView(card(name, date.getDayOfMonth() + ". " + date.getMonthValue() + ".",
                    Weather.icon(daily.getJSONArray("weather_code").optInt(i, -1), true),
                    Math.round(daily.getJSONArray("temperature_2m_max").getDouble(i)) + "° / "
                            + Math.round(daily.getJSONArray("temperature_2m_min").getDouble(i)) + "°",
                    rain >= 0.1 ? String.format(locale, "%.1f mm", rain) : "", 38), weight(i < 6));
        }
        footer.setText(getString(R.string.wx_footer, LocalTime.now().withSecond(0).withNano(0).toString())
                + "  ·  " + getString(R.string.weather_refresh_hint));
    }

    private LinearLayout card(String top, String sub, int icon, String temp, String rain, int iconDp) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        c.setPadding(dp(4), dp(8), dp(4), dp(8));
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(14));
        bg.setColor(0x14FFFFFF);
        c.setBackground(bg);
        TextView t = text(top, 13, medium, 0xD9FFFFFF);
        t.setGravity(Gravity.CENTER);
        t.setSingleLine(true);
        c.addView(t);
        if (sub != null) {
            TextView s = text(sub, 11, regular, 0x80FFFFFF);
            s.setGravity(Gravity.CENTER);
            c.addView(s);
        }
        ImageView i = new ImageView(this);
        i.setImageResource(icon);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(iconDp), dp(iconDp));
        ilp.topMargin = dp(4);
        ilp.bottomMargin = dp(2);
        c.addView(i, ilp);
        TextView v = text(temp, 16, regular, 0xFFFFFFFF);
        v.setGravity(Gravity.CENTER);
        c.addView(v);
        TextView r = text(rain, 11, regular, 0xFF64B5F6);
        r.setGravity(Gravity.CENTER);
        c.addView(r);
        return c;
    }

    private static String clock(String isoTime) {
        return isoTime.length() >= 16 ? isoTime.substring(11, 16) : isoTime;
    }

    private LinearLayout.LayoutParams weight(boolean gap) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f);
        if (gap) lp.setMarginEnd(dp(10));
        return lp;
    }

    private LinearLayout row() {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        return r;
    }

    private TextView label(String s) {
        TextView t = text(s.toUpperCase(Locale.getDefault()), 12, medium, 0x8CFFFFFF);
        t.setLetterSpacing(0.16f);
        t.setPadding(0, dp(10), 0, dp(6));
        return t;
    }

    private LinearLayout.LayoutParams wrap() {
        return new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
    }

    private TextView text(String s, float sp, Typeface face, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTypeface(face);
        if (color != 0) t.setTextColor(color);
        t.setIncludeFontPadding(false);
        return t;
    }

    private Typeface font(int res) {
        try {
            return getResources().getFont(res);
        } catch (RuntimeException missing) {
            return Typeface.DEFAULT;
        }
    }

    private int dp(int v) {
        return Math.round(v * density);
    }

    @Override
    protected void onDestroy() {
        main.removeCallbacksAndMessages(null);
        request++;
        super.onDestroy();
    }
}
