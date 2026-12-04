package com.gathin.tvhome;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.time.temporal.TemporalAdjusters;
import java.util.Locale;

/**
 * Fork philips-oled818: the name days of one week, Monday to Sunday, opened from the name-day line on Home.
 * Left and Right page by week, OK comes back to this week, Back closes. Offline (Meniny.java).
 */
public class NamedayActivity extends Activity {
    private LocalDate monday;
    private LinearLayout week;
    private TextView range;
    private Typeface light;
    private Typeface regular;
    private Typeface medium;
    private float density;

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

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.BLACK);
        root.setPadding(dp(56), dp(40), dp(56), dp(32));

        TextView title = text(getString(R.string.nd_title), 40, light, 0xFFFFFFFF);
        root.addView(title);
        range = text("", 16, regular, 0xA6FFFFFF);
        range.setLetterSpacing(0.08f);
        range.setPadding(0, dp(4), 0, dp(28));
        root.addView(range);

        week = new LinearLayout(this);
        week.setOrientation(LinearLayout.HORIZONTAL);
        root.addView(week, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        TextView hint = text(getString(R.string.nd_hint),
                14, regular, 0x80FFFFFF);
        hint.setPadding(0, dp(24), 0, 0);
        root.addView(hint);

        setContentView(root);
        root.setFocusable(true);
        root.requestFocus();
        show(LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)));
    }

    private void show(LocalDate from) {
        monday = from;
        LocalDate today = LocalDate.now();
        LocalDate sunday = from.plusDays(6);
        Locale locale = Locale.getDefault();
        DateTimeFormatter dayMonth = DateTimeFormatter.ofPattern("d. MMMM", locale);
        DateTimeFormatter full = DateTimeFormatter.ofPattern("d. MMMM yyyy", locale);
        range.setText((from.getMonth() == sunday.getMonth() ? from.getDayOfMonth() + "." : from.format(dayMonth))
                + " – " + sunday.format(full));

        week.removeAllViews();
        for (int i = 0; i < 7; i++) {
            LocalDate day = from.plusDays(i);
            boolean isToday = day.equals(today);
            boolean weekend = day.getDayOfWeek() == DayOfWeek.SATURDAY || day.getDayOfWeek() == DayOfWeek.SUNDAY;

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(12), dp(18), dp(10), dp(18));
            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(dp(18));
            bg.setColor(isToday ? 0x33FFFFFF : 0x14FFFFFF);
            if (isToday) bg.setStroke(dp(2), 0xCCFFFFFF);
            card.setBackground(bg);

            String weekday = day.getDayOfWeek().getDisplayName(TextStyle.FULL, locale);
            TextView wd = text(weekday.toUpperCase(locale), 13, medium, weekend ? 0xFFFF8A80 : 0xA6FFFFFF);
            wd.setLetterSpacing(0.08f);
            fit(wd, 9, 13);
            card.addView(wd);
            TextView date = text(day.getDayOfMonth() + ". " + day.getMonthValue() + ".", 26, light, 0xFFFFFFFF);
            date.setPadding(0, dp(4), 0, dp(14));
            card.addView(date);

            String names = Meniny.forDate(day.getMonthValue(), day.getDayOfMonth());
            if (names.isEmpty()) {
                card.addView(text(Meniny.holiday(day.getMonthValue(), day.getDayOfMonth()), 17, regular, 0xFFFF8A80));
            } else {
                for (String name : names.split(", ")) {
                    TextView n = text(name, 20, isToday ? medium : regular, 0xFFFFFFFF);
                    n.setPadding(0, 0, 0, dp(4));
                    fit(n, 12, 20);
                    card.addView(n);
                }
            }
            if (isToday) {
                TextView badge = text(getString(R.string.nd_today), 12, medium, 0xFF111111);
                badge.setLetterSpacing(0.12f);
                GradientDrawable pill = new GradientDrawable();
                pill.setCornerRadius(dp(10));
                pill.setColor(0xF5FFFFFF);
                badge.setBackground(pill);
                badge.setPadding(dp(10), dp(3), dp(10), dp(3));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                lp.topMargin = dp(10);
                card.addView(badge, lp);
            }

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f);
            lp.setMarginEnd(i < 6 ? dp(14) : 0);
            week.addView(card, lp);
        }
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_LEFT:
                show(monday.minusWeeks(1));
                return true;
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                show(monday.plusWeeks(1));
                return true;
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER:
                show(LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)));
                return true;
            case KeyEvent.KEYCODE_DPAD_UP:
            case KeyEvent.KEYCODE_DPAD_DOWN:
                return true;
            default:
                return super.onKeyDown(keyCode, event);
        }
    }

    private TextView text(String s, float sp, Typeface face, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTypeface(face);
        t.setTextColor(color);
        t.setGravity(Gravity.START);
        t.setIncludeFontPadding(false);
        return t;
    }

    /** One line that shrinks to fit the narrow day column instead of breaking a word ("Barbor-a"). */
    private static void fit(TextView t, int minSp, int maxSp) {
        t.setSingleLine(true);
        t.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        t.setAutoSizeTextTypeUniformWithConfiguration(minSp, maxSp, 1, TypedValue.COMPLEX_UNIT_SP);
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
}
