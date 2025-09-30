package com.example.unitconverter;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.SimpleCursorAdapter;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.example.unitconverter.data.HistoryContract.HistoryEntry;
import com.example.unitconverter.data.HistoryDbHelper;
import java.text.DecimalFormat;
import java.util.HashMap;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    private Spinner categorySpinner, fromUnitSpinner, toUnitSpinner;
    private EditText valueEditText;
    private TextView resultTextView;
    private ListView historyListView;
    private HistoryDbHelper mDbHelper;
    private Map<String, Double> conversionRates = new HashMap<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        mDbHelper = new HistoryDbHelper(this);
        initializeUI();
        setupCategorySpinner();
        setupConvertButton();
        populateConversionRates();
        displayHistory();
    }

    private void initializeUI() {
        categorySpinner = findViewById(R.id.categorySpinner);
        fromUnitSpinner = findViewById(R.id.fromUnitSpinner);
        toUnitSpinner = findViewById(R.id.toUnitSpinner);
        valueEditText = findViewById(R.id.valueEditText);
        Button convertButton = findViewById(R.id.convertButton);
        resultTextView = findViewById(R.id.resultTextView);
        historyListView = findViewById(R.id.historyListView);
    }

    private void setupCategorySpinner() {
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(this,
                R.array.conversion_categories, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        categorySpinner.setAdapter(adapter);

        categorySpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                updateUnitSpinners(position);
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    private void updateUnitSpinners(int categoryPosition) {
        int unitArrayResourceId = 0;
        switch (categoryPosition) {
            case 0: unitArrayResourceId = R.array.length_units; break;
            case 1: unitArrayResourceId = R.array.weight_units; break;
            case 2: unitArrayResourceId = R.array.temperature_units; break;
            case 3: unitArrayResourceId = R.array.area_units; break;
            case 4: unitArrayResourceId = R.array.speed_units; break;
        }

        if (unitArrayResourceId != 0) {
            ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(this,
                    unitArrayResourceId, android.R.layout.simple_spinner_item);
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            fromUnitSpinner.setAdapter(adapter);
            toUnitSpinner.setAdapter(adapter);
        }
    }

    private void setupConvertButton() {
        findViewById(R.id.convertButton).setOnClickListener(v -> performConversion());
    }

    private void performConversion() {
        String valueString = valueEditText.getText().toString().trim();
        if (valueString.isEmpty()) {
            Toast.makeText(this, "Please enter a value", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            double inputValue = Double.parseDouble(valueString);
            String fromUnit = fromUnitSpinner.getSelectedItem().toString();
            String toUnit = toUnitSpinner.getSelectedItem().toString();
            String category = categorySpinner.getSelectedItem().toString();
            double result;

            if (category.equals("Temperature")) {
                result = convertTemperature(inputValue, fromUnit, toUnit);
            } else {
                double fromValueInBase = inputValue * conversionRates.get(fromUnit);
                result = fromValueInBase / conversionRates.get(toUnit);
            }

            DecimalFormat df = new DecimalFormat("#.####");
            String resultString = df.format(result);
            resultTextView.setText(resultString);

            saveConversionToHistory(valueString, fromUnit, resultString, toUnit);
            displayHistory();
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Invalid number format", Toast.LENGTH_SHORT).show();
        }
    }

    private void populateConversionRates() {
        // Length (base: Meter)
        conversionRates.put("Meters", 1.0);
        conversionRates.put("Kilometers", 1000.0);
        conversionRates.put("Feet", 0.3048);
        conversionRates.put("Inches", 0.0254);
        conversionRates.put("Miles", 1609.34);
        // Weight (base: Kilogram)
        conversionRates.put("Kilograms", 1.0);
        conversionRates.put("Grams", 0.001);
        conversionRates.put("Pounds", 0.453592);
        conversionRates.put("Ounces", 0.0283495);
        // Area (base: Square Meter)
        conversionRates.put("Square Meters", 1.0);
        conversionRates.put("Square Kilometers", 1_000_000.0);
        conversionRates.put("Square Feet", 0.092903);
        conversionRates.put("Acres", 4046.86);
        // Speed (base: Meters per second)
        conversionRates.put("Meters per second", 1.0);
        conversionRates.put("Kilometers per hour", 0.277778);
        conversionRates.put("Miles per hour", 0.44704);
        conversionRates.put("Knots", 0.514444);
    }

    private double convertTemperature(double value, String fromUnit, String toUnit) {
        if (fromUnit.equals(toUnit)) return value;
        double valueInCelsius = value;
        if (fromUnit.equals("Fahrenheit")) valueInCelsius = (value - 32) * 5.0 / 9.0;
        else if (fromUnit.equals("Kelvin")) valueInCelsius = value - 273.15;

        if (toUnit.equals("Fahrenheit")) return (valueInCelsius * 9.0 / 5.0) + 32;
        if (toUnit.equals("Kelvin")) return valueInCelsius + 273.15;
        return valueInCelsius; // To Celsius
    }

    private void saveConversionToHistory(String fromVal, String fromUnit, String toVal, String toUnit) {
        SQLiteDatabase db = mDbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(HistoryEntry.COLUMN_NAME_FROM_VALUE, fromVal);
        values.put(HistoryEntry.COLUMN_NAME_FROM_UNIT, fromUnit);
        values.put(HistoryEntry.COLUMN_NAME_TO_VALUE, toVal);
        values.put(HistoryEntry.COLUMN_NAME_TO_UNIT, toUnit);
        db.insert(HistoryEntry.TABLE_NAME, null, values);
    }

    private void displayHistory() {
        SQLiteDatabase db = mDbHelper.getReadableDatabase();
        String[] projection = {
                HistoryEntry._ID, HistoryEntry.COLUMN_NAME_FROM_VALUE, HistoryEntry.COLUMN_NAME_FROM_UNIT,
                HistoryEntry.COLUMN_NAME_TO_VALUE, HistoryEntry.COLUMN_NAME_TO_UNIT
        };
        Cursor cursor = db.query(HistoryEntry.TABLE_NAME, projection, null, null, null, null, HistoryEntry._ID + " DESC");
        String[] columns = {
                HistoryEntry.COLUMN_NAME_FROM_VALUE, HistoryEntry.COLUMN_NAME_FROM_UNIT,
                HistoryEntry.COLUMN_NAME_TO_VALUE, HistoryEntry.COLUMN_NAME_TO_UNIT
        };
        int[] to = {
                R.id.fromValueTextView, R.id.fromUnitTextView, R.id.toValueTextView, R.id.toUnitTextView
        };
        SimpleCursorAdapter adapter = new SimpleCursorAdapter(this, R.layout.list_item_history, cursor, columns, to, 0);
        historyListView.setAdapter(adapter);
    }

    @Override
    protected void onDestroy() {
        mDbHelper.close();
        super.onDestroy();
    }
}