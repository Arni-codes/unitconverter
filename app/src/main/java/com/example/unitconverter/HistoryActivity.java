package com.example.unitconverter;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ListView;
import android.widget.SimpleCursorAdapter;
import android.widget.TextView;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import com.example.unitconverter.data.HistoryContract.HistoryEntry;
import com.example.unitconverter.data.HistoryDbHelper;
import java.text.DecimalFormat;

public class HistoryActivity extends AppCompatActivity {

    private HistoryDbHelper mDbHelper;
    private ListView historyListView;
    private SimpleCursorAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        mDbHelper = new HistoryDbHelper(this);
        historyListView = findViewById(R.id.historyListView);
        Button clearHistoryButton = findViewById(R.id.clearHistoryButton);

        clearHistoryButton.setOnClickListener(v -> showClearHistoryConfirmationDialog());

        // Set the title for the activity
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Conversion History");
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        displayHistory();
    }

    private void displayHistory() {
        SQLiteDatabase db = mDbHelper.getReadableDatabase();
        String[] projection = {
                HistoryEntry._ID,
                HistoryEntry.COLUMN_NAME_FROM_VALUE,
                HistoryEntry.COLUMN_NAME_FROM_UNIT,
                HistoryEntry.COLUMN_NAME_TO_VALUE,
                HistoryEntry.COLUMN_NAME_TO_UNIT
        };

        Cursor cursor = db.query(
                HistoryEntry.TABLE_NAME,
                projection,
                null,
                null,
                null,
                null,
                HistoryEntry._ID + " DESC" // Order by most recent
        );

        String[] columns = new String[cursor.getColumnCount()];
        int[] to = new int[cursor.getColumnCount()];

        adapter = new SimpleCursorAdapter(this,
                R.layout.list_item_history,
                cursor,
                columns,
                to,
                0);

        adapter.setViewBinder(new SimpleCursorAdapter.ViewBinder() {
            @Override
            public boolean setViewValue(View view, Cursor cursor, int columnIndex) {
                // We are only interested in binding the TextView
                if (view.getId() == R.id.history_text_view) {
                    double fromVal = cursor.getDouble(cursor.getColumnIndexOrThrow(HistoryEntry.COLUMN_NAME_FROM_VALUE));
                    String fromUnit = cursor.getString(cursor.getColumnIndexOrThrow(HistoryEntry.COLUMN_NAME_FROM_UNIT));
                    double toVal = cursor.getDouble(cursor.getColumnIndexOrThrow(HistoryEntry.COLUMN_NAME_TO_VALUE));
                    String toUnit = cursor.getString(cursor.getColumnIndexOrThrow(HistoryEntry.COLUMN_NAME_TO_UNIT));

                    DecimalFormat df = new DecimalFormat("#.##");
                    String historyText = df.format(fromVal) + " " + fromUnit + " = " + df.format(toVal) + " " + toUnit;
                    ((TextView) view).setText(historyText);

                    // Return true to indicate we've handled the binding
                    return true;
                }
                // Return false for any other view, letting the adapter handle it
                return false;
            }
        });

        historyListView.setAdapter(adapter);
    }

    private void clearHistory() {
        SQLiteDatabase db = mDbHelper.getWritableDatabase();
        db.delete(HistoryEntry.TABLE_NAME, null, null);
        displayHistory(); // Refresh the list
    }

    private void showClearHistoryConfirmationDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Clear History")
                .setMessage("Are you sure you want to delete all conversion history?")
                .setPositiveButton(android.R.string.yes, (dialog, which) -> clearHistory())
                .setNegativeButton(android.R.string.no, null)
                .setIcon(android.R.drawable.ic_dialog_alert)
                .show();
    }

    @Override
    protected void onDestroy() {
        mDbHelper.close();
        super.onDestroy();
    }
}