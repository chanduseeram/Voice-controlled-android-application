package com.example.voicecontrolledandroidapplication.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.text.SimpleDateFormat;
import java.util.*;

public class CommandLogDB extends SQLiteOpenHelper {

    private static final String DB_NAME = "voice_control.db";
    private static final int DB_VERSION = 2;
    private static final String TABLE = "command_log";

    public static class LogEntry {
        public int id;
        public String command;
        public String cmd_action; // renamed from action
        public String status;
        public String timestamp;
    }

    public CommandLogDB(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "command TEXT,"
                + "cmd_action TEXT,"
                + "status TEXT,"
                + "timestamp TEXT)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db,
                          int oldV, int newV) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE);
        onCreate(db);
    }

    public void log(String command,
                    String action, String status) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("command", command);
        cv.put("cmd_action", action);
        cv.put("status", status);
        cv.put("timestamp", new SimpleDateFormat(
                "hh:mm a", Locale.getDefault())
                .format(new Date()));
        db.insert(TABLE, null, cv);
        db.close();
    }

    public List<LogEntry> getRecent(int limit) {
        List<LogEntry> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery(
                "SELECT * FROM " + TABLE
                        + " ORDER BY id DESC LIMIT " + limit,
                null);
        while (c.moveToNext()) {
            LogEntry e = new LogEntry();
            e.id = c.getInt(0);
            e.command = c.getString(1);
            e.cmd_action = c.getString(2);
            e.status = c.getString(3);
            e.timestamp = c.getString(4);
            list.add(e);
        }
        c.close();
        db.close();
        return list;
    }
}