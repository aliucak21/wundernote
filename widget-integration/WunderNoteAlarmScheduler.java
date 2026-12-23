package com.aliucak21.wundernote;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class WunderNoteAlarmScheduler {

    public static final String CHANNEL_ID = "task_reminders";
    private static final String KEY_ALARMS = "alarms_json";
    private static final String KEY_CODES = "alarm_codes";

    public static void ensureChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager manager =
                    (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (manager != null && manager.getNotificationChannel(CHANNEL_ID) == null) {
                NotificationChannel channel = new NotificationChannel(
                        CHANNEL_ID, "Gorev Hatirlatmalari", NotificationManager.IMPORTANCE_HIGH);
                channel.setDescription("Saatli gorevler icin bildirim ve ses");
                manager.createNotificationChannel(channel);
            }
        }
    }

    public static synchronized void scheduleAll(Context context, String json) {
        try {
            ensureChannel(context);
            SharedPreferences prefs = context.getSharedPreferences(
                    WunderNoteWidgetProvider.PREFS, Context.MODE_PRIVATE);
            prefs.edit().putString(KEY_ALARMS, json).apply();

            AlarmManager alarmManager =
                    (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
            if (alarmManager == null) return;

            // Onceki alarmlari iptal et
            String oldCodes = prefs.getString(KEY_CODES, "");
            if (!oldCodes.isEmpty()) {
                for (String part : oldCodes.split(",")) {
                    try {
                        int code = Integer.parseInt(part.trim());
                        Intent oldIntent = new Intent(context, WunderNoteAlarmReceiver.class);
                        PendingIntent oldPending = PendingIntent.getBroadcast(context, code,
                                oldIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                        alarmManager.cancel(oldPending);
                        oldPending.cancel();
                    } catch (Exception ignored) {
                    }
                }
            }

            StringBuilder codes = new StringBuilder();
            JSONArray arr = new JSONArray(json);
            SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US);
            long now = System.currentTimeMillis();

            for (int i = 0; i < arr.length(); i++) {
                JSONObject obj = arr.optJSONObject(i);
                if (obj == null) continue;
                String id = obj.optString("id", "");
                String title = obj.optString("title", "");
                String date = obj.optString("date", "");
                String time = obj.optString("time", "");
                if (title.isEmpty() || date.isEmpty() || time.isEmpty()) continue;

                Calendar calendar = Calendar.getInstance();
                try {
                    calendar.setTime(format.parse(date + " " + time));
                } catch (Exception ignored) {
                    continue;
                }
                long triggerAt = calendar.getTimeInMillis();
                if (triggerAt <= now) continue;

                int code = (id + date + time).hashCode() & 0x7fffffff;
                if (code == 0) code = 1;

                Intent intent = new Intent(context, WunderNoteAlarmReceiver.class);
                intent.putExtra("title", title);
                intent.putExtra("time", time);
                intent.putExtra("code", code);
                PendingIntent pending = PendingIntent.getBroadcast(context, code, intent,
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

                boolean exact = true;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    exact = alarmManager.canScheduleExactAlarms();
                }
                if (exact) {
                    alarmManager.setExactAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP, triggerAt, pending);
                } else {
                    alarmManager.setAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP, triggerAt, pending);
                }
                if (codes.length() > 0) codes.append(",");
                codes.append(code);
            }
            prefs.edit().putString(KEY_CODES, codes.toString()).apply();
        } catch (Exception ignored) {
        }
    }

    public static void scheduleSnooze(Context context, String title, int code) {
        try {
            ensureChannel(context);
            AlarmManager alarmManager =
                    (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
            if (alarmManager == null) return;
            Intent intent = new Intent(context, WunderNoteAlarmReceiver.class);
            intent.putExtra("title", title);
            intent.putExtra("time", "");
            intent.putExtra("code", code);
            int snoozeCode = (code ^ 0x5eed) & 0x7fffffff;
            PendingIntent pending = PendingIntent.getBroadcast(context, snoozeCode, intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            long triggerAt = System.currentTimeMillis() + 5 * 60 * 1000L;
            boolean exact = true;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                exact = alarmManager.canScheduleExactAlarms();
            }
            if (exact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending);
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending);
            }
        } catch (Exception ignored) {
        }
    }

    public static String loadSavedAlarms(Context context) {
        return context.getSharedPreferences(WunderNoteWidgetProvider.PREFS, Context.MODE_PRIVATE)
                .getString(KEY_ALARMS, "[]");
    }
}
