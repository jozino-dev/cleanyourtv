package com.gathin.tvhome;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Intent;
import android.os.Bundle;

/**
 * Fork philips-oled818: the "Screensaver" tile. Starts the screensaver chosen in the TV's settings right away, through
 * TV Settings' own "start screensaver" action (com.google.android.pano.action.SLEEP, what the Assistant uses; it starts
 * the dream, it does not put the TV in standby). Falls back to SystemUI's Somnambulator, then to the launcher's clock.
 * Shows nothing itself.
 */
public class DreamNowActivity extends Activity {
    static final Intent TV_SETTINGS_DREAM = new Intent("com.google.android.pano.action.SLEEP")
            .setComponent(new ComponentName("com.android.tv.settings",
                    "com.android.tv.settings.device.display.daydream.DaydreamVoiceAction"));

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Intent[] tries = {
                new Intent(TV_SETTINGS_DREAM),
                new Intent(Intent.ACTION_MAIN).setClassName("com.android.systemui", "com.android.systemui.Somnambulator"),
                new Intent(this, ClockActivity.class),
        };
        for (Intent i : tries) {
            if (getPackageManager().resolveActivity(i, 0) == null) continue;
            try {
                startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                break;
            } catch (ActivityNotFoundException | SecurityException next) {
                // try the next one
            }
        }
        finish();
    }
}
