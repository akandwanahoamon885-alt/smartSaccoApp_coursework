package com.example.smartsaccoapp.activities;

import android.content.ContentValues;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.animation.AlphaAnimation;
import android.view.animation.Animation;
import android.widget.*;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;

import com.example.smartsaccoapp.R;
import com.example.smartsaccoapp.activities.database.DBHelper;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.Executor;

public class LoginActivity extends AppCompatActivity {

    EditText email, password;
    Button login;
    ImageButton biometricLogin;
    TextView toRegister, forgotPassword;
    CheckBox showPassword;
    ImageView logo, backgroundSlideshow;
    DBHelper dbHelper;

    private final int[] attractiveImages = {
            R.drawable.login_slide_1,
            R.drawable.login_slide_2,
            R.drawable.img
    };
    private int currentImageIndex = 0;
    private final Handler imageHandler = new Handler(Looper.getMainLooper());
    private Runnable imageSwitcher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        email = findViewById(R.id.email);
        password = findViewById(R.id.password);
        login = findViewById(R.id.login);
        toRegister = findViewById(R.id.toRegister);
        biometricLogin = findViewById(R.id.biometricLogin);
        forgotPassword = findViewById(R.id.forgotPassword);
        showPassword = findViewById(R.id.showPassword);
        logo = findViewById(R.id.logo);
        backgroundSlideshow = findViewById(R.id.backgroundSlideshow);

        dbHelper = new DBHelper(this);

        startImageSlideshow();

        showPassword.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                password.setInputType(InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
            } else {
                password.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
            }
            password.setSelection(password.getText().length());
        });

        if (SecurityUtils.isLoggedIn(this)) {
             showBiometricPrompt();
        }

        login.setOnClickListener(v -> {
            String emailText = email.getText().toString();
            String passText = password.getText().toString();

            if (emailText.isEmpty() || passText.isEmpty()) {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
                return;
            }

            SQLiteDatabase db = dbHelper.getReadableDatabase();
            Cursor cursor = db.rawQuery(
                    "SELECT id, role, account_number, terms_accepted FROM users WHERE email=? AND password=?",
                    new String[]{emailText, passText}
            );

            if (cursor.moveToFirst()) {
                int userId = cursor.getInt(0);
                String role = cursor.getString(1);
                String accNum = cursor.getString(2);
                int termsAccepted = cursor.getInt(3);

                updateLastVisit(userId);
                SecurityUtils.saveUserSession(this, userId, role);

                if (termsAccepted == 0 && !"admin".equals(role)) {
                    Intent intent = new Intent(this, TermsActivity.class);
                    intent.putExtra("userId", userId);
                    startActivity(intent);
                    finish();
                } else if ("admin".equals(role)) {
                    startActivity(new Intent(this, AdminDashboardActivity.class));
                    finish();
                } else if (accNum == null || accNum.isEmpty()) {
                    Intent intent = new Intent(this, SaccoVerificationActivity.class);
                    intent.putExtra("userId", userId);
                    startActivity(intent);
                    finish();
                } else {
                    navigateToDashboard(userId, role);
                }
            } else {
                Toast.makeText(this, "Invalid Email or Password", Toast.LENGTH_SHORT).show();
            }
            cursor.close();
        });

        biometricLogin.setOnClickListener(v -> {
            if (SecurityUtils.isLoggedIn(this)) {
                showBiometricPrompt();
            } else {
                Toast.makeText(this, "Please log in with password first", Toast.LENGTH_LONG).show();
            }
        });

        toRegister.setOnClickListener(v -> {
            startActivity(new Intent(this, RegisterActivity.class));
        });

        forgotPassword.setOnClickListener(v -> {
            startActivity(new Intent(this, ForgotPasswordActivity.class));
        });
    }

    private void updateLastVisit(int userId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        String currentDateTime = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date());
        cv.put("last_visit", currentDateTime);
        db.update("users", cv, "id = ?", new String[]{String.valueOf(userId)});
    }

    private void startImageSlideshow() {
        imageSwitcher = new Runnable() {
            @Override
            public void run() {
                // Fade out
                Animation fadeOut = new AlphaAnimation(1, 0.4f); // Keep some visibility
                fadeOut.setDuration(1000);
                fadeOut.setAnimationListener(new Animation.AnimationListener() {
                    @Override
                    public void onAnimationStart(Animation animation) {}

                    @Override
                    public void onAnimationEnd(Animation animation) {
                        currentImageIndex = (currentImageIndex + 1) % attractiveImages.length;
                        backgroundSlideshow.setImageResource(attractiveImages[currentImageIndex]);
                        
                        // Fade in
                        Animation fadeIn = new AlphaAnimation(0.4f, 1);
                        fadeIn.setDuration(1000);
                        backgroundSlideshow.startAnimation(fadeIn);
                    }

                    @Override
                    public void onAnimationRepeat(Animation animation) {}
                });
                backgroundSlideshow.startAnimation(fadeOut);
                
                imageHandler.postDelayed(this, 5000); // Change image every 5 seconds
            }
        };
        imageHandler.postDelayed(imageSwitcher, 5000);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (imageHandler != null && imageSwitcher != null) {
            imageHandler.removeCallbacks(imageSwitcher);
        }
    }

    private void navigateToDashboard(int userId, String role) {
        if ("admin".equals(role)) {
            startActivity(new Intent(this, AdminDashboardActivity.class));
        } else {
            Intent intent = new Intent(this, DashboardActivity.class);
            intent.putExtra("userId", userId);
            startActivity(intent);
        }
        finish();
    }

    private void showBiometricPrompt() {
        Executor executor = ContextCompat.getMainExecutor(this);
        BiometricPrompt biometricPrompt = new BiometricPrompt(LoginActivity.this,
                executor, new BiometricPrompt.AuthenticationCallback() {
            @Override
            public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                super.onAuthenticationError(errorCode, errString);
            }

            @Override
            public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                super.onAuthenticationSucceeded(result);
                int userId = SecurityUtils.getUserId(LoginActivity.this);
                String role = SecurityUtils.getUserRole(LoginActivity.this);
                updateLastVisit(userId);
                navigateToDashboard(userId, role);
            }

            @Override
            public void onAuthenticationFailed() {
                super.onAuthenticationFailed();
            }
        });

        BiometricPrompt.PromptInfo promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle("Biometric login")
                .setSubtitle("Log in using biometrics")
                .setNegativeButtonText("Use password")
                .build();

        biometricPrompt.authenticate(promptInfo);
    }
}