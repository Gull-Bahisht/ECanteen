package com.example.e_canteen;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.e_canteen.model.OrderSummary;
import com.example.e_canteen.model.PaymentStatus;
import com.example.e_canteen.repository.OrderRepository;
import com.example.e_canteen.util.OrderUi;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Student orders: shows every order with its live payment status. */
public class StudentOrdersFragment extends Fragment {

    private LinearLayout llOrders;
    private TextView tvEmpty;
    private ExecutorService executor;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        View view = inflater.inflate(
                R.layout.fragment_student_orders, container, false);

        llOrders = view.findViewById(R.id.llOrdersContainer);
        tvEmpty = view.findViewById(R.id.tvOrdersEmpty);
        executor = Executors.newSingleThreadExecutor();

        return view;
    }

    // Reload every time the screen comes back (e.g. after uploading a
    // screenshot, or when staff may have changed the status).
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

        String studentId = prefs.getString("USER_ID", null);
        String token = prefs.getString("ACCESS_TOKEN", null);

        if (studentId == null || token == null) {
            tvEmpty.setText("Please log in again.");
            return;
        }

        executor.execute(() -> {
            try {
                List<OrderSummary> orders =
                        new OrderRepository(token).getStudentOrders(studentId);

                runOnUi(() -> showOrders(orders));

            } catch (Exception e) {
                runOnUi(() -> tvEmpty.setText(
                        "Could not load your orders.\n"
                                + OrderRepository.friendlyError(e)));
            }
        });
    }

    private void showOrders(List<OrderSummary> orders) {

        llOrders.removeAllViews();

        if (orders.isEmpty()) {
            tvEmpty.setVisibility(View.VISIBLE);
            tvEmpty.setText("You have no orders yet.");
            return;
        }

        tvEmpty.setVisibility(View.GONE);

        LayoutInflater inflater = LayoutInflater.from(requireContext());

        for (OrderSummary order : orders) {
            View row = inflater.inflate(
                    R.layout.item_student_order, llOrders, false);

            bindRow(row, order);
            llOrders.addView(row);
        }
    }

    private void bindRow(View row, OrderSummary o) {

        ((TextView) row.findViewById(R.id.tvOrderNumber))
                .setText("Order #" + o.orderNumber);
        ((TextView) row.findViewById(R.id.tvOrderDate))
                .setText(OrderUi.shortDate(o.createdAt));
        ((TextView) row.findViewById(R.id.tvOrderStatus))
                .setText(OrderUi.orderStatusLabel(o.orderStatus));
        ((TextView) row.findViewById(R.id.tvOrderItems))
                .setText(o.itemsText);
        ((TextView) row.findViewById(R.id.tvOrderTotal))
                .setText("Total: " + OrderUi.money(o.totalAmount));

        TextView tvPayment = row.findViewById(R.id.tvPaymentStatus);
        TextView tvRemarks = row.findViewById(R.id.tvPaymentRemarks);
        Button btnUpload = row.findViewById(R.id.btnUploadPayment);

        boolean cancelled = "Cancelled".equals(o.orderStatus);

        tvRemarks.setVisibility(View.GONE);
        btnUpload.setVisibility(View.GONE);

        if (o.paymentStatus == PaymentStatus.Verified) {

            tvPayment.setText("Payment: Verified");
            tvPayment.setTextColor(requireContext().getColor(R.color.success));

        } else if (o.paymentStatus == PaymentStatus.Rejected) {

            tvPayment.setText("Payment: Rejected by staff");
            tvPayment.setTextColor(requireContext().getColor(R.color.error));

            if (o.remarks != null && !o.remarks.isEmpty()) {
                tvRemarks.setText("Reason: " + o.remarks);
                tvRemarks.setVisibility(View.VISIBLE);
            }

            if (!cancelled) {
                showUploadButton(btnUpload, o, "Upload new screenshot");
            }

        } else if (!o.hasReceipt()) {

            tvPayment.setText("Payment: Not submitted yet");
            tvPayment.setTextColor(requireContext().getColor(R.color.warning));

            if (!cancelled) {
                showUploadButton(btnUpload, o, "Upload payment screenshot");
            }

        } else {

            tvPayment.setText("Payment: Submitted, awaiting staff verification");
            tvPayment.setTextColor(requireContext().getColor(R.color.warning));
        }
    }

    private void showUploadButton(Button button, OrderSummary o, String text) {

        button.setText(text);
        button.setVisibility(View.VISIBLE);

        button.setOnClickListener(v -> {
            Intent intent = new Intent(
                    requireContext(), PaymentReceiptActivity.class);

            intent.putExtra(
                    PaymentReceiptActivity.EXTRA_ORDER_ID, o.orderId);

            startActivity(intent);
        });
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
    }
}
