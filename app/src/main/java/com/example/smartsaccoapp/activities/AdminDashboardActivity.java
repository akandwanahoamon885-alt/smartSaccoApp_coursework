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
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

public class AdminDashboardActivity extends AppCompatActivity {

    private static final int PICK_IMAGE = 101;
    TextView totalUsers, totalSystemSavings, notificationBadge, adminGreeting;
    ListView loanRequestsList;
    View cardManageUsers, cardReports, cardSettings, notificationContainer;
    Button btnManageResets;
    ImageView adminIcon;
    DBHelper dbHelper;
    ArrayList<String> loanRequestsData;
    ArrayList<Integer> loanIds;
    ArrayList<Integer> userIds;
    ArrayAdapter<String> adapter;
    int adminId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_dashboard);

        adminId = SecurityUtils.getUserId(this);
        dbHelper = new DBHelper(this);

        totalUsers = findViewById(R.id.totalUsers);
        totalSystemSavings = findViewById(R.id.totalSystemSavings);
        loanRequestsList = findViewById(R.id.loanRequestsList);
        cardManageUsers = findViewById(R.id.cardManageUsers);
        cardReports = findViewById(R.id.cardReports);
        cardSettings = findViewById(R.id.cardSettings);
        btnManageResets = findViewById(R.id.btnManageResets);
        notificationBadge = findViewById(R.id.notificationBadge);
        notificationContainer = findViewById(R.id.notificationContainer);
        adminGreeting = findViewById(R.id.adminGreeting);
        adminIcon = findViewById(R.id.adminIcon);
        ImageButton logout = findViewById(R.id.logout);

        loanRequestsData = new ArrayList<>();
        loanIds = new ArrayList<>();
        userIds = new ArrayList<>();

        loadAdminDetails();
        loadStats();
        loadLoanRequests();
        checkNotifications();

        adminIcon.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
            startActivityForResult(intent, PICK_IMAGE);
        });

        cardManageUsers.setOnClickListener(v -> {
            startActivity(new Intent(this, ManageMembersActivity.class));
        });

        cardReports.setOnClickListener(v -> {
            showReportsDialog();
        });

        cardSettings.setOnClickListener(v -> {
            startActivity(new Intent(this, AdminSettingsActivity.class));
        });

        btnManageResets.setOnClickListener(v -> {
            startActivity(new Intent(this, ManageResetsActivity.class));
        });

        notificationContainer.setOnClickListener(v -> {
            Intent i = new Intent(this, NotificationsActivity.class);
            i.putExtra("userId", adminId);
            startActivity(i);
        });

        logout.setOnClickListener(v -> {
            SecurityUtils.clearSession(this);
            startActivity(new Intent(this, LoginActivity.class));
            finish();
        });

        loanRequestsList.setOnItemClickListener((parent, view, position, id) -> {
            int loanId = loanIds.get(position);
            int userId = userIds.get(position);
            String amountStr = loanRequestsData.get(position).split(" - ")[1];
            showApproveDialog(loanId, userId, amountStr);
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
                adminIcon.setImageBitmap(bitmap);
                
                byte[] imageBytes = SecurityUtils.bitmapToByteArray(bitmap);
                SQLiteDatabase db = dbHelper.getWritableDatabase();
                ContentValues cv = new ContentValues();
                cv.put("profile_image", imageBytes);
                db.update("users", cv, "id = ?", new String[]{String.valueOf(adminId)});
                Toast.makeText(this, "Profile picture updated", Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                e.printStackTrace();
                Toast.makeText(this, "Failed to update image", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void loadAdminDetails() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT name, profile_image FROM users WHERE id = ?", new String[]{String.valueOf(adminId)});
        if (cursor.moveToFirst()) {
            adminGreeting.setText("Welcome back, " + cursor.getString(0));
            byte[] imageBytes = cursor.getBlob(1);
            if (imageBytes != null) {
                Bitmap bitmap = SecurityUtils.byteArrayToBitmap(imageBytes);
                adminIcon.setImageBitmap(bitmap);
            }
        }
        cursor.close();
    }

    private void loadStats() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        
        Cursor userCursor = db.rawQuery("SELECT COUNT(*) FROM users WHERE role = 'user'", null);
        if (userCursor.moveToFirst()) {
            totalUsers.setText(String.valueOf(userCursor.getInt(0)));
        }
        userCursor.close();

        Cursor savingsCursor = db.rawQuery("SELECT SUM(amount) FROM savings", null);
        if (savingsCursor.moveToFirst()) {
            totalSystemSavings.setText(String.format(Locale.getDefault(), "UGX %,.0f", savingsCursor.getDouble(0)));
        }
        savingsCursor.close();
    }

    private void loadLoanRequests() {
        loanRequestsData.clear();
        loanIds.clear();
        userIds.clear();
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT loans.id, users.name, loans.amount, loans.userId FROM loans JOIN users ON loans.userId = users.id WHERE loans.status = 'Pending'",
                null
        );

        while (cursor.moveToNext()) {
            int id = cursor.getInt(0);
            String name = cursor.getString(1);
            double amount = cursor.getDouble(2);
            int uId = cursor.getInt(3);
            loanIds.add(id);
            userIds.add(uId);
            loanRequestsData.add(name + " - UGX " + String.format(Locale.getDefault(), "%,.0f", amount));
        }
        cursor.close();

        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, loanRequestsData);
        loanRequestsList.setAdapter(adapter);
    }

    private void checkNotifications() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT COUNT(*) FROM notifications WHERE userId = ? AND isRead = 0",
                new String[]{String.valueOf(adminId)});
        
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

    private void showApproveDialog(int loanId, int userId, String amountStr) {
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Loan Request")
                .setMessage("Do you want to approve or reject this loan request of " + amountStr + "?")
                .setPositiveButton("Approve", (dialog, which) -> updateLoanStatus(loanId, userId, "Approved", amountStr))
                .setNegativeButton("Reject", (dialog, which) -> updateLoanStatus(loanId, userId, "Rejected", amountStr))
                .show();
    }

    private void updateLoanStatus(int loanId, int userId, String status, String amountStr) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.execSQL("UPDATE loans SET status = ? WHERE id = ?", new Object[]{status, loanId});
        
        // Add notification for the user
        String date = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(new Date());
        String message = "Your loan request of " + amountStr + " has been " + status.toLowerCase() + ".";
        db.execSQL("INSERT INTO notifications(userId, message, date) VALUES(?, ?, ?)",
                new Object[]{userId, message, date});

        Toast.makeText(this, "Loan " + status, Toast.LENGTH_SHORT).show();
        loadLoanRequests();
    }

    private void showReportsDialog() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        
        Cursor deposits = db.rawQuery("SELECT SUM(amount) FROM savings WHERE amount > 0", null);
        double totalDeposits = 0;
        if (deposits.moveToFirst()) totalDeposits = deposits.getDouble(0);
        deposits.close();

        Cursor withdrawals = db.rawQuery("SELECT SUM(amount) FROM savings WHERE amount < 0", null);
        double totalWithdrawals = Math.abs(withdrawals.moveToFirst() ? withdrawals.getDouble(0) : 0);
        withdrawals.close();

        Cursor loans = db.rawQuery("SELECT SUM(amount) FROM loans WHERE status = 'Approved'", null);
        double totalLoans = loans.moveToFirst() ? loans.getDouble(0) : 0;
        loans.close();

        String report = String.format(Locale.getDefault(),
                "Total Deposits: UGX %,.0f\n" +
                "Total Withdrawals: UGX %,.0f\n" +
                "Approved Loans: UGX %,.0f",
                totalDeposits, totalWithdrawals, totalLoans);

        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("System-Wide Report")
                .setMessage(report)
                .setPositiveButton("Close", null)
                .show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadStats();
        loadLoanRequests();
        checkNotifications();
    }
}