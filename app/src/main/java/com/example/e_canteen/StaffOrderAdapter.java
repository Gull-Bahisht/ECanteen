
package com.example.e_canteen;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Button;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.e_canteen.model.Order;
import com.example.e_canteen.model.OrderItem;
import com.example.e_canteen.model.OrderStatus;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class StaffOrderAdapter
        extends RecyclerView.Adapter<StaffOrderAdapter.OrderViewHolder> {

    public interface StaffOrderListener {

        void onUpdateStatus(Order order, OrderStatus newStatus);

        void onMarkPaid(Order order);
    }

    private final List<Order> orders = new ArrayList<>();
    private final Map<String, String> studentNames;
    private final StaffOrderListener listener;

    public StaffOrderAdapter(
            Map<String, String> studentNames,
            StaffOrderListener listener) {

        this.studentNames = studentNames;
        this.listener = listener;
    }

    @NonNull
    @Override
    public OrderViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent, int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_staff_order, parent, false);

        return new OrderViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull OrderViewHolder holder, int position) {

        Order order = orders.get(position);

        // Order number
        holder.tvOrderNumber.setText(
                "Order #" + order.getOrderNumber());

        // Student name
        String studentName = studentNames.get(order.getStudentId());

        if (studentName == null || studentName.trim().isEmpty()) {
            studentName = "Student";
        }

        holder.tvStudent.setText("Student: " + studentName);

        // Food items
        StringBuilder itemsText = new StringBuilder();

        for (OrderItem item : order.getOrderItems()) {
            itemsText.append(item.getItemName())
                    .append(" × ")
                    .append(item.getQuantity())
                    .append("\n");
        }

        if (itemsText.length() > 0) {
            itemsText.setLength(itemsText.length() - 1);
        } else {
            itemsText.append("No items available");
        }

        holder.tvItems.setText(itemsText.toString());

        // Pickup date and time
        String startTime = order.getPickupStartTime();
        String endTime = order.getPickupEndTime();

        if (startTime != null && endTime != null) {
            holder.tvPickup.setText(
                    formatPickupDateTime(startTime, endTime));
        } else {
            holder.tvPickup.setText("Pickup details unavailable");
        }

        // Total amount
        holder.tvTotal.setText(
                "Rs. " + order.getTotalAmount().toPlainString());

        // Current order status
        OrderStatus currentStatus = order.getOrderStatus();

        holder.tvStatus.setText(formatStatus(currentStatus));
        setStatusStyle(holder.tvStatus, currentStatus);

        // Determine next status
        OrderStatus nextStatus = getNextStatus(currentStatus);

        if (nextStatus == null) {

            holder.tvNextStatus.setText(formatStatus(currentStatus));
            holder.tvNextStatus.setEnabled(false);
            holder.tvNextStatus.setAlpha(0.6f);
            holder.tvNextStatus.setOnClickListener(null);

        } else {

            holder.tvNextStatus.setText(getButtonText(nextStatus));
            holder.tvNextStatus.setEnabled(true);
            holder.tvNextStatus.setAlpha(1f);

            holder.tvNextStatus.setOnClickListener(v -> {

                if (listener != null) {
                    holder.tvNextStatus.setEnabled(false);
                    listener.onUpdateStatus(order, nextStatus);
                }

            });
        }

        // Cash collection button
        boolean eligibleForCollection =
                currentStatus == OrderStatus.Ready
                        || currentStatus == OrderStatus.Completed;

        if (order.isPaid()) {

            holder.tvCashCollection.setText("Cash Collected");
            holder.tvCashCollection.setEnabled(false);
            holder.tvCashCollection.setAlpha(0.7f);
            holder.tvCashCollection.setVisibility(View.VISIBLE);
            holder.tvCashCollection.setOnClickListener(null);

        } else if (eligibleForCollection) {

            holder.tvCashCollection.setText("Mark Cash Collected");
            holder.tvCashCollection.setEnabled(true);
            holder.tvCashCollection.setAlpha(1f);
            holder.tvCashCollection.setVisibility(View.VISIBLE);

            holder.tvCashCollection.setOnClickListener(v -> {

                if (listener != null) {
                    holder.tvCashCollection.setEnabled(false);
                    listener.onMarkPaid(order);
                }

            });

        } else {

            holder.tvCashCollection.setVisibility(View.GONE);
            holder.tvCashCollection.setOnClickListener(null);
        }
    }

    // Determine the next status in the order process
    private OrderStatus getNextStatus(OrderStatus status) {

        switch (status) {

            case PendingPayment:
                return OrderStatus.Confirmed;

            case Confirmed:
                return OrderStatus.Preparing;

            case Preparing:
                return OrderStatus.Ready;

            case Ready:
                return OrderStatus.Completed;

            case Completed:
            case Cancelled:
                return null;

            default:
                return null;
        }
    }

    // Button text according to the next status
    private String getButtonText(OrderStatus status) {

        switch (status) {

            case Confirmed:
                return "Confirm Order";

            case Preparing:
                return "Start Preparing";

            case Ready:
                return "Mark as Ready";

            case Completed:
                return "Complete Order";

            default:
                return "Update Status";
        }
    }

    // Display readable status names
    private String formatStatus(OrderStatus status) {

        switch (status) {

            case PendingPayment:
                return "Pending";

            case Confirmed:
                return "Confirmed";

            case Preparing:
                return "Preparing";

            case Ready:
                return "Ready";

            case Completed:
                return "Completed";

            case Cancelled:
                return "Cancelled";

            default:
                return status.name();
        }
    }

    // Different colors for different statuses
    private void setStatusStyle(
            TextView textView, OrderStatus status) {

        int backgroundColor;
        int textColor;

        switch (status) {

            case PendingPayment:
                backgroundColor = Color.parseColor("#FFF0D3");
                textColor = Color.parseColor("#94651D");
                break;

            case Confirmed:
                backgroundColor = Color.parseColor("#E3F0E9");
                textColor = Color.parseColor("#267347");
                break;

            case Preparing:
                backgroundColor = Color.parseColor("#E5EDFF");
                textColor = Color.parseColor("#315A9B");
                break;

            case Ready:
                backgroundColor = Color.parseColor("#DDF5EC");
                textColor = Color.parseColor("#087B55");
                break;

            case Completed:
                backgroundColor = Color.parseColor("#E8E8E8");
                textColor = Color.parseColor("#555555");
                break;

            case Cancelled:
                backgroundColor = Color.parseColor("#FCE4E4");
                textColor = Color.parseColor("#B3261E");
                break;

            default:
                backgroundColor = Color.LTGRAY;
                textColor = Color.DKGRAY;
        }

        textView.setBackgroundColor(backgroundColor);
        textView.setTextColor(textColor);
    }

    // Convert database time into a readable 12-hour format
    private String formatTime(String time) {

        try {
            String[] parts = time.split(":");

            int hour = Integer.parseInt(parts[0]);
            int minute = Integer.parseInt(parts[1]);

            String period = hour >= 12 ? "PM" : "AM";

            int displayHour = hour % 12;

            if (displayHour == 0) {
                displayHour = 12;
            }

            return String.format(
                    Locale.getDefault(),
                    "%d:%02d %s",
                    displayHour, minute, period
            );

        } catch (Exception e) {
            return time;
        }
    }

    // Format pickup date and time from ISO timestamps
    private String formatPickupDateTime(String start, String end) {

        try {
            java.text.SimpleDateFormat input =
                    new java.text.SimpleDateFormat(
                            "yyyy-MM-dd'T'HH:mm:ssXXX",
                            Locale.US
                    );

            java.text.SimpleDateFormat dateOutput =
                    new java.text.SimpleDateFormat(
                            "EEE, dd MMM yyyy",
                            Locale.getDefault()
                    );

            java.text.SimpleDateFormat timeOutput =
                    new java.text.SimpleDateFormat(
                            "hh:mm a",
                            Locale.getDefault()
                    );

            java.util.Date startDate = input.parse(start);
            java.util.Date endDate = input.parse(end);

            if (startDate != null && endDate != null) {

                return dateOutput.format(startDate)
                        + "\n"
                        + timeOutput.format(startDate)
                        + " - "
                        + timeOutput.format(endDate);
            }

        } catch (Exception e) {

            android.util.Log.e(
                    "StaffOrderAdapter",
                    "Pickup date formatting failed",
                    e
            );
        }

        return "Pickup details unavailable";
    }

    private String formatDate(String date) {

        if (date == null || date.trim().isEmpty()) {
            return "Date unavailable";
        }

        try {
            String datePart = date.length() >= 10
                    ? date.substring(0, 10)
                    : date;

            java.text.SimpleDateFormat input =
                    new java.text.SimpleDateFormat(
                            "yyyy-MM-dd",
                            Locale.getDefault()
                    );

            java.text.SimpleDateFormat output =
                    new java.text.SimpleDateFormat(
                            "EEE, dd MMM yyyy",
                            Locale.getDefault()
                    );

            java.util.Date parsedDate = input.parse(datePart);

            if (parsedDate != null) {
                return output.format(parsedDate);
            }

        } catch (Exception e) {

            android.util.Log.e(
                    "StaffOrderAdapter",
                    "Date formatting failed",
                    e
            );
        }

        return date;
    }

    // Replace the displayed orders
    public void setOrders(List<Order> newOrders) {

        orders.clear();

        if (newOrders != null) {
            orders.addAll(newOrders);
        }

        notifyDataSetChanged();
    }

    // Refresh student names when profiles are loaded
    public void updateStudentNames(Map<String, String> names) {

        studentNames.clear();
        studentNames.putAll(names);

        notifyDataSetChanged();
    }

    @Override
    public int getItemCount() {
        return orders.size();
    }

    static class OrderViewHolder extends RecyclerView.ViewHolder {

        TextView tvOrderNumber;
        TextView tvStatus;
        TextView tvStudent;
        TextView tvItems;
        TextView tvPickup;
        TextView tvTotal;
        TextView tvNextStatus;
        Button tvCashCollection;

        public OrderViewHolder(@NonNull View itemView) {
            super(itemView);

            tvOrderNumber = itemView.findViewById(
                    R.id.tvStaffOrderNumber);

            tvStatus = itemView.findViewById(
                    R.id.tvStaffOrderStatus);

            tvStudent = itemView.findViewById(
                    R.id.tvStaffOrderStudent);

            tvItems = itemView.findViewById(
                    R.id.tvStaffOrderItems);

            tvPickup = itemView.findViewById(
                    R.id.tvStaffOrderPickup);

            tvTotal = itemView.findViewById(
                    R.id.tvStaffOrderTotal);

            tvNextStatus = itemView.findViewById(
                    R.id.tvStaffNextStatus);

            tvCashCollection = itemView.findViewById(
                    R.id.tvStaffCashCollection);
        }
    }
}
