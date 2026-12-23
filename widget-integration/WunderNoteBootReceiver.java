package com.aliucak21.wundernote;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class WunderNoteBootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            WunderNoteAlarmScheduler.scheduleAll(
                    context, WunderNoteAlarmScheduler.loadSavedAlarms(context));
        }
    }
}
