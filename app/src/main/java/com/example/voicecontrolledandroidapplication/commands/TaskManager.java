package com.example.voicecontrolledandroidapplication.commands;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.HashMap;
import java.util.Map;

public class TaskManager {

    private static final String PREFS =
            "voice_tasks";

    // Save a task: name → command
    public static void saveTask(Context ctx,
                                String name, String command) {
        SharedPreferences prefs = ctx
                .getSharedPreferences(PREFS,
                        Context.MODE_PRIVATE);
        prefs.edit()
                .putString(name.toLowerCase().trim(),
                        command)
                .apply();
    }

    // Get command for task name
    public static String getTask(Context ctx,
                                 String name) {
        SharedPreferences prefs = ctx
                .getSharedPreferences(PREFS,
                        Context.MODE_PRIVATE);
        return prefs.getString(
                name.toLowerCase().trim(), null);
    }

    // Delete a task
    public static void deleteTask(Context ctx,
                                  String name) {
        SharedPreferences prefs = ctx
                .getSharedPreferences(PREFS,
                        Context.MODE_PRIVATE);
        prefs.edit()
                .remove(name.toLowerCase().trim())
                .apply();
    }


    // Save task WITH schedule
    public static void saveTaskWithSchedule(Context ctx,
                                            String name, String command,
                                            String scheduleType, // "daily", "once", "off"
                                            String timeHHMM) {    // "09:30"
        SharedPreferences prefs = ctx
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        prefs.edit()
                .putString(name.toLowerCase().trim(), command)
                .putString(name.toLowerCase().trim() + "_schedule",
                        scheduleType)
                .putString(name.toLowerCase().trim() + "_time",
                        timeHHMM)
                .apply();
    }





    public static String getScheduleType(Context ctx,
                                         String name) {
        SharedPreferences prefs = ctx
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        return prefs.getString(
                name.toLowerCase().trim() + "_schedule", "off");
    }


    // Parse condition syntax:
// "click search | scroll down" means:
// try "click search", if fails do "scroll down"
    public static String[] parseCondition(
            String command) {
        if (command.contains("|")) {
            return command.split("\\|");
        }
        return null;
    }

    public static String getScheduleTime(Context ctx,
                                         String name) {
        SharedPreferences prefs = ctx
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        return prefs.getString(
                name.toLowerCase().trim() + "_time", "");
    }

    public static void setScheduleEnabled(Context ctx,
                                          String name, boolean enabled) {
        ctx.getSharedPreferences("voice_tasks",
                        Context.MODE_PRIVATE)
                .edit()
                .putString(name.toLowerCase().trim()
                                + "_schedule",
                        enabled ? "daily" : "off")
                .apply();
    }

    // Get all tasks
    public static Map<String, String> getAllTasks(Context ctx) {
        SharedPreferences prefs = ctx
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        Map<String, ?> all = prefs.getAll();
        Map<String, String> result = new HashMap<>();
        for (Map.Entry<String, ?> e : all.entrySet()) {
            // Skip schedule/time metadata keys
            String key = e.getKey();
            if (key.endsWith("_schedule")
                    || key.endsWith("_time"))
                continue;
            result.put(key, String.valueOf(e.getValue()));
        }
        return result;
    }
}