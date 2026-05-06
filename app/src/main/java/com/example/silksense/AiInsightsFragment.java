package com.example.silksense;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.ai.client.generativeai.GenerativeModel;
import com.google.ai.client.generativeai.java.GenerativeModelFutures;
import com.google.ai.client.generativeai.type.Content;
import com.google.ai.client.generativeai.type.GenerateContentResponse;
import com.google.android.material.button.MaterialButton;
import com.google.common.util.concurrent.FutureCallback;
import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.remoteconfig.FirebaseRemoteConfig;
import com.google.firebase.remoteconfig.FirebaseRemoteConfigSettings;

import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

// 1. NEW IMPORT: Bring in the Markdown translator
import io.noties.markwon.Markwon;

public class AiInsightsFragment extends Fragment {

    private TextView tvAiOutput;
    private MaterialButton btnRunAi;
    private ProgressBar progressBar;
    private FirebaseFirestore db;
    private Executor executor;

    // 2. NEW VARIABLE: Declare the Markwon engine
    private Markwon markwon;
    // 🍏 THE DYNAMIC TEXT ENGINE VARIABLES
    private Handler thinkingHandler = new Handler(Looper.getMainLooper());
    private boolean isAiThinking = false;
    private Runnable thinkingRunnable;

    private final String[] thinkingPhrases = {
            "Analyzing environmental data... 📊",
            "Checking Instar 3 optimal zones... 🐛",
            "Consulting biological models... 🧬",
            "Generating actionable insights... ✨",
            "Finalizing prediction... ⏳"
    };
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_ai_insights, container, false);

        tvAiOutput = view.findViewById(R.id.tv_ai_output);
        btnRunAi = view.findViewById(R.id.btn_run_ai);
        progressBar = view.findViewById(R.id.ai_progress_bar);

        db = FirebaseFirestore.getInstance();
        executor = Executors.newSingleThreadExecutor();

        // 3. INITIALIZATION: Build the engine when the screen loads
        markwon = Markwon.create(requireContext());

        btnRunAi.setOnClickListener(v -> fetchDataAndRunAI());

        return view;
    }

    private void fetchDataAndRunAI() {
        btnRunAi.setEnabled(false);
        progressBar.setVisibility(View.VISIBLE);
        updateUI("Extracting cloud data..."); // Handled safely by Markwon now

        db.collection("climate_logs")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .limit(3)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    StringBuilder dataString = new StringBuilder();
                    for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                        ClimateLog log = doc.toObject(ClimateLog.class);
                        dataString.append("Temp: ").append(log.getTemperature())
                                .append("°C, Humidity: ").append(log.getHumidity()).append("% | ");
                    }

                    if (dataString.length() > 0) {
                        fetchKeyAndAskGemini(dataString.toString());
                    } else {
                        updateUI("No data found. Please log some data first.");
                    }
                })
                .addOnFailureListener(e -> updateUI("Failed to fetch data from cloud."));
    }

    private void fetchKeyAndAskGemini(String recentData) {
        updateUI("Fetching secure AI credentials from cloud...");

        FirebaseRemoteConfig mFirebaseRemoteConfig = FirebaseRemoteConfig.getInstance();
        FirebaseRemoteConfigSettings configSettings = new FirebaseRemoteConfigSettings.Builder()
                .setMinimumFetchIntervalInSeconds(0)
                .build();
        mFirebaseRemoteConfig.setConfigSettingsAsync(configSettings);

        mFirebaseRemoteConfig.fetchAndActivate()
                .addOnCompleteListener(requireActivity(), task -> {
                    if (task.isSuccessful()) {
                        String dynamicApiKey = mFirebaseRemoteConfig.getString("gemini_api_key");

                        if (dynamicApiKey.isEmpty()) {
                            updateUI("Error: Cloud configuration missing API Key.");
                            return;
                        }

                        updateUI("Credentials verified. Analyzing biological trends...");
                        runGeminiModel(recentData, dynamicApiKey);

                    } else {
                        updateUI("Failed to fetch secure credentials from cloud.");
                    }
                });
    }

    private void runGeminiModel(String recentData, String apiKey) {
        // 🍏 1. START THE ANIMATION LOOP!
        startDynamicLoadingText();

        String prompt = "Act as an expert agricultural AI monitoring a silkworm farm. The silkworms are in Instar 3. " +
                "OPTIMAL ZONE: 24-27°C and 70-80% humidity. " +
                "Here are the last 3 environmental logs (in chronological order): " + recentData + " " +
                "TASK: Write a strict 2-sentence biological prediction. " +
                "Sentence 1: State if the current trend is safe, drifting, or dangerous for Instar 3 development. " +
                "Sentence 2: Give one specific, actionable command to the farmer. Use **Markdown bolding** for the specific action.";

        GenerativeModel gm = new GenerativeModel("gemini-2.5-flash", apiKey);
        GenerativeModelFutures model = GenerativeModelFutures.from(gm);
        Content content = new Content.Builder().addText(prompt).build();

        ListenableFuture<GenerateContentResponse> response = model.generateContent(content);
        Futures.addCallback(response, new FutureCallback<GenerateContentResponse>() {
            @Override
            public void onSuccess(GenerateContentResponse result) {
                // 🍏 2. STOP LOOP & SHOW FINAL ANSWER
                stopDynamicLoadingText(result.getText());
            }

            @Override
            public void onFailure(Throwable t) {
                String errorMessage = t.getMessage();
                // 🍏 3. STOP LOOP & SHOW ERROR
                if (errorMessage != null && errorMessage.contains("503")) {
                    stopDynamicLoadingText("The AI servers are currently experiencing high demand. Please wait a moment and tap 'Run Analysis' again.");
                } else if (errorMessage != null && errorMessage.contains("MissingFieldException")) {
                    stopDynamicLoadingText("Connection to the AI engine was temporarily interrupted. Please try again.");
                } else {
                    stopDynamicLoadingText("Unable to generate insight at this time. Please check your connection and try again.");
                }
            }

        }, executor);
    }

    private void updateUI(String text) {
        new Handler(Looper.getMainLooper()).post(() -> {

            // 4. THE MAGIC: Markwon intercepts the text, renders the Markdown, and sets it!
            markwon.setMarkdown(tvAiOutput, text);

            progressBar.setVisibility(View.GONE);
            btnRunAi.setEnabled(true);
        });
    }
    private void startDynamicLoadingText() {
        isAiThinking = true;

        thinkingRunnable = new Runnable() {
            int index = 0;
            @Override
            public void run() {
                if (isAiThinking) {
                    // Smoothly fade out
                    tvAiOutput.animate().alpha(0f).setDuration(250).withEndAction(() -> {
                        if (isAiThinking) {
                            // Update text and fade back in
                            tvAiOutput.setText(thinkingPhrases[index % thinkingPhrases.length]);
                            index++;
                            tvAiOutput.animate().alpha(1f).setDuration(250).start();
                        }
                    }).start();
                    // Change phrases every 1.5 seconds
                    thinkingHandler.postDelayed(this, 1500);
                }
            }
        };
        // Start the loop immediately
        thinkingHandler.post(thinkingRunnable);
    }

    private void stopDynamicLoadingText(String finalMessage) {
        // Break the loop
        isAiThinking = false;
        if (thinkingRunnable != null) {
            thinkingHandler.removeCallbacks(thinkingRunnable);
        }

        new Handler(Looper.getMainLooper()).post(() -> {
            // Force animation to stop and set full visibility
            tvAiOutput.animate().cancel();
            tvAiOutput.setAlpha(1f);

            // Render the final Markdown message!
            markwon.setMarkdown(tvAiOutput, finalMessage);

            progressBar.setVisibility(View.GONE);
            btnRunAi.setEnabled(true);
        });
    }
}