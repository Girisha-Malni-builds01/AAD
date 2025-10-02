package com.example.aad;

import androidx.appcompat.app.AppCompatActivity;
import android.os.Bundle;
import android.widget.*;
import android.database.sqlite.*;
import android.content.*;
import android.database.*;
import java.text.SimpleDateFormat;
import java.util.*;
import android.view.View;


public class MainActivity extends AppCompatActivity {

    EditText etName, etContact, etAccount, etPayroll, etSearch;
    Button btnAdd, btnSort;
    TableLayout tableCustomers;
    TextView tvTotal;
    ProgressBar progressPayroll;
    LinearLayout chartContainer;
    DBHelper db;

    ArrayList<Customer> currentList; // for filtering/sorting

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        etName = findViewById(R.id.etName);
        etContact = findViewById(R.id.etContact);
        etAccount = findViewById(R.id.etAccount);
        etPayroll = findViewById(R.id.etPayroll);
        etSearch = findViewById(R.id.etSearch);
        btnAdd = findViewById(R.id.btnAdd);
        btnSort = findViewById(R.id.btnSort);
        tableCustomers = findViewById(R.id.tableCustomers);
        tvTotal = findViewById(R.id.tvTotal);
        progressPayroll = findViewById(R.id.progressPayroll);
        chartContainer = findViewById(R.id.chartContainer);

        db = new DBHelper(this);

        btnAdd.setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            String contact = etContact.getText().toString().trim();
            String account = etAccount.getText().toString().trim();
            String payroll = etPayroll.getText().toString().trim();

            if (name.isEmpty() || contact.isEmpty() || account.isEmpty() || payroll.isEmpty()) {
                Toast.makeText(this, "Enter all fields", Toast.LENGTH_SHORT).show();
                return;
            }

            String createdOn = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
            db.insertCustomer(name, contact, account, createdOn, payroll);
            clearFields();
            loadCustomers();
        });

        btnSort.setOnClickListener(v -> {
            Collections.sort(currentList, (a, b) -> {
                try {
                    return Double.compare(Double.parseDouble(b.payroll), Double.parseDouble(a.payroll));
                } catch (Exception e) { return 0; }
            });
            displayCustomers(currentList);
        });

        etSearch.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterCustomers(s.toString());
            }
            @Override public void afterTextChanged(android.text.Editable s) {}
        });

        loadCustomers();
    }

    void clearFields() {
        etName.setText(""); etContact.setText(""); etAccount.setText(""); etPayroll.setText("");
    }

    void loadCustomers() {
        currentList = db.getAllCustomers();
        displayCustomers(currentList);
    }

    void filterCustomers(String query) {
        ArrayList<Customer> filtered = new ArrayList<>();
        for (Customer c : currentList) {
            if (c.name.toLowerCase().contains(query.toLowerCase())) {
                filtered.add(c);
            }
        }
        displayCustomers(filtered);
    }

    void displayCustomers(ArrayList<Customer> list) {
        tableCustomers.removeAllViews();
        chartContainer.removeAllViews();
        double totalPayroll = 0;

        // Header
        TableRow header = new TableRow(this);
        String[] headers = {"Name", "Contact", "Account", "Created", "Payroll", "Delete"};
        for (String h : headers) {
            TextView tv = new TextView(this);
            tv.setText(h); tv.setPadding(8, 8, 8, 8);
            header.addView(tv);
        }
        tableCustomers.addView(header);

        double maxPayroll = 1;
        for (Customer c : list) {
            try { maxPayroll = Math.max(maxPayroll, Double.parseDouble(c.payroll)); }
            catch (Exception ignored) {}
        }

        for (Customer c : list) {
            TableRow row = new TableRow(this);
            row.addView(makeText(c.name));
            row.addView(makeText(c.contact));
            row.addView(makeText(c.account));
            row.addView(makeText(c.createdon));
            row.addView(makeText("₹" + c.payroll));

            Button btnDel = new Button(this);
            btnDel.setText("X");
            btnDel.setOnClickListener(v -> {
                db.deleteCustomer(c.id);
                loadCustomers();
            });
            row.addView(btnDel);
            tableCustomers.addView(row);

            try {
                double val = Double.parseDouble(c.payroll);
                totalPayroll += val;
                addBar(c.name, (float) (val / maxPayroll));
            } catch (Exception ignored) {}
        }

        tvTotal.setText("Total Payroll: ₹" + totalPayroll);
        progressPayroll.setProgress((int) Math.min(100, totalPayroll / 1000 * 10));
    }

    void addBar(String label, float ratio) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(4, 4, 4, 4);

        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setWidth(200);

        View bar = new View(this);
        bar.setBackgroundColor(0xFF3F51B5); // blue
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, 40, ratio);
        bar.setLayoutParams(lp);

        row.addView(tv);
        row.addView(bar);

        chartContainer.addView(row);
    }

    TextView makeText(String s) {
        TextView tv = new TextView(this);
        tv.setText(s); tv.setPadding(6, 6, 6, 6);
        return tv;
    }

    // -------- DB + Model ----------
    static class Customer {
        int id;
        String name, contact, account, createdon, payroll;
        Customer(int i, String n, String c, String a, String cr, String p) {
            id=i; name=n; contact=c; account=a; createdon=cr; payroll=p;
        }
    }

    static class DBHelper extends SQLiteOpenHelper {
        static final String DBNAME = "simplecrm.db";
        static final String TABLE = "customers";
        public DBHelper(Context ctx) { super(ctx, DBNAME, null, 1); }
        @Override public void onCreate(SQLiteDatabase db) {
            db.execSQL("CREATE TABLE " + TABLE +
                    " (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT, contact TEXT, account TEXT, createdon TEXT, payroll TEXT)");
        }
        @Override public void onUpgrade(SQLiteDatabase db, int oldV, int newV) {
            db.execSQL("DROP TABLE IF EXISTS " + TABLE); onCreate(db);
        }
        void insertCustomer(String n, String c, String a, String cr, String p) {
            SQLiteDatabase db = getWritableDatabase();
            ContentValues cv = new ContentValues();
            cv.put("name", n); cv.put("contact", c); cv.put("account", a); cv.put("createdon", cr); cv.put("payroll", p);
            db.insert(TABLE, null, cv);
        }
        void deleteCustomer(int id) {
            SQLiteDatabase db = getWritableDatabase();
            db.delete(TABLE, "id=?", new String[]{String.valueOf(id)});
        }
        ArrayList<Customer> getAllCustomers() {
            ArrayList<Customer> list = new ArrayList<>();
            SQLiteDatabase db = getReadableDatabase();
            Cursor cur = db.rawQuery("SELECT * FROM " + TABLE, null);
            while (cur.moveToNext()) {
                list.add(new Customer(cur.getInt(0),cur.getString(1),cur.getString(2),
                        cur.getString(3),cur.getString(4),cur.getString(5)));
            }
            cur.close(); return list;
        }
    }
}
