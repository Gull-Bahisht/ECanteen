
package com.example.e_canteen;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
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
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class StudentOrdersFragment extends Fragment
        implements OrderObserver {

    private RecyclerView rvCurrentOrders;
    private RecyclerView rvPreviousOrders;

    private TextView tvNoCurrentOrders;
    private TextView tvNoPreviousOrders;

    private ProgressBar progressOrders;

    private OrderAdapter currentAdapter;
    private OrderAdapter previousAdapter;

    private OrderController orderController;

    private ExecutorService executorService;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(
                R.layout.fragment_student_orders,
                container,
                false
        );

        initializeViews(view);
        setupRecyclerViews();

        return view;
    }

    private void initializeViews(View view) {

        rvCurrentOrders = view.findViewById(
                R.id.rvCurrentOrders);

        rvPreviousOrders = view.findViewById(
                R.id.rvPreviousOrders);

        tvNoCurrentOrders = view.findViewById(
                R.id.tvNoCurrentOrders);

        tvNoPreviousOrders = view.findViewById(
                R.id.tvNoPreviousOrders);

        progressOrders = view.findViewById(
                R.id.progressOrders);
    }

    private void setupRecyclerViews() {

        currentAdapter = new OrderAdapter();
        previousAdapter = new OrderAdapter();

        rvCurrentOrders.setLayoutManager(
                new LinearLayoutManager(requireContext()));

        rvPreviousOrders.setLayoutManager(
                new LinearLayoutManager(requireContext()));

        rvCurrentOrders.setAdapter(currentAdapter);
        rvPreviousOrders.setAdapter(previousAdapter);

        rvCurrentOrders.setNestedScrollingEnabled(false);
        rvPreviousOrders.setNestedScrollingEnabled(false);
    }

    private void setupOrderController() {

        SharedPreferences preferences =
                requireContext().getSharedPreferences(
                        "ECanteenSession",
                        android.content.Context.MODE_PRIVATE
                );

        String studentId = preferences.getString(
                "USER_ID", null);

        String accessToken = preferences.getString(
                "ACCESS_TOKEN", null);

        android.util.Log.d("OrderSession",
                "Student ID exists: " + (studentId != null));

        android.util.Log.d("OrderSession",
                "Access token exists: "
                        + (accessToken != null
                        && !accessToken.isEmpty()));

        if (studentId == null || accessToken == null) {

            progressOrders.setVisibility(View.GONE);

            Toast.makeText(
                    requireContext(),
                    "Please log in again to view your orders.",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        orderController = new OrderController(
                studentId,
                accessToken
        );

        orderController.addObserver(this);

        executorService = Executors.newSingleThreadExecutor();
    }

    @Override
    public void onResume() {
        super.onResume();

        if (orderController == null) {
            setupOrderController();
        }

        if (orderController != null
                && executorService != null
                && !executorService.isShutdown()) {

            loadOrders();
        }
    }

    private void loadOrders() {

        progressOrders.setVisibility(View.VISIBLE);

        tvNoCurrentOrders.setVisibility(View.GONE);
        tvNoPreviousOrders.setVisibility(View.GONE);

        executorService.execute(() -> {

            try {
                orderController.loadOrders();

            } catch (Exception e) {
                android.util.Log.e(
                        "OrderHistory",
                        "Failed to load student orders",
                        e
                );
            }
        });
    }

    @Override
    public void onOrdersLoaded(List<Order> orders) {

        if (!isAdded() || getView() == null) {
            return;
        }

        progressOrders.setVisibility(View.GONE);

        List<Order> currentOrders = new ArrayList<>();
        List<Order> previousOrders = new ArrayList<>();

        for (Order order : orders) {

            OrderStatus status = order.getOrderStatus();

            if (status == OrderStatus.Completed
                    || status == OrderStatus.Cancelled) {

                previousOrders.add(order);

            } else {
                currentOrders.add(order);
            }
        }

        // Update current orders
        currentAdapter.setOrders(currentOrders);

        // Update previous orders
        previousAdapter.setOrders(previousOrders);

        // Show empty messages when needed
        tvNoCurrentOrders.setVisibility(
                currentOrders.isEmpty()
                        ? View.VISIBLE
                        : View.GONE
        );

        tvNoPreviousOrders.setVisibility(
                previousOrders.isEmpty()
                        ? View.VISIBLE
                        : View.GONE
        );
    }

    @Override
    public void onOrderError(String message) {

        if (!isAdded() || getView() == null) {
            return;
        }

        progressOrders.setVisibility(View.GONE);

        Toast.makeText(
                requireContext(),
                "Unable to load orders: " + message,
                Toast.LENGTH_LONG
        ).show();

        if (currentAdapter.getItemCount() == 0) {
            tvNoCurrentOrders.setVisibility(View.VISIBLE);
        }

        if (previousAdapter.getItemCount() == 0) {
            tvNoPreviousOrders.setVisibility(View.VISIBLE);
        }
    }

    @Override
    public void onDestroyView() {

        if (orderController != null) {
            orderController.removeObserver(this);
        }

        if (executorService != null) {
            executorService.shutdownNow();
            executorService = null;
        }

        orderController = null;

        rvCurrentOrders = null;
        rvPreviousOrders = null;

        super.onDestroyView();
    }
}
