package dev.still;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.*;

import org.json.JSONObject;

import java.util.*;

/** Each post is a self-contained snapshot, independent of subsequent library edits. */
final class LocalStore extends SQLiteOpenHelper implements Still.Store {
    LocalStore(Context context) {
        super(context, "still.db", null, 1);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE settings (id INTEGER PRIMARY KEY, data TEXT NOT NULL)");
        db.execSQL(
                "CREATE TABLE events (id TEXT PRIMARY KEY, posted INTEGER NOT NULL, data TEXT NOT"
                    + " NULL)");
        db.execSQL("CREATE INDEX chronology ON events(posted DESC)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        throw new IllegalStateException("Unknown database version");
    }

    private JSONObject one(String sql, String... args) {
        try (Cursor cursor = getReadableDatabase().rawQuery(sql, args)) {
            return cursor.moveToFirst() ? Data.parse(cursor.getString(0)) : null;
        }
    }

    public JSONObject settings() {
        return one("SELECT data FROM settings WHERE id=1");
    }

    public JSONObject find(String id) {
        return one("SELECT data FROM events WHERE id=?", id);
    }

    public List<JSONObject> history(long since, int limit) {
        List<JSONObject> result = new ArrayList<>();
        try (Cursor cursor =
                getReadableDatabase()
                        .rawQuery(
                                "SELECT data FROM events WHERE posted>=? ORDER BY posted DESC LIMIT"
                                    + " ?",
                                new String[] {Long.toString(since), Integer.toString(limit)})) {
            while (cursor.moveToNext()) result.add(Data.parse(cursor.getString(0)));
        }
        return result;
    }

    public void save(JSONObject config, JSONObject event) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            db.execSQL(
                    "INSERT OR REPLACE INTO settings VALUES(1,?)",
                    new Object[] {config.toString()});
            if (event != null) {
                ContentValues row = new ContentValues();
                row.put("id", event.optString("id"));
                row.put("posted", event.optLong("posted"));
                row.put("data", event.toString());
                db.insertWithOnConflict("events", null, row, SQLiteDatabase.CONFLICT_REPLACE);
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }
}
