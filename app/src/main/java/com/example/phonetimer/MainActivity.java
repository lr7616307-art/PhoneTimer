package com.example.phonetimer;

import android.Manifest;
import android.app.Activity;
import android.app.admin.DevicePolicyManager;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

public class MainActivity extends Activity {

    private SharedPreferences prefs;
    private TextView tvLimit, tvNotif, tvOverlay, tvAdmin;
    private Button btnToggle;
    private Switch swBubble;
    private SeekBar seek;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        prefs = getSharedPreferences(Engine.PREFS, MODE_PRIVATE);

        tvLimit = findViewById(R.id.tvLimit);
        tvNotif = findViewById(R.id.tvNotif);
        tvOverlay = findViewById(R.id.tvOverlay);
        tvAdmin = findViewById(R.id.tvAdmin);
        btnToggle = findViewById(R.id.btnToggle);
        seek = findViewById(R.id.seekLimit);

        swBubble = findViewById(R.id.swBubble);
        swBubble.setChecked(prefs.getBoolean(Engine.KEY_BUBBLE, true));
        swBubble.setOnCheckedChangeListener((button, on) -> {
            prefs.edit().putBoolean(Engine.KEY_BUBBLE, on).apply();
            Engine.kickNow();
            WidgetProvider.refresh(this);
        });

        // 1..60 minutes
        seek.setMax(59);
        int limit = prefs.getInt(Engine.KEY_LIMIT, 5);
        seek.setProgress(Math.max(0, Math.min(59, limit - 1)));
        showLimit(limit);
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                showLimit(progress + 1);
                if (fromUser) {
                    prefs.edit().putInt(Engine.KEY_LIMIT, progress + 1).apply();
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar bar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar bar) {
                Engine.kickNow();
                WidgetProvider.refresh(MainActivity.this);
            }
        });

        findViewById(R.id.btnNotif).setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= 33) {
                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
            }
        });

        findViewById(R.id.btnOverlay).setOnClickListener(v -> startActivity(new Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + getPackageName()))));

        findViewById(R.id.btnAdmin).setOnClickListener(v -> {
            Intent i = new Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN);
            i.putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent());
            i.putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                    "Only used to lock the screen when your time is up.");
            startActivity(i);
        });

        findViewById(R.id.btnBattery).setOnClickListener(v -> {
            try {
                startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                        Uri.parse("package:" + getPackageName())));
            } catch (ActivityNotFoundException e) {
                startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
            }
        });

        btnToggle.setOnClickListener(v -> {
            boolean on = prefs.getBoolean(Engine.KEY_RUNNING, false);
            prefs.edit().putBoolean(Engine.KEY_RUNNING, !on).apply();
            if (on) {
                stopService(new Intent(this, TimerService.class));
            } else {
                ensureEngine();
            }
            Engine.kickNow();
            refresh();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        ensureEngine();
        Engine.kickNow();
        refresh();
    }

    /** Make sure the tracker is running whenever it is switched on. */
    private void ensureEngine() {
        if (prefs.getBoolean(Engine.KEY_RUNNING, false) && Engine.current == null) {
            try {
                startForegroundService(new Intent(this, TimerService.class));
            } catch (Exception ignored) {
            }
        }
    }

    private ComponentName adminComponent() {
        return new ComponentName(this, AdminReceiver.class);
    }

    private void showLimit(int minutes) {
        tvLimit.setText("Auto-lock after: " + Engine.limitText(minutes));
    }

    private void refresh() {
        boolean notifOk = Build.VERSION.SDK_INT < 33
                || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED;
        tvNotif.setText(notifOk ? "✔ Notifications allowed" : "✘ Notifications not allowed yet");
        tvOverlay.setText(Settings.canDrawOverlays(this)
                ? "✔ Floating circle allowed" : "✘ Floating circle not allowed yet");

        DevicePolicyManager dpm = getSystemService(DevicePolicyManager.class);
        boolean adminOk = dpm != null && dpm.isAdminActive(adminComponent());
        tvAdmin.setText(adminOk ? "✔ Auto-lock allowed" : "✘ Auto-lock not allowed yet");

        // The widgets can change these, so show the current values.
        int limit = prefs.getInt(Engine.KEY_LIMIT, 5);
        seek.setProgress(Math.max(0, Math.min(59, limit - 1)));
        showLimit(limit);
        swBubble.setChecked(prefs.getBoolean(Engine.KEY_BUBBLE, true));
        btnToggle.setText(prefs.getBoolean(Engine.KEY_RUNNING, false)
                ? "Turn OFF Phone Timer" : "Turn ON Phone Timer");
        WidgetProvider.refresh(this);
    }
}
