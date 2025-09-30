package com.example.unitconverter;

import android.content.ContentValues;
import android.content.Intent;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.example.unitconverter.data.HistoryContract.HistoryEntry;
import com.example.unitconverter.data.HistoryDbHelper;
import java.text.DecimalFormat;

public class MainActivity extends AppCompatActivity {

    private Spinner categorySpinner, fromUnitSpinner, toUnitSpinner;
    private EditText valueEditText;
    private Button convertButton, viewHistoryButton;
    private TextView resultTextView;

    private HistoryDbHelper mDbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Initialize UI components
        categorySpinner = findViewById(R.id.categorySpinner);
        fromUnitSpinner = findViewById(R.id.fromUnitSpinner);
        toUnitSpinner = findViewById(R.id.toUnitSpinner);
        valueEditText = findViewById(R.id.valueEditText);
        convertButton = findViewById(R.id.convertButton);
        viewHistoryButton = findViewById(R.id.viewHistoryButton);
        resultTextView = findViewById(R.id.resultTextView);

        mDbHelper = new HistoryDbHelper(this);

        setupCategorySpinner();

        convertButton.setOnClickListener(v -> performConversion());

        viewHistoryButton.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, HistoryActivity.class);
            startActivity(intent);
        });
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
        int unitArrayResourceId;
        switch (categoryPosition) {
            case 0: // Length
                unitArrayResourceId = R.array.units_length;
                break;
            case 1: // Weight
                unitArrayResourceId = R.array.units_weight;
                break;
            case 2: // Temperature
                unitArrayResourceId = R.array.units_temperature;
                break;
            case 3: // Area
                unitArrayResourceId = R.array.units_area;
                break;
            case 4: // Speed
                unitArrayResourceId = R.array.units_speed;
                break;
            default:
                unitArrayResourceId = R.array.units_length; // Default case
        }

        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(this,
                unitArrayResourceId, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        fromUnitSpinner.setAdapter(adapter);
        toUnitSpinner.setAdapter(adapter);
    }

    private void performConversion() {
        String valueString = valueEditText.getText().toString();
        if (valueString.isEmpty()) {
            Toast.makeText(this, "Please enter a value to convert", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            double value = Double.parseDouble(valueString);
            String fromUnit = fromUnitSpinner.getSelectedItem().toString();
            String toUnit = toUnitSpinner.getSelectedItem().toString();
            String category = categorySpinner.getSelectedItem().toString();

            double result = convert(value, fromUnit, toUnit, category);

            DecimalFormat df = new DecimalFormat("#.####");
            resultTextView.setText(df.format(result));

            saveConversion(value, fromUnit, result, toUnit);

        } catch (NumberFormatException e) {
            Toast.makeText(this, "Invalid number format", Toast.LENGTH_SHORT).show();
        }
    }

    private double convert(double value, String fromUnit, String toUnit, String category) {
        if (fromUnit.equals(toUnit)) {
            return value;
        }

        // Handle temperature separately due to non-linear conversion
        if (category.equals("Temperature")) {
            return convertTemperature(value, fromUnit, toUnit);
        }

        // For other units, use a factor-based conversion
        double fromFactor = getConversionFactor(fromUnit, category);
        double toFactor = getConversionFactor(toUnit, category);

        // Convert 'fromUnit' to the base unit, then convert from base unit to 'toUnit'
        double valueInBaseUnit = value * fromFactor;
        return valueInBaseUnit / toFactor;
    }

    private double convertTemperature(double value, String from, String to) {
        // Convert input to Celsius first, as it's a good base
        double valueInCelsius;
        if (from.equals("Celsius")) {
            valueInCelsius = value;
        } else if (from.equals("Fahrenheit")) {
            valueInCelsius = (value - 32) * 5 / 9;
        } else { // Kelvin
            valueInCelsius = value - 273.15;
        }

        // Now convert from Celsius to the target unit
        if (to.equals("Celsius")) {
            return valueInCelsius;
        } else if (to.equals("Fahrenheit")) {
            return (valueInCelsius * 9 / 5) + 32;
        } else { // Kelvin
            return valueInCelsius + 273.15;
        }
    }

    private double getConversionFactor(String unit, String category) {
        switch (category) {
            case "Length":
                if (unit.equals("Meters")) return 1.0;
                if (unit.equals("Centimeters")) return 0.01;
                if (unit.equals("Kilometers")) return 1000.0;
                if (unit.equals("Miles")) return 1609.34;
                if (unit.equals("Feet")) return 0.3048;
                if (unit.equals("Inches")) return 0.0254;
                break;
            case "Weight":
                if (unit.equals("Grams")) return 1.0;
                if (unit.equals("Kilograms")) return 1000.0;
                if (unit.equals("Pounds")) return 453.592;
                if (unit.equals("Ounces")) return 28.3495;
                break;
            case "Area":
                if (unit.equals("Square Meters")) return 1.0;
                if (unit.equals("Square Kilometers")) return 1_000_000.0;
                if (unit.equals("Square Miles")) return 2_590_000.0;
                if (unit.equals("Acres")) return 4046.86;
                break;
            case "Speed":
                if (unit.equals("Meters/second")) return 1.0;
                if (unit.equals("Kilometers/hour")) return 0.277778;
                if (unit.equals("Miles/hour")) return 0.44704;
                break;
        }
        return 1.0; // Default factor
    }

    private void saveConversion(double fromValue, String fromUnit, double toValue, String toUnit) {
        SQLiteDatabase db = mDbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(HistoryEntry.COLUMN_NAME_FROM_VALUE, fromValue);
        values.put(HistoryEntry.COLUMN_NAME_FROM_UNIT, fromUnit);
        values.put(HistoryEntry.COLUMN_NAME_TO_VALUE, toValue);
        values.put(HistoryEntry.COLUMN_NAME_TO_UNIT, toUnit);

        db.insert(HistoryEntry.TABLE_NAME, null, values);
    }

    @Override
    protected void onDestroy() {
        mDbHelper.close();
        super.onDestroy();
    }
}