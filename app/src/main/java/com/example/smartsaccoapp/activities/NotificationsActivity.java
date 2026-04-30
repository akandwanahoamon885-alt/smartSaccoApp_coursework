package com.example.smartsaccoapp.activities;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.example.smartsaccoapp.R;
import com.example.smartsaccoapp.activities.database.DBHelper;
import java.util.ArrayList;

public class NotificationsActivity extends AppCompatActivity {

    ListView notificationsList;
    DBHelper dbHelper;
    ArrayList<String> notificationsData;
    ArrayAdapter<String> adapter;
    int userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notifications);

        userId = getIntent().getIntExtra("userId", -1);
        notificationsList = findViewById(R.id.notificationsList);
        dbHelper = new DBHelper(this);
        notificationsData = new ArrayList<>();

        loadNotifications();
        markAsRead();
    }

    private void loadNotifications() {
        notificationsData.clear();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT message, date FROM notifications WHERE userId = ? ORDER BY id DESC",
                new String[]{String.valueOf(userId)}
        );

        while (cursor.moveToNext()) {
            String message = cursor.getString(0);
            String date = cursor.getString(1);
            notificationsData.add(message + "\n" + date);
        }
        cursor.close();

        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, notificationsData);
        notificationsList.setAdapter(adapter);

        if (notificationsData.isEmpty()) {
            Toast.makeText(this, "No new notifications", Toast.LENGTH_SHORT).show();
        }
    }

    private void markAsRead() {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.execSQL("UPDATE notifications SET isRead = 1 WHERE userId = ?", new Object[]{userId});
    }
}