package com.example.smartsaccoapp.activities.database;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DBHelper extends SQLiteOpenHelper {

    public DBHelper(Context context) {
        super(context, "sacco.db", null, 18);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE saccos(id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT, code TEXT)");
        db.execSQL("CREATE TABLE users(id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT, email TEXT, phone TEXT, password TEXT, role TEXT DEFAULT 'user', account_number TEXT, sacco_id INTEGER, nin TEXT UNIQUE, terms_accepted INTEGER DEFAULT 0, is_active INTEGER DEFAULT 1, account_type TEXT DEFAULT 'Regular', profile_image BLOB, last_visit TEXT)");
        db.execSQL("CREATE TABLE savings(id INTEGER PRIMARY KEY AUTOINCREMENT, userId INTEGER, amount REAL, type TEXT, date TEXT)");
        db.execSQL("CREATE TABLE loans(id INTEGER PRIMARY KEY AUTOINCREMENT, userId INTEGER, amount REAL, purpose TEXT, status TEXT, date TEXT, interest_rate REAL, duration_months INTEGER, due_date TEXT, balance REAL, total_payable REAL)");
        db.execSQL("CREATE TABLE repayments(id INTEGER PRIMARY KEY AUTOINCREMENT, loanId INTEGER, amount REAL, date TEXT)");
        db.execSQL("CREATE TABLE notifications(id INTEGER PRIMARY KEY AUTOINCREMENT, userId INTEGER, message TEXT, isRead INTEGER DEFAULT 0, date TEXT)");
        db.execSQL("CREATE TABLE settings(key TEXT PRIMARY KEY, value TEXT)");
        db.execSQL("CREATE TABLE password_resets(id INTEGER PRIMARY KEY AUTOINCREMENT, userId INTEGER, token TEXT, status TEXT DEFAULT 'Pending', date TEXT)");
        db.execSQL("CREATE TABLE financial_literacy(id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT, content TEXT, date TEXT)");

        // Seed Requested Saccos
        db.execSQL("INSERT INTO saccos(name, code) VALUES('Rukiga SACCO', 'RUK001')");
        db.execSQL("INSERT INTO saccos(name, code) VALUES('Lyamujungu SACCO', 'LYA002')");
        db.execSQL("INSERT INTO saccos(name, code) VALUES('Tulibamwe SACCO', 'TUL003')");
        db.execSQL("INSERT INTO saccos(name, code) VALUES('Kabale Traders SACCO', 'KAB004')");
        db.execSQL("INSERT INTO saccos(name, code) VALUES('Kabale University SACCO', 'KUN005')");

        // Seed Specific Admin Accounts
        db.execSQL("INSERT INTO users(name, email, phone, password, role, terms_accepted) VALUES('AMON', 'AMON', '0700000001', 'amonizer', 'admin', 1)");
        db.execSQL("INSERT INTO users(name, email, phone, password, role, terms_accepted) VALUES('JOSEPH', 'JOSEPH', '0700000002', 'geniusjoze', 'admin', 1)");

        // Seed Default Settings
        db.execSQL("INSERT INTO settings(key, value) VALUES('interest_rate', '10')");
        db.execSQL("INSERT INTO settings(key, value) VALUES('max_loan_ratio', '3')"); // 3x savings
        db.execSQL("INSERT INTO settings(key, value) VALUES('loan_policy', 'Members must have 6 months of active savings.')");
        db.execSQL("INSERT INTO settings(key, value) VALUES('surcharge_rate', '2')"); // 2% per month overdue
        db.execSQL("INSERT INTO settings(key, value) VALUES('savings_interest_regular', '5')"); // 5% per year
        db.execSQL("INSERT INTO settings(key, value) VALUES('savings_interest_fixed', '8')"); // 8% per year
        db.execSQL("INSERT INTO settings(key, value) VALUES('min_loan_amount', '50000')");
        db.execSQL("INSERT INTO settings(key, value) VALUES('max_loan_amount', '50000000')");

        // Seed Financial Literacy
        db.execSQL("INSERT INTO financial_literacy(title, content, date) VALUES('The Power of Saving', 'Saving consistently, even small amounts, can lead to significant wealth over time due to compound interest.', '2024-01-01')");
        db.execSQL("INSERT INTO financial_literacy(title, content, date) VALUES('Understanding Loans', 'Only borrow what you can afford to repay. Understand interest rates and repayment schedules before committing.', '2024-01-02')");
        db.execSQL("INSERT INTO financial_literacy(title, content, date) VALUES('Budgeting 101', 'Create a monthly budget to track your income and expenses. This helps you stay in control of your finances.', '2024-01-03')");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 18) {
            db.execSQL("UPDATE settings SET value = '50000000' WHERE key = 'max_loan_amount'");
        }
    }
}