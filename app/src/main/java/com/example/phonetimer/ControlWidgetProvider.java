package com.example.phonetimer;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.widget.RemoteViews;

/** Second widget: tracker on/off, circle on/off and quick auto-lock times. */
public class ControlWidgetProvider extends AppWidgetProvider {

    private static final int INDIGO = 0xFF3F51B5;
    private static final int WHITE = 0xFFFFFFFF;

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        manager.updateAppWidget(ids, build(context));
    }

    static void refresh(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        int[] ids = manager.getAppWidgetIds(new ComponentName(context, ControlWidgetProvider.class));
        if (ids != null && ids.length > 0) {
            manager.updateAppWidget(ids, build(context));
        }
    }

    private static RemoteViews build(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(Engine.PREFS, Context.MODE_PRIVATE);
        boolean running = prefs.getBoolean(Engine.KEY_RUNNING, false);
        boolean circle = prefs.getBoolean(Engine.KEY_BUBBLE, true);
        int limit = prefs.getInt(Engine.KEY_LIMIT, 5);

        RemoteViews rv = new RemoteViews(context.getPackageName(), R.layout.widget_control);
        rv.setInt(R.id.widgetRoot2, "setBackgroundResource",
                running ? R.drawable.widget_bg_on : R.drawable.widget_bg_off);
        rv.setTextViewText(R.id.wInfo, "Auto-lock " + Engine.limitText(limit));

        style(rv, R.id.bTracker, running, running ? "Tracker ON" : "Tracker OFF");
        style(rv, R.id.bCircle, circle, circle ? "Circle ON" : "Circle OFF");
        rv.setOnClickPendingIntent(R.id.bTracker, pi(context, ToggleActivity.ACT_TRACKER));
        rv.setOnClickPendingIntent(R.id.bCircle, pi(context, ToggleActivity.ACT_CIRCLE));

        int[] ids = {R.id.c1, R.id.c2, R.id.c3, R.id.c5, R.id.c10};
        int[] minutes = {1, 2, 3, 5, 10};
        for (int i = 0; i < ids.length; i++) {
            style(rv, ids[i], limit == minutes[i], minutes[i] + "m");
            rv.setOnClickPendingIntent(ids[i],
                    pi(context, ToggleActivity.ACT_LIMIT + minutes[i]));
        }
        return rv;
    }

    /** Selected = white chip with blue text, not selected = soft chip with white text. */
    private static void style(RemoteViews rv, int id, boolean selected, String text) {
        rv.setTextViewText(id, text);
        rv.setInt(id, "setBackgroundResource",
                selected ? R.drawable.chip_on : R.drawable.chip_off);
        rv.setTextColor(id, selected ? INDIGO : WHITE);
    }

    private static PendingIntent pi(Context context, String action) {
        Intent intent = new Intent(context, ToggleActivity.class)
                .setAction(action)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return PendingIntent.getActivity(context, action.hashCode(), intent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }
}
