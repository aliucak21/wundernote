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
    public static final String ACTION_TOGGLE = "com.aliucak21.wundernote.TOGGLE_TASK";

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        if (intent == null || !ACTION_TOGGLE.equals(intent.getAction())) return;
        try {
            SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            JSONArray arr = new JSONArray(prefs.getString(KEY, "[]"));
            int idx = intent.getIntExtra("idx", -1);
            String title = intent.getStringExtra("title");
            String time = intent.getStringExtra("time");
            int target = -1;
            if (idx >= 0 && idx < arr.length()) {
                JSONObject atIdx = arr.optJSONObject(idx);
                if (atIdx != null && (title == null || title.equals(atIdx.optString("title", "")))) {
                    target = idx;
                }
            }
            if (target < 0) {
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject obj = arr.optJSONObject(i);
                    if (obj != null
                            && obj.optString("title", "").equals(title == null ? "" : title)
                            && obj.optString("time", "").equals(time == null ? "" : time)) {
                        target = i;
                        break;
                    }
                }
            }
            if (target >= 0) {
                JSONObject obj = arr.optJSONObject(target);
                obj.put("completed", !obj.optBoolean("completed", false));
                saveAndUpdate(context, arr.toString());
            }
        } catch (Exception ignored) {
        }
    }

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
            views.setOnClickPendingIntent(R.id.widget_add, pending);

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

        int total = 0;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o != null && !o.optBoolean("completed", false)) total++;
        }
        views.setTextViewText(R.id.widget_title,
                total == 0 ? "Tüm Görevler" : "Tüm Görevler • " + total + " görev");

        if (total == 0) {
            RemoteViews empty = new RemoteViews(context.getPackageName(), R.layout.widget_row);
            empty.setTextViewText(R.id.widget_row_circle, "○");
            empty.setTextViewText(R.id.widget_row_title, "Görevin yok");
            empty.setTextViewText(R.id.widget_row_time, "");
            views.addView(R.id.widget_rows, empty);
            return;
        }

        int shown = 0;
        for (int i = 0; i < arr.length() && shown < 12; i++) {
            JSONObject obj = arr.optJSONObject(i);
            if (obj == null) continue;
            boolean done = obj.optBoolean("completed", false);
            if (done) continue; // Tamamlanan gorevler widget'ta gizlenir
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

            Intent toggleIntent = new Intent(context, WunderNoteWidgetProvider.class);
            toggleIntent.setAction(ACTION_TOGGLE);
            toggleIntent.putExtra("idx", i);
            toggleIntent.putExtra("title", title);
            toggleIntent.putExtra("time", time);
            PendingIntent togglePending = PendingIntent.getBroadcast(context, 5000 + i,
                    toggleIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            row.setOnClickPendingIntent(R.id.widget_row_circle, togglePending);

            views.addView(R.id.widget_rows, row);
            shown++;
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
