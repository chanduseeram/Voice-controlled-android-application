package com.example.voicecontrolledandroidapplication.services;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import androidx.core.app.NotificationCompat;
import com.example.voicecontrolledandroidapplication.R;
import com.example.voicecontrolledandroidapplication.activities.MainActivity;

/**
 * Fires when a "remind me to X in N minutes" alarm goes off (scheduled
 * in FloatingUIService.scheduleReminder()). Posts a notification —
 * works even if the app/service was killed in the meantime, since
 * AlarmManager wakes this receiver up independently.
 */
public class ReminderReceiver extends BroadcastReceiver {

    private static final String CHANNEL_ID = "VoiceControlReminders";

    @Override
    public void onReceive(Context context, Intent intent) {
        String text = intent.getStringExtra("reminder_text");
        if (text == null) text = "Reminder";

        NotificationManager nm = (NotificationManager)
                context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel ch = new NotificationChannel(
                    CHANNEL_ID, "Voice Reminders",
                    NotificationManager.IMPORTANCE_HIGH);
            nm.createNotificationChannel(ch);
        }

        Intent open = new Intent(context, MainActivity.class);
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(
                context, text.hashCode(), open,
                PendingIntent.FLAG_UPDATE_CURRENT
                        | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder b =
                new NotificationCompat.Builder(context, CHANNEL_ID)
                        .setSmallIcon(R.drawable.logo)
                        .setContentTitle("⏰ Reminder")
                        .setContentText(text)
                        .setPriority(NotificationCompat.PRIORITY_HIGH)
                        .setAutoCancel(true)
                        .setContentIntent(pi);

        nm.notify(text.hashCode(), b.build());
    }
}