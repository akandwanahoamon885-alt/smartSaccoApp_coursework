package com.example.smartsaccoapp.activities;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.example.smartsaccoapp.R;
import com.example.smartsaccoapp.activities.database.DBHelper;

public class AdminSettingsActivity extends AppCompatActivity {

    EditText editInterestRate, editLoanRatio, editLoanPolicy;
    Button btnSaveSettings;
    DBHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_settings);

        editInterestRate = findViewById(R.id.editInterestRate);
        editLoanRatio = findViewById(R.id.editLoanRatio);
        editLoanPolicy = findViewById(R.id.editLoanPolicy);
        btnSaveSettings = findViewById(R.id.btnSaveSettings);

        dbHelper = new DBHelper(this);

        loadSettings();

        btnSaveSettings.setOnClickListener(v -> saveSettings());
    }

    private void loadSettings() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT key, value FROM settings", null);
        while (cursor.moveToNext()) {
            String key = cursor.getString(0);
            String value = cursor.getString(1);
            if (key.equals("interest_rate")) editInterestRate.setText(value);
            else if (key.equals("max_loan_ratio")) editLoanRatio.setText(value);
            else if (key.equals("loan_policy")) editLoanPolicy.setText(value);
        }
        cursor.close();
    }

    private void saveSettings() {
        String rate = editInterestRate.getText().toString();
        String ratio = editLoanRatio.getText().toString();
        String policy = editLoanPolicy.getText().toString();

        if (rate.isEmpty() || ratio.isEmpty() || policy.isEmpty()) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        SQLiteDatabase db = dbHelper.getWritableDatabase();
        updateSetting(db, "interest_rate", rate);
        updateSetting(db, "max_loan_ratio", ratio);
        updateSetting(db, "loan_policy", policy);

        Toast.makeText(this, "System Configuration Updated", Toast.LENGTH_SHORT).show();
        finish();
    }

    private void updateSetting(SQLiteDatabase db, String key, String value) {
        ContentValues values = new ContentValues();
        values.put("value", value);
        db.update("settings", values, "key = ?", new String[]{key});
    }
}