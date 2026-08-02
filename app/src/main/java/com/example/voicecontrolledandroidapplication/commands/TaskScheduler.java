package com.example.voicecontrolledandroidapplication.commands;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.util.Log;
import java.util.Calendar;
import java.util.Map;
import java.util.TimeZone;

public class TaskScheduler {

    private static final String TAG = "TaskScheduler";

    // Call this when user saves a task with a schedule
    public static void scheduleTask(Context ctx,
                                    String taskName, String timeHHMM,
                                    String scheduleType) {

        if (scheduleType.equals("off")
                || timeHHMM == null
                || timeHHMM.isEmpty()) return;

        try {
            AlarmManager am = (AlarmManager)
                    ctx.getSystemService(Context.ALARM_SERVICE);
            if (am == null) return;

            // Parse time — handle both "9:00" and "09:00"
            String[] parts = timeHHMM.trim().split(":");
            int hour = Integer.parseInt(parts[0].trim());
            int min  = Integer.parseInt(parts[1].trim()
                    .replaceAll("[^0-9]", ""));

            // Set IST calendar
            Calendar cal = Calendar.getInstance(
                    TimeZone.getTimeZone("Asia/Kolkata"));
            cal.set(Calendar.HOUR_OF_DAY, hour);
            cal.set(Calendar.MINUTE, min);
            cal.set(Calendar.SECOND, 0);
            cal.set(Calendar.MILLISECOND, 0);

            // If time already passed today, set for tomorrow
            if (cal.getTimeInMillis()
                    <= System.currentTimeMillis()) {
                cal.add(Calendar.DAY_OF_YEAR, 1);
            }

            // Build intent
            Intent intent = new Intent(ctx,
                    TaskAlarmReceiver.class);
            intent.putExtra("task_name", taskName);

            PendingIntent pi = PendingIntent.getBroadcast(
                    ctx,
                    taskName.hashCode(),
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT
                            | PendingIntent.FLAG_IMMUTABLE);

            // Set exact alarm
            if (android.os.Build.VERSION.SDK_INT >= 23) {
                am.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        cal.getTimeInMillis(), pi);
            } else {
                am.setExact(
                        AlarmManager.RTC_WAKEUP,
                        cal.getTimeInMillis(), pi);
            }

            Log.d(TAG, "Alarm set: " + taskName
                    + " at " + hour + ":" + min);

        } catch (Exception e) {
            Log.e(TAG, "Schedule error: " + e.getMessage());
        }
    }

    // Call this to cancel a task alarm
    public static void cancelTask(Context ctx,
                                  String taskName) {
        try {
            AlarmManager am = (AlarmManager)
                    ctx.getSystemService(Context.ALARM_SERVICE);
            if (am == null) return;

            Intent intent = new Intent(ctx,
                    TaskAlarmReceiver.class);
            PendingIntent pi = PendingIntent.getBroadcast(
                    ctx,
                    taskName.hashCode(),
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT
                            | PendingIntent.FLAG_IMMUTABLE);
            am.cancel(pi);
            Log.d(TAG, "Alarm cancelled: " + taskName);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // Call this on app start to re-schedule all saved tasks
    public static void rescheduleAll(Context ctx) {
        Map<String, String> tasks =
                TaskManager.getAllTasks(ctx);
        for (Map.Entry<String, String> entry
                : tasks.entrySet()) {
            String name = entry.getKey();
            String sched =
                    TaskManager.getScheduleType(ctx, name);
            String time =
                    TaskManager.getScheduleTime(ctx, name);
            if (!sched.equals("off") && !time.isEmpty()) {
                scheduleTask(ctx, name, time, sched);
                Log.d(TAG, "Rescheduled: " + name);
            }
        }
    }

    // Keep these so old code doesnt break
    public static void start(Context ctx, Object cb) {}
    public static void stop() {}
}