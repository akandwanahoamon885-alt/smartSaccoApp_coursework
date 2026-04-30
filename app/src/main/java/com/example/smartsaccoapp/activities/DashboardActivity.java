package com.example.smartsaccoapp.activities;

import android.content.ContentValues;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.View;
import android.widget.*;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.smartsaccoapp.R;
import com.example.smartsaccoapp.activities.database.DBHelper;

import java.io.InputStream;
import java.util.Locale;

public class DashboardActivity extends AppCompatActivity {

    private static final int PICK_IMAGE = 100;
    TextView totalSavings, userName, saccoName, accNumberDisplay, notificationBadge;
    View deposit, loan, withdraw, repayment, history, supportCard, notificationContainer, literacyCard;
    ImageButton logout;
    ImageView userIcon;
    int userId;
    DBHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        dbHelper = new DBHelper(this);

        userId = getIntent().getIntExtra("userId", -1);
        if (userId == -1) {
            userId = SecurityUtils.getUserId(this);
        }

        totalSavings = findViewById(R.id.totalSavings);
        userName = findViewById(R.id.userName);
        saccoName = findViewById(R.id.saccoName);
        accNumberDisplay = findViewById(R.id.accNumberDisplay);
        notificationBadge = findViewById(R.id.notificationBadge);
        notificationContainer = findViewById(R.id.notificationContainer);
        userIcon = findViewById(R.id.userIcon);
        
        deposit = findViewById(R.id.deposit);
        loan = findViewById(R.id.loan);
        withdraw = findViewById(R.id.withdraw);
        repayment = findViewById(R.id.cardRepayment); 
        history = findViewById(R.id.history);
        logout = findViewById(R.id.logout);
        supportCard = findViewById(R.id.supportCard);
        literacyCard = findViewById(R.id.cardLiteracy);

        loadUserDetails();
        loadSavings();
        checkNotifications();
        checkActiveLoan();

        userIcon.setOnClickListener(v -> {
            String[] options = {"View Profile", "Change Picture"};
            new androidx.appcompat.app.AlertDialog.Builder(this)
                    .setItems(options, (dialog, which) -> {
                        if (which == 0) {
                            startActivity(new Intent(this, ProfileActivity.class));
                        } else {
                            Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
                            startActivityForResult(intent, PICK_IMAGE);
                        }
                    }).show();
        });

        deposit.setOnClickListener(v -> {
            Intent i = new Intent(this, DepositActivity.class);
            i.putExtra("userId", userId);
            startActivity(i);
        });

        loan.setOnClickListener(v -> {
            Intent i = new Intent(this, LoanActivity.class);
            i.putExtra("userId", userId);
            startActivity(i);
        });

        withdraw.setOnClickListener(v -> {
            Intent i = new Intent(this, WithdrawActivity.class);
            i.putExtra("userId", userId);
            startActivity(i);
        });

        repayment.setOnClickListener(v -> {
            Intent i = new Intent(this, RepaymentActivity.class);
            i.putExtra("userId", userId);
            startActivity(i);
        });

        history.setOnClickListener(v -> {
            Intent i = new Intent(this, TransactionsActivity.class);
            i.putExtra("userId", userId);
            startActivity(i);
        });

        literacyCard.setOnClickListener(v -> {
            startActivity(new Intent(this, FinancialLiteracyActivity.class));
        });

        supportCard.setOnClickListener(v -> {
            showSupportOptions();
        });

        if (notificationContainer != null) {
            notificationContainer.setOnClickListener(v -> {
                Intent i = new Intent(DashboardActivity.this, NotificationsActivity.class);
                i.putExtra("userId", userId);
                startActivity(i);
            });
        }

        logout.setOnClickListener(v -> {
            SecurityUtils.clearSession(this);
            startActivity(new Intent(this, LoginActivity.class));
            finish();
        });
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_IMAGE && resultCode == RESULT_OK && data != null) {
            Uri imageUri = data.getData();
            try {
                InputStream inputStream = getContentResolver().openInputStream(imageUri);
                Bitmap bitmap = BitmapFactory.decodeStream(inputStream);
                userIcon.setImageBitmap(bitmap);
                
                byte[] imageBytes = SecurityUtils.bitmapToByteArray(bitmap);
                SQLiteDatabase db = dbHelper.getWritableDatabase();
                ContentValues cv = new ContentValues();
                cv.put("profile_image", imageBytes);
                db.update("users", cv, "id = ?", new String[]{String.valueOf(userId)});
                Toast.makeText(this, "Profile picture updated", Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                e.printStackTrace();
                Toast.makeText(this, "Failed to update image", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void loadUserDetails() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT users.name, users.account_number, saccos.name, users.profile_image FROM users " +
                "LEFT JOIN saccos ON users.sacco_id = saccos.id WHERE users.id = ?",
                new String[]{String.valueOf(userId)}
        );

        if (cursor.moveToFirst()) {
            userName.setText("Welcome back, " + cursor.getString(0));
            accNumberDisplay.setText("Acc: " + cursor.getString(1));
            String sName = cursor.getString(2);
            saccoName.setText(sName != null ? sName : "SmartSacco Member");
            
            byte[] imageBytes = cursor.getBlob(3);
            if (imageBytes != null) {
                Bitmap bitmap = SecurityUtils.byteArrayToBitmap(imageBytes);
                userIcon.setImageBitmap(bitmap);
            }
        }
        cursor.close();
    }

    private void checkNotifications() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT COUNT(*) FROM notifications WHERE userId = ? AND isRead = 0",
                new String[]{String.valueOf(userId)});
        
        if (cursor.moveToFirst()) {
            int count = cursor.getInt(0);
            if (count > 0) {
                notificationBadge.setVisibility(View.VISIBLE);
                notificationBadge.setText(String.valueOf(count));
            } else {
                notificationBadge.setVisibility(View.GONE);
            }
        }
        cursor.close();
    }

    private void checkActiveLoan() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT id FROM loans WHERE userId = ? AND status = 'Approved' AND balance > 0",
                new String[]{String.valueOf(userId)}
        );

        if (cursor.moveToFirst()) {
            repayment.setVisibility(View.VISIBLE);
        } else {
            repayment.setVisibility(View.GONE);
        }
        cursor.close();
    }

    private void showSupportOptions() {
        String[] options = {
            "Call Support (Airtel)", 
            "Call Support (MTN)", 
            "WhatsApp (Airtel)", 
            "WhatsApp (MTN)", 
            "Email Support"
        };
        
        String numAirtel = "+256771840687";
        String numMtn = "+256786524827";

        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Customer Assistance")
                .setItems(options, (dialog, which) -> {
                    switch (which) {
                        case 0: dialNumber(numAirtel); break;
                        case 1: dialNumber(numMtn); break;
                        case 2: openWhatsApp(numAirtel); break;
                        case 3: openWhatsApp(numMtn); break;
                        case 4: sendEmail(); break;
                    }
                })
                .show();
    }

    private void dialNumber(String number) {
        Intent intent = new Intent(Intent.ACTION_DIAL);
        intent.setData(Uri.parse("tel:" + number));
        startActivity(intent);
    }

    private void openWhatsApp(String number) {
        try {
            String url = "https://api.whatsapp.com/send?phone=" + number;
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setData(Uri.parse(url));
            startActivity(i);
        } catch (Exception e) {
            Toast.makeText(this, "WhatsApp not installed", Toast.LENGTH_SHORT).show();
        }
    }

    private void sendEmail() {
        Intent emailIntent = new Intent(Intent.ACTION_SENDTO);
        emailIntent.setData(Uri.parse("mailto:support@smartsacco.com"));
        emailIntent.putExtra(Intent.EXTRA_SUBJECT, "SmartSacco Inquiry");
        startActivity(Intent.createChooser(emailIntent, "Send Email"));
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadSavings();
        checkNotifications();
        checkActiveLoan();
    }

    private void loadSavings() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT SUM(amount) FROM savings WHERE userId=?",
                new String[]{String.valueOf(userId)}
        );

        if (cursor.moveToFirst()) {
            double total = cursor.getDouble(0);
            totalSavings.setText(String.format(Locale.getDefault(), "UGX %,.0f", total));
        }
        cursor.close();
    }
}