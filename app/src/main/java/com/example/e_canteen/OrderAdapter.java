
package com.example.e_canteen;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.e_canteen.model.Order;
import com.example.e_canteen.model.OrderItem;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class OrderAdapter
        extends RecyclerView.Adapter<OrderAdapter.OrderViewHolder> {

    private final List<Order> orders = new ArrayList<>();

    public void setOrders(List<Order> newOrders) {
        orders.clear();

        if (newOrders != null) {
            orders.addAll(newOrders);
        }

        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public OrderViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent, int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_order_history, parent, false);

        return new OrderViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull OrderViewHolder holder, int position) {

        Order order = orders.get(position);

        holder.tvOrderNumber.setText(order.getOrderNumber());
        holder.tvOrderStatus.setText(
                order.getOrderStatus().name()
        );

        holder.tvOrderDate.setText(
                "Placed: " + formatDate(order.getOrderDate())
        );

        holder.tvOrderItems.setText(formatItems(order));

        holder.tvOrderTotal.setText(
                "Rs. " + order.getTotalAmount().toPlainString()
        );

        holder.tvPayment.setText(
                "Payment: " + order.getPaymentStatus().name()
        );

        holder.tvPickup.setText(formatPickup(order));
    }

    @Override
    public int getItemCount() {
        return orders.size();
    }

    private String formatItems(Order order) {

        StringBuilder result = new StringBuilder();

        for (OrderItem item : order.getOrderItems()) {
            result.append(item.getItemName())
                    .append(" × ")
                    .append(item.getQuantity())
                    .append("\n");
        }

        if (result.length() > 0) {
            result.setLength(result.length() - 1);
        }

        return result.length() == 0
                ? "No item details available"
                : result.toString();
    }

    private String formatDate(String date) {

        if (date == null || date.isEmpty()) {
            return "Date unavailable";
        }

        try {
            OffsetDateTime dateTime = OffsetDateTime.parse(date);

            return dateTime
                    .atZoneSameInstant(ZoneId.of("Asia/Karachi"))
                    .format(DateTimeFormatter.ofPattern(
                            "dd MMM yyyy, hh:mm a",
                            Locale.getDefault()
                    ));

        } catch (Exception e) {
            return date;
        }
    }

    private String formatPickup(Order order) {

        String start = order.getPickupStartTime();
        String end = order.getPickupEndTime();

        if (start == null || end == null) {
            return "Pickup: Not available";
        }

        return "Pickup: " + formatDate(start)
                + " - " + formatTime(end);
    }

    private String formatTime(String time) {

        try {
            OffsetDateTime dateTime = OffsetDateTime.parse(time);

            return dateTime
                    .atZoneSameInstant(ZoneId.of("Asia/Karachi"))
                    .format(DateTimeFormatter.ofPattern(
                            "hh:mm a",
                            Locale.getDefault()
                    ));

        } catch (Exception e) {
            return time;
        }
    }

    static class OrderViewHolder extends RecyclerView.ViewHolder {

        TextView tvOrderNumber;
        TextView tvOrderStatus;
        TextView tvOrderDate;
        TextView tvOrderItems;
        TextView tvPickup;
        TextView tvPayment;
        TextView tvOrderTotal;

        OrderViewHolder(@NonNull View itemView) {
            super(itemView);

            tvOrderNumber = itemView.findViewById(
                    R.id.tvHistoryOrderNumber);

            tvOrderStatus = itemView.findViewById(
                    R.id.tvHistoryOrderStatus);

            tvOrderDate = itemView.findViewById(
                    R.id.tvHistoryOrderDate);

            tvOrderItems = itemView.findViewById(
                    R.id.tvHistoryOrderItems);

            tvPickup = itemView.findViewById(
                    R.id.tvHistoryPickup);

            tvPayment = itemView.findViewById(
                    R.id.tvHistoryPayment);

            tvOrderTotal = itemView.findViewById(
                    R.id.tvHistoryOrderTotal);
        }
    }
}
