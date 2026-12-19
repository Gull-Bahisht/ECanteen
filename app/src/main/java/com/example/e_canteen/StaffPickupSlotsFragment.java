
package com.example.e_canteen;

import android.app.DatePickerDialog;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.e_canteen.model.PickupSlot;
import com.example.e_canteen.repository.SupabasePickupSlotRepository;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class StaffPickupSlotsFragment extends Fragment {

    private Button btnSelectDate;
    private TextView tvTotalSlots, tvAvailableSlots,
            tvFullSlots, tvMessage;

    private ProgressBar progressBar;
    private RecyclerView recyclerView;

    private StaffPickupSlotAdapter adapter;

    private SupabasePickupSlotRepository repository;

    private ExecutorService executor;
    private final Handler mainHandler =
            new Handler(Looper.getMainLooper());

    private String selectedDate;
    private String accessToken;

    private final List<PickupSlot> pickupSlots = new ArrayList<>();

    public StaffPickupSlotsFragment() {
        // Required empty public constructor
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        return inflater.inflate(
                R.layout.fragment_staff_pickup_slots,
                container,
                false
        );
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState) {

        super.onViewCreated(view, savedInstanceState);

        executor = Executors.newSingleThreadExecutor();

        initializeViews(view);
        initializeSession();
        initializeRecyclerView();

        selectedDate = getTodayDate();
        updateDateButton();

        btnSelectDate.setOnClickListener(v ->
                showDatePicker()
        );

        loadPickupSlots();
    }

    private void initializeViews(View view) {

        btnSelectDate = view.findViewById(
                R.id.btnSelectPickupDate);

        tvTotalSlots = view.findViewById(
                R.id.tvTotalPickupSlots);

        tvAvailableSlots = view.findViewById(
                R.id.tvAvailablePickupSlots);

        tvFullSlots = view.findViewById(
                R.id.tvFullPickupSlots);

        tvMessage = view.findViewById(
                R.id.tvPickupSlotsMessage);

        progressBar = view.findViewById(
                R.id.progressPickupSlots);

        recyclerView = view.findViewById(
                R.id.rvStaffPickupSlots);
    }

    private void initializeSession() {

        SharedPreferences preferences =
                requireContext().getSharedPreferences(
                        "ECanteenSession",
                        android.content.Context.MODE_PRIVATE
                );

        accessToken = preferences.getString(
                "ACCESS_TOKEN", null
        );

        if (accessToken != null) {
            repository =
                    new SupabasePickupSlotRepository(accessToken);
        }
    }

    private void initializeRecyclerView() {

        recyclerView.setLayoutManager(
                new LinearLayoutManager(requireContext())
        );

        adapter = new StaffPickupSlotAdapter(
                pickupSlots,
                this::updateSlotAvailability
        );

        recyclerView.setAdapter(adapter);
    }

    private String getTodayDate() {

        SimpleDateFormat formatter =
                new SimpleDateFormat("yyyy-MM-dd", Locale.US);

        formatter.setTimeZone(
                java.util.TimeZone.getTimeZone("Asia/Karachi")
        );

        return formatter.format(new java.util.Date());
    }

    private void updateDateButton() {

        btnSelectDate.setText(
                "Selected Date: " + selectedDate
        );
    }

    private void showDatePicker() {

        Calendar calendar = Calendar.getInstance(
                java.util.TimeZone.getTimeZone("Asia/Karachi")
        );

        String[] parts = selectedDate.split("-");

        int year = Integer.parseInt(parts[0]);
        int month = Integer.parseInt(parts[1]) - 1;
        int day = Integer.parseInt(parts[2]);

        DatePickerDialog datePickerDialog =
                new DatePickerDialog(
                        requireContext(),
                        (picker, selectedYear,
                         selectedMonth, selectedDay) -> {

                            selectedDate = String.format(
                                    Locale.US,
                                    "%04d-%02d-%02d",
                                    selectedYear,
                                    selectedMonth + 1,
                                    selectedDay
                            );

                            updateDateButton();
                            loadPickupSlots();
                        },
                        year,
                        month,
                        day
                );

        datePickerDialog.getDatePicker().setMinDate(
                calendar.getTimeInMillis()
        );

        datePickerDialog.show();
    }

    private void loadPickupSlots() {

        if (repository == null) {
            tvMessage.setText(
                    "Session expired. Please log in again."
            );

            tvMessage.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);
            return;
        }

        progressBar.setVisibility(View.VISIBLE);
        tvMessage.setVisibility(View.GONE);
        recyclerView.setVisibility(View.GONE);

        String requestedDate = selectedDate;

        executor.execute(() -> {

            try {

                List<PickupSlot> slots =
                        repository.getAllSlots(requestedDate);

                mainHandler.post(() -> {

                    if (!isAdded()
                            || !requestedDate.equals(selectedDate)) {
                        return;
                    }

                    pickupSlots.clear();
                    pickupSlots.addAll(slots);

                    adapter.notifyDataSetChanged();

                    updateSummary(slots);

                    progressBar.setVisibility(View.GONE);

                    if (slots.isEmpty()) {

                        recyclerView.setVisibility(View.GONE);
                        tvMessage.setText(
                                "No pickup slots found for this date."
                        );
                        tvMessage.setVisibility(View.VISIBLE);

                    } else {

                        tvMessage.setVisibility(View.GONE);
                        recyclerView.setVisibility(View.VISIBLE);
                    }
                });

            } catch (Exception e) {

                mainHandler.post(() -> {

                    if (!isAdded()
                            || !requestedDate.equals(selectedDate)) {
                        return;
                    }

                    progressBar.setVisibility(View.GONE);
                    recyclerView.setVisibility(View.GONE);

                    tvMessage.setText(
                            "Unable to load pickup slots. Please try again."
                    );

                    tvMessage.setVisibility(View.VISIBLE);

                    Toast.makeText(
                            requireContext(),
                            e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
            }
        });
    }

    private void updateSummary(List<PickupSlot> slots) {

        int total = slots.size();
        int available = 0;
        int full = 0;

        for (PickupSlot slot : slots) {

            if (!slot.isActive()) {
                continue;
            }

            if (slot.getBookedCount() >= slot.getCapacity()) {
                full++;
            } else {
                available++;
            }
        }

        tvTotalSlots.setText(String.valueOf(total));
        tvAvailableSlots.setText(String.valueOf(available));
        tvFullSlots.setText(String.valueOf(full));
    }

    private void updateSlotAvailability(
            PickupSlot slot, boolean isActive) {

        if (repository == null) {
            Toast.makeText(
                    requireContext(),
                    "Session expired. Please log in again.",
                    Toast.LENGTH_SHORT
            ).show();

            loadPickupSlots();
            return;
        }

        executor.execute(() -> {

            try {

                repository.updateSlotAvailability(
                        slot.getSlotId(),
                        isActive
                );

                mainHandler.post(() -> {

                    if (!isAdded()) {
                        return;
                    }

                    Toast.makeText(
                            requireContext(),
                            isActive
                                    ? "Pickup slot activated."
                                    : "Pickup slot deactivated.",
                            Toast.LENGTH_SHORT
                    ).show();

                    loadPickupSlots();
                });

            } catch (Exception e) {

                mainHandler.post(() -> {

                    if (!isAdded()) {
                        return;
                    }

                    Toast.makeText(
                            requireContext(),
                            "Could not update slot: " + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();

                    // Reload the actual database state.
                    loadPickupSlots();
                });
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();

        if (executor != null) {
            executor.shutdownNow();
            executor = null;
        }
    }
}
