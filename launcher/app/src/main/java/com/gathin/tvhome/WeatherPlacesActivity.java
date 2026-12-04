package com.gathin.tvhome;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;

/**
 * Fork philips-oled818: the forecast places, edited on the TV (Launcher settings > Forecast places). OK on a place
 * offers move up, move down, make it the first (the weather on Home) and remove; the last row adds one, searched by
 * name in Open-Meteo's public place list (only the typed name is sent). Saved in ForkPrefs; Home and the forecast
 * read it on their next start.
 */
public class WeatherPlacesActivity extends Activity {
    private final Handler main = new Handler(Looper.getMainLooper());
    private final List<ForkPrefs.Place> places = new ArrayList<>();
    private LinearLayout list;
    private float density;
    private volatile boolean closed;

    @Override
    protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(LauncherLocale.wrap(base));   // the launcher's language
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        density = getResources().getDisplayMetrics().density;
        places.addAll(ForkPrefs.places(this));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF101419);
        root.setPadding(dp(72), dp(38), dp(72), dp(24));
        root.addView(text(getString(R.string.places_title), 34, 0xFFFFFFFF));
        TextView hint = text(getString(R.string.places_hint), 14, 0xFFACB8C1);
        hint.setPadding(0, dp(6), 0, dp(18));
        root.addView(hint);

        ScrollView scroll = new ScrollView(this);
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list);
        root.addView(scroll, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);
        rebuild(0);
    }

    /** Lists the places, then the Add row, and focuses row index focus. */
    private void rebuild(int focus) {
        list.removeAllViews();
        for (int i = 0; i < places.size(); i++) {
            ForkPrefs.Place p = places.get(i);
            TextView row = row((i + 1) + ".  " + p.name + "      " + ForkPrefs.coords(p));
            int index = i;
            row.setOnClickListener(v -> showOptions(index));
            list.addView(row);
        }
        TextView add = row("+  " + getString(R.string.places_add));
        add.setOnClickListener(v -> askName(""));
        list.addView(add);
        list.getChildAt(Math.max(0, Math.min(focus, list.getChildCount() - 1))).requestFocus();
    }

    private void showOptions(int index) {
        String[] labels = {
                getString(R.string.places_move_up), getString(R.string.places_move_down),
                getString(R.string.places_make_first), getString(R.string.places_remove)};
        new AlertDialog.Builder(this)
                .setTitle(places.get(index).name)
                .setItems(labels, (dialog, which) -> {
                    int focus = index;
                    if (which == 0 && index > 0) {
                        places.add(index - 1, places.remove(index));
                        focus = index - 1;
                    } else if (which == 1 && index < places.size() - 1) {
                        places.add(index + 1, places.remove(index));
                        focus = index + 1;
                    } else if (which == 2 && index > 0) {
                        places.add(0, places.remove(index));
                        focus = 0;
                    } else if (which == 3) {
                        if (places.size() == 1) {
                            Toast.makeText(this, R.string.places_last_one, Toast.LENGTH_SHORT).show();
                            return;
                        }
                        places.remove(index);
                    } else {
                        return;
                    }
                    ForkPrefs.savePlaces(this, places);
                    rebuild(focus);
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    /** The name to search for, typed with the TV's keyboard (or voice). */
    private void askName(String start) {
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setText(start);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        input.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        LinearLayout box = new LinearLayout(this);
        box.setPadding(dp(24), dp(8), dp(24), 0);
        box.addView(input, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.places_search_title)
                .setView(box)
                .setPositiveButton(android.R.string.search_go, (d, w) -> search(input.getText().toString().trim()))
                .setNegativeButton(android.R.string.cancel, null)
                .create();
        input.setOnEditorActionListener((v, action, event) -> {
            if (action != EditorInfo.IME_ACTION_SEARCH && action != EditorInfo.IME_ACTION_DONE) return false;
            dialog.dismiss();
            search(input.getText().toString().trim());
            return true;
        });
        dialog.show();
        input.requestFocus();
    }

    private void search(String name) {
        if (name.isEmpty()) return;
        Toast.makeText(this, R.string.places_searching, Toast.LENGTH_SHORT).show();
        String lang = getResources().getConfiguration().getLocales().get(0).getLanguage();
        new Thread(() -> {
            List<ForkPrefs.Place> found = new ArrayList<>();
            List<String> labels = new ArrayList<>();
            boolean failed = false;
            try {
                String url = "https://geocoding-api.open-meteo.com/v1/search?count=12&format=json&name="
                        + URLEncoder.encode(name, "UTF-8") + "&language=" + (lang.isEmpty() ? "en" : lang);
                JSONObject json = new JSONObject(Weather.get(url));
                JSONArray results = json.optJSONArray("results");
                for (int i = 0; results != null && i < results.length(); i++) {
                    JSONObject r = results.getJSONObject(i);
                    String place = r.getString("name");
                    found.add(new ForkPrefs.Place(place, r.getDouble("latitude"), r.getDouble("longitude")));
                    StringBuilder where = new StringBuilder(place);
                    for (String key : new String[] {"admin2", "admin1", "country"}) {
                        String part = r.optString(key, "");
                        if (!part.isEmpty() && !part.equals(place)) where.append(", ").append(part);
                    }
                    labels.add(where.toString());
                }
            } catch (Exception e) {
                failed = true;
            }
            boolean offline = failed;
            main.post(() -> {
                if (closed) return;
                if (offline) {
                    Toast.makeText(this, R.string.places_offline, Toast.LENGTH_LONG).show();
                } else if (found.isEmpty()) {
                    Toast.makeText(this, getString(R.string.places_none_found, name), Toast.LENGTH_LONG).show();
                    askName(name);
                } else {
                    new AlertDialog.Builder(this)
                            .setTitle(name)
                            .setItems(labels.toArray(new String[0]), (d, which) -> {
                                places.add(found.get(which));
                                ForkPrefs.savePlaces(this, places);
                                rebuild(places.size() - 1);
                            })
                            .setNegativeButton(android.R.string.cancel, null)
                            .show();
                }
            });
        }, "place-search").start();
    }

    private TextView row(String s) {
        TextView t = text(s, 18, 0xFFFFFFFF);
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setPadding(dp(18), 0, dp(18), 0);
        t.setBackgroundResource(R.drawable.settings_choice_bg);
        t.setFocusable(true);
        t.setClickable(true);
        t.setSingleLine(true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(52));
        lp.bottomMargin = dp(8);
        t.setLayoutParams(lp);
        return t;
    }

    private TextView text(String s, float sp, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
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
