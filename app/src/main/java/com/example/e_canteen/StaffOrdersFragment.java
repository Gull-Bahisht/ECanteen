
package com.example.e_canteen;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.e_canteen.controller.OrderController;
import com.example.e_canteen.controller.OrderObserver;
import com.example.e_canteen.model.Order;
import com.example.e_canteen.model.OrderStatus;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class StaffOrdersFragment extends Fragment
        implements OrderObserver {

    private EditText etSearch;
    private ProgressBar progressBar;
    private TextView tvEmpty;
    private RecyclerView rvOrders;

    private Button btnAll, btnPending, btnPreparing,
            btnReady, btnCompleted;

    private OrderController orderController;
    private StaffOrderAdapter adapter;

    private ExecutorService executor;

    private final List<Order> allOrders = new ArrayList<>();

    private String selectedFilter = "ALL";
    private String searchQuery = "";

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {

        View view = inflater.inflate(
                R.layout.fragment_staff_orders,
                container,
                false
        );

        initializeViews(view);
        setupRecyclerView();
        setupFilters();
        setupSearch();

        SharedPreferences preferences =
                requireContext().getSharedPreferences(
                        "ECanteenSession",
                        android.content.Context.MODE_PRIVATE
                );

        String accessToken =
                preferences.getString("ACCESS_TOKEN", "");

        if (accessToken == null || accessToken.trim().isEmpty()) {

            Toast.makeText(
                    requireContext(),
                    "Session expired. Please log in again.",
                    Toast.LENGTH_LONG
            ).show();

            return view;
        }

        executor = Executors.newSingleThreadExecutor();

        orderController = OrderController.forStaff(accessToken);
        orderController.addObserver(this);

        loadOrders();

        return view;
    }

    // Initialize XML views
    private void initializeViews(View view) {

        etSearch = view.findViewById(R.id.etStaffOrderSearch);
        progressBar = view.findViewById(R.id.progressStaffOrders);
        tvEmpty = view.findViewById(R.id.tvStaffOrdersEmpty);
        rvOrders = view.findViewById(R.id.rvStaffOrders);

        btnAll = view.findViewById(R.id.filterAllOrders);
        btnPending = view.findViewById(R.id.filterPendingOrders);
        btnPreparing = view.findViewById(R.id.filterPreparingOrders);
        btnReady = view.findViewById(R.id.filterReadyOrders);
        btnCompleted = view.findViewById(R.id.filterCompletedOrders);
    }

    // Setup RecyclerView and adapter listeners
    private void setupRecyclerView() {

        adapter = new StaffOrderAdapter(
                new HashMap<>(),
                new StaffOrderAdapter.StaffOrderListener() {

                    @Override
                    public void onUpdateStatus(
                            Order order,
                            OrderStatus newStatus
                    ) {
                        updateOrderStatus(order, newStatus);
                    }

                    @Override
                    public void onMarkPaid(Order order) {
                        markOrderPaid(order);
                    }
                }
        );

        rvOrders.setLayoutManager(
                new LinearLayoutManager(requireContext()));

        rvOrders.setAdapter(adapter);
    }

    // Setup order filters
    private void setupFilters() {

        btnAll.setOnClickListener(v -> selectFilter("ALL"));

        btnPending.setOnClickListener(v -> selectFilter("PENDING"));

        btnPreparing.setOnClickListener(v -> selectFilter("PREPARING"));

        btnReady.setOnClickListener(v -> selectFilter("READY"));

        btnCompleted.setOnClickListener(v -> selectFilter("COMPLETED"));
    }

    private void selectFilter(String filter) {

        selectedFilter = filter;
        applyFilters();
    }

    // Setup search
    private void setupSearch() {

        etSearch.addTextChangedListener(new TextWatcher() {

            @Override
            public void beforeTextChanged(
                    CharSequence s,
                    int start,
                    int count,
                    int after
            ) {
            }

            @Override
            public void onTextChanged(
                    CharSequence s,
                    int start,
                    int before,
                    int count
            ) {

                searchQuery = s.toString().trim().toLowerCase();
                applyFilters();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    // Load orders through controller
    private void loadOrders() {

        if (orderController == null || executor == null
                || executor.isShutdown()) {
            return;
        }

        showLoading(true);

        executor.execute(() -> {

            try {

                orderController.loadOrders();

            } catch (Exception e) {

                android.util.Log.e(
                        "StaffOrders",
                        "Unable to load orders",
                        e
                );
            }
        });
    }

    // Called when orders are successfully loaded
    @Override
    public void onOrdersLoaded(List<Order> orders) {

        if (!isAdded()) return;

        allOrders.clear();
        allOrders.addAll(orders);

        showLoading(false);
        applyFilters();
    }

    // Called when loading orders fails
    @Override
    public void onOrderError(String message) {

        if (!isAdded()) return;

        showLoading(false);

        Toast.makeText(
                requireContext(),
                "Order error: " + message,
                Toast.LENGTH_LONG
        ).show();

        if (allOrders.isEmpty()) {
            tvEmpty.setText(
                    "Unable to load orders. Please try again.");
            tvEmpty.setVisibility(View.VISIBLE);
        }
    }

    // Called after order status updates
    @Override
    public void onOrderStatusUpdated(Order order) {

        if (!isAdded()) return;

        Toast.makeText(
                requireContext(),
                "Order status updated successfully!",
                Toast.LENGTH_SHORT
        ).show();
    }

    // Apply selected filter and search query
    private void applyFilters() {

        List<Order> filteredOrders = new ArrayList<>();

        for (Order order : allOrders) {

            String status = order.getOrderStatus().name();

            boolean matchesFilter;

            switch (selectedFilter) {

                case "PENDING":
                    matchesFilter =
                            status.equals("PendingPayment")
                                    || status.equals("Confirmed");
                    break;

                case "PREPARING":
                    matchesFilter = status.equals("Preparing");
                    break;

                case "READY":
                    matchesFilter = status.equals("Ready");
                    break;

                case "COMPLETED":
                    matchesFilter = status.equals("Completed");
                    break;

                default:
                    matchesFilter = true;
                    break;
            }

            String orderNumber =
                    order.getOrderNumber() == null
                            ? ""
                            : order.getOrderNumber().toLowerCase();

            String studentId =
                    order.getStudentId() == null
                            ? ""
                            : order.getStudentId().toLowerCase();

            boolean matchesSearch =
                    orderNumber.contains(searchQuery)
                            || studentId.contains(searchQuery);

            if (matchesFilter && matchesSearch) {
                filteredOrders.add(order);
            }
        }

        adapter.setOrders(filteredOrders);

        if (filteredOrders.isEmpty()) {

            tvEmpty.setText("No orders found.");
            tvEmpty.setVisibility(View.VISIBLE);
            rvOrders.setVisibility(View.GONE);

        } else {

            tvEmpty.setVisibility(View.GONE);
            rvOrders.setVisibility(View.VISIBLE);
        }
    }

    // Update order status
    private void updateOrderStatus(
            Order order,
            OrderStatus newStatus
    ) {

        if (orderController == null || executor == null
                || executor.isShutdown()) {
            return;
        }

        showLoading(true);

        executor.execute(() -> {

            try {

                orderController.updateOrderStatus(
                        order.getOrderId(),
                        newStatus
                );

            } catch (Exception e) {

                android.util.Log.e(
                        "StaffOrders",
                        "Status update failed",
                        e
                );

                if (isAdded()) {
                    requireActivity().runOnUiThread(() -> {

                        if (isAdded()) {
                            showLoading(false);

                            Toast.makeText(
                                    requireContext(),
                                    "Could not update order status.",
                                    Toast.LENGTH_SHORT
                            ).show();
                        }
                    });
                }
            }
        });
    }

    // Mark cash as collected
    private void markOrderPaid(Order order) {

        if (orderController == null || executor == null
                || executor.isShutdown()) {
            return;
        }

        showLoading(true);

        executor.execute(() -> {

            try {

                orderController.markOrderPaid(order.getOrderId());

                if (isAdded()) {
                    requireActivity().runOnUiThread(() -> {

                        if (isAdded()) {
                            Toast.makeText(
                                    requireContext(),
                                    "Cash collected successfully!",
                                    Toast.LENGTH_SHORT
                            ).show();
                        }
                    });
                }

            } catch (Exception e) {

                android.util.Log.e(
                        "StaffOrders",
                        "Cash collection update failed",
                        e
                );

                if (isAdded()) {
                    requireActivity().runOnUiThread(() -> {

                        if (isAdded()) {
                            showLoading(false);

                            Toast.makeText(
                                    requireContext(),
                                    "Could not update cash collection.",
                                    Toast.LENGTH_SHORT
                            ).show();
                        }
                    });
                }
            }
        });
    }

    // Show or hide loading indicator
    private void showLoading(boolean loading) {

        if (!isAdded() || progressBar == null) return;

        progressBar.setVisibility(
                loading ? View.VISIBLE : View.GONE
        );
    }

    @Override
    public void onResume() {
        super.onResume();

        if (orderController != null) {
            loadOrders();
        }
    }

    @Override
    public void onDestroyView() {

        if (orderController != null) {
            orderController.removeObserver(this);
        }

        if (executor != null) {
            executor.shutdownNow();
        }

        super.onDestroyView();
    }
}
