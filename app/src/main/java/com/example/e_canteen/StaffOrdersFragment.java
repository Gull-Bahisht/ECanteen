package com.example.e_canteen;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.e_canteen.model.OrderSummary;
import com.example.e_canteen.model.PaymentStatus;
import com.example.e_canteen.repository.OrderRepository;
import com.example.e_canteen.util.OrderUi;
import com.example.e_canteen.util.StaffOrderActions;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Staff orders: review queue with uploaded payment screenshots. */
public class StaffOrdersFragment extends Fragment {

    // null = show all, otherwise the order_status to show
    private String statusFilter = null;
    private String searchText = "";

    private final List<OrderSummary> allOrders = new ArrayList<>();

    private LinearLayout llOrders;
    private TextView tvEmpty;
    private EditText etSearch;
    private TextView[] filterViews;
    private String[] filterValues;
    private ExecutorService executor;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        View view = inflater.inflate(
                R.layout.fragment_staff_orders, container, false);

        llOrders = view.findViewById(R.id.llStaffOrders);
        tvEmpty = view.findViewById(R.id.tvStaffOrdersEmpty);
        etSearch = view.findViewById(R.id.etStaffOrderSearch);
        executor = Executors.newSingleThreadExecutor();

        filterViews = new TextView[]{
                view.findViewById(R.id.filterAllOrders),
                view.findViewById(R.id.filterPendingOrders),
                view.findViewById(R.id.filterConfirmedOrders),
                view.findViewById(R.id.filterPreparingOrders),
                view.findViewById(R.id.filterReadyOrders),
                view.findViewById(R.id.filterCompletedOrders)
        };

        filterValues = new String[]{
                null, "PendingPayment", "Confirmed", "Preparing", "Ready", "Completed"
        };

        for (int i = 0; i < filterViews.length; i++) {
            final int index = i;

            filterViews[i].setOnClickListener(v -> {
                statusFilter = filterValues[index];
                updateFilterStyles();
                render();
            });
        }

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(
                    CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(
                    CharSequence s, int start, int before, int count) {
                searchText = s.toString().trim().toLowerCase(Locale.ROOT);
                render();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        updateFilterStyles();

        return view;
    }

    // Reload when returning from the review screen so the list is current.
    @Override
    public void onResume() {
        super.onResume();
        loadOrders();
    }

    private void loadOrders() {

        if (executor == null || executor.isShutdown()) {
            return;
        }

        SharedPreferences prefs = requireActivity().getSharedPreferences(
                "ECanteenSession", Context.MODE_PRIVATE);

        String token = prefs.getString("ACCESS_TOKEN", null);

        if (token == null) {
            tvEmpty.setText("Please log in again.");
            return;
        }

        executor.execute(() -> {
            try {
                List<OrderSummary> orders =
                        new OrderRepository(token).getAllOrders();

                runOnUi(() -> {
                    allOrders.clear();
                    allOrders.addAll(orders);
                    render();
                });

            } catch (Exception e) {
                runOnUi(() -> {
                    tvEmpty.setVisibility(View.VISIBLE);
                    tvEmpty.setText("Could not load orders.\n"
                            + OrderRepository.friendlyError(e));
                });
            }
        });
    }

    private void render() {

        if (llOrders == null) {
            return;
        }

        llOrders.removeAllViews();

        LayoutInflater inflater = LayoutInflater.from(requireContext());
        int shown = 0;

        for (OrderSummary o : allOrders) {

            if (statusFilter != null && !statusFilter.equals(o.orderStatus)) {
                continue;
            }

            if (!searchText.isEmpty()
                    && !o.orderNumber.toLowerCase(Locale.ROOT)
                    .contains(searchText)
                    && !o.studentName.toLowerCase(Locale.ROOT)
                    .contains(searchText)) {
                continue;
            }

            View row = inflater.inflate(
                    R.layout.item_staff_order, llOrders, false);

            bindRow(row, o);
            llOrders.addView(row);
            shown++;
        }

        tvEmpty.setVisibility(shown == 0 ? View.VISIBLE : View.GONE);
        tvEmpty.setText("No orders found.");
    }

    private void bindRow(View row, OrderSummary o) {

        ((TextView) row.findViewById(R.id.tvStaffOrderNumber))
                .setText(o.orderNumber);
        ((TextView) row.findViewById(R.id.tvStaffOrderStatus))
                .setText(OrderUi.orderStatusLabel(o.orderStatus));
        ((TextView) row.findViewById(R.id.tvStaffStudent))
                .setText("Student: " + o.studentName);
        ((TextView) row.findViewById(R.id.tvStaffItems))
                .setText(o.itemsText);
        ((TextView) row.findViewById(R.id.tvStaffTotal))
                .setText("Total: " + OrderUi.money(o.totalAmount));

        bindAdvanceButton(row, o);
        bindUnpaidActions(row, o);

        TextView tvPayment = row.findViewById(R.id.tvStaffPaymentStatus);
        Button btnReview = row.findViewById(R.id.btnStaffReviewPayment);

        if (!o.hasReceipt()) {

            tvPayment.setText("No payment receipt uploaded yet");
            tvPayment.setTextColor(
                    requireContext().getColor(R.color.text_secondary));
            btnReview.setVisibility(View.GONE);
            return;
        }

        btnReview.setVisibility(View.VISIBLE);

        if (o.receiptStatus == PaymentStatus.Verified) {

            tvPayment.setText("Payment: Verified");
            tvPayment.setTextColor(requireContext().getColor(R.color.success));
            btnReview.setText("View receipt");

        } else if (o.receiptStatus == PaymentStatus.Rejected) {

            tvPayment.setText("Payment: Rejected");
            tvPayment.setTextColor(requireContext().getColor(R.color.error));
            btnReview.setText("View receipt");

        } else {

            tvPayment.setText("Payment: Awaiting verification");
            tvPayment.setTextColor(requireContext().getColor(R.color.warning));
            btnReview.setText("Review payment");
        }

        btnReview.setOnClickListener(v -> {
            Intent intent = new Intent(
                    requireContext(), ReceiptReviewActivity.class);

            intent.putExtra(ReceiptReviewActivity.EXTRA_ORDER_ID, o.orderId);
            startActivity(intent);
        });
    }

    // Orders with no receipt to review: request one, or cancel the order.
    private void bindUnpaidActions(View row, OrderSummary o) {

        View box = row.findViewById(R.id.llStaffUnpaidActions);

        if (!StaffOrderActions.needsReceipt(o)) {
            box.setVisibility(View.GONE);
            return;
        }

        SharedPreferences prefs = requireActivity().getSharedPreferences(
                "ECanteenSession", Context.MODE_PRIVATE);

        String token = prefs.getString("ACCESS_TOKEN", null);

        box.setVisibility(View.VISIBLE);

        row.findViewById(R.id.btnStaffRequestReceipt).setOnClickListener(v ->
                StaffOrderActions.requestReceipt(
                        requireActivity(), token, o, null));

        row.findViewById(R.id.btnStaffCancelOrder).setOnClickListener(v ->
                StaffOrderActions.cancelOrder(
                        requireActivity(), token, o, this::loadOrders));
    }

    // The next step for a paid order: Confirmed -> Preparing -> Ready -> Completed
    private void bindAdvanceButton(View row, OrderSummary o) {

        Button btn = row.findViewById(R.id.btnStaffAdvanceStatus);

        String next;
        String label;

        if ("Confirmed".equals(o.orderStatus)) {
            next = "Preparing";
            label = "Start preparing";
        } else if ("Preparing".equals(o.orderStatus)) {
            next = "Ready";
            label = "Mark as ready for pickup";
        } else if ("Ready".equals(o.orderStatus)) {
            next = "Completed";
            label = "Mark as completed";
        } else {
            btn.setVisibility(View.GONE);
            return;
        }

        btn.setVisibility(View.VISIBLE);
        btn.setEnabled(true);
        btn.setAlpha(1f);
        btn.setText(label);

        btn.setOnClickListener(v -> updateStatus(btn, o, next));
    }

    private void updateStatus(Button btn, OrderSummary o, String next) {

        if (executor == null || executor.isShutdown()) {
            return;
        }

        SharedPreferences prefs = requireActivity().getSharedPreferences(
                "ECanteenSession", Context.MODE_PRIVATE);

        String token = prefs.getString("ACCESS_TOKEN", null);

        if (token == null) {
            Toast.makeText(requireContext(), "Please log in again.",
                    Toast.LENGTH_LONG).show();
            return;
        }

        btn.setEnabled(false);
        btn.setAlpha(0.5f);

        executor.execute(() -> {
            try {
                new OrderRepository(token)
                        .updateOrderStatus(o.orderId, next);

                runOnUi(() -> {
                    Toast.makeText(requireContext(),
                            o.orderNumber + " marked as "
                                    + OrderUi.orderStatusLabel(next) + ".",
                            Toast.LENGTH_SHORT).show();
                    loadOrders();
                });

            } catch (Exception e) {
                runOnUi(() -> {
                    btn.setEnabled(true);
                    btn.setAlpha(1f);
                    Toast.makeText(requireContext(),
                            OrderRepository.friendlyError(e),
                            Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void updateFilterStyles() {

        for (int i = 0; i < filterViews.length; i++) {

            boolean active = java.util.Objects.equals(
                    filterValues[i], statusFilter);

            filterViews[i].setBackgroundResource(active
                    ? R.drawable.bg_button_gradient
                    : R.drawable.bg_card);

            filterViews[i].setTextColor(requireContext().getColor(active
                    ? R.color.white
                    : R.color.text_primary));
        }
    }

    private void runOnUi(Runnable action) {

        if (isAdded() && getActivity() != null) {
            getActivity().runOnUiThread(() -> {
                if (isAdded() && llOrders != null) {
                    action.run();
                }
            });
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();

        if (executor != null) {
            executor.shutdownNow();
            executor = null;
        }

        llOrders = null;
        tvEmpty = null;
        etSearch = null;
        filterViews = null;
    }
}
