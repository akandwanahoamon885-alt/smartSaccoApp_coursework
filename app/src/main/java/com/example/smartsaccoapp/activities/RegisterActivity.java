package com.example.smartsaccoapp.activities;

import android.content.ContentValues;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.text.InputType;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.example.smartsaccoapp.R;
import com.example.smartsaccoapp.activities.database.DBHelper;
import java.util.regex.Pattern;

public class RegisterActivity extends AppCompatActivity {

    EditText name, email, phone, password, confirmPassword, nin;
    Button register;
    TextView toLogin;
    CheckBox showPassword;
    DBHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        dbHelper = new DBHelper(this);

        name = findViewById(R.id.name);
        email = findViewById(R.id.email);
        phone = findViewById(R.id.phone);
        nin = findViewById(R.id.nin);
        password = findViewById(R.id.password);
        confirmPassword = findViewById(R.id.confirmPassword);
        showPassword = findViewById(R.id.showPassword);
        register = findViewById(R.id.register);
        toLogin = findViewById(R.id.toLogin);

        showPassword.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                password.setInputType(InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
                confirmPassword.setInputType(InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
            } else {
                password.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
                confirmPassword.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
            }
            password.setSelection(password.getText().length());
            confirmPassword.setSelection(confirmPassword.getText().length());
        });

        register.setOnClickListener(v -> {
            String nameText = name.getText().toString().trim();
            String emailText = email.getText().toString().trim();
            String phoneText = phone.getText().toString().trim();
            String ninText = nin.getText().toString().trim().toUpperCase();
            String passText = password.getText().toString().trim();
            String confirmPass = confirmPassword.getText().toString().trim();

            if (nameText.isEmpty() || emailText.isEmpty() || phoneText.isEmpty() || ninText.isEmpty() || passText.isEmpty()) {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
                return;
            }

            if (!isValidNin(ninText)) {
                Toast.makeText(this, "Invalid NIN! Must be 14 characters starting with CM or CF (e.g., CM123456789012)", Toast.LENGTH_LONG).show();
                return;
            }

            if (!isValidPassword(passText)) {
                Toast.makeText(this, "Weak Password! Must be 8+ chars with letters, digits, and special characters", Toast.LENGTH_LONG).show();
                return;
            }

            if (!passText.equals(confirmPass)) {
                Toast.makeText(this, "Passwords do not match! Try again.", Toast.LENGTH_SHORT).show();
                return;
            }

            if (isNinExists(ninText)) {
                Toast.makeText(this, "This NIN is already registered! Use another or login.", Toast.LENGTH_LONG).show();
                return;
            }

            SQLiteDatabase db = dbHelper.getWritableDatabase();
            ContentValues values = new ContentValues();
            values.put("name", nameText);
            values.put("email", emailText);
            values.put("phone", phoneText);
            values.put("nin", ninText);
            values.put("password", passText);
            values.put("role", "user");
            values.put("terms_accepted", 0);

            long id = db.insert("users", null, values);

            if (id != -1) {
                Toast.makeText(this, "Registration Successful!", Toast.LENGTH_SHORT).show();
                startActivity(new Intent(this, LoginActivity.class));
                finish();
            } else {
                Toast.makeText(this, "Registration Failed! Please try again.", Toast.LENGTH_SHORT).show();
            }
        });

        toLogin.setOnClickListener(v -> {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
        });
    }

    private boolean isValidNin(String nin) {
        return nin.matches("^(CM|CF)[A-Z0-9]{12}$");
    }

    private boolean isValidPassword(String password) {
        Pattern pattern = Pattern.compile("^(?=.*[0-9])(?=.*[a-zA-Z])(?=.*[@#$%^&+=!])(?=\\S+$).{8,}$");
        return pattern.matcher(password).matches();
    }

    private boolean isNinExists(String nin) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT id FROM users WHERE nin = ?", new String[]{nin});
        boolean exists = cursor.getCount() > 0;
        cursor.close();
        return exists;
    }
}