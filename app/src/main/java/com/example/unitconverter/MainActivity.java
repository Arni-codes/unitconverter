package com.example.unitconverter;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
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
    private ImageButton swapButton, copyButton, clearInputButton;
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
        swapButton = findViewById(R.id.swapButton);
        copyButton = findViewById(R.id.copyButton);
        clearInputButton = findViewById(R.id.clearInputButton);

        mDbHelper = new HistoryDbHelper(this);

        setupCategorySpinner();
        setupActionButtons();
        setupInputWatcher();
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

    private void setupActionButtons() {
        convertButton.setOnClickListener(v -> performConversion());

        viewHistoryButton.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, HistoryActivity.class);
            startActivity(intent);
        });

        swapButton.setOnClickListener(v -> {
            int fromPosition = fromUnitSpinner.getSelectedItemPosition();
            int toPosition = toUnitSpinner.getSelectedItemPosition();
            fromUnitSpinner.setSelection(toPosition);
            toUnitSpinner.setSelection(fromPosition);
        });

        copyButton.setOnClickListener(v -> {
            String result = resultTextView.getText().toString();
            if (!result.isEmpty() && !result.equals("Result")) {
                ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                ClipData clip = ClipData.newPlainText("conversion_result", result);
                clipboard.setPrimaryClip(clip);
                Toast.makeText(this, "Result copied to clipboard!", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Nothing to copy", Toast.LENGTH_SHORT).show();
            }
        });

        clearInputButton.setOnClickListener(v -> valueEditText.setText(""));
    }

    private void setupInputWatcher() {
        valueEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (s.length() > 0) {
                    clearInputButton.setVisibility(View.VISIBLE);
                } else {
                    clearInputButton.setVisibility(View.GONE);
                }
            }
            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void updateUnitSpinners(int categoryPosition) {
        int unitArrayResourceId;
        switch (categoryPosition) {
            case 0: unitArrayResourceId = R.array.units_length; break;
            case 1: unitArrayResourceId = R.array.units_weight; break;
            case 2: unitArrayResourceId = R.array.units_temperature; break;
            case 3: unitArrayResourceId = R.array.units_area; break;
            case 4: unitArrayResourceId = R.array.units_speed; break;
            default: unitArrayResourceId = R.array.units_length;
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

            // Animate result
            Animation fadeIn = AnimationUtils.loadAnimation(this, R.anim.fade_in);
            resultTextView.startAnimation(fadeIn);
            copyButton.setVisibility(View.VISIBLE);

            saveConversion(value, fromUnit, result, toUnit);

        } catch (NumberFormatException e) {
            Toast.makeText(this, "Invalid number format", Toast.LENGTH_SHORT).show();
        }
    }

    private double convert(double value, String fromUnit, String toUnit, String category) {
        if (fromUnit.equals(toUnit)) return value;

        if (category.equals("Temperature")) return convertTemperature(value, fromUnit, toUnit);

        double fromFactor = getConversionFactor(fromUnit, category);
        double toFactor = getConversionFactor(toUnit, category);

        double valueInBaseUnit = value * fromFactor;
        return valueInBaseUnit / toFactor;
    }

    private double convertTemperature(double value, String from, String to) {
        double valueInCelsius;
        if (from.equals("Celsius")) valueInCelsius = value;
        else if (from.equals("Fahrenheit")) valueInCelsius = (value - 32) * 5 / 9;
        else valueInCelsius = value - 273.15;

        if (to.equals("Celsius")) return valueInCelsius;
        else if (to.equals("Fahrenheit")) return (valueInCelsius * 9 / 5) + 32;
        else return valueInCelsius + 273.15;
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
        return 1.0;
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