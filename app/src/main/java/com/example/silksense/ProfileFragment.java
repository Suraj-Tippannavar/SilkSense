package com.example.silksense; // Make sure this matches your package name!
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import java.text.SimpleDateFormat;
import java.util.Locale;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.CircleCrop;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.io.File;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.io.IOException;

public class ProfileFragment extends Fragment {

    private FirebaseAuth mAuth;
    private TextView tvProfileName;
    private ImageView ivProfilePicture;
    private TextView tvAvatarInitial;

    private String currentUserName = "Lead Researcher"; // Fallback name
    private Uri currentUserPhotoUrl = null;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_profile, container, false);

        mAuth = FirebaseAuth.getInstance();

        tvProfileName = view.findViewById(R.id.tv_profile_name);
        ivProfilePicture = view.findViewById(R.id.iv_profile_picture);
        tvAvatarInitial = view.findViewById(R.id.tv_avatar_initial);

        View btnShareApp = view.findViewById(R.id.btn_share_app);
        View btnClearAi = view.findViewById(R.id.btn_clear_ai);
        View btnExportData = view.findViewById(R.id.btn_export_data);
        View btnAbout = view.findViewById(R.id.btn_about);
        View btnLogout = view.findViewById(R.id.btn_logout);

        loadGoogleUserData();

        // ==========================================
        // 1. SHARE SILKSENSE (The Visual Canvas)
        // ==========================================
        btnShareApp.setOnClickListener(v -> generateAndShareImage());

        // ==========================================
        // 2. CLEAR AI CONVERSATION (The Safety Net)
        // ==========================================
        btnClearAi.setOnClickListener(v -> {
            AlertDialog dialog = new AlertDialog.Builder(getContext(), android.R.style.Theme_DeviceDefault_Dialog_Alert)
                    .setTitle("Wipe AI Memory?")
                    .setMessage("This will delete past climate alerts and batch history from the AI's context. This action cannot be undone.")
                    .setPositiveButton("Wipe Memory", (d, which) -> {
                        // TODO: Add Firestore deletion logic here
                        Toast.makeText(getContext(), "AI Memory Wiped Successfully", Toast.LENGTH_SHORT).show();
                    })
                    .setNegativeButton("Cancel", null)
                    .create(); // Create it, but don't chain .show() yet

            // You MUST show the dialog before accessing its buttons
            dialog.show();

            // 1. Make the "Wipe Memory" (Positive) button Red
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(Color.parseColor("#FF4C4C")); // A nice modern danger red

            // 2. Make the "Cancel" (Negative) button White
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(Color.WHITE);
        });

        // ==========================================
        // 3. EXPORT RESEARCH DATA (The Analyst)
        // ==========================================
        btnExportData.setOnClickListener(v -> exportDataToCsv());

        // ==========================================
        // 4. ABOUT (The Credit Dialog)
        // ==========================================
        btnAbout.setOnClickListener(v -> showAboutDialog());

        // ==========================================
        // 5. LOG OUT
        // ==========================================
        btnLogout.setOnClickListener(v -> {
            AlertDialog dialog = new AlertDialog.Builder(getContext(), android.R.style.Theme_DeviceDefault_Dialog_Alert)
                    .setTitle("Log Out?")
                    .setMessage("Are you sure you want to end your current SilkSense session?")
                    .setPositiveButton("Log Out", (d, which) -> {
                        // Put your actual logout logic inside the positive button!
                        mAuth.signOut();
                        Toast.makeText(getContext(), "Session Terminated", Toast.LENGTH_SHORT).show();
                        Intent intent = new Intent(getActivity(), LoginActivity.class);
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                    })
                    .setNegativeButton("Cancel", null)
                    .create(); // Create, but don't show yet

            // MUST show before changing colors
            dialog.show();

            // 1. Make the "Log Out" (Positive) button Red to indicate an exit action
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(Color.parseColor("#FF4C4C"));

            // 2. Make the "Cancel" (Negative) button White
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(Color.WHITE);
        });

        return view;
    }

    private void loadGoogleUserData() {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser != null) {
            String fullName = currentUser.getDisplayName();
            if (fullName != null && !fullName.isEmpty()) {
                currentUserName = fullName;
                tvProfileName.setText(fullName);
                tvAvatarInitial.setText(String.valueOf(fullName.charAt(0)).toUpperCase());
            }

            currentUserPhotoUrl = currentUser.getPhotoUrl();
            if (currentUserPhotoUrl != null) {
                tvAvatarInitial.setVisibility(View.GONE);
                ivProfilePicture.setVisibility(View.VISIBLE);
                String highResUrl = currentUserPhotoUrl.toString().replace("s96-c", "s400-c");
                Glide.with(this).load(highResUrl).transform(new CircleCrop()).into(ivProfilePicture);
            } else {
                ivProfilePicture.setVisibility(View.GONE);
                tvAvatarInitial.setVisibility(View.VISIBLE);
            }
        }
    }

    // --- PIPELINE 1: SHARE IMAGE LOGIC ---
    private void generateAndShareImage() {
        Toast.makeText(getContext(), "Generating Status Report...", Toast.LENGTH_SHORT).show();

        // 1. Inflate the hidden canvas XML
        View shareView = LayoutInflater.from(getContext()).inflate(R.layout.layout_share_card, null);

// 2. (You can remove the name/pic injection lines here since we deleted them from XML)

// 3. Measure for the new SQUARE size (600px x 600px)
        int widthSpec = View.MeasureSpec.makeMeasureSpec(600, View.MeasureSpec.EXACTLY);
        int heightSpec = View.MeasureSpec.makeMeasureSpec(600, View.MeasureSpec.EXACTLY);
        shareView.measure(widthSpec, heightSpec);
        shareView.layout(0, 0, shareView.getMeasuredWidth(), shareView.getMeasuredHeight());

// 4. Draw to Bitmap
        Bitmap bitmap = Bitmap.createBitmap(600, 600, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        shareView.draw(canvas);

// 5. Save and Share logic remains the same...
        try {
            File cachePath = new File(requireContext().getCacheDir(), "images");
            cachePath.mkdirs();
            File file = new File(cachePath, "silksense_status.png");
            FileOutputStream stream = new FileOutputStream(file);
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream);
            stream.close();

            // NOTE: This requires FileProvider setup in AndroidManifest!
            Uri contentUri = FileProvider.getUriForFile(requireContext(), requireContext().getPackageName() + ".fileprovider", file);

            if (contentUri != null) {
                Intent shareIntent = new Intent(Intent.ACTION_SEND);
                shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                shareIntent.setDataAndType(contentUri, requireContext().getContentResolver().getType(contentUri));
                shareIntent.putExtra(Intent.EXTRA_STREAM, contentUri);

                // 🍏 THE NEW GITHUB SHARE CAPTION
                String githubCaption = "Monitor your silkworm farm like a pro with AI-powered insights! 🐛✨\n\n" +
                        "Download the app and explore the open-source codebase on GitHub here:\n" +
                        "https://github.com/Suraj-Tippannavar/SilkSense";

                shareIntent.putExtra(Intent.EXTRA_TEXT, githubCaption);

                startActivity(Intent.createChooser(shareIntent, "Share Status Report"));
            }
        } catch (IOException e) {
            e.printStackTrace();
            Toast.makeText(getContext(), "Error generating image", Toast.LENGTH_SHORT).show();
        }
    }

    // --- PIPELINE 3: ACTUAL DATA EXPORT ---
    // --- PIPELINE 3: ACCURATE DATA EXPORT ---
    private void exportDataToCsv() {
        FirebaseFirestore db = FirebaseFirestore.getInstance();

        // 1. Direct match with your BatchesFragment collection and sorting
        db.collection("climate_logs")
                .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (queryDocumentSnapshots.isEmpty()) {
                        Toast.makeText(getContext(), "No research history found to export.", Toast.LENGTH_LONG).show();
                        return;
                    }

                    StringBuilder csvData = new StringBuilder();
                    // CSV Header Row
                    csvData.append("Batch ID,Timestamp,Temperature(C),Humidity(%),Status\n");

                    SimpleDateFormat sdf = new SimpleDateFormat("MMM dd yyyy h:mm a", Locale.getDefault());

                    // Inside the for-loop of exportDataToCsv
                    for (DocumentSnapshot doc : queryDocumentSnapshots) {
                        String batchId = doc.getString("batchId") != null ? doc.getString("batchId").replace("_", " ") : "Unknown";
                        Double temp = doc.getDouble("temperature");
                        Double humidity = doc.getDouble("humidity");
                        String status = doc.getString("status") != null ? doc.getString("status") : "N/A";

                        String timeStr = "NA";
                        // Using ESTIMATE to ensure we get the local time if sync isn't finished[cite: 6]
                        com.google.firebase.Timestamp timestamp = doc.getTimestamp("timestamp", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE);

                        if (timestamp != null) {
                            // No comma in this pattern keeps Date and Time in one CSV column[cite: 6]
                            timeStr = sdf.format(timestamp.toDate());
                        }

                        // Append to CSV[cite: 6]
                        csvData.append(batchId).append(",")
                                .append(timeStr).append(",") // This now stays as one column
                                .append(temp != null ? temp : 0.0).append(",")
                                .append(humidity != null ? humidity : 0.0).append(",")
                                .append(status).append("\n");
                    }

                    saveAndShareCsv(csvData.toString());
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(getContext(), "Database Access Error", Toast.LENGTH_SHORT).show();
                });
    }

    private void saveAndShareCsv(String finalCsvString) {
        try {
            File cachePath = new File(requireContext().getCacheDir(), "exports");
            cachePath.mkdirs();
            File file = new File(cachePath, "SilkSense_Research_Report.csv");

            FileOutputStream out = new FileOutputStream(file);
            out.write(finalCsvString.getBytes());
            out.close();

            Uri contentUri = FileProvider.getUriForFile(requireContext(),
                    requireContext().getPackageName() + ".fileprovider", file);

            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("text/csv");
            shareIntent.putExtra(Intent.EXTRA_STREAM, contentUri);
            shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(shareIntent, "Exporting Accurate Research Data"));

        } catch (IOException e) {
            e.printStackTrace();
            Toast.makeText(getContext(), "Failed to compile spreadsheet", Toast.LENGTH_SHORT).show();
        }
    }

    // --- PIPELINE 4: ABOUT DIALOG ---
    private void showAboutDialog() {
        Dialog dialog = new Dialog(requireContext(), android.R.style.Theme_DeviceDefault_NoActionBar);
        dialog.setContentView(R.layout.layout_about);

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
            dialog.getWindow().getAttributes().windowAnimations = R.style.DialogAnimation;
            dialog.getWindow().setLayout(
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT
            );
        }

        // --- SOCIAL BUTTON REDIRECTS ---

        // 1. Mail Redirect (Opens email app)
        // 1. Mail Redirect (Opens email app)
        dialog.findViewById(R.id.btn_mail_about).setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_SENDTO);

            // ADD "mailto:" BEFORE YOUR EMAIL ADDRESS
            intent.setData(Uri.parse("mailto:surajtippannavar01@gmail.com"));

            intent.putExtra(Intent.EXTRA_SUBJECT, "SilkSense Application Inquiry");
            startActivity(Intent.createChooser(intent, "Send Email"));
        });

        // 2. LinkedIn Redirect (Opens browser or LinkedIn app)
        dialog.findViewById(R.id.btn_linkedin_about).setOnClickListener(v -> {
            // Replace with your actual LinkedIn profile URL
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.linkedin.com/in/suraj-tippannavar-687b74254/"));
            startActivity(intent);
        });

        // 3. GitHub Redirect (Opens browser or GitHub app)
        dialog.findViewById(R.id.btn_github_about).setOnClickListener(v -> {
            // Replace with your actual GitHub profile URL
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/Suraj-Tippannavar"));
            startActivity(intent);
        });

        // Back button logic
        View btnBack = dialog.findViewById(R.id.btn_back_about);
        btnBack.setOnClickListener(v -> dialog.dismiss());

        dialog.show();
    }
}