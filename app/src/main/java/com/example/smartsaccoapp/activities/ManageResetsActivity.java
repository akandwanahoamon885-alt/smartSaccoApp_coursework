package com.example.smartsaccoapp.activities;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.example.smartsaccoapp.R;
import com.example.smartsaccoapp.activities.database.DBHelper;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

public class ManageResetsActivity extends AppCompatActivity {

    ListView resetsList;
    DBHelper dbHelper;
    ArrayList<String> resetsData;
    ArrayList<Integer> resetIds;
    ArrayList<Integer> userIds;
    ArrayList<String> tokens;
    ArrayAdapter<String> adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_manage_resets);

        dbHelper = new DBHelper(this);
        resetsList = findViewById(R.id.resetsList);
        resetsData = new ArrayList<>();
        resetIds = new ArrayList<>();
        userIds = new ArrayList<>();
        tokens = new ArrayList<>();

        loadResets();

        resetsList.setOnItemClickListener((parent, view, position, id) -> {
            int resetId = resetIds.get(position);
            int userId = userIds.get(position);
            String token = tokens.get(position);
            showApproveDialog(resetId, userId, token);
        });
    }

    private void loadResets() {
        resetsData.clear();
        resetIds.clear();
        userIds.clear();
        tokens.clear();
        
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT password_resets.id, users.name, password_resets.token, password_resets.userId " +
                "FROM password_resets JOIN users ON password_resets.userId = users.id " +
                "WHERE password_resets.status = 'Pending'", null);

        while (cursor.moveToNext()) {
            resetIds.add(cursor.getInt(0));
            String name = cursor.getString(1);
            String token = cursor.getString(2);
            userIds.add(cursor.getInt(3));
            tokens.add(token);
            resetsData.add("User: " + name + "\nToken: " + token);
        }
        cursor.close();

        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, resetsData);
        resetsList.setAdapter(adapter);

        if (resetsData.isEmpty()) {
            Toast.makeText(this, "No pending reset requests", Toast.LENGTH_SHORT).show();
        }
    }

    private void showApproveDialog(int resetId, int userId, String token) {
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Approve Reset")
                .setMessage("Approve this password reset request? The user will need to use token: " + token)
                .setPositiveButton("Approve", (dialog, which) -> updateResetStatus(resetId, userId, "Approved"))
                .setNegativeButton("Reject", (dialog, which) -> updateResetStatus(resetId, userId, "Rejected"))
                .show();
    }

    private void updateResetStatus(int resetId, int userId, String status) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.execSQL("UPDATE password_resets SET status = ? WHERE id = ?", new Object[]{status, resetId});

        // Notify user
        String date = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(new Date());
        String message = "Your password reset request has been " + status.toLowerCase() + ".";
        db.execSQL("INSERT INTO notifications(userId, message, date) VALUES(?, ?, ?)",
                new Object[]{userId, message, date});

        Toast.makeText(this, "Request " + status, Toast.LENGTH_SHORT).show();
        loadResets();
    }
}