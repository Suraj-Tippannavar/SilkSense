package com.example.silksense;

import android.os.Bundle;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback; // <-- 1. ADDED IMPORT
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.firebase.remoteconfig.FirebaseRemoteConfig;
import com.google.firebase.remoteconfig.FirebaseRemoteConfigSettings;
public class MainActivity extends AppCompatActivity {

    // 1. Declare our main screens
    private final Fragment dashboardFragment = new DashboardFragment();
    private final Fragment batchesFragment = new BatchesFragment();
    private final Fragment aiFragment = new AiInsightsFragment();
    private final Fragment profileFragment = new ProfileFragment();
    // ── ANNOUNCEMENT STATE ──

    private FirebaseRemoteConfig mFirebaseRemoteConfig;

    // 2. FragmentManager and active tracker
    private final FragmentManager fm = getSupportFragmentManager();
    private Fragment activeFragment = dashboardFragment;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);


        // 🔥 INIT REMOTE CONFIG: The Global Cloud Switchboard
        mFirebaseRemoteConfig = FirebaseRemoteConfig.getInstance();
        FirebaseRemoteConfigSettings configSettings = new FirebaseRemoteConfigSettings.Builder()
                .setMinimumFetchIntervalInSeconds(0) // 0 for instant updates during testing
                .build();
        mFirebaseRemoteConfig.setConfigSettingsAsync(configSettings);

        // Fetch the latest announcements from the cloud
        fetchRemoteAnnouncement();
        getWindow().setStatusBarColor(androidx.core.content.ContextCompat.getColor(this, R.color.bg_dark));

        // ==========================================
        // --- THE PERFECT STATUS BAR FIX ---
        // ==========================================
        // Inside onCreate, replace the old Status Bar Fix with this:
        View mainWrapper = findViewById(R.id.main_content_wrapper); // 🍏 Target the wrapper instead
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(mainWrapper, (v, insets) -> {
            androidx.core.graphics.Insets systemBars = insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.systemBars());
            v.setPadding(0, systemBars.top, 0, 0); // This pushes the WHOLE stack (announcement + fragment) down
            return insets;
        });

        BottomNavigationView bottomNav = findViewById(R.id.bottom_navigation);
        ExtendedFloatingActionButton fab = findViewById(R.id.fab_log_climate);

        // 3. THE SETUP: Load all screens into background
        if (savedInstanceState == null) {
            fm.beginTransaction().add(R.id.nav_host_fragment, profileFragment, "4").hide(profileFragment).commit();
            fm.beginTransaction().add(R.id.nav_host_fragment, aiFragment, "3").hide(aiFragment).commit();
            fm.beginTransaction().add(R.id.nav_host_fragment, batchesFragment, "2").hide(batchesFragment).commit();
            fm.beginTransaction().add(R.id.nav_host_fragment, dashboardFragment, "1").commit();
        }

        // 4. THE BLANKET STRATEGY: Tab Switching
        bottomNav.setOnItemSelectedListener(item -> {
            bottomNav.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);

            int id = item.getItemId();

            if (id == R.id.nav_dashboard) {
                fm.beginTransaction()
                        .setCustomAnimations(R.anim.fade_in, R.anim.fade_out) // <-- ADD THIS LINE
                        .hide(activeFragment).show(dashboardFragment).commit();
                activeFragment = dashboardFragment;
                fab.show();
                return true;

            } else if (id == R.id.nav_batches) {
                fm.beginTransaction()
                        .setCustomAnimations(R.anim.fade_in, R.anim.fade_out) // <-- ADD THIS LINE
                        .hide(activeFragment).show(batchesFragment).commit();
                activeFragment = batchesFragment;
                fab.show();
                return true;

            } else if (id == R.id.nav_ai) {
                fm.beginTransaction()
                        .setCustomAnimations(R.anim.fade_in, R.anim.fade_out) // <-- ADD THIS LINE
                        .hide(activeFragment).show(aiFragment).commit();
                activeFragment = aiFragment;
                fab.show();
                return true;

            } else if (id == R.id.nav_profile) {
                fm.beginTransaction()
                        .setCustomAnimations(R.anim.fade_in, R.anim.fade_out) // <-- ADD THIS LINE
                        .hide(activeFragment).show(profileFragment).commit();
                activeFragment = profileFragment;
                fab.hide();
                return true;
            }

            return false;
        });

        // In MainActivity.java, inside Section 5
        fab.setOnClickListener(v -> {
            // 🍏 PHYSICAL FEEDBACK
            v.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY);

            if (activeFragment == dashboardFragment) {
                ((DashboardFragment) dashboardFragment).openLogSheet();
            } else {
                bottomNav.setSelectedItemId(R.id.nav_dashboard);
                // Reduce the delay and use a smoother post
                v.postDelayed(() -> {
                    if (activeFragment == dashboardFragment) {
                        ((DashboardFragment) dashboardFragment).openLogSheet();
                    }
                }, 150); // Cut the wait time in half for a snappier feel
            }
        });

        // ==========================================
        // 6. THE HOME FALLBACK (NEW BACK BUTTON LOGIC)
        // ==========================================
        setupHomeFallbackBehavior(bottomNav);
    }

    // --- THE NEW METHOD ---
    private void setupHomeFallbackBehavior(BottomNavigationView bottomNav) {
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                // If the user is NOT on the Dashboard...
                if (bottomNav.getSelectedItemId() != R.id.nav_dashboard) {
                    // Route them back to the Dashboard tab
                    bottomNav.setSelectedItemId(R.id.nav_dashboard);
                } else {
                    // If they are already on the Dashboard, let the app close smoothly
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });
    }
    private void fetchRemoteAnnouncement() {
        android.util.Log.d("SilkSense_Debug", "Step 1: Starting Firebase fetch...");

        mFirebaseRemoteConfig.fetchAndActivate().addOnCompleteListener(this, task -> {
            if (task.isSuccessful()) {
                android.util.Log.d("SilkSense_Debug", "Step 2: Fetch successful!");

                String title = mFirebaseRemoteConfig.getString("announcement_title");
                String message = mFirebaseRemoteConfig.getString("announcement_message");

                android.util.Log.d("SilkSense_Debug", "Step 3: Data Received -> Title: [" + title + "] | Message: [" + message + "]");

                if (title == null || title.isEmpty()) { title = "SYSTEM MESSAGE"; }

                if (message != null && !message.trim().isEmpty()) {
                    android.util.Log.d("SilkSense_Debug", "Step 4: Message found. Preparing to show Dialog...");

                    String finalTitle = title;
                    String finalMsg = message;

                    runOnUiThread(() -> {
                        android.util.Log.d("SilkSense_Debug", "Step 5: On UI Thread. Triggering Dialog NOW.");
                        try {
                            // 🍏 CRITICAL FIX: Call your premium method instead of the gray default box!
                            showPremiumAnnouncement(finalTitle, finalMsg);

                        } catch (Exception e) {
                            // If the dialog crashes, it will tell us why here
                            android.util.Log.e("SilkSense_Debug", "CRITICAL UI ERROR: " + e.getMessage());
                        }
                    });
                } else {
                    android.util.Log.w("SilkSense_Debug", "Step 4 Failed: Message is empty in Firebase. Aborting.");
                }
            } else {
                // If the phone can't talk to Firebase at all, this catches it
                android.util.Log.e("SilkSense_Debug", "Step 2 Failed: Fetch failed entirely.", task.getException());
            }
        });
    }

    private void showPremiumAnnouncement(String title, String rawMessage) {
        View customView = getLayoutInflater().inflate(R.layout.item_announcement_card, null);

        android.widget.TextView tvTitle = customView.findViewById(R.id.tv_announcement_title);
        android.widget.TextView tvMsg = customView.findViewById(R.id.tv_announcement_message);
        android.widget.TextView btnDismiss = customView.findViewById(R.id.btn_dismiss_announcement);
        android.widget.TextView btnAction = customView.findViewById(R.id.btn_action_announcement);

        String detectedUrl = "";
        java.util.regex.Pattern pattern = java.util.regex.Pattern.compile("https?://\\S+");
        java.util.regex.Matcher matcher = pattern.matcher(rawMessage);
        if (matcher.find()) {
            detectedUrl = matcher.group().trim();
        }

        String cleanMessage = detectedUrl.isEmpty() ? rawMessage : rawMessage.replace(detectedUrl, "").trim();

        tvTitle.setText(title);
        tvMsg.setText(cleanMessage);

        // 1. Change .show() to .create() at the end!
        androidx.appcompat.app.AlertDialog dialog = new com.google.android.material.dialog.MaterialAlertDialogBuilder(MainActivity.this)
                .setView(customView)
                .setBackground(new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT))
                .setCancelable(false)
                .create();

        // 🍏 2. THE iOS BLUR EFFECT ENGINE
        if (dialog.getWindow() != null) {
            // Optional: Set how dark the background gets (0.0 is clear, 1.0 is pitch black)
            dialog.getWindow().setDimAmount(0.45f);

            // Apply native hardware blur for Android 12 and above
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                dialog.getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_BLUR_BEHIND);
                dialog.getWindow().getAttributes().setBlurBehindRadius(45); // 🔥 45px is the "iOS sweet spot"
            }
        }

        // 3. Now we show it!
        dialog.show();

        // 🍏 DYNAMIC BUTTON LOGIC
        if (!detectedUrl.isEmpty()) {
            btnAction.setVisibility(View.VISIBLE);
            final String finalUrl = detectedUrl;

            btnAction.setOnClickListener(v -> {
                v.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY);
                try {
                    android.content.Intent browserIntent = new android.content.Intent(android.content.Intent.ACTION_VIEW);
                    browserIntent.setData(android.net.Uri.parse(finalUrl));
                    browserIntent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(browserIntent);
                    dialog.dismiss();
                } catch (Exception e) {
                    android.util.Log.e("SilkSense_Debug", "Could not open URL: " + finalUrl);
                    android.widget.Toast.makeText(MainActivity.this, "Can't open browser", android.widget.Toast.LENGTH_SHORT).show();
                }
            });
        } else {
            btnAction.setVisibility(View.GONE);
        }

        btnDismiss.setOnClickListener(v -> {
            v.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY);
            dialog.dismiss();
        });
    }

}