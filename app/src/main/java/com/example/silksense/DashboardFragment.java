package com.example.silksense;

import android.animation.ObjectAnimator;
import android.os.Bundle;
import android.view.HapticFeedbackConstants;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.google.android.material.slider.Slider;
import com.google.firebase.firestore.FirebaseFirestore;
import android.widget.Toast;
public class DashboardFragment extends Fragment {

    private CircularProgressIndicator dialTemp;
    private CircularProgressIndicator dialHumidity;
    private TextView tvDialTemp;
    private TextView tvDialHumidity;
    private TextView tvDialStatus;

    private float currentTemp = 26.0f;
    private float currentHumidity = 65.0f;
    // NEW: Variable to hold the active batch name
    private String currentActiveBatch = "Instar 3";
    // NEW: Declare the Dropdown
    private android.widget.AutoCompleteTextView dropdownBatch;
    private android.content.SharedPreferences prefs;
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        // Inflates the fragment_dashboard.xml layout we created earlier
        View view = inflater.inflate(R.layout.fragment_dashboard, container, false);

        dialTemp = view.findViewById(R.id.dial_temp);
        dialHumidity = view.findViewById(R.id.dial_humidity);
        tvDialTemp = view.findViewById(R.id.tv_dial_temp);
        tvDialHumidity = view.findViewById(R.id.tv_dial_humidity);
        tvDialStatus = view.findViewById(R.id.tv_dial_status);

        // FIND YOUR VIEWS (dialTemp, tvDialStatus, etc...)
        tvDialStatus = view.findViewById(R.id.tv_dial_status);
        dropdownBatch = view.findViewById(R.id.dropdown_batch);

        // --- NEW: 1. OPEN THE NOTEBOOK & READ SAVED VALUES ---
        prefs = requireActivity().getSharedPreferences("SilkSensePrefs", android.content.Context.MODE_PRIVATE);
        currentActiveBatch = prefs.getString("savedBatch", "Instar 3");
        currentTemp = prefs.getFloat("savedTemp", 26.0f);
        currentHumidity = prefs.getFloat("savedHumidity", 65.0f);

        // 1. Create a list of professional batch names
        String[] batchOptions = new String[]{"Instar 1", "Instar 2", "Instar 3", "Instar 4", "Instar 5", "Tray A", "Tray B"};

        // 2. Build the adapter that paints these names onto the screen
        android.widget.ArrayAdapter<String> adapter = new android.widget.ArrayAdapter<>(
                requireContext(),
                R.layout.item_premium_spinner, // 🍏 CHANGED TO YOUR PREMIUM LAYOUT
                batchOptions
        );

        dropdownBatch.setAdapter(adapter);

        // 3. Set the default visual text to match our starting variable
        dropdownBatch.setText(currentActiveBatch, false);

        // 4. THE MAGIC: When the user clicks a new name, update our variable AND save it!
        dropdownBatch.setOnItemClickListener((parent, view1, position, id) -> {
            currentActiveBatch = parent.getItemAtPosition(position).toString();

            // NEW: Save the batch name to the hard drive
            prefs.edit().putString("savedBatch", currentActiveBatch).apply();

            android.widget.Toast.makeText(getContext(), "Switched to: " + currentActiveBatch, android.widget.Toast.LENGTH_SHORT).show();
            // Add that haptic feel we talked about!
            view1.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY);
        });
        // ------------------------------------

        updateDashboard(currentTemp, currentHumidity);
        return view;
    }

    // This handles the bottom sheet popping up
    public void openLogSheet() {
        if (getContext() == null) return;

        // Use the custom theme we just created
        BottomSheetDialog bottomSheetDialog = new BottomSheetDialog(getContext(), R.style.Theme_SilkSense_BottomSheet);

        View sheetView = getLayoutInflater().inflate(R.layout.bottom_sheet_log, null);
        bottomSheetDialog.setContentView(sheetView);

        Slider sliderTemp = sheetView.findViewById(R.id.slider_temp);
        Slider sliderHumidity = sheetView.findViewById(R.id.slider_humidity);
        TextView tvSheetTempVal = sheetView.findViewById(R.id.tv_sheet_temp_val);
        TextView tvSheetHumVal = sheetView.findViewById(R.id.tv_sheet_humidity_val);
        TextView btnSecureLog = sheetView.findViewById(R.id.btn_secure_log);

        sliderTemp.setValue(currentTemp);
        sliderHumidity.setValue(currentHumidity);
        tvSheetTempVal.setText(String.format("%.1f°C", currentTemp));
        tvSheetHumVal.setText(String.format("%.0f%%", currentHumidity));

        sliderTemp.addOnChangeListener((slider, value, fromUser) -> {
            if (fromUser) slider.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            tvSheetTempVal.setText(String.format("%.1f°C", value));
            SilkwormLogicEngine.ClimateStatus status = SilkwormLogicEngine.evaluateInstar3(value, sliderHumidity.getValue());
            tvSheetTempVal.setTextColor(status.statusColor);
            sliderTemp.setThumbTintList(android.content.res.ColorStateList.valueOf(status.statusColor));
            sliderTemp.setTrackActiveTintList(android.content.res.ColorStateList.valueOf(status.statusColor));
        });

        sliderHumidity.addOnChangeListener((slider, value, fromUser) -> {
            if (fromUser) slider.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            tvSheetHumVal.setText(String.format("%.0f%%", value));
        });

        btnSecureLog.setOnClickListener(v -> {
            // 1. Grab the values from the sliders
            currentTemp = sliderTemp.getValue();
            currentHumidity = sliderHumidity.getValue();

            // NEW: Save the exact dial numbers to the hard drive
            prefs.edit()
                    .putFloat("savedTemp", currentTemp)
                    .putFloat("savedHumidity", currentHumidity)
                    .apply();

            // 2. Evaluate the biological status
            SilkwormLogicEngine.ClimateStatus status = SilkwormLogicEngine.evaluateInstar3(currentTemp, currentHumidity);

            // 3. FIX: Use the variable instead of the hardcoded string!
            ClimateLog newLog = new ClimateLog(currentActiveBatch, currentTemp, currentHumidity, status.statusText);
            // 4. Fire it to Cloud Firestore
            FirebaseFirestore db = FirebaseFirestore.getInstance();
            db.collection("climate_logs")
                    .add(newLog)
                    .addOnSuccessListener(documentReference -> {
                        if (getContext() != null) {
                            Toast.makeText(getContext(), "☁ Synced to Cloud", Toast.LENGTH_SHORT).show();
                        }
                    })
                    .addOnFailureListener(e -> {
                        if (getContext() != null) {
                            Toast.makeText(getContext(), "Sync Failed: Saved Locally", Toast.LENGTH_SHORT).show();
                        }
                    });

            // 5. Update the beautiful UI and close the sheet
            updateDashboard(currentTemp, currentHumidity);
            bottomSheetDialog.dismiss();
        });
        bottomSheetDialog.show();
    }

    private void updateDashboard(float temp, float humidity) {
        tvDialTemp.setText(String.format("%.1f°C", temp));
        tvDialHumidity.setText(String.format("%.0f%%", humidity));

        SilkwormLogicEngine.ClimateStatus status = SilkwormLogicEngine.evaluateInstar3(temp, humidity);
        tvDialStatus.setText(status.statusText);
        tvDialStatus.setTextColor(status.statusColor);

        int currentColor = dialTemp.getIndicatorColor().length > 0 ? dialTemp.getIndicatorColor()[0] : SilkwormLogicEngine.COLOR_SAFE;
        android.animation.ValueAnimator colorAnim = android.animation.ValueAnimator.ofArgb(currentColor, status.statusColor);
        colorAnim.setDuration(500);
        colorAnim.addUpdateListener(animator -> {
            int animatedColor = (int) animator.getAnimatedValue();
            dialTemp.setIndicatorColor(new int[]{animatedColor});
        });
        colorAnim.start();

        int tempProgress = (int) ((temp / 45.0f) * 100);
        ObjectAnimator tempAnim = ObjectAnimator.ofInt(dialTemp, "progress", dialTemp.getProgress(), tempProgress);
        tempAnim.setDuration(800);
        tempAnim.setInterpolator(new DecelerateInterpolator(1.5f));
        tempAnim.start();

        ObjectAnimator humAnim = ObjectAnimator.ofInt(dialHumidity, "progress", dialHumidity.getProgress(), (int) humidity);
        humAnim.setDuration(800);
        humAnim.setInterpolator(new DecelerateInterpolator(1.5f));
        humAnim.start();
    }
}