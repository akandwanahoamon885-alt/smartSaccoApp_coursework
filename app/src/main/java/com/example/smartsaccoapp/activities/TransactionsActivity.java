package com.example.smartsaccoapp.activities;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.example.smartsaccoapp.R;
import com.example.smartsaccoapp.activities.database.DBHelper;
import java.util.ArrayList;
import java.util.Locale;

public class TransactionsActivity extends AppCompatActivity {

    ListView transactionsList;
    EditText searchTransaction;
    DBHelper dbHelper;
    ArrayList<String> transactionsData;
    ArrayAdapter<String> adapter;
    int userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_transactions);

        userId = getIntent().getIntExtra("userId", -1);
        transactionsList = findViewById(R.id.transactionsList);
        searchTransaction = findViewById(R.id.searchTransaction);
        dbHelper = new DBHelper(this);
        transactionsData = new ArrayList<>();

        loadTransactions("");

        searchTransaction.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                loadTransactions(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void loadTransactions(String query) {
        transactionsData.clear();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        
        String sql = "SELECT type, amount, date FROM savings WHERE userId = ?";
        ArrayList<String> args = new ArrayList<>();
        args.add(String.valueOf(userId));
        
        if (query != null && !query.isEmpty()) {
            sql += " AND (type LIKE ? OR date LIKE ? OR CAST(amount AS TEXT) LIKE ?)";
            String q = "%" + query + "%";
            args.add(q);
            args.add(q);
            args.add(q);
        }
        
        sql += " ORDER BY id DESC";
        
        Cursor cursor = db.rawQuery(sql, args.toArray(new String[0]));

        while (cursor.moveToNext()) {
            String type = cursor.getString(0);
            double amount = cursor.getDouble(1);
            String date = cursor.getString(2);
            
            String sign = amount > 0 ? "+" : "";
            String info = String.format(Locale.getDefault(), "%s\n%sUGX %,.0f\n%s", 
                    type, sign, amount, date);
            transactionsData.add(info);
        }
        cursor.close();

        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, transactionsData);
        transactionsList.setAdapter(adapter);
    }
}