package com.example.paypocket;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.widget.Toast;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DbHelper extends SQLiteOpenHelper {
    private final Context context;
    private final FirebaseFirestore cloud = FirebaseFirestore.getInstance();

    public DbHelper(Context c) {
        super(c, "paypocket.db", null, 1);
        context = c.getApplicationContext();
    }

    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE transactions(id INTEGER PRIMARY KEY AUTOINCREMENT, type TEXT, amount REAL, category TEXT, note TEXT, date TEXT DEFAULT CURRENT_TIMESTAMP)");
        db.execSQL("CREATE TABLE budgets(id INTEGER PRIMARY KEY AUTOINCREMENT, category TEXT UNIQUE, amount REAL)");
        db.execSQL("CREATE TABLE groups_tbl(id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT, members TEXT)");
        db.execSQL("CREATE TABLE group_expenses(id INTEGER PRIMARY KEY AUTOINCREMENT, group_id INTEGER, title TEXT, amount REAL, payer TEXT, date TEXT DEFAULT CURRENT_TIMESTAMP)");
        db.execSQL("CREATE TABLE splits(id INTEGER PRIMARY KEY AUTOINCREMENT, expense_id INTEGER, member TEXT, share REAL)");
    }

    @Override public void onUpgrade(SQLiteDatabase db, int oldV, int newV) {
        db.execSQL("DROP TABLE IF EXISTS splits");
        db.execSQL("DROP TABLE IF EXISTS group_expenses");
        db.execSQL("DROP TABLE IF EXISTS groups_tbl");
        db.execSQL("DROP TABLE IF EXISTS budgets");
        db.execSQL("DROP TABLE IF EXISTS transactions");
        onCreate(db);
    }

    public long addTransaction(String type, double amount, String category, String note) {
        ContentValues v = new ContentValues(); v.put("type", type); v.put("amount", amount); v.put("category", category); v.put("note", note);
        long id = getWritableDatabase().insert("transactions", null, v); saveCloudSnapshot(); return id;
    }

    public long setBudget(String category, double amount) {
        ContentValues v = new ContentValues(); v.put("category", category); v.put("amount", amount);
        long id = getWritableDatabase().insertWithOnConflict("budgets", null, v, SQLiteDatabase.CONFLICT_REPLACE); saveCloudSnapshot(); return id;
    }

    public long addGroup(String name, String members) {
        ContentValues v = new ContentValues(); v.put("name", name); v.put("members", members);
        long id = getWritableDatabase().insert("groups_tbl", null, v); saveCloudSnapshot(); return id;
    }

    public long addGroupExpense(long groupId, String title, double amount, String payer, String[] members, double[] shares) {
        SQLiteDatabase db = getWritableDatabase(); db.beginTransaction(); long id;
        try {
            ContentValues v = new ContentValues(); v.put("group_id", groupId); v.put("title", title); v.put("amount", amount); v.put("payer", payer);
            id = db.insert("group_expenses", null, v);
            for (int i = 0; i < members.length; i++) {
                ContentValues s = new ContentValues(); s.put("expense_id", id); s.put("member", members[i].trim()); s.put("share", shares[i]); db.insert("splits", null, s);
            }
            db.setTransactionSuccessful();
        } finally { db.endTransaction(); }
        saveCloudSnapshot(); return id;
    }

    public Cursor query(String sql, String... args) { return getReadableDatabase().rawQuery(sql, args); }


    /** Clears device-side records after logout so another account cannot see them. */
    public void clearLocalData() {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete("splits", null, null);
            db.delete("group_expenses", null, null);
            db.delete("groups_tbl", null, null);
            db.delete("budgets", null, null);
            db.delete("transactions", null, null);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    /** Saves this signed-in user's complete local app data to their private Firestore document. */
    public void saveCloudSnapshot() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;
        Map<String, Object> snapshot = new HashMap<>();
        snapshot.put("transactions", readRows("SELECT id,type,amount,category,note,date FROM transactions"));
        snapshot.put("budgets", readRows("SELECT id,category,amount FROM budgets"));
        snapshot.put("groups", readRows("SELECT id,name,members FROM groups_tbl"));
        snapshot.put("groupExpenses", readRows("SELECT id,group_id,title,amount,payer,date FROM group_expenses"));
        snapshot.put("splits", readRows("SELECT id,expense_id,member,share FROM splits"));
        snapshot.put("updatedAt", System.currentTimeMillis());
        cloud.collection("users").document(user.getUid()).collection("appData").document("main")
                .set(snapshot)
                .addOnFailureListener(e -> Toast.makeText(context, "Cloud save failed: " + e.getLocalizedMessage(), Toast.LENGTH_LONG).show());
    }

    private List<Map<String, Object>> readRows(String sql) {
        ArrayList<Map<String, Object>> rows = new ArrayList<>();
        Cursor c = query(sql);
        try {
            while (c.moveToNext()) {
                Map<String, Object> row = new HashMap<>();
                for (int i = 0; i < c.getColumnCount(); i++) {
                    int type = c.getType(i);
                    if (type == Cursor.FIELD_TYPE_INTEGER) row.put(c.getColumnName(i), c.getLong(i));
                    else if (type == Cursor.FIELD_TYPE_FLOAT) row.put(c.getColumnName(i), c.getDouble(i));
                    else if (type == Cursor.FIELD_TYPE_NULL) row.put(c.getColumnName(i), null);
                    else row.put(c.getColumnName(i), c.getString(i));
                }
                rows.add(row);
            }
        } finally { c.close(); }
        return rows;
    }

    /** Downloads the signed-in user's cloud snapshot before opening the dashboard. */
    public void syncFromCloud(Runnable finished) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) { finished.run(); return; }
        cloud.collection("users").document(user.getUid()).collection("appData").document("main").get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        restoreSnapshot(doc);
                    } else {
                        // First Firebase login: preserve existing device records and upload them.
                        saveCloudSnapshot();
                    }
                    finished.run();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(context, "Could not download cloud data. Showing device data.", Toast.LENGTH_LONG).show();
                    finished.run();
                });
    }

    @SuppressWarnings("unchecked")
    private void restoreSnapshot(DocumentSnapshot doc) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete("splits", null, null); db.delete("group_expenses", null, null); db.delete("groups_tbl", null, null);
            db.delete("budgets", null, null); db.delete("transactions", null, null);
            if (doc.exists()) {
                insertRows(db, "transactions", (List<Map<String, Object>>) doc.get("transactions"));
                insertRows(db, "budgets", (List<Map<String, Object>>) doc.get("budgets"));
                insertRows(db, "groups_tbl", (List<Map<String, Object>>) doc.get("groups"));
                insertRows(db, "group_expenses", (List<Map<String, Object>>) doc.get("groupExpenses"));
                insertRows(db, "splits", (List<Map<String, Object>>) doc.get("splits"));
            }
            db.setTransactionSuccessful();
        } finally { db.endTransaction(); }
    }

    private void insertRows(SQLiteDatabase db, String table, List<Map<String, Object>> rows) {
        if (rows == null) return;
        for (Map<String, Object> row : rows) {
            ContentValues values = new ContentValues();
            for (Map.Entry<String, Object> entry : row.entrySet()) {
                Object value = entry.getValue();
                if (value == null) values.putNull(entry.getKey());
                else if (value instanceof String) values.put(entry.getKey(), (String) value);
                else if (value instanceof Integer) values.put(entry.getKey(), (Integer) value);
                else if (value instanceof Long) values.put(entry.getKey(), (Long) value);
                else if (value instanceof Double) values.put(entry.getKey(), (Double) value);
                else if (value instanceof Number) values.put(entry.getKey(), ((Number) value).doubleValue());
                else values.put(entry.getKey(), value.toString());
            }
            db.insertWithOnConflict(table, null, values, SQLiteDatabase.CONFLICT_REPLACE);
        }
    }
}
