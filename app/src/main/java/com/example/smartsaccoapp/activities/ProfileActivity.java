package com.example.smartsaccoapp.activities;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.example.smartsaccoapp.R;
import com.example.smartsaccoapp.activities.database.DBHelper;

public class ProfileActivity extends AppCompatActivity {

    ImageView profileImage;
    TextView profileName, profileRole, detailEmail, detailPhone, detailNin, detailAcc, detailType, detailLastVisit;
    Button btnClose;
    DBHelper dbHelper;
    int userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        userId = SecurityUtils.getUserId(this);
        dbHelper = new DBHelper(this);

        profileImage = findViewById(R.id.profileImage);
        profileName = findViewById(R.id.profileName);
        profileRole = findViewById(R.id.profileRole);
        detailEmail = findViewById(R.id.detailEmail);
        detailPhone = findViewById(R.id.detailPhone);
        detailNin = findViewById(R.id.detailNin);
        detailAcc = findViewById(R.id.detailAcc);
        detailType = findViewById(R.id.detailType);
        detailLastVisit = findViewById(R.id.detailLastVisit);
        btnClose = findViewById(R.id.btnClose);

        loadProfileDetails();

        btnClose.setOnClickListener(v -> finish());
    }

    private void loadProfileDetails() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM users WHERE id = ?", new String[]{String.valueOf(userId)});

        if (cursor.moveToFirst()) {
            profileName.setText(cursor.getString(cursor.getColumnIndexOrThrow("name")));
            String role = cursor.getString(cursor.getColumnIndexOrThrow("role"));
            profileRole.setText(role.substring(0, 1).toUpperCase() + role.substring(1));
            
            detailEmail.setText("Email: " + cursor.getString(cursor.getColumnIndexOrThrow("email")));
            detailPhone.setText("Phone: " + cursor.getString(cursor.getColumnIndexOrThrow("phone")));
            detailNin.setText("NIN: " + cursor.getString(cursor.getColumnIndexOrThrow("nin")));
            
            String acc = cursor.getString(cursor.getColumnIndexOrThrow("account_number"));
            detailAcc.setText("Account No: " + (acc != null ? acc : "Not Verified"));
            
            detailType.setText("Account Type: " + cursor.getString(cursor.getColumnIndexOrThrow("account_type")));
            
            String lastVisit = cursor.getString(cursor.getColumnIndexOrThrow("last_visit"));
            detailLastVisit.setText("Last Visit: " + (lastVisit != null ? lastVisit : "N/A"));

            byte[] imageBytes = cursor.getBlob(cursor.getColumnIndexOrThrow("profile_image"));
            if (imageBytes != null) {
                Bitmap bitmap = SecurityUtils.byteArrayToBitmap(imageBytes);
                profileImage.setImageBitmap(bitmap);
            }
        }
        cursor.close();
    }
}