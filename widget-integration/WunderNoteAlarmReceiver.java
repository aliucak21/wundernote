package com.aliucak21.wundernote;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.media.RingtoneManager;
import android.net.Uri;

import androidx.core.app.NotificationCompat;

public class WunderNoteAlarmReceiver extends BroadcastReceiver {

    public static final String ACTION_SNOOZE = "com.aliucak21.wundernote.SNOOZE";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent != null && ACTION_SNOOZE.equals(intent.getAction())) {
            String snoozeTitle = intent.getStringExtra("title");
            int snoozeCode = intent.getIntExtra("code", 0);
            WunderNoteAlarmScheduler.scheduleSnooze(context,
                    snoozeTitle == null ? "Gorev hatirlatma" : snoozeTitle, snoozeCode);
            NotificationManager manager =
                    (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (manager != null && snoozeCode != 0) manager.cancel(snoozeCode);
            return;
        }
        WunderNoteAlarmScheduler.ensureChannel(context);

        String title = intent.getStringExtra("title");
        if (title == null || title.isEmpty()) title = "Gorev hatirlatma";
        String time = intent.getStringExtra("time");
        String text = (time == null || time.isEmpty())
                ? "Hatirlatma zamani geldi" : "Saat " + time + " - gorev zamani";

        Intent openIntent = new Intent(context, MainActivity.class);
        openIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        PendingIntent activityPending = PendingIntent.getActivity(context, 0, openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Uri sound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
        int notifCode = intent.getIntExtra("code", title.hashCode() & 0x7fffffff);

        Intent snoozeIntent = new Intent(context, WunderNoteAlarmReceiver.class);
        snoozeIntent.setAction(ACTION_SNOOZE);
        snoozeIntent.putExtra("title", title);
        snoozeIntent.putExtra("code", notifCode);
        PendingIntent snoozePending = PendingIntent.getBroadcast(context, (notifCode ^ 0x5eed) & 0x7fffffff,
                snoozeIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification notification = new NotificationCompat.Builder(context, WunderNoteAlarmScheduler.CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(text))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setSound(sound)
                .setAutoCancel(true)
                .setContentIntent(activityPending)
                .addAction(android.R.drawable.ic_lock_idle_alarm, "5 dk ertele", snoozePending)
                .build();

        NotificationManager manager =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) {
            manager.notify(notifCode, notification);
        }
    }
}
