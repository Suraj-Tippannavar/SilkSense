package com.example.silksense;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class LoginActivity extends AppCompatActivity {

    private FirebaseAuth auth;
    private FirebaseFirestore db;
    private GoogleSignInClient googleSignInClient;
    private static final int RC_SIGN_IN = 9001;

    private boolean isSignUpMode = true;

    // View References
    private TextView tvTitle, tvSubtitle, tvTogglePrefix, tvToggleAction, tvGoogleBtnText, tvDynamicLogo;
    private View btnGoogleLogin, btnToggleMode;

    // Typewriter Engine
    private Handler typewriterHandler = new Handler(Looper.getMainLooper());
    private String currentText = "";
    private String targetText = "Create Account";
    private boolean isDeleting = false;

    // Cinematic Dissolve Engine Variables
    private Handler logoHandler = new Handler(Looper.getMainLooper());
    private String[] logoWords = {"Sense", "Farm", "Guard", "Instar"};
    private int wordIndex = 0;

    @Override
    protected void onStart() {
        super.onStart();
        // If they are already logged in, skip the login screen entirely!
        if (FirebaseAuth.getInstance().getCurrentUser() != null) {
            goToMainActivity();
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_login);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(getString(R.string.default_web_client_id)) // Make sure this is in your strings.xml
                .requestEmail()
                .build();
        googleSignInClient = GoogleSignIn.getClient(this, gso);
        googleSignInClient.signOut(); // Ensure fresh state

        tvTitle = findViewById(R.id.tv_auth_title);
        tvSubtitle = findViewById(R.id.tv_auth_subtitle);
        tvTogglePrefix = findViewById(R.id.tv_toggle_prefix);
        tvToggleAction = findViewById(R.id.tv_toggle_action);
        tvGoogleBtnText = findViewById(R.id.tv_google_btn_text);
        tvDynamicLogo = findViewById(R.id.tv_dynamic_logo);
        btnGoogleLogin = findViewById(R.id.btn_google_login);
        btnToggleMode = findViewById(R.id.btn_toggle_mode);

        btnGoogleLogin.setOnClickListener(v -> signInWithGoogle());
        btnToggleMode.setOnClickListener(v -> toggleAuthMode());

        // UI Animations
        tvTitle.setText("");
        tvSubtitle.setAlpha(0f);
        typeOutText("Create Account");
        tvSubtitle.animate().alpha(1f).setStartDelay(600).setDuration(600).start();
        logoHandler.postDelayed(dissolveRunnable, 3000);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
    }

    private void showLoadingState() {
        btnGoogleLogin.setEnabled(false);
        btnGoogleLogin.setAlpha(0.5f);
        btnToggleMode.setEnabled(false);
        tvGoogleBtnText.setText("Authenticating...");
    }

    private void hideLoadingState() {
        btnGoogleLogin.setEnabled(true);
        btnGoogleLogin.setAlpha(1f);
        btnToggleMode.setEnabled(true);
        tvGoogleBtnText.setText(isSignUpMode ? "Sign up with Google" : "Sign in with Google");
    }

    private void toggleAuthMode() {
        isSignUpMode = !isSignUpMode;

        if (isSignUpMode) {
            typeOutText("Create Account");
            tvSubtitle.setText("Initialize your farm environment.");
            tvTogglePrefix.setText("Already have a node? ");
            tvToggleAction.setText("Sign In");
            tvGoogleBtnText.setText("Sign up with Google");
        } else {
            typeOutText("System Login");
            tvSubtitle.setText("Re-establish secure connection.");
            tvTogglePrefix.setText("Unregistered device? ");
            tvToggleAction.setText("Create One");
            tvGoogleBtnText.setText("Sign in with Google");
        }
    }
    // 🍏 THE INTERNET SHIELD HELPER
    private boolean isNetworkAvailable() {
        android.net.ConnectivityManager connectivityManager = (android.net.ConnectivityManager) getSystemService(android.content.Context.CONNECTIVITY_SERVICE);
        if (connectivityManager != null) {
            android.net.NetworkInfo activeNetworkInfo = connectivityManager.getActiveNetworkInfo();
            return activeNetworkInfo != null && activeNetworkInfo.isConnected();
        }
        return false;
    }
    private void signInWithGoogle() {
        // 1. Check internet BEFORE opening the Google popup
        if (!isNetworkAvailable()) {
            Toast.makeText(this, "No Internet Connection! 🌐\nPlease connect to a network to continue.", Toast.LENGTH_LONG).show();
            return; // Stop the code right here
        }

        // 2. If internet is good, proceed as normal
        showLoadingState();
        googleSignInClient.signOut().addOnCompleteListener(this, task -> {
            Intent signInIntent = googleSignInClient.getSignInIntent();
            startActivityForResult(signInIntent, RC_SIGN_IN);
        });
    }
    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == RC_SIGN_IN) {
            Task<GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(data);
            try {
                GoogleSignInAccount account = task.getResult(ApiException.class);
                firebaseAuthWithGoogle(account.getIdToken());
            } catch (ApiException e) {
                // 🍏 TRANSLATE THE GOOGLE ERRORS
                int statusCode = e.getStatusCode();

                if (statusCode == 7) { // 7 = NETWORK_ERROR
                    Toast.makeText(this, "Connection lost! 📡 Please check your internet.", Toast.LENGTH_LONG).show();
                } else if (statusCode == 12501) { // 12501 = USER_CANCELED (They clicked outside the box)
                    // You can leave this blank to just fail silently, or show a tiny toast
                    Toast.makeText(this, "Sign in canceled.", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(this, "Google Error: " + statusCode, Toast.LENGTH_LONG).show();
                }

                hideLoadingState();
            }
        }
    }

    private void firebaseAuthWithGoogle(String idToken) {
        showLoadingState();
        AuthCredential credential = GoogleAuthProvider.getCredential(idToken, null);

        auth.signInWithCredential(credential).addOnCompleteListener(this, task -> {
            if (task.isSuccessful() && task.getResult() != null) {
                boolean isNewUser = task.getResult().getAdditionalUserInfo().isNewUser();
                FirebaseUser user = auth.getCurrentUser();

                // --- THE BOUNCER ---
                if (isSignUpMode) {
                    if (!isNewUser) {
                        auth.signOut();
                        googleSignInClient.signOut();
                        Toast.makeText(this, "An account with this email already exists! Please Sign In.", Toast.LENGTH_LONG).show();
                        hideLoadingState();
                        return;
                    } else {
                        // NEW ACCOUNT SECURED! Let's build their Firestore Profile.
                        buildFirestoreProfile(user);
                        return; // Prevent the code below from running until the DB is ready
                    }
                } else {
                    if (isNewUser) {
                        if (user != null) {
                            user.delete().addOnCompleteListener(deleteTask -> {
                                auth.signOut();
                                googleSignInClient.signOut();
                                Toast.makeText(this, "No record found. Please Create an Account.", Toast.LENGTH_LONG).show();
                                hideLoadingState();
                            });
                        }
                        return;
                    }
                }

                // If they are an existing user signing in, just let them straight in!
                goToMainActivity();

            } else {
                Toast.makeText(LoginActivity.this, "Authentication Failed! Check your internet connection and try again.", Toast.LENGTH_SHORT).show();
                hideLoadingState();
            }
        });
    }

    // 🔥 THE PROFILE BUILDER 🔥
    private void buildFirestoreProfile(FirebaseUser user) {
        tvGoogleBtnText.setText("Initializing Node...");

        // Extracting their real name from Google
        String fullName = user.getDisplayName();
        String firstName = "Researcher"; // Safe default

        if (fullName != null && fullName.contains(" ")) {
            firstName = fullName.split(" ")[0]; // Grabs everything before the first space
        } else if (fullName != null) {
            firstName = fullName;
        }

        // Preparing the data for the database
        Map<String, Object> profileData = new HashMap<>();
        profileData.put("firstName", firstName);
        profileData.put("fullName", fullName);
        profileData.put("email", user.getEmail());
        profileData.put("role", "Lead Researcher");

        profileData.put("createdAt", System.currentTimeMillis());

        // Pushing to Firestore
        db.collection("users").document(user.getUid())
                .set(profileData)
                .addOnSuccessListener(aVoid -> {
                    // Profile successfully built! Now we enter the app.
                    goToMainActivity();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Failed to initialize profile in cloud.", Toast.LENGTH_LONG).show();
                    hideLoadingState();
                });
    }

    private void goToMainActivity() {
        Intent intent = new Intent(LoginActivity.this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    // Typewriter Engine Logic
    private final Runnable typewriterRunnable = new Runnable() {
        @Override
        public void run() {
            if (isDeleting) {
                if (currentText.length() > 0) {
                    currentText = currentText.substring(0, currentText.length() - 1);
                    tvTitle.setText(currentText + "|");
                    typewriterHandler.postDelayed(this, 15);
                } else {
                    isDeleting = false;
                    typewriterHandler.postDelayed(this, 150);
                }
            } else {
                if (currentText.length() < targetText.length()) {
                    currentText = targetText.substring(0, currentText.length() + 1);
                    tvTitle.setText(currentText + "|");
                    typewriterHandler.postDelayed(this, 45);
                } else {
                    tvTitle.setText(currentText);
                }
            }
        }
    };

    private void typeOutText(String newText) {
        targetText = newText;
        isDeleting = true;
        typewriterHandler.removeCallbacks(typewriterRunnable);
        typewriterHandler.post(typewriterRunnable);
    }

    // Cinematic Dissolve Engine
    private final Runnable dissolveRunnable = new Runnable() {
        @Override
        public void run() {
            tvDynamicLogo.animate()
                    .alpha(0f)
                    .setDuration(600)
                    .withEndAction(() -> {
                        wordIndex = (wordIndex + 1) % logoWords.length;
                        tvDynamicLogo.setText(logoWords[wordIndex]);

                        tvDynamicLogo.animate()
                                .alpha(1f)
                                .setDuration(600)
                                .withEndAction(() -> {
                                    logoHandler.postDelayed(dissolveRunnable, 5000);
                                }).start();
                    }).start();
        }
    };

    @Override
    protected void onDestroy() {
        super.onDestroy();
        logoHandler.removeCallbacks(dissolveRunnable);
        typewriterHandler.removeCallbacks(typewriterRunnable);

        }
}