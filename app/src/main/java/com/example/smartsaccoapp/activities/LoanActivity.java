package com.example.smartsaccoapp.activities;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.widget.*;

import androidx.appcompat.app.AppCompatActivity;

import com.example.smartsaccoapp.R;
import com.example.smartsaccoapp.activities.database.DBHelper;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class LoanActivity extends AppCompatActivity {

    EditText amount;
    Spinner purposeSpinner, durationSpinner;
    Button apply;
    int userId;
    DBHelper dbHelper;
    double minLoan = 50000, maxLoan = 5000000;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_loan);

        userId = getIntent().getIntExtra("userId", -1);
        dbHelper = new DBHelper(this);

        amount = findViewById(R.id.amount);
        purposeSpinner = findViewById(R.id.purposeSpinner);
        durationSpinner = findViewById(R.id.durationSpinner);
        apply = findViewById(R.id.apply);

        loadLoanLimits();
        setupSpinners();
        checkActiveLoanStatus();

        apply.setOnClickListener(v -> {
            String amtStr = amount.getText().toString();
            if (amtStr.isEmpty()) {
                Toast.makeText(this, "Please enter amount", Toast.LENGTH_SHORT).show();
                return;
            }

            double loanAmount = Double.parseDouble(amtStr);
            
            if (loanAmount < minLoan || loanAmount > maxLoan) {
                Toast.makeText(this, String.format(Locale.getDefault(), "Loan must be between UGX %,.0f and UGX %,.0f", minLoan, maxLoan), Toast.LENGTH_LONG).show();
                return;
            }

            String purpose = purposeSpinner.getSelectedItem().toString();
            int durationMonths = getDurationInMonths(durationSpinner.getSelectedItemPosition());
            
            String date = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(new Date());
            
            Calendar cal = Calendar.getInstance();
            cal.add(Calendar.MONTH, durationMonths);
            String dueDate = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(cal.getTime());

            SQLiteDatabase db = dbHelper.getWritableDatabase();
            
            double interestRate = 10.0;
            Cursor settingsCursor = db.rawQuery("SELECT value FROM settings WHERE key = 'interest_rate'", null);
            if (settingsCursor.moveToFirst()) interestRate = settingsCursor.getDouble(0);
            settingsCursor.close();

            double totalPayable = loanAmount + (loanAmount * (interestRate / 100));

            db.execSQL("INSERT INTO loans(userId, amount, purpose, status, date, interest_rate, duration_months, due_date, balance, total_payable) VALUES(?,?,?,?,?,?,?,?,?,?)",
                    new Object[]{userId, loanAmount, purpose, "Pending", date, interestRate, durationMonths, dueDate, totalPayable, totalPayable});

            notifyAdmins(db, loanAmount, userId);

            Toast.makeText(this, "Loan application submitted successfully", Toast.LENGTH_LONG).show();
            finish();
        });
    }

    private void loadLoanLimits() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT key, value FROM settings WHERE key IN ('min_loan_amount', 'max_loan_amount')", null);
        while (cursor.moveToNext()) {
            String key = cursor.getString(0);
            double val = Double.parseDouble(cursor.getString(1));
            if (key.equals("min_loan_amount")) minLoan = val;
            else if (key.equals("max_loan_amount")) maxLoan = val;
        }
        cursor.close();
        
        amount.setHint(String.format(Locale.getDefault(), "Min: %,.0f - Max: %,.0f", minLoan, maxLoan));
    }

    private void checkActiveLoanStatus() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT status FROM loans WHERE userId = ? AND status IN ('Pending', 'Approved')",
                new String[]{String.valueOf(userId)}
        );

        if (cursor.moveToFirst()) {
            String status = cursor.getString(0);
            apply.setEnabled(false);
            apply.setAlpha(0.5f);
            
            String message = status.equals("Pending") ? 
                    "You have a pending loan request awaiting approval." : 
                    "You already have an active unpaid loan.";
            
            Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        }
        cursor.close();
    }

    private void setupSpinners() {
        String[] purposes = {"Business Loan", "Agricultural", "School Fees", "Building", "Family", "Emergency"};
        ArrayAdapter<String> pAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, purposes);
        pAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        purposeSpinner.setAdapter(pAdapter);

        String[] durations = {"3 Months", "6 Months", "1 Year", "2 Years", "3 Years", "5 Years"};
        ArrayAdapter<String> dAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, durations);
        dAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        durationSpinner.setAdapter(dAdapter);
    }

    private int getDurationInMonths(int position) {
        switch (position) {
            case 0: return 3;
            case 1: return 6;
            case 2: return 12;
            case 3: return 24;
            case 4: return 36;
            case 5: return 60;
            default: return 3;
        }
    }

    private void notifyAdmins(SQLiteDatabase db, double amount, int memberId) {
        String memberName = "A member";
        Cursor memberCursor = db.rawQuery("SELECT name FROM users WHERE id = ?", new String[]{String.valueOf(memberId)});
        if (memberCursor.moveToFirst()) memberName = memberCursor.getString(0);
        memberCursor.close();

        String date = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(new Date());
        String message = "New loan request of UGX " + String.format(Locale.getDefault(), "%,.0f", amount) + " from " + memberName;

        Cursor adminCursor = db.rawQuery("SELECT id FROM users WHERE role = 'admin'", null);
        while (adminCursor.moveToNext()) {
            db.execSQL("INSERT INTO notifications(userId, message, date) VALUES(?, ?, ?)",
                    new Object[]{adminCursor.getInt(0), message, date});
        }
        adminCursor.close();
    }
}