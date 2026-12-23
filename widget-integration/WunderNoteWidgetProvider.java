package com.aliucak21.wundernote;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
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

            String dateText = new SimpleDateFormat("d MMMM EEEE", new Locale("tr", "TR"))
                    .format(new Date());
            views.setTextViewText(R.id.widget_date, dateText);
            views.setTextViewText(R.id.widget_tasks, buildTaskText(context));

            Intent intent = new Intent(context, MainActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            PendingIntent pending = PendingIntent.getActivity(context, 0, intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            views.setOnClickPendingIntent(R.id.widget_root, pending);
            views.setOnClickPendingIntent(R.id.widget_title, pending);

            manager.updateAppWidget(appWidgetId, views);
        }
    }

    private String buildTaskText(Context context) {
        String json = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(KEY, "[]");
        StringBuilder sb = new StringBuilder();
        try {
            JSONArray arr = new JSONArray(json);
            if (arr.length() == 0) {
                return "Bugunun gorevi yok";
            }
            for (int i = 0; i < arr.length(); i++) {
                JSONObject obj = arr.optJSONObject(i);
                if (obj == null) continue;
                boolean done = obj.optBoolean("completed", false);
                String title = obj.optString("title", "");
                String time = obj.optString("time", "");
                if (title.length() == 0) continue;
                if (sb.length() > 0) sb.append("\n");
                sb.append(done ? "[x] " : "[ ] ").append(title);
                if (!time.isEmpty()) sb.append("  ").append(time);
            }
        } catch (Exception ignored) {
        }
        return sb.length() == 0 ? "Bugunun gorevi yok" : sb.toString();
    }
}
