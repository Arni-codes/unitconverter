package com.example.unitconverter.data;

import android.provider.BaseColumns;

public final class HistoryContract {
    private HistoryContract() {}

    public static class HistoryEntry implements BaseColumns {
        public static final String TABLE_NAME = "history";
        public static final String COLUMN_NAME_FROM_VALUE = "from_value";
        public static final String COLUMN_NAME_FROM_UNIT = "from_unit";
        public static final String COLUMN_NAME_TO_VALUE = "to_value";
        public static final String COLUMN_NAME_TO_UNIT = "to_unit";
    }
}