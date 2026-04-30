package com.example.smartsaccoapp.activities;

import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.example.smartsaccoapp.R;
import com.example.smartsaccoapp.activities.database.DBHelper;

public class TermsActivity extends AppCompatActivity {

    CheckBox checkAccept;
    Button btnContinue;
    int userId;
    DBHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_terms);

        userId = getIntent().getIntExtra("userId", -1);
        dbHelper = new DBHelper(this);

        checkAccept = findViewById(R.id.checkAccept);
        btnContinue = findViewById(R.id.btnContinue);

        checkAccept.setOnCheckedChangeListener((buttonView, isChecked) -> {
            btnContinue.setEnabled(isChecked);
        });

        btnContinue.setOnClickListener(v -> {
            acceptTerms();
        });
    }

    private void acceptTerms() {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.execSQL("UPDATE users SET terms_accepted = 1 WHERE id = ?", new Object[]{userId});
        
        Toast.makeText(this, "Thank you for accepting our terms.", Toast.LENGTH_SHORT).show();
        
        // After accepting terms, proceed to Sacco Verification or Dashboard
        // Check if user has an account number
        Cursor cursor = db.rawQuery("SELECT account_number FROM users WHERE id = ?", new String[]{String.valueOf(userId)});
        String accNum = "";
        if (cursor.moveToFirst()) {
            accNum = cursor.getString(0);
        }
        cursor.close();

        if (accNum == null || accNum.isEmpty()) {
            Intent intent = new Intent(this, SaccoVerificationActivity.class);
            intent.putExtra("userId", userId);
            startActivity(intent);
        } else {
            Intent intent = new Intent(this, DashboardActivity.class);
            intent.putExtra("userId", userId);
            startActivity(intent);
        }
        finish();
    }
}