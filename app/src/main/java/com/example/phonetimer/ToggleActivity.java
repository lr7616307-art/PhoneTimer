package com.example.phonetimer;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Toast;

/** Invisible. Opened by the widgets, does its job and closes straight away. */
public class ToggleActivity extends Activity {

    static final String ACT_TRACKER = "pt.tracker";
    static final String ACT_CIRCLE = "pt.circle";
    static final String ACT_LIMIT = "pt.limit.";   // followed by the minutes

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        SharedPreferences prefs = getSharedPreferences(Engine.PREFS, MODE_PRIVATE);
        String act = getIntent().getAction();
        boolean running = prefs.getBoolean(Engine.KEY_RUNNING, false);
        String message;

        if (ACT_TRACKER.equals(act)) {
            if (running) {
                prefs.edit().putBoolean(Engine.KEY_RUNNING, false).apply();
                stopService(new Intent(this, TimerService.class));
                message = "Phone Timer is off";
            } else {
                startTracker(prefs);
                message = "Phone Timer is on";
            }
        } else if (ACT_CIRCLE.equals(act)) {
            message = toggleCircle(prefs);
        } else if (act != null && act.startsWith(ACT_LIMIT)) {
            int minutes = 5;
            try {
                minutes = Integer.parseInt(act.substring(ACT_LIMIT.length()));
            } catch (NumberFormatException ignored) {
            }
            prefs.edit().putInt(Engine.KEY_LIMIT, minutes).apply();
            message = "Auto-lock: " + Engine.limitText(minutes);
        } else if (!running || Engine.current == null) {
            // First widget: start the tracker if it is off or not running.
            startTracker(prefs);
            message = "Phone Timer is on";
        } else {
            // First widget: already working, so show or hide the circle.
            message = toggleCircle(prefs);
        }

        Engine.kickNow();
        WidgetProvider.refresh(this);
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
        finish();
    }

    private void startTracker(SharedPreferences prefs) {
        prefs.edit().putBoolean(Engine.KEY_RUNNING, true).apply();
        try {
            startForegroundService(new Intent(this, TimerService.class));
        } catch (Exception ignored) {
        }
    }

    private String toggleCircle(SharedPreferences prefs) {
        boolean show = !prefs.getBoolean(Engine.KEY_BUBBLE, true);
        prefs.edit().putBoolean(Engine.KEY_BUBBLE, show).apply();
        return show ? "Circle shown" : "Circle hidden";
    }
}
