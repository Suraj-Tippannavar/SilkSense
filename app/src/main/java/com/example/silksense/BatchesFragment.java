
package com.example.silksense;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.RelativeLayout;
import android.widget.TextView;
import android.widget.Toast;

// NEW IMPORT for the Back Button
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.WriteBatch;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class BatchesFragment extends Fragment {

    public interface OnSelectionChangeListener {
        void onSelectionChanged(int selectedCount);
    }

    private RecyclerView recyclerView;
    private ClimateLogAdapter adapter;
    private List<DocumentSnapshot> logList = new ArrayList<>();
    private FirebaseFirestore db;
    private RelativeLayout layoutBulkActions;
    private CheckBox cbSelectAll;
    private MaterialButton btnDeleteSelected;

    // NEW: The Back Button Interceptor
    private OnBackPressedCallback backCallback;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_batches, container, false);

        recyclerView = view.findViewById(R.id.recycler_batches);
        layoutBulkActions = view.findViewById(R.id.layout_bulk_actions);
        cbSelectAll = view.findViewById(R.id.cb_select_all);
        btnDeleteSelected = view.findViewById(R.id.btn_delete_selected);

        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));

        // --- NEW: Setting up the Back Button Trap ---
        backCallback = new OnBackPressedCallback(false) { // false = disabled by default
            @Override
            public void handleOnBackPressed() {
                // When user presses back, clear everything and hide the top bar
                adapter.clearSelection();
                adapter.setSelectionModeEnabled(false);
                layoutBulkActions.setVisibility(View.GONE);
                cbSelectAll.setChecked(false);

                // Disable the trap so the next back press actually leaves the screen
                this.setEnabled(false);
            }
        };
        // Attach the trap to the fragment
        requireActivity().getOnBackPressedDispatcher().addCallback(getViewLifecycleOwner(), backCallback);


        // The Brain: Controls the visibility of the top bar AND the Back Button
        adapter = new ClimateLogAdapter(logList, selectedCount -> {
            if (selectedCount > 0) {
                layoutBulkActions.setVisibility(View.VISIBLE);
                btnDeleteSelected.setText("CLEAR SELECTED (" + selectedCount + ")");

                // Turn ON the back button trap
                backCallback.setEnabled(true);
            } else {
                layoutBulkActions.setVisibility(View.GONE);
                cbSelectAll.setChecked(false);
                adapter.setSelectionModeEnabled(false);

                // Turn OFF the back button trap
                backCallback.setEnabled(false);
            }
        });
        recyclerView.setAdapter(adapter);

        db = FirebaseFirestore.getInstance();
        fetchLogsFromCloud();
        setupClickListeners();

        return view;
    }

    private void fetchLogsFromCloud() {
        db.collection("climate_logs")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .addSnapshotListener((value, error) -> {
                    if (error != null || value == null) return;

                    logList.clear();
                    logList.addAll(value.getDocuments());
                    adapter.notifyDataSetChanged();
                });
    }

    private void setupClickListeners() {
        cbSelectAll.setOnClickListener(v -> {
            if (cbSelectAll.isChecked()) adapter.selectAll();
            else adapter.clearSelection();
        });

        btnDeleteSelected.setOnClickListener(v -> {
            Set<String> selectedIds = adapter.getSelectedDocumentIds();
            if (selectedIds.isEmpty()) return;

            btnDeleteSelected.setText("DELETING...");
            btnDeleteSelected.setEnabled(false);

            WriteBatch batch = db.batch();
            for (String id : selectedIds) {
                batch.delete(db.collection("climate_logs").document(id));
            }
            batch.commit();

            if (getContext() != null) {
                Toast.makeText(getContext(), "Cloud logs cleared", Toast.LENGTH_SHORT).show();
            }

            adapter.clearSelection();
            adapter.setSelectionModeEnabled(false);

            layoutBulkActions.setVisibility(View.GONE);
            cbSelectAll.setChecked(false);
            btnDeleteSelected.setText("CLEAR SELECTED");
            btnDeleteSelected.setEnabled(true);

            // Turn off the back button trap after deleting
            backCallback.setEnabled(false);
        });
    }

    // --- INNER ADAPTER CLASS --- //
    public class ClimateLogAdapter extends RecyclerView.Adapter<ClimateLogAdapter.LogViewHolder> {
        private List<DocumentSnapshot> logs;
        private Set<String> selectedDocumentIds = new HashSet<>();
        private boolean isSelectionMode = false;
        private SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, h:mm a", Locale.getDefault());
        private OnSelectionChangeListener listener;

        public ClimateLogAdapter(List<DocumentSnapshot> logs, OnSelectionChangeListener listener) {
            this.logs = logs;
            this.listener = listener;
        }

        public void setSelectionModeEnabled(boolean enabled) {
            isSelectionMode = enabled;
            if (!enabled) selectedDocumentIds.clear();
            notifyDataSetChanged();
        }

        public void selectAll() {
            for (DocumentSnapshot doc : logs) selectedDocumentIds.add(doc.getId());
            notifyDataSetChanged();
            listener.onSelectionChanged(selectedDocumentIds.size());
        }

        public void clearSelection() {
            selectedDocumentIds.clear();
            notifyDataSetChanged();
            listener.onSelectionChanged(0);
        }

        public Set<String> getSelectedDocumentIds() { return selectedDocumentIds; }

        @NonNull
        @Override
        public LogViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_climate_log, parent, false);
            return new LogViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull LogViewHolder holder, int position) {
            DocumentSnapshot doc = logs.get(position);
            ClimateLog log = doc.toObject(ClimateLog.class, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE);
            String docId = doc.getId();

            if (log != null) {
                holder.tvBatch.setText(log.getBatchId().replace("_", " "));
                holder.tvTemp.setText(String.format(Locale.getDefault(), "%.1f°C", log.getTemperature()));
                holder.tvHumidity.setText(String.format(Locale.getDefault(), "%.0f%%", log.getHumidity()));
                holder.tvStatus.setText(log.getStatus());

                if (log.getTimestamp() != null) holder.tvTime.setText(sdf.format(log.getTimestamp()));
                else holder.tvTime.setText("Syncing...");

                if (log.getStatus().contains("Warning")) {
                    holder.tvStatus.setTextColor(Color.parseColor("#FF5252"));
                } else {
                    holder.tvStatus.setTextColor(Color.parseColor("#00C35A"));
                }
            }

            holder.checkBox.setVisibility(isSelectionMode ? View.VISIBLE : View.GONE);
            holder.checkBox.setOnCheckedChangeListener(null);
            holder.checkBox.setChecked(selectedDocumentIds.contains(docId));

            holder.itemView.setOnLongClickListener(v -> {
                if (!isSelectionMode) {
                    isSelectionMode = true;
                    selectedDocumentIds.add(docId);
                    notifyDataSetChanged();
                    listener.onSelectionChanged(selectedDocumentIds.size());
                    return true;
                }
                return false;
            });

            holder.itemView.setOnClickListener(v -> {
                if (isSelectionMode) {
                    if (selectedDocumentIds.contains(docId)) {
                        selectedDocumentIds.remove(docId);
                    } else {
                        selectedDocumentIds.add(docId);
                    }
                    notifyDataSetChanged();
                    listener.onSelectionChanged(selectedDocumentIds.size());
                }
            });

            holder.checkBox.setOnClickListener(v -> {
                if (holder.checkBox.isChecked()) selectedDocumentIds.add(docId);
                else selectedDocumentIds.remove(docId);
                listener.onSelectionChanged(selectedDocumentIds.size());
            });
        }

        @Override
        public int getItemCount() { return logs.size(); }

        class LogViewHolder extends RecyclerView.ViewHolder {
            TextView tvBatch, tvTime, tvTemp, tvHumidity, tvStatus;
            CheckBox checkBox;
            public LogViewHolder(@NonNull View itemView) {
                super(itemView);
                tvBatch = itemView.findViewById(R.id.tv_item_batch);
                tvTime = itemView.findViewById(R.id.tv_item_time);
                tvTemp = itemView.findViewById(R.id.tv_item_temp);
                tvHumidity = itemView.findViewById(R.id.tv_item_humidity);
                tvStatus = itemView.findViewById(R.id.tv_item_status);
                checkBox = itemView.findViewById(R.id.checkbox_select);
            }
        }
    }
}