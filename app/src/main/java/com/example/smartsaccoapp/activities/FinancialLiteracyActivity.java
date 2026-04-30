package com.example.smartsaccoapp.activities;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import androidx.appcompat.app.AppCompatActivity;
import com.example.smartsaccoapp.R;
import com.example.smartsaccoapp.activities.database.DBHelper;
import java.util.ArrayList;

public class FinancialLiteracyActivity extends AppCompatActivity {

    ListView literacyList;
    DBHelper dbHelper;
    ArrayList<String> literacyData;
    ArrayAdapter<String> adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_financial_literacy);

        literacyList = findViewById(R.id.literacyList);
        dbHelper = new DBHelper(this);
        literacyData = new ArrayList<>();

        loadLiteracyContent();
    }

    private void loadLiteracyContent() {
        literacyData.clear();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT title, content FROM financial_literacy", null);

        while (cursor.moveToNext()) {
            String title = cursor.getString(0);
            String content = cursor.getString(1);
            literacyData.add(title + "\n\n" + content);
        }
        cursor.close();

        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, literacyData);
        literacyList.setAdapter(adapter);
    }
}