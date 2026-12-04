package com.gathin.tvhome;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Fork philips-oled818: the choices made on the TV for the fork's own features. config.xml gives the defaults
 * (show_nameday, weather_places, locale); a choice saved here overrides them. Kept in the launcher settings file, so
 * Launcher settings' revision counter rebuilds Home after a change, as for the upstream choices.
 */
final class ForkPrefs {
    static final String NAMEDAY = "fork_nameday";
    static final String WEATHER = "fork_weather";
    /** "" for the TV's language, else a language tag such as "sk"; absent: config.xml's locale. */
    static final String LOCALE = "fork_locale";
    /** JSON array of {name, lat, lon}; absent: config.xml's weather_places. */
    static final String PLACES = "fork_weather_places";

    /** Languages the launcher is translated into that the Language row offers, after "the TV's". */
    static final String[] LANGUAGES = {"sk", "cs", "en"};

    private ForkPrefs() {
    }

    static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences(Config.SETTINGS_NAME, Context.MODE_PRIVATE);
    }

    static boolean nameday(Context ctx) {
        return prefs(ctx).getBoolean(NAMEDAY, ctx.getResources().getBoolean(R.bool.show_nameday));
    }

    static boolean weather(Context ctx) {
        return prefs(ctx).getBoolean(WEATHER, !places(ctx).isEmpty());
    }

    /** The saved language tag ("" = the TV's), or null when nothing was chosen on the TV. */
    static String locale(Context ctx) {
        return prefs(ctx).getString(LOCALE, null);
    }

    /** One forecast place. */
    static final class Place {
        final String name;
        final double lat;
        final double lon;

        Place(String name, double lat, double lon) {
            this.name = name;
            this.lat = lat;
            this.lon = lon;
        }
    }

    /** The forecast places, the first one also the place of the weather line on Home. */
    static List<Place> places(Context ctx) {
        String saved = prefs(ctx).getString(PLACES, null);
        List<Place> out = new ArrayList<>();
        if (saved != null) {
            try {
                JSONArray a = new JSONArray(saved);
                for (int i = 0; i < a.length(); i++) {
                    JSONObject o = a.getJSONObject(i);
                    out.add(new Place(o.getString("name"), o.getDouble("lat"), o.getDouble("lon")));
                }
                return out;
            } catch (Exception broken) {
                out.clear();   // a damaged list falls back to config.xml
            }
        }
        for (String item : ctx.getResources().getStringArray(R.array.weather_places)) {
            String[] p = item.split("\\|");
            if (p.length != 3) continue;
            try {
                out.add(new Place(p[0].trim(), Double.parseDouble(p[1].trim()), Double.parseDouble(p[2].trim())));
            } catch (NumberFormatException skip) {
                // a malformed entry is left out
            }
        }
        return out;
    }

    static void savePlaces(Context ctx, List<Place> places) {
        JSONArray a = new JSONArray();
        try {
            for (Place p : places) {
                a.put(new JSONObject().put("name", p.name).put("lat", p.lat).put("lon", p.lon));
            }
        } catch (Exception impossible) {
            return;
        }
        bump(ctx, prefs(ctx).edit().putString(PLACES, a.toString()));
    }

    static void put(Context ctx, String key, boolean value) {
        bump(ctx, prefs(ctx).edit().putBoolean(key, value));
    }

    static void putLocale(Context ctx, String tag) {
        bump(ctx, prefs(ctx).edit().putString(LOCALE, tag));
    }

    /** Saves, then moves Launcher settings' revision so Home rebuilds with the change on its next resume. */
    private static void bump(Context ctx, SharedPreferences.Editor e) {
        e.commit();
        SharedPreferences p = prefs(ctx);
        p.edit().putLong(Config.SETTINGS_REVISION_KEY, p.getLong(Config.SETTINGS_REVISION_KEY, 0) + 1).commit();
    }

    /** "48.11, 17.11" style coordinates for a place row. */
    static String coords(Place p) {
        return String.format(Locale.US, "%.3f, %.3f", p.lat, p.lon);
    }
}
