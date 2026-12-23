package com.aliucak21.wundernote;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Paint;
import android.widget.RemoteViews;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class WunderNoteWidgetProvider extends AppWidgetProvider {

    public static final String PREFS = "wundernote_widget";
    public static final String KEY = "today_tasks_json";

    public static void saveAndUpdate(Context context, String json) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        prefs.edit().putString(KEY, json).apply();
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        int[] ids = manager.getAppWidgetIds(
                new ComponentName(context, WunderNoteWidgetProvider.class));
        if (ids.length > 0) {
            new WunderNoteWidgetProvider().onUpdate(context, manager, ids);
        }
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] appWidgetIds) {
        for (int appWidgetId : appWidgetIds) {
            RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_today);

            String dateText = new SimpleDateFormat("d MMM EEEE", new Locale("tr", "TR"))
                    .format(new Date());
            views.setTextViewText(R.id.widget_date, dateText);
            fillTaskRows(context, views);

            Intent intent = new Intent(context, MainActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            PendingIntent pending = PendingIntent.getActivity(context, 0, intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            views.setOnClickPendingIntent(R.id.widget_root, pending);
            views.setOnClickPendingIntent(R.id.widget_title, pending);

            manager.updateAppWidget(appWidgetId, views);
        }
    }

    private void fillTaskRows(Context context, RemoteViews views) {
        views.removeAllViews(R.id.widget_rows);
        String json = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(KEY, "[]");
        JSONArray arr;
        try {
            arr = new JSONArray(json);
        } catch (Exception ignored) {
            arr = new JSONArray();
        }

        int total = arr.length();
        views.setTextViewText(R.id.widget_title,
                total == 0 ? "Bugün" : "Bugün • " + total + " görev");

        if (total == 0) {
            RemoteViews empty = new RemoteViews(context.getPackageName(), R.layout.widget_row);
            empty.setTextViewText(R.id.widget_row_circle, "○");
            empty.setTextViewText(R.id.widget_row_title, "Bugünün gorevi yok");
            empty.setTextViewText(R.id.widget_row_time, "");
            views.addView(R.id.widget_rows, empty);
            return;
        }

        int shown = Math.min(total, 6);
        for (int i = 0; i < shown; i++) {
            JSONObject obj = arr.optJSONObject(i);
            if (obj == null) continue;
            boolean done = obj.optBoolean("completed", false);
            String title = obj.optString("title", "");
            String time = obj.optString("time", "");
            if (title.length() == 0) continue;

            RemoteViews row = new RemoteViews(context.getPackageName(), R.layout.widget_row);
            row.setTextViewText(R.id.widget_row_circle, done ? "✓" : "○");
            row.setInt(R.id.widget_row_circle, "setTextColor",
                    done ? 0xFF16A34A : 0xFF0E7CC4);
            row.setTextViewText(R.id.widget_row_title, title);
            row.setInt(R.id.widget_row_title, "setTextColor",
                    done ? 0xFF94A3B8 : 0xFF1E293B);
            if (done) {
                row.setInt(R.id.widget_row_title, "setPaintFlags",
                        Paint.STRIKE_THRU_TEXT_FLAG | Paint.ANTI_ALIAS_FLAG);
            }
            row.setTextViewText(R.id.widget_row_time, time);
            views.addView(R.id.widget_rows, row);
        }

        if (total > shown) {
            RemoteViews more = new RemoteViews(context.getPackageName(), R.layout.widget_row);
            more.setTextViewText(R.id.widget_row_circle, "…");
            more.setTextViewText(R.id.widget_row_title, "+" + (total - shown) + " gorev daha");
            more.setInt(R.id.widget_row_title, "setTextColor", 0xFF64748B);
            more.setTextViewText(R.id.widget_row_time, "");
            views.addView(R.id.widget_rows, more);
        }
    }
}
