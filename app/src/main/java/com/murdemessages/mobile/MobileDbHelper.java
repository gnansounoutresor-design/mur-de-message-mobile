package com.murdemessages.mobile;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import org.json.JSONObject;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;

public final class MobileDbHelper extends SQLiteOpenHelper {
    private static final String DATABASE_NAME = "mur_mobile.db";
    private static final int DATABASE_VERSION = 1;
    private static final SecureRandom RANDOM = new SecureRandom();

    private static final String[] ADJECTIVES = {
            "Soleil", "Étoile", "Nuage", "Brise", "Lumière", "Cocon", "Élan", "Aube",
            "Rêve", "Sourire", "Voyage", "Écho", "Flocon", "Pétale", "Éclair", "Horizon"
    };
    private static final String[] ANIMALS = {
            "curieux", "serein", "rêveur", "joyeux", "discret", "créatif", "libre", "malin",
            "pétillant", "patient", "nomade", "chaleureux", "rapide", "zen", "audacieux"
    };

    public MobileDbHelper(Context context) {
        super(context.getApplicationContext(), DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE messages (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "nickname TEXT NOT NULL," +
                "body TEXT NOT NULL DEFAULT ''," +
                "photo_uri TEXT," +
                "reactions TEXT NOT NULL DEFAULT '{}'," +
                "created_at INTEGER NOT NULL" +
                ")");
        db.execSQL("CREATE INDEX messages_created_at_idx ON messages(created_at DESC)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Future migrations stay additive so local messages are never deleted.
    }

    public long addMessage(String body, String photoUri) {
        ContentValues values = new ContentValues();
        values.put("nickname", randomNickname());
        values.put("body", body == null ? "" : body.trim());
        if (photoUri == null) values.putNull("photo_uri");
        else values.put("photo_uri", photoUri);
        values.put("reactions", "{}");
        values.put("created_at", System.currentTimeMillis());
        return getWritableDatabase().insertOrThrow("messages", null, values);
    }

    public List<Message> getMessages() {
        List<Message> result = new ArrayList<>();
        String sql = "SELECT id,nickname,body,photo_uri,created_at,reactions FROM messages " +
                "ORDER BY (SELECT COALESCE(SUM(CAST(value AS INTEGER)),0) FROM json_each(messages.reactions)) DESC, created_at DESC";
        try (Cursor cursor = getReadableDatabase().rawQuery(sql, null)) {
            while (cursor.moveToNext()) {
                result.add(new Message(
                        cursor.getLong(0),
                        cursor.getString(1),
                        cursor.getString(2),
                        cursor.isNull(3) ? null : cursor.getString(3),
                        cursor.getLong(4),
                        cursor.getString(5)
                ));
            }
        } catch (Exception ignored) {
            // Some older Android SQLite builds do not expose json_each; use a safe fallback.
            try (Cursor cursor = getReadableDatabase().query("messages", null, null, null, null, null, "created_at DESC")) {
                while (cursor.moveToNext()) {
                    result.add(new Message(cursor.getLong(0), cursor.getString(1), cursor.getString(2),
                            cursor.isNull(3) ? null : cursor.getString(3), cursor.getLong(4), cursor.getString(5)));
                }
            }
        }
        result.sort((left, right) -> {
            int reactionCompare = Integer.compare(right.reactionTotal(), left.reactionTotal());
            return reactionCompare != 0 ? reactionCompare : Long.compare(right.createdAt, left.createdAt);
        });
        return result;
    }

    public void addReaction(long messageId, String emoji) {
        SQLiteDatabase db = getWritableDatabase();
        String current = "{}";
        try (Cursor cursor = db.query("messages", new String[]{"reactions"}, "id=?",
                new String[]{String.valueOf(messageId)}, null, null, null)) {
            if (cursor.moveToFirst()) current = cursor.getString(0);
        }
        try {
            JSONObject json = new JSONObject(current == null ? "{}" : current);
            json.put(emoji, json.optInt(emoji, 0) + 1);
            ContentValues values = new ContentValues();
            values.put("reactions", json.toString());
            db.update("messages", values, "id=?", new String[]{String.valueOf(messageId)});
        } catch (Exception ignored) {
        }
    }

    public static String randomNickname() {
        return ADJECTIVES[RANDOM.nextInt(ADJECTIVES.length)] + " " +
                ANIMALS[RANDOM.nextInt(ANIMALS.length)] + " #" + (100 + RANDOM.nextInt(900));
    }
}
