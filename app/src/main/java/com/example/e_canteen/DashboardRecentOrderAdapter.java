package com.example.e_canteen;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class DashboardRecentOrderAdapter
        extends RecyclerView.Adapter<DashboardRecentOrderAdapter.OrderViewHolder> {

    private final List<JSONObject> orders = new ArrayList<>();

    public DashboardRecentOrderAdapter(List<JSONObject> orders) {
        if (orders != null) {
            this.orders.addAll(orders);
        }
    }

    @NonNull
    @Override
    public OrderViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent, int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_dashboard_recent_order, parent, false);

        return new OrderViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull OrderViewHolder holder, int position) {

        JSONObject order = orders.get(position);

        String orderNumber = order.optString("order_number", "Order");
        String studentId = order.optString("student_id", "N/A");
        String status = order.optString("order_status", "Unknown");
        String date = order.optString("order_date", "");
        String amount = order.optString("total_amount", "0");

        holder.tvOrderNumber.setText("#" + orderNumber);
        holder.tvStudent.setText("Student ID: " + studentId);
        holder.tvStatus.setText(status);
        holder.tvAmount.setText("Rs. " + amount);

        if (date.length() >= 10) {
            date = date.substring(0, 10);
        }

        holder.tvDate.setText(date.isEmpty() ? "Date unavailable" : date);
    }

    @Override
    public int getItemCount() {
        return orders.size();
    }

    static class OrderViewHolder extends RecyclerView.ViewHolder {

        TextView tvOrderNumber;
        TextView tvStudent;
        TextView tvStatus;
        TextView tvDate;
        TextView tvAmount;

        public OrderViewHolder(@NonNull View itemView) {
            super(itemView);

            tvOrderNumber = itemView.findViewById(
                    R.id.tvDashboardOrderNumber);

            tvStudent = itemView.findViewById(
                    R.id.tvDashboardOrderStudent);

            tvStatus = itemView.findViewById(
                    R.id.tvDashboardOrderStatus);

            tvDate = itemView.findViewById(
                    R.id.tvDashboardOrderDate);

            tvAmount = itemView.findViewById(
                    R.id.tvDashboardOrderAmount);
        }
    }
}