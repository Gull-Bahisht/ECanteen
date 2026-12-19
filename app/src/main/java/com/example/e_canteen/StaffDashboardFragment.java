
package com.example.e_canteen;

import android.app.Activity;
import android.content.SharedPreferences;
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
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class StaffDashboardFragment extends Fragment {

    private TextView tvGreeting;
    private TextView tvTotalOrders;
    private TextView tvPending;
    private TextView tvPreparing;
    private TextView tvReady;
    private TextView tvCompleted;
    private TextView tvMessage;
    private TextView tvRecentOrdersEmpty;

    private ProgressBar progressBar;
    private RecyclerView rvRecentOrders;

    private DashboardRecentOrderAdapter recentOrderAdapter;

    private ExecutorService executor;
    private Handler mainHandler;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {

        View view = inflater.inflate(
                R.layout.fragment_staff_dashboard,
                container,
                false
        );

        tvGreeting = view.findViewById(R.id.tvStaffGreeting);

        tvTotalOrders = view.findViewById(R.id.tvTotalOrdersCount);
        tvPending = view.findViewById(R.id.tvPendingCount);
        tvPreparing = view.findViewById(R.id.tvPreparingCount);
        tvReady = view.findViewById(R.id.tvReadyCount);
        tvCompleted = view.findViewById(R.id.tvCompletedCount);

        tvMessage = view.findViewById(R.id.tvDashboardMessage);
        progressBar = view.findViewById(R.id.progressStaffDashboard);

        rvRecentOrders = view.findViewById(
                R.id.rvDashboardRecentOrders
        );

        tvRecentOrdersEmpty = view.findViewById(
                R.id.tvRecentOrdersEmpty
        );

        rvRecentOrders.setLayoutManager(
                new LinearLayoutManager(requireContext())
        );

        recentOrderAdapter = new DashboardRecentOrderAdapter(
                new ArrayList<>()
        );

        rvRecentOrders.setAdapter(recentOrderAdapter);

        executor = Executors.newSingleThreadExecutor();
        mainHandler = new Handler(Looper.getMainLooper());

        SharedPreferences preferences =
                requireActivity().getSharedPreferences(
                        "ECanteenSession",
                        Activity.MODE_PRIVATE
                );

        String name = preferences.getString("USER_NAME", "Staff");

        tvGreeting.setText("Welcome back, " + name + "! 👋");

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        loadDashboardStatistics();
    }

    private void loadDashboardStatistics() {

        SharedPreferences preferences =
                requireActivity().getSharedPreferences(
                        "ECanteenSession",
                        Activity.MODE_PRIVATE
                );

        String accessToken =
                preferences.getString("ACCESS_TOKEN", "");

        if (accessToken.isEmpty()) {
            tvMessage.setText(
                    "Please log in again to load dashboard data."
            );
            return;
        }

        progressBar.setVisibility(View.VISIBLE);
        tvMessage.setText("");

        executor.execute(() -> {

            try {

                JSONArray orders = SupabaseClient.getArray(
                        "/rest/v1/orders?select=order_id,order_number,student_id,total_amount,order_status,order_date&order=order_date.desc.nullslast",
                        accessToken
                );

                int total = orders.length();
                int pending = 0;
                int preparing = 0;
                int ready = 0;
                int completed = 0;

                List<JSONObject> recentOrders = new ArrayList<>();

                for (int i = 0; i < orders.length(); i++) {

                    JSONObject order = orders.getJSONObject(i);

                    String status = order.optString(
                            "order_status",
                            ""
                    );

                    if (status.equalsIgnoreCase("Confirmed")
                            || status.equalsIgnoreCase("PendingPayment")) {

                        pending++;

                    } else if (status.equalsIgnoreCase("Preparing")) {

                        preparing++;

                    } else if (status.equalsIgnoreCase("Ready")) {

                        ready++;

                    } else if (status.equalsIgnoreCase("Completed")) {

                        completed++;
                    }

                    // Keep only the latest five orders.
                    if (recentOrders.size() < 5) {
                        recentOrders.add(order);
                    }
                }

                final int finalTotal = total;
                final int finalPending = pending;
                final int finalPreparing = preparing;
                final int finalReady = ready;
                final int finalCompleted = completed;

                mainHandler.post(() -> {

                    if (!isAdded()) return;

                    tvTotalOrders.setText(String.valueOf(finalTotal));
                    tvPending.setText(String.valueOf(finalPending));
                    tvPreparing.setText(String.valueOf(finalPreparing));
                    tvReady.setText(String.valueOf(finalReady));
                    tvCompleted.setText(String.valueOf(finalCompleted));

                    recentOrderAdapter =
                            new DashboardRecentOrderAdapter(recentOrders);

                    rvRecentOrders.setAdapter(recentOrderAdapter);

                    if (recentOrders.isEmpty()) {
                        tvRecentOrdersEmpty.setVisibility(View.VISIBLE);
                        rvRecentOrders.setVisibility(View.GONE);
                    } else {
                        tvRecentOrdersEmpty.setVisibility(View.GONE);
                        rvRecentOrders.setVisibility(View.VISIBLE);
                    }

                    progressBar.setVisibility(View.GONE);
                    tvMessage.setText("");

                });

            } catch (Exception e) {

                mainHandler.post(() -> {

                    if (!isAdded()) return;

                    progressBar.setVisibility(View.GONE);
                    tvMessage.setText(
                            "Unable to load dashboard: " + e.getMessage()
                    );

                });
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();

        if (executor != null) {
            executor.shutdownNow();
        }
    }
}
