package com.example.smartsaccoapp.activities;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.*;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import com.example.smartsaccoapp.R;
import com.example.smartsaccoapp.activities.database.DBHelper;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import java.util.ArrayList;
import java.util.Locale;
import java.util.regex.Pattern;

public class ManageMembersActivity extends AppCompatActivity {

    ListView membersList;
    EditText searchMember;
    FloatingActionButton btnAddMember;
    DBHelper dbHelper;
    ArrayList<String> membersData;
    ArrayList<Integer> userIds;
    ArrayAdapter<String> adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_manage_members);

        membersList = findViewById(R.id.membersList);
        searchMember = findViewById(R.id.searchMember);
        btnAddMember = findViewById(R.id.btnAddMember);
        dbHelper = new DBHelper(this);
        membersData = new ArrayList<>();
        userIds = new ArrayList<>();

        loadMembers("");

        searchMember.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                loadMembers(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        membersList.setOnItemClickListener((parent, view, position, id) -> {
            int userId = userIds.get(position);
            showMemberOptions(userId, position);
        });

        btnAddMember.setOnClickListener(v -> showAddMemberDialog());
    }

    private void loadMembers(String query) {
        membersData.clear();
        userIds.clear();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        
        String sql = "SELECT id, name, email, phone, nin, account_number, is_active, last_visit FROM users WHERE role = 'user'";
        String[] args = null;
        
        if (query != null && !query.isEmpty()) {
            sql += " AND (name LIKE ? OR email LIKE ? OR phone LIKE ? OR nin LIKE ?)";
            String q = "%" + query + "%";
            args = new String[]{q, q, q, q};
        }
        
        Cursor cursor = db.rawQuery(sql, args);

        while (cursor.moveToNext()) {
            int id = cursor.getInt(0);
            String name = cursor.getString(1);
            String email = cursor.getString(2);
            String phone = cursor.getString(3);
            String nin = cursor.getString(4);
            String acc = cursor.getString(5);
            int isActive = cursor.getInt(6);
            String lastVisit = cursor.getString(7);
            
            userIds.add(id);
            String statusStr = (isActive == 1) ? "Active" : "Deactivated";
            String visitStr = (lastVisit != null) ? lastVisit : "Never";
            
            String info = String.format("%s (%s)\nNIN: %s\nEmail: %s\nAcc: %s\nLast Visit: %s", 
                    name, statusStr, 
                    (nin != null ? nin : "N/A"),
                    email, 
                    (acc != null ? acc : "Pending"),
                    visitStr);
            
            membersData.add(info);
        }
        cursor.close();

        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, membersData);
        membersList.setAdapter(adapter);
    }

    private void showMemberOptions(int userId, int position) {
        String[] options = {"View Profile", "Edit Member", "Activate/Deactivate", "Credit Status", "Delete Member"};
        new AlertDialog.Builder(this)
                .setTitle("Member Options")
                .setItems(options, (dialog, which) -> {
                    switch (which) {
                        case 0: viewProfile(userId); break;
                        case 1: showEditMemberDialog(userId); break;
                        case 2: toggleMemberStatus(userId); break;
                        case 3: showCreditStatus(userId, membersData.get(position).split(" ")[0]); break;
                        case 4: confirmDeleteMember(userId); break;
                    }
                })
                .show();
    }

    private void viewProfile(int userId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM users WHERE id = ?", new String[]{String.valueOf(userId)});
        if (cursor.moveToFirst()) {
            String profile = "Name: " + cursor.getString(cursor.getColumnIndexOrThrow("name")) +
                    "\nEmail: " + cursor.getString(cursor.getColumnIndexOrThrow("email")) +
                    "\nPhone: " + cursor.getString(cursor.getColumnIndexOrThrow("phone")) +
                    "\nNIN: " + cursor.getString(cursor.getColumnIndexOrThrow("nin")) +
                    "\nAccount: " + cursor.getString(cursor.getColumnIndexOrThrow("account_number")) +
                    "\nType: " + cursor.getString(cursor.getColumnIndexOrThrow("account_type")) +
                    "\nStatus: " + (cursor.getInt(cursor.getColumnIndexOrThrow("is_active")) == 1 ? "Active" : "Deactivated") +
                    "\nLast Visit: " + (cursor.getString(cursor.getColumnIndexOrThrow("last_visit")) != null ? cursor.getString(cursor.getColumnIndexOrThrow("last_visit")) : "Never");

            new AlertDialog.Builder(this)
                    .setTitle("Member Profile")
                    .setMessage(profile)
                    .setPositiveButton("Close", null)
                    .show();
        }
        cursor.close();
    }

    private void showAddMemberDialog() {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_add_edit_member, null);
        EditText etName = view.findViewById(R.id.etName);
        EditText etEmail = view.findViewById(R.id.etEmail);
        EditText etPhone = view.findViewById(R.id.etPhone);
        EditText etNin = view.findViewById(R.id.etNin);
        EditText etPassword = view.findViewById(R.id.etPassword);
        Spinner spType = view.findViewById(R.id.spAccountType);

        new AlertDialog.Builder(this)
                .setTitle("Add New Member")
                .setView(view)
                .setPositiveButton("Add", (dialog, which) -> {
                    String name = etName.getText().toString().trim();
                    String email = etEmail.getText().toString().trim();
                    String phone = etPhone.getText().toString().trim();
                    String nin = etNin.getText().toString().trim().toUpperCase();
                    String pass = etPassword.getText().toString().trim();
                    String type = spType.getSelectedItem().toString();

                    if (name.isEmpty() || email.isEmpty() || pass.isEmpty() || nin.isEmpty()) {
                        Toast.makeText(this, "Fill required fields including NIN", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    if (!isValidNin(nin)) {
                        Toast.makeText(this, "Invalid NIN! Must be 14 chars starting with CM/CF", Toast.LENGTH_LONG).show();
                        return;
                    }

                    if (!isValidPassword(pass)) {
                        Toast.makeText(this, "Weak Password! Use 8+ chars with special char, letter, and digit", Toast.LENGTH_LONG).show();
                        return;
                    }

                    SQLiteDatabase db = dbHelper.getWritableDatabase();
                    ContentValues cv = new ContentValues();
                    cv.put("name", name);
                    cv.put("email", email);
                    cv.put("phone", phone);
                    cv.put("nin", nin);
                    cv.put("password", pass);
                    cv.put("account_type", type);
                    cv.put("role", "user");
                    cv.put("is_active", 1);
                    
                    long result = db.insert("users", null, cv);
                    if (result == -1) {
                        Toast.makeText(this, "Failed to add member (NIN may already exist)", Toast.LENGTH_SHORT).show();
                    } else {
                        loadMembers(searchMember.getText().toString());
                        Toast.makeText(this, "Member added", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showEditMemberDialog(int userId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM users WHERE id = ?", new String[]{String.valueOf(userId)});
        if (cursor.moveToFirst()) {
            View view = LayoutInflater.from(this).inflate(R.layout.dialog_add_edit_member, null);
            EditText etName = view.findViewById(R.id.etName);
            EditText etEmail = view.findViewById(R.id.etEmail);
            EditText etPhone = view.findViewById(R.id.etPhone);
            EditText etNin = view.findViewById(R.id.etNin);
            EditText etPassword = view.findViewById(R.id.etPassword);
            Spinner spType = view.findViewById(R.id.spAccountType);

            etName.setText(cursor.getString(cursor.getColumnIndexOrThrow("name")));
            etEmail.setText(cursor.getString(cursor.getColumnIndexOrThrow("email")));
            etPhone.setText(cursor.getString(cursor.getColumnIndexOrThrow("phone")));
            etNin.setText(cursor.getString(cursor.getColumnIndexOrThrow("nin")));
            etPassword.setText(cursor.getString(cursor.getColumnIndexOrThrow("password")));
            
            String currentType = cursor.getString(cursor.getColumnIndexOrThrow("account_type"));
            if ("Fixed".equals(currentType)) spType.setSelection(1);

            new AlertDialog.Builder(this)
                    .setTitle("Edit Member")
                    .setView(view)
                    .setPositiveButton("Update", (dialog, which) -> {
                        String pass = etPassword.getText().toString().trim();
                        String nin = etNin.getText().toString().trim().toUpperCase();

                        if (!isValidNin(nin)) {
                            Toast.makeText(this, "Invalid NIN!", Toast.LENGTH_SHORT).show();
                            return;
                        }

                        if (!isValidPassword(pass)) {
                             Toast.makeText(this, "Weak Password!", Toast.LENGTH_LONG).show();
                             return;
                        }

                        ContentValues cv = new ContentValues();
                        cv.put("name", etName.getText().toString());
                        cv.put("email", etEmail.getText().toString());
                        cv.put("phone", etPhone.getText().toString());
                        cv.put("nin", nin);
                        cv.put("password", pass);
                        cv.put("account_type", spType.getSelectedItem().toString());
                        
                        try {
                            db.update("users", cv, "id = ?", new String[]{String.valueOf(userId)});
                            loadMembers(searchMember.getText().toString());
                            Toast.makeText(this, "Member updated", Toast.LENGTH_SHORT).show();
                        } catch (Exception e) {
                            Toast.makeText(this, "Update failed (Duplicate NIN?)", Toast.LENGTH_SHORT).show();
                        }
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        }
        cursor.close();
    }

    private boolean isValidNin(String nin) {
        return nin.matches("^(CM|CF)[A-Z0-9]{12}$");
    }

    private boolean isValidPassword(String password) {
        Pattern pattern = Pattern.compile("^(?=.*[0-9])(?=.*[a-zA-Z])(?=.*[@#$%^&+=!])(?=\\S+$).{8,}$");
        return pattern.matcher(password).matches();
    }

    private void toggleMemberStatus(int userId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.execSQL("UPDATE users SET is_active = 1 - is_active WHERE id = ?", new Object[]{userId});
        loadMembers(searchMember.getText().toString());
        Toast.makeText(this, "Status toggled", Toast.LENGTH_SHORT).show();
    }

    private void confirmDeleteMember(int userId) {
        new AlertDialog.Builder(this)
                .setTitle("Delete Member")
                .setMessage("Are you sure you want to delete this member? All their records will be lost.")
                .setPositiveButton("Delete", (dialog, which) -> {
                    SQLiteDatabase db = dbHelper.getWritableDatabase();
                    db.delete("users", "id = ?", new String[]{String.valueOf(userId)});
                    loadMembers(searchMember.getText().toString());
                    Toast.makeText(this, "Member deleted", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showCreditStatus(int userId, String name) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        
        double totalSavings = 0;
        Cursor savingsCursor = db.rawQuery("SELECT SUM(amount) FROM savings WHERE userId = ?", new String[]{String.valueOf(userId)});
        if (savingsCursor.moveToFirst()) totalSavings = savingsCursor.getDouble(0);
        savingsCursor.close();

        double totalLoans = 0;
        Cursor loansCursor = db.rawQuery("SELECT SUM(amount) FROM loans WHERE userId = ? AND status = 'Approved'", new String[]{String.valueOf(userId)});
        if (loansCursor.moveToFirst()) totalLoans = loansCursor.getDouble(0);
        loansCursor.close();

        double netBalance = totalSavings - totalLoans;
        String status = netBalance >= 0 ? "Good" : "At Risk";
        
        String report = String.format(Locale.getDefault(),
                "Member: %s\n\n" +
                "Total Savings: UGX %,.0f\n" +
                "Outstanding Loans: UGX %,.0f\n" +
                "Net Liquidity: UGX %,.0f\n\n" +
                "Credit Status: %s",
                name, totalSavings, totalLoans, netBalance, status);

        new AlertDialog.Builder(this)
                .setTitle("Credit Status Report")
                .setMessage(report)
                .setPositiveButton("Close", null)
                .show();
    }
}