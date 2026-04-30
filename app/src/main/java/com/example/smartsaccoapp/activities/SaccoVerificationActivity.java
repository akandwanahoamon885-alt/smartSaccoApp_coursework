package com.example.smartsaccoapp.activities;

import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.example.smartsaccoapp.R;
import com.example.smartsaccoapp.activities.database.DBHelper;
import java.util.ArrayList;

public class SaccoVerificationActivity extends AppCompatActivity {

    Spinner saccoSpinner;
    EditText accountNumber, ninNumber;
    Button btnVerify;
    DBHelper dbHelper;
    ArrayList<String> saccoNames;
    ArrayList<Integer> saccoIds;
    int userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sacco_verification);

        userId = getIntent().getIntExtra("userId", -1);
        dbHelper = new DBHelper(this);
        
        saccoSpinner = findViewById(R.id.saccoSpinner);
        accountNumber = findViewById(R.id.accountNumber);
        ninNumber = findViewById(R.id.ninNumber);
        btnVerify = findViewById(R.id.btnVerify);

        loadSaccos();

        btnVerify.setOnClickListener(v -> {
            String accNum = accountNumber.getText().toString().trim().toUpperCase();
            String nin = ninNumber.getText().toString().trim().toUpperCase();

            if (accNum.isEmpty() || nin.isEmpty()) {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
                return;
            }

            if (!isValidNin(nin)) {
                Toast.makeText(this, "NIN must be 14 characters and start with CM or CF", Toast.LENGTH_LONG).show();
                return;
            }

            if (!isValidAccountNumber(accNum)) {
                Toast.makeText(this, "Invalid Account Number! Must start with ACC followed by up to 8 digits (e.g., ACC12345678)", Toast.LENGTH_LONG).show();
                return;
            }

            if (!isNinMatching(nin)) {
                Toast.makeText(this, "Security Error: NIN does not match registration records. Access Denied.", Toast.LENGTH_LONG).show();
                return;
            }

            int saccoId = saccoIds.get(saccoSpinner.getSelectedItemPosition());
            saveVerificationDetails(saccoId, accNum, nin);
        });
    }

    private boolean isValidNin(String nin) {
        return nin.matches("^(CM|CF)[A-Z0-9]{12}$");
    }

    private boolean isValidAccountNumber(String acc) {
        return acc.matches("^ACC\\d{1,8}$");
    }

    private boolean isNinMatching(String nin) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT nin FROM users WHERE id = ?", new String[]{String.valueOf(userId)});
        boolean matches = false;
        if (cursor.moveToFirst()) {
            String registeredNin = cursor.getString(0);
            matches = nin.equals(registeredNin);
        }
        cursor.close();
        return matches;
    }

    private void loadSaccos() {
        saccoNames = new ArrayList<>();
        saccoIds = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT id, name FROM saccos", null);
        while (cursor.moveToNext()) {
            saccoIds.add(cursor.getInt(0));
            saccoNames.add(cursor.getString(1));
        }
        cursor.close();

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, saccoNames);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        saccoSpinner.setAdapter(adapter);
    }

    private void saveVerificationDetails(int saccoId, String accNum, String nin) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.execSQL("UPDATE users SET sacco_id = ?, account_number = ?, nin = ? WHERE id = ?", 
                new Object[]{saccoId, accNum, nin, userId});
        
        Toast.makeText(this, "Identity Verified Successfully!", Toast.LENGTH_SHORT).show();
        
        Intent intent = new Intent(this, DashboardActivity.class);
        intent.putExtra("userId", userId);
        startActivity(intent);
        finish();
    }
}