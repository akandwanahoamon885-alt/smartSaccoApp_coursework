package com.example.smartsaccoapp.activities;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.example.smartsaccoapp.R;
import com.example.smartsaccoapp.activities.database.DBHelper;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

public class RepaymentActivity extends AppCompatActivity {

    TextView loanSummary, overdueWarning;
    EditText editRepayAmount;
    Button btnRepay;
    DBHelper dbHelper;
    int userId;
    int activeLoanId = -1;
    double currentBalance = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_repayment);

        userId = getIntent().getIntExtra("userId", -1);
        dbHelper = new DBHelper(this);

        loanSummary = findViewById(R.id.loanSummary);
        overdueWarning = findViewById(R.id.overdueWarning);
        editRepayAmount = findViewById(R.id.editRepayAmount);
        btnRepay = findViewById(R.id.btnRepay);

        loadActiveLoan();

        btnRepay.setOnClickListener(v -> processRepayment());
    }

    private void loadActiveLoan() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT id, balance, due_date, total_payable FROM loans WHERE userId = ? AND status = 'Approved' AND balance > 0 LIMIT 1",
                new String[]{String.valueOf(userId)}
        );

        if (cursor.moveToFirst()) {
            activeLoanId = cursor.getInt(0);
            currentBalance = cursor.getDouble(1);
            String dueDate = cursor.getString(2);
            double totalPayable = cursor.getDouble(3);

            calculateSurcharge(dueDate);

            String summary = String.format(Locale.getDefault(),
                    "Total Loan: UGX %,.0f\n" +
                    "Remaining Balance: UGX %,.0f\n" +
                    "Due Date: %s",
                    totalPayable, currentBalance, dueDate);
            
            loanSummary.setText(summary);
        } else {
            loanSummary.setText("No active approved loans found.");
            btnRepay.setEnabled(false);
            editRepayAmount.setEnabled(false);
        }
        cursor.close();
    }

    private void calculateSurcharge(String dueDateStr) {
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            Date dueDate = sdf.parse(dueDateStr);
            Date today = new Date();

            if (today.after(dueDate)) {
                long diffInMs = today.getTime() - dueDate.getTime();
                long diffInDays = TimeUnit.DAYS.convert(diffInMs, TimeUnit.MILLISECONDS);
                int monthsOverdue = (int) (diffInDays / 30) + 1;

                // Get surcharge rate from settings
                double surchargeRate = 2.0; 
                SQLiteDatabase db = dbHelper.getReadableDatabase();
                Cursor c = db.rawQuery("SELECT value FROM settings WHERE key = 'surcharge_rate'", null);
                if (c.moveToFirst()) surchargeRate = Double.parseDouble(c.getString(0));
                c.close();

                double surchargeAmount = currentBalance * (surchargeRate / 100) * monthsOverdue;
                currentBalance += surchargeAmount;

                overdueWarning.setVisibility(android.view.View.VISIBLE);
                overdueWarning.setText(String.format(Locale.getDefault(), 
                        "LOAN OVERDUE! %d day(s). Surcharge of UGX %,.0f applied.", diffInDays, surchargeAmount));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void processRepayment() {
        String amountStr = editRepayAmount.getText().toString();
        if (amountStr.isEmpty()) {
            Toast.makeText(this, "Enter repayment amount", Toast.LENGTH_SHORT).show();
            return;
        }

        double repayAmount = Double.parseDouble(amountStr);
        if (repayAmount <= 0) return;

        if (repayAmount > currentBalance) {
            repayAmount = currentBalance; // Cap at balance for full payment
        }

        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.beginTransaction();
        try {
            // Update loan balance
            double newBalance = currentBalance - repayAmount;
            ContentValues loanValues = new ContentValues();
            loanValues.put("balance", newBalance);
            if (newBalance <= 0) loanValues.put("status", "Cleared");
            db.update("loans", loanValues, "id = ?", new String[]{String.valueOf(activeLoanId)});

            // Record repayment
            String date = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(new Date());
            db.execSQL("INSERT INTO repayments(loanId, amount, date) VALUES(?, ?, ?)",
                    new Object[]{activeLoanId, repayAmount, date});

            // Log to transaction history
            db.execSQL("INSERT INTO savings(userId, amount, type, date) VALUES(?, ?, ?, ?)",
                    new Object[]{userId, -repayAmount, "Loan Repayment", date});

            db.setTransactionSuccessful();
            
            String msg = newBalance <= 0 ? "Loan fully cleared! Thank you." : "Repayment successful. Remaining: UGX " + String.format(Locale.getDefault(), "%,.0f", newBalance);
            Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
            finish();
        } finally {
            db.endTransaction();
        }
    }
}