package com.example.voicecontrolledandroidapplication
        .commands;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import androidx.core.app.NotificationCompat;
import com.example.voicecontrolledandroidapplication
        .services.FloatingUIService;

public class TaskAlarmReceiver
        extends BroadcastReceiver {

    @Override
    public void onReceive(Context ctx, Intent intent) {
        String taskName = intent.getStringExtra(
                "task_name");
        if (taskName == null || taskName.isEmpty())
            return;

        String command = TaskManager.getTask(
                ctx, taskName);
        if (command == null || command.isEmpty()) {
            return;
        }

        if (FloatingUIService.instance != null) {
            // App running — execute on main thread
            new Handler(Looper.getMainLooper()).post(
                    () -> FloatingUIService.instance
                            .runTaskByName(taskName));
        } else {
            // App not running — show notification
            showNotification(ctx, taskName);
        }

        // If daily, reschedule for next day
        String schedType =
                TaskManager.getScheduleType(ctx, taskName);
        if ("daily".equals(schedType)) {
            String time =
                    TaskManager.getScheduleTime(ctx, taskName);
            // Reschedule for tomorrow
            TaskScheduler.scheduleTask(
                    ctx, taskName, time, "daily");
        } else if ("once".equals(schedType)) {
            // Disable after firing once
            TaskManager.setScheduleEnabled(
                    ctx, taskName, false);
        }
    }

    private void showNotification(Context ctx,
                                  String taskName) {
        try {
            NotificationManager nm =
                    (NotificationManager) ctx.getSystemService(
                            Context.NOTIFICATION_SERVICE);
            if (nm == null) return;

            if (android.os.Build.VERSION.SDK_INT >= 26) {
                NotificationChannel ch =
                        new NotificationChannel(
                                "task_alarm",
                                "Task Alarms",
                                NotificationManager.IMPORTANCE_HIGH);
                ch.setDescription(
                        "Scheduled task reminders");
                nm.createNotificationChannel(ch);
            }

            nm.notify(taskName.hashCode(),
                    new NotificationCompat
                            .Builder(ctx, "task_alarm")
                            .setContentTitle(
                                    "⏰ Task: " + taskName)
                            .setContentText(
                                    "Open Voice Control to run")
                            .setSmallIcon(
                                    android.R.drawable
                                            .ic_lock_idle_alarm)
                            .setPriority(
                                    NotificationCompat
                                            .PRIORITY_HIGH)
                            .setAutoCancel(true)
                            .build());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}