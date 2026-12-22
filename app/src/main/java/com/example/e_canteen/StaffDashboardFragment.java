package com.example.e_canteen;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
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
import com.example.e_canteen.util.SessionManager;
import com.example.e_canteen.util.StaffOrderActions;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Staff dashboard: live counts, upcoming orders and popular items. */
public class StaffDashboardFragment extends Fragment {

    private static final int UPCOMING_LIMIT = 5;

    private TextView tvPending;
    private TextView tvPreparing;
    private TextView tvReady;
    private TextView tvCompleted;
    private TextView tvUpcomingEmpty;
    private LinearLayout llUpcoming;
    private LinearLayout llPopular;

    private ExecutorService executor;
    private String token;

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

        TextView tvGreeting =
                view.findViewById(R.id.tvStaffGreeting);

        SharedPreferences preferences =
                requireActivity().getSharedPreferences(
                        "ECanteenSession",
                        Activity.MODE_PRIVATE
                );

        String name = preferences.getString(
                "USER_NAME",
                "Staff"
        );

        token = preferences.getString("ACCESS_TOKEN", null);

        tvGreeting.setText("Welcome back, " + name + "! 👋");

        view.findViewById(R.id.btnStaffLogout).setOnClickListener(v ->
                SessionManager.confirmLogout(requireActivity()));

        tvPending = view.findViewById(R.id.tvPendingCount);
        tvPreparing = view.findViewById(R.id.tvPreparingCount);
        tvReady = view.findViewById(R.id.tvReadyCount);
        tvCompleted = view.findViewById(R.id.tvCompletedCount);
        tvUpcomingEmpty = view.findViewById(R.id.tvUpcomingEmpty);
        llUpcoming = view.findViewById(R.id.llUpcomingOrders);
        llPopular = view.findViewById(R.id.llPopularItems);

        view.findViewById(R.id.tvViewAllOrders).setOnClickListener(v -> {
            if (getActivity() instanceof StaffMainActivity) {
                ((StaffMainActivity) getActivity()).openOrdersTab();
            }
        });

        executor = Executors.newSingleThreadExecutor();

        return view;
    }

    // Reload every time the dashboard is shown (e.g. after reviewing a payment).
    @Override
    public void onResume() {
        super.onResume();
        loadOrders();
    }

    // ------------------------------------------------------------------
    // Loading
    // ------------------------------------------------------------------

    private void loadOrders() {

        if (executor == null || executor.isShutdown()) {
            return;
        }

        if (token == null) {
            tvUpcomingEmpty.setText("Please log in again.");
            return;
        }

        executor.execute(() -> {
            try {
                List<OrderSummary> orders =
                        new OrderRepository(token).getAllOrders();

                runOnUi(() -> render(orders));

            } catch (Exception e) {
                android.util.Log.e("DASH_ERROR", "Failed to load orders", e);

                runOnUi(() -> {
                    tvUpcomingEmpty.setVisibility(View.VISIBLE);
                    tvUpcomingEmpty.setText("Could not load orders.\n"
                            + OrderRepository.friendlyError(e));
                });
            }
        });
    }

    // ------------------------------------------------------------------
    // Rendering
    // ------------------------------------------------------------------

    private void render(List<OrderSummary> orders) {

        Date startOfToday = startOfToday();

        int toStart = 0;
        int preparing = 0;
        int ready = 0;
        int completedToday = 0;

        Map<String, Integer> popular = new HashMap<>();
        List<OrderSummary> upcoming = new ArrayList<>();

        for (OrderSummary o : orders) {

            String status = o.orderStatus == null ? "" : o.orderStatus;

            switch (status) {
                case "PendingPayment":
                case "Confirmed":
                    toStart++;
                    upcoming.add(o);
                    break;
                case "Preparing":
                    preparing++;
                    upcoming.add(o);
                    break;
                case "Ready":
                    ready++;
                    upcoming.add(o);
                    break;
                default:
                    break;
            }

            Date created = OrderUi.parseIso(o.createdAt);
            boolean today = created != null && !created.before(startOfToday);

            if (today && "Completed".equals(status)) {
                completedToday++;
            }

            if (today && !"Cancelled".equals(status)) {
                for (Map.Entry<String, Integer> e
                        : o.itemQuantities.entrySet()) {
                    Integer prev = popular.get(e.getKey());
                    popular.put(e.getKey(),
                            (prev == null ? 0 : prev) + e.getValue());
                }
            }
        }

        tvPending.setText(String.valueOf(toStart));
        tvPreparing.setText(String.valueOf(preparing));
        tvReady.setText(String.valueOf(ready));
        tvCompleted.setText(String.valueOf(completedToday));

        renderUpcoming(upcoming);
        renderPopular(popular);
    }

    private void renderUpcoming(List<OrderSummary> upcoming) {

        // Earliest pickup first; orders without a pickup time go last.
        Collections.sort(upcoming, (a, b) -> {
            Date da = OrderUi.parseIso(a.pickupTime);
            Date db = OrderUi.parseIso(b.pickupTime);

            if (da == null && db == null) {
                return a.createdAt.compareTo(b.createdAt);
            }
            if (da == null) {
                return 1;
            }
            if (db == null) {
                return -1;
            }
            return da.compareTo(db);
        });

        llUpcoming.removeAllViews();

        if (upcoming.isEmpty()) {
            tvUpcomingEmpty.setVisibility(View.VISIBLE);
            tvUpcomingEmpty.setText("No upcoming orders right now.");
            return;
        }

        tvUpcomingEmpty.setVisibility(View.GONE);

        LayoutInflater inflater = LayoutInflater.from(requireContext());

        int shown = Math.min(UPCOMING_LIMIT, upcoming.size());

        for (int i = 0; i < shown; i++) {
            View row = inflater.inflate(
                    R.layout.item_dashboard_order, llUpcoming, false);

            bindOrder(row, upcoming.get(i));
            llUpcoming.addView(row);
        }

        if (upcoming.size() > shown) {
            TextView more = new TextView(requireContext());
            more.setText("+ " + (upcoming.size() - shown)
                    + " more - tap \"View all\"");
            more.setGravity(android.view.Gravity.CENTER);
            more.setTextColor(requireContext()
                    .getColor(R.color.text_secondary));
            more.setTextSize(12);
            more.setPadding(0, dp(12), 0, 0);
            llUpcoming.addView(more);
        }
    }

    private void bindOrder(View row, OrderSummary o) {

        ((TextView) row.findViewById(R.id.tvDashOrderNumber))
                .setText(o.orderNumber);
        ((TextView) row.findViewById(R.id.tvDashOrderStatus))
                .setText(OrderUi.orderStatusLabel(o.orderStatus));

        String pickup = OrderUi.pickupLabel(o.pickupTime);
        ((TextView) row.findViewById(R.id.tvDashOrderWho))
                .setText(o.studentName
                        + (pickup.isEmpty() ? "" : "  •  Pickup " + pickup));

        ((TextView) row.findViewById(R.id.tvDashOrderItems))
                .setText(o.itemsText.replace("\n", ", "));
        ((TextView) row.findViewById(R.id.tvDashOrderTotal))
                .setText("Total: " + OrderUi.money(o.totalAmount));

        TextView btn = row.findViewById(R.id.btnDashOrderAction);
        btn.setAlpha(1f);
        btn.setOnClickListener(null);
        btn.setClickable(false);
        row.findViewById(R.id.btnDashOrderSecondary)
                .setVisibility(View.GONE);

        String status = o.orderStatus == null ? "" : o.orderStatus;

        switch (status) {

            case "PendingPayment":
                if (o.hasReceipt()
                        && o.receiptStatus == PaymentStatus.Pending) {
                    btn.setText("Review Payment");
                    enable(btn, v -> {
                        Intent intent = new Intent(requireContext(),
                                ReceiptReviewActivity.class);
                        intent.putExtra(
                                ReceiptReviewActivity.EXTRA_ORDER_ID,
                                o.orderId);
                        startActivity(intent);
                    });
                } else {
                    // nothing to review: ask for a receipt, or cancel
                    btn.setText("Request Payment Receipt");
                    enable(btn, v -> StaffOrderActions.requestReceipt(
                            requireActivity(), token, o, null));

                    TextView cancel =
                            row.findViewById(R.id.btnDashOrderSecondary);
                    cancel.setVisibility(View.VISIBLE);
                    cancel.setOnClickListener(v ->
                            StaffOrderActions.cancelOrder(
                                    requireActivity(), token, o,
                                    this::loadOrders));
                }
                break;

            case "Confirmed":
                btn.setText("Start Preparing");
                enable(btn, v -> advance(btn, o, "Preparing"));
                break;

            case "Preparing":
                btn.setText("Mark as Ready");
                enable(btn, v -> advance(btn, o, "Ready"));
                break;

            case "Ready":
                btn.setText("Mark as Completed");
                enable(btn, v -> advance(btn, o, "Completed"));
                break;

            default:
                btn.setVisibility(View.GONE);
        }
    }

    private void enable(TextView btn, View.OnClickListener listener) {
        btn.setClickable(true);
        btn.setOnClickListener(listener);
    }

    private void renderPopular(Map<String, Integer> popular) {

        llPopular.removeAllViews();

        if (popular.isEmpty()) {
            TextView none = new TextView(requireContext());
            none.setText("No orders yet today.");
            none.setTextColor(requireContext()
                    .getColor(R.color.text_secondary));
            none.setTextSize(14);
            llPopular.addView(none);
            return;
        }

        List<Map.Entry<String, Integer>> sorted =
                new ArrayList<>(popular.entrySet());

        Collections.sort(sorted, (a, b) -> {
            int c = b.getValue().compareTo(a.getValue());
            return c != 0 ? c : a.getKey().compareTo(b.getKey());
        });

        int shown = Math.min(3, sorted.size());

        for (int i = 0; i < shown; i++) {

            if (i > 0) {
                View line = new View(requireContext());
                line.setBackgroundColor(
                        requireContext().getColor(R.color.border));

                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dp(1));
                lp.topMargin = dp(12);
                lp.bottomMargin = dp(12);
                llPopular.addView(line, lp);
            }

            LinearLayout row = new LinearLayout(requireContext());
            row.setOrientation(LinearLayout.HORIZONTAL);

            TextView name = new TextView(requireContext());
            name.setText((i + 1) + ".  " + sorted.get(i).getKey());
            name.setTextColor(requireContext()
                    .getColor(R.color.text_primary));
            name.setTextSize(14);

            int qty = sorted.get(i).getValue();
            TextView count = new TextView(requireContext());
            count.setText(qty + (qty == 1 ? " order" : " orders"));
            count.setTextColor(requireContext()
                    .getColor(R.color.text_secondary));
            count.setTextSize(14);

            row.addView(name, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            row.addView(count);

            llPopular.addView(row);
        }
    }

    // ------------------------------------------------------------------
    // Actions
    // ------------------------------------------------------------------

    private void advance(TextView btn, OrderSummary o, String next) {

        if (executor == null || executor.isShutdown() || token == null) {
            return;
        }

        btn.setClickable(false);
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
                    btn.setClickable(true);
                    btn.setAlpha(1f);
                    Toast.makeText(requireContext(),
                            OrderRepository.friendlyError(e),
                            Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    // ------------------------------------------------------------------

    private static Date startOfToday() {
        Calendar c = Calendar.getInstance();
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTime();
    }

    private int dp(int value) {
        return Math.round(value
                * getResources().getDisplayMetrics().density);
    }

    private void runOnUi(Runnable action) {

        if (isAdded() && getActivity() != null) {
            getActivity().runOnUiThread(() -> {
                if (isAdded() && llUpcoming != null) {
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

        tvPending = null;
        tvPreparing = null;
        tvReady = null;
        tvCompleted = null;
        tvUpcomingEmpty = null;
        llUpcoming = null;
        llPopular = null;
    }
}
