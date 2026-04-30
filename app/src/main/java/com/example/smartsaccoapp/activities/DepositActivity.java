package com.example.smartsaccoapp.activities;

import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.widget.*;

import androidx.appcompat.app.AppCompatActivity;

import com.example.smartsaccoapp.R;
import com.example.smartsaccoapp.activities.database.DBHelper;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class DepositActivity extends AppCompatActivity {

    EditText amount, phoneNumber, accountNumber;
    RadioGroup providerGroup;
    LinearLayout mobileMoneyFields, bankFields;
    Spinner bankSpinner;
    Button depositBtn;
    TextView footerNote;
    int userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_deposit);

        userId = getIntent().getIntExtra("userId", -1);

        amount = findViewById(R.id.amount);
        phoneNumber = findViewById(R.id.phoneNumber);
        accountNumber = findViewById(R.id.accountNumber);
        providerGroup = findViewById(R.id.providerGroup);
        mobileMoneyFields = findViewById(R.id.mobileMoneyFields);
        bankFields = findViewById(R.id.bankFields);
        bankSpinner = findViewById(R.id.bankSpinner);
        depositBtn = findViewById(R.id.deposit);
        footerNote = findViewById(R.id.footerNote);

        setupBankSpinner();

        providerGroup.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.rbBank) {
                mobileMoneyFields.setVisibility(View.GONE);
                bankFields.setVisibility(View.VISIBLE);
                footerNote.setText("Bank transfers take 1-2 hours to reflect.");
            } else {
                mobileMoneyFields.setVisibility(View.VISIBLE);
                bankFields.setVisibility(View.GONE);
                footerNote.setText("A push notification will be sent to your phone.");
            }
        });

        depositBtn.setOnClickListener(v -> {
            String amtStr = amount.getText().toString();
            if (amtStr.isEmpty()) {
                Toast.makeText(this, "Please enter amount", Toast.LENGTH_SHORT).show();
                return;
            }

            int selectedId = providerGroup.getCheckedRadioButtonId();
            if (selectedId == R.id.rbBank) {
                String acc = accountNumber.getText().toString();
                if (acc.isEmpty()) {
                    Toast.makeText(this, "Please enter account number", Toast.LENGTH_SHORT).show();
                    return;
                }
                processBankDeposit(Double.parseDouble(amtStr), acc, bankSpinner.getSelectedItem().toString());
            } else {
                String phone = phoneNumber.getText().toString();
                if (phone.isEmpty()) {
                    Toast.makeText(this, "Please enter phone number", Toast.LENGTH_SHORT).show();
                    return;
                }
                String provider = (selectedId == R.id.rbMtn) ? "MTN MoMo" : "Airtel Money";
                processMobileMoneyPayment(Double.parseDouble(amtStr), phone, provider);
            }
        });
    }

    private void setupBankSpinner() {
        String[] banks = {"Centenary Bank", "Stanbic Bank", "Equity Bank", "Absa Bank", "PostBank"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, banks);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        bankSpinner.setAdapter(adapter);
    }

    private void processMobileMoneyPayment(double amountValue, String phone, String provider) {
        ProgressDialogSimulation progress = new ProgressDialogSimulation(this, "Processing " + provider + " Payment...");
        progress.show();

        new Handler().postDelayed(() -> {
            progress.dismiss();
            saveTransactionToDatabase(amountValue, "Deposit (" + provider + ")");
            showSuccessDialog("Success! UGX " + amountValue + " deposited from " + phone + " (" + provider + ")");
        }, 2500);
    }

    private void processBankDeposit(double amountValue, String acc, String bank) {
        ProgressDialogSimulation progress = new ProgressDialogSimulation(this, "Connecting to " + bank + " Secure Gateway...");
        progress.show();

        new Handler().postDelayed(() -> {
            progress.dismiss();
            saveTransactionToDatabase(amountValue, "Deposit (" + bank + ")");
            showSuccessDialog("Bank Deposit Initiated! UGX " + amountValue + " from Account " + acc + " (" + bank + ")");
        }, 3000);
    }

    private void saveTransactionToDatabase(double amountValue, String type) {
        DBHelper dbHelper = new DBHelper(this);
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        String date = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(new Date());
        db.execSQL("INSERT INTO savings(userId, amount, type, date) VALUES(?, ?, ?, ?)",
                new Object[]{userId, amountValue, type, date});
    }

    private void showSuccessDialog(String message) {
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Transaction Successful")
                .setMessage(message)
                .setPositiveButton("OK", (dialog, which) -> finish())
                .show();
    }

    private static class ProgressDialogSimulation {
        private final android.app.AlertDialog dialog;

        public ProgressDialogSimulation(android.content.Context context, String message) {
            ProgressBar progressBar = new ProgressBar(context);
            progressBar.setPadding(40, 40, 40, 40);
            dialog = new android.app.AlertDialog.Builder(context)
                    .setMessage(message)
                    .setView(progressBar)
                    .setCancelable(false)
                    .create();
        }

        public void show() { dialog.show(); }
        public void dismiss() { dialog.dismiss(); }
    }
}