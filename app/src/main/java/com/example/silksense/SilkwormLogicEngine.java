package com.example.silksense;

import android.graphics.Color;

public class SilkwormLogicEngine {

    // Using exact Hex colors from our colors.xml
    public static final int COLOR_SAFE = Color.parseColor("#00C35A");
    public static final int COLOR_CAUTION = Color.parseColor("#FF9800");
    public static final int COLOR_DANGER = Color.parseColor("#E63946");

    public static class ClimateStatus {
        public String statusText;
        public int statusColor;

        public ClimateStatus(String text, int color) {
            this.statusText = text;
            this.statusColor = color;
        }
    }

    /**
     * Evaluates the climate for Instar 3 (Ideal: Temp 26°C, Humidity 75%)
     */
    public static ClimateStatus evaluateInstar3(float temp, float humidity) {
        // Temperature Logic
        boolean tempSafe = temp >= 25.0f && temp <= 27.0f;
        boolean tempCaution = (temp >= 23.0f && temp < 25.0f) || (temp > 27.0f && temp <= 29.0f);

        // Humidity Logic
        boolean humSafe = humidity >= 70.0f && humidity <= 80.0f;
        boolean humCaution = (humidity >= 60.0f && humidity < 70.0f) || (humidity > 80.0f && humidity <= 85.0f);

        // Determine overall status
        if (tempSafe && humSafe) {
            return new ClimateStatus("STATUS: OPTIMAL", COLOR_SAFE);
        } else if (tempCaution || humCaution) {
            return new ClimateStatus("STATUS: CAUTION - ADJUST CLIMATE", COLOR_CAUTION);
        } else {
            return new ClimateStatus("STATUS: DANGER - CROP AT RISK", COLOR_DANGER);
        }
    }
}