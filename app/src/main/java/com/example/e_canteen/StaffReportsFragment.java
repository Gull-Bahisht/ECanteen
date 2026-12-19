
package com.example.e_canteen;

import android.app.DatePickerDialog;
import android.content.Context;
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

import com.example.e_canteen.facade.SupabaseFacade;
import com.example.e_canteen.model.Order;
import com.example.e_canteen.model.OrderStatus;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class StaffReportsFragment extends Fragment {

    private Button btnSelectReportDate;

    private TextView tvReportTotalOrders;
    private TextView tvReportCompletedOrders;
    private TextView tvReportDailySales;
    private TextView tvReportTotalRevenue;
    private TextView tvReportMessage;

    private ProgressBar progressReport;

    private ExecutorService executor;
    private final Handler mainHandler =
            new Handler(Looper.getMainLooper());

    private SupabaseFacade facade;

    private String selectedDate;

    public StaffReportsFragment() {
        // Required empty public constructor
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        return inflater.inflate(
                R.layout.fragment_staff_reports,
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

        selectedDate = getTodayDate();
        updateDateButton();

        btnSelectReportDate.setOnClickListener(v ->
                showDatePicker()
        );

        loadReports();
    }

    private void initializeViews(View view) {

        btnSelectReportDate = view.findViewById(
                R.id.btnSelectReportDate);

        tvReportTotalOrders = view.findViewById(
                R.id.tvReportTotalOrders);

        tvReportCompletedOrders = view.findViewById(
                R.id.tvReportCompletedOrders);

        tvReportDailySales = view.findViewById(
                R.id.tvReportDailySales);

        tvReportTotalRevenue = view.findViewById(
                R.id.tvReportTotalRevenue);

        tvReportMessage = view.findViewById(
                R.id.tvReportMessage);

        progressReport = view.findViewById(
                R.id.progressReport);
    }

    private void initializeSession() {

        SharedPreferences preferences =
                requireContext().getSharedPreferences(
                        "ECanteenSession",
                        Context.MODE_PRIVATE
                );

        String accessToken = preferences.getString(
                "ACCESS_TOKEN", null
        );

        if (accessToken != null) {
            facade = new SupabaseFacade(accessToken);
        }
    }

    private String getTodayDate() {

        SimpleDateFormat formatter =
                new SimpleDateFormat("yyyy-MM-dd", Locale.US);

        formatter.setTimeZone(
                TimeZone.getTimeZone("Asia/Karachi")
        );

        return formatter.format(new java.util.Date());
    }

    private void updateDateButton() {

        btnSelectReportDate.setText(
                "Report Date: " + selectedDate
        );
    }

    private void showDatePicker() {

        Calendar calendar = Calendar.getInstance(
                TimeZone.getTimeZone("Asia/Karachi")
        );

        String[] parts = selectedDate.split("-");

        int year = Integer.parseInt(parts[0]);
        int month = Integer.parseInt(parts[1]) - 1;
        int day = Integer.parseInt(parts[2]);

        DatePickerDialog dialog = new DatePickerDialog(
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
                    loadReports();
                },

                year,
                month,
                day
        );

        dialog.getDatePicker().setMaxDate(
                calendar.getTimeInMillis()
        );

        dialog.show();
    }

    private void loadReports() {

        if (facade == null) {

            tvReportMessage.setText(
                    "Session expired. Please log in again."
            );

            tvReportMessage.setVisibility(View.VISIBLE);
            return;
        }

        progressReport.setVisibility(View.VISIBLE);
        tvReportMessage.setVisibility(View.GONE);

        String requestedDate = selectedDate;

        executor.execute(() -> {

            try {

                List<Order> orders = facade.getAllOrders();

                int totalOrders = 0;
                int completedOrders = 0;

                BigDecimal dailySales = BigDecimal.ZERO;
                BigDecimal totalRevenue = BigDecimal.ZERO;

                for (Order order : orders) {

                    OrderStatus status = order.getOrderStatus();

                    if (status == OrderStatus.Cancelled) {
                        continue;
                    }

                    // Calculate all-time revenue from completed orders.
                    if (status == OrderStatus.Completed) {

                        totalRevenue = totalRevenue.add(
                                order.getTotalAmount()
                        );
                    }

                    // Calculate statistics for the selected date.
                    String orderDate = order.getOrderDate();

                    if (orderDate == null ||
                            orderDate.length() < 10 ||
                            !orderDate.substring(0, 10)
                                    .equals(requestedDate)) {
                        continue;
                    }

                    totalOrders++;

                    dailySales = dailySales.add(
                            order.getTotalAmount()
                    );

                    if (status == OrderStatus.Completed) {
                        completedOrders++;
                    }
                }

                int finalTotalOrders = totalOrders;
                int finalCompletedOrders = completedOrders;

                BigDecimal finalDailySales = dailySales;
                BigDecimal finalTotalRevenue = totalRevenue;

                mainHandler.post(() -> {

                    if (!isAdded() ||
                            !requestedDate.equals(selectedDate)) {
                        return;
                    }

                    tvReportTotalOrders.setText(
                            String.valueOf(finalTotalOrders)
                    );

                    tvReportCompletedOrders.setText(
                            String.valueOf(finalCompletedOrders)
                    );

                    tvReportDailySales.setText(
                            formatAmount(finalDailySales)
                    );

                    tvReportTotalRevenue.setText(
                            formatAmount(finalTotalRevenue)
                    );

                    progressReport.setVisibility(View.GONE);
                    tvReportMessage.setVisibility(View.GONE);
                });

            } catch (Exception e) {

                mainHandler.post(() -> {

                    if (!isAdded() ||
                            !requestedDate.equals(selectedDate)) {
                        return;
                    }

                    progressReport.setVisibility(View.GONE);

                    tvReportMessage.setText(
                            "Unable to load reports. Please try again."
                    );

                    tvReportMessage.setVisibility(View.VISIBLE);

                    Toast.makeText(
                            requireContext(),
                            e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
            }
        });
    }

    private String formatAmount(BigDecimal amount) {

        return "Rs. " + amount.setScale(
                2,
                RoundingMode.HALF_UP
        ).toPlainString();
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
