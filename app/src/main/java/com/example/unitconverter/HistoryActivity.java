package com.example.unitconverter;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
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
    private LinearLayout emptyView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        mDbHelper = new HistoryDbHelper(this);
        historyListView = findViewById(R.id.historyListView);
        emptyView = findViewById(R.id.empty_view);
        Button clearHistoryButton = findViewById(R.id.clearHistoryButton);

        // Set the empty view on the ListView
        historyListView.setEmptyView(emptyView);

        clearHistoryButton.setOnClickListener(v -> showClearHistoryConfirmationDialog());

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
                projection, null, null, null, null,
                HistoryEntry._ID + " DESC"
        );

        if (cursor.getCount() == 0) {
            findViewById(R.id.clearHistoryButton).setVisibility(View.GONE);
        } else {
            findViewById(R.id.clearHistoryButton).setVisibility(View.VISIBLE);
        }

        // ** THE FIX IS HERE **
        // We must tell the adapter which columns to expect, even with a ViewBinder.
        String[] fromColumns = { HistoryEntry.COLUMN_NAME_FROM_UNIT };
        int[] toViews = { R.id.history_text_view };

        adapter = new SimpleCursorAdapter(this, R.layout.list_item_history, cursor, fromColumns, toViews, 0);

        adapter.setViewBinder((view, cursor1, columnIndex) -> {
            if (view.getId() == R.id.history_text_view) {
                double fromVal = cursor1.getDouble(cursor1.getColumnIndexOrThrow(HistoryEntry.COLUMN_NAME_FROM_VALUE));
                String fromUnit = cursor1.getString(cursor1.getColumnIndexOrThrow(HistoryEntry.COLUMN_NAME_FROM_UNIT));
                double toVal = cursor1.getDouble(cursor1.getColumnIndexOrThrow(HistoryEntry.COLUMN_NAME_TO_VALUE));
                String toUnit = cursor1.getString(cursor1.getColumnIndexOrThrow(HistoryEntry.COLUMN_NAME_TO_UNIT));

                DecimalFormat df = new DecimalFormat("#.##");
                String historyText = df.format(fromVal) + " " + fromUnit + " = " + df.format(toVal) + " " + toUnit;
                ((TextView) view).setText(historyText);
                return true;
            }
            return false;
        });

        historyListView.setAdapter(adapter);
    }

    private void clearHistory() {
        SQLiteDatabase db = mDbHelper.getWritableDatabase();
        db.delete(HistoryEntry.TABLE_NAME, null, null);
        displayHistory();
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