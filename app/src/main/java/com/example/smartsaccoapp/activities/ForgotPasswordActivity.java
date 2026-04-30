package com.example.smartsaccoapp.activities;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.view.View;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.example.smartsaccoapp.R;
import com.example.smartsaccoapp.activities.database.DBHelper;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Random;
import java.util.regex.Pattern;

public class ForgotPasswordActivity extends AppCompatActivity {

    EditText resetEmail, resetToken, newPassword;
    Button btnRequestToken, btnResetPassword;
    LinearLayout step1Container, step2Container;
    TextView statusMessage;
    DBHelper dbHelper;
    int targetUserId = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_forgot_password);

        dbHelper = new DBHelper(this);

        resetEmail = findViewById(R.id.resetEmail);
        resetToken = findViewById(R.id.resetToken);
        newPassword = findViewById(R.id.newPassword);
        btnRequestToken = findViewById(R.id.btnRequestToken);
        btnResetPassword = findViewById(R.id.btnResetPassword);
        step1Container = findViewById(R.id.step1Container);
        step2Container = findViewById(R.id.step2Container);
        statusMessage = findViewById(R.id.statusMessage);

        btnRequestToken.setOnClickListener(v -> requestReset());
        btnResetPassword.setOnClickListener(v -> resetPassword());
    }

    private void requestReset() {
        String email = resetEmail.getText().toString().trim();
        if (email.isEmpty()) {
            Toast.makeText(this, "Please enter your email", Toast.LENGTH_SHORT).show();
            return;
        }

        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT id FROM users WHERE email = ?", new String[]{email});
        
        if (cursor.moveToFirst()) {
            targetUserId = cursor.getInt(0);
            cursor.close();

            // Generate a 6-digit token
            String token = String.format(Locale.getDefault(), "%06d", new Random().nextInt(1000000));
            String date = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(new Date());

            SQLiteDatabase writeDb = dbHelper.getWritableDatabase();
            // Clear previous pending resets for this user to allow fresh attempt
            writeDb.execSQL("DELETE FROM password_resets WHERE userId = ? AND status = 'Pending'", new Object[]{targetUserId});
            
            writeDb.execSQL("INSERT INTO password_resets(userId, token, date) VALUES(?, ?, ?)",
                    new Object[]{targetUserId, token, date});

            // Notify admins for approval
            notifyAdminsOfReset(writeDb, targetUserId);

            step1Container.setVisibility(View.GONE);
            step2Container.setVisibility(View.VISIBLE);
            Toast.makeText(this, "Reset request sent! Please contact admin for your token.", Toast.LENGTH_LONG).show();
        } else {
            cursor.close();
            Toast.makeText(this, "Email not found in our system", Toast.LENGTH_SHORT).show();
        }
    }

    private void notifyAdminsOfReset(SQLiteDatabase db, int userId) {
        String userName = "A user";
        Cursor userCursor = db.rawQuery("SELECT name FROM users WHERE id = ?", new String[]{String.valueOf(userId)});
        if (userCursor.moveToFirst()) userName = userCursor.getString(0);
        userCursor.close();

        String date = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(new Date());
        String message = "CRITICAL: Password reset request from " + userName + ". Phone access lost? Approve in 'Manage Resets'.";

        Cursor adminCursor = db.rawQuery("SELECT id FROM users WHERE role = 'admin'", null);
        while (adminCursor.moveToNext()) {
            db.execSQL("INSERT INTO notifications(userId, message, date) VALUES(?, ?, ?)",
                    new Object[]{adminCursor.getInt(0), message, date});
        }
        adminCursor.close();
    }

    private void resetPassword() {
        String tokenInput = resetToken.getText().toString().trim();
        String newPass = newPassword.getText().toString().trim();

        if (tokenInput.isEmpty() || newPass.isEmpty()) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!isValidPassword(newPass)) {
            Toast.makeText(this, "New password must be 8+ chars with letters, digits, and special characters", Toast.LENGTH_LONG).show();
            return;
        }

        SQLiteDatabase db = dbHelper.getReadableDatabase();
        // Check if token is approved by admin (Matches the centralized DB)
        Cursor cursor = db.rawQuery(
                "SELECT id FROM password_resets WHERE userId = ? AND token = ? AND status = 'Approved'",
                new String[]{String.valueOf(targetUserId), tokenInput}
        );

        if (cursor.moveToFirst()) {
            cursor.close();
            SQLiteDatabase writeDb = dbHelper.getWritableDatabase();
            writeDb.execSQL("UPDATE users SET password = ? WHERE id = ?", new Object[]{newPass, targetUserId});
            writeDb.execSQL("UPDATE password_resets SET status = 'Completed' WHERE userId = ?", new Object[]{targetUserId});

            Toast.makeText(this, "Success! You can now log in on any device.", Toast.LENGTH_LONG).show();
            finish();
        } else {
            cursor.close();
            Toast.makeText(this, "Invalid token or request not yet approved. Contact your SACCO Admin.", Toast.LENGTH_LONG).show();
        }
    }

    private boolean isValidPassword(String password) {
        Pattern pattern = Pattern.compile("^(?=.*[0-9])(?=.*[a-zA-Z])(?=.*[@#$%^&+=!])(?=\\S+$).{8,}$");
        return pattern.matcher(password).matches();
    }
}