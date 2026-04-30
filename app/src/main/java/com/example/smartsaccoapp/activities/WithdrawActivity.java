package com.example.smartsaccoapp.activities;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.os.Handler;
import android.widget.*;

import androidx.appcompat.app.AppCompatActivity;

import com.example.smartsaccoapp.R;
import com.example.smartsaccoapp.activities.database.DBHelper;

public class WithdrawActivity extends AppCompatActivity {

    EditText amount, phoneNumber;
    RadioGroup providerGroup;
    Button withdrawBtn;
    int userId;
    DBHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_withdraw);

        userId = getIntent().getIntExtra("userId", -1);
        dbHelper = new DBHelper(this);

        amount = findViewById(R.id.amount);
        phoneNumber = findViewById(R.id.phoneNumber);
        providerGroup = findViewById(R.id.providerGroup);
        withdrawBtn = findViewById(R.id.withdrawBtn);

        withdrawBtn.setOnClickListener(v -> {
            String amtStr = amount.getText().toString();
            String phone = phoneNumber.getText().toString();

            if (amtStr.isEmpty() || phone.isEmpty()) {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
                return;
            }

            double withdrawAmount = Double.parseDouble(amtStr);
            double currentBalance = getCurrentBalance();

            if (withdrawAmount > currentBalance) {
                Toast.makeText(this, "Insufficient balance. Your balance is UGX " + currentBalance, Toast.LENGTH_LONG).show();
                return;
            }

            int selectedId = providerGroup.getCheckedRadioButtonId();
            String provider = (selectedId == R.id.rbMtn) ? "MTN MoMo" : "Airtel Money";

            processWithdrawal(withdrawAmount, phone, provider);
        });
    }

    private double getCurrentBalance() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT SUM(amount) FROM savings WHERE userId=?", new String[]{String.valueOf(userId)});
        double balance = 0;
        if (cursor.moveToFirst()) {
            balance = cursor.getDouble(0);
        }
        cursor.close();
        return balance;
    }

    private void processWithdrawal(double amountValue, String phone, String provider) {
        ProgressBar progressBar = new ProgressBar(this);
        android.app.AlertDialog progressDialog = new android.app.AlertDialog.Builder(this)
                .setMessage("Processing " + provider + " Withdrawal...")
                .setView(progressBar)
                .setCancelable(false)
                .create();
        progressDialog.show();

        new Handler().postDelayed(() -> {
            progressDialog.dismiss();
            
            // Deduct from balance (inserting negative amount)
            SQLiteDatabase db = dbHelper.getWritableDatabase();
            db.execSQL("INSERT INTO savings(userId, amount) VALUES(?, ?)",
                    new Object[]{userId, -amountValue});

            new androidx.appcompat.app.AlertDialog.Builder(this)
                    .setTitle("Withdrawal Successful")
                    .setMessage("UGX " + amountValue + " has been sent to " + phone + " (" + provider + ").")
                    .setPositiveButton("Done", (dialog, which) -> finish())
                    .show();
        }, 3000);
    }
}