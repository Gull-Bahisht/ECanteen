
package com.example.e_canteen;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.Switch;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.e_canteen.model.PickupSlot;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

public class StaffPickupSlotAdapter
        extends RecyclerView.Adapter<StaffPickupSlotAdapter.SlotViewHolder> {

    public interface PickupSlotListener {
        void onAvailabilityChanged(PickupSlot slot, boolean isActive);
    }

    private final List<PickupSlot> slots;
    private final PickupSlotListener listener;

    public StaffPickupSlotAdapter(
            List<PickupSlot> slots,
            PickupSlotListener listener) {

        this.slots = slots;
        this.listener = listener;
    }

    @NonNull
    @Override
    public SlotViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent, int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_staff_pickup_slot, parent, false);

        return new SlotViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull SlotViewHolder holder, int position) {

        PickupSlot slot = slots.get(position);

        holder.tvTime.setText(
                formatTime(slot.getStartTime())
                        + " - " + formatTime(slot.getEndTime())
        );

        int booked = slot.getBookedCount();
        int capacity = slot.getCapacity();

        holder.tvBookingCount.setText(booked + " / " + capacity);

        holder.progressCapacity.setMax(capacity);
        holder.progressCapacity.setProgress(booked);

        String status;
        int statusColor;

        if (!slot.isActive()) {
            status = "Disabled";
            statusColor = android.graphics.Color.GRAY;
        } else if (booked >= capacity) {
            status = "Full";
            statusColor = holder.itemView.getContext()
                    .getColor(R.color.error);
        } else {
            status = "Available";
            statusColor = holder.itemView.getContext()
                    .getColor(R.color.success);
        }

        holder.tvStatus.setText(status);
        holder.tvStatus.setTextColor(statusColor);

        holder.tvAvailabilityHint.setText(
                slot.isActive()
                        ? "Students can book this slot"
                        : "Booking is currently disabled"
        );

        holder.switchActive.setOnCheckedChangeListener(null);
        holder.switchActive.setChecked(slot.isActive());

        holder.switchActive.setOnCheckedChangeListener(
                (buttonView, isChecked) ->
                        listener.onAvailabilityChanged(slot, isChecked)
        );
    }

    private String formatTime(String timestamp) {

        try {
            SimpleDateFormat inputFormat =
                    new SimpleDateFormat(
                            "yyyy-MM-dd'T'HH:mm:ssXXX",
                            Locale.getDefault()
                    );

            SimpleDateFormat outputFormat =
                    new SimpleDateFormat("hh:mm a", Locale.getDefault());

            outputFormat.setTimeZone(TimeZone.getDefault());

            return outputFormat.format(inputFormat.parse(timestamp));

        } catch (Exception e) {
            return timestamp;
        }
    }

    @Override
    public int getItemCount() {
        return slots.size();
    }

    static class SlotViewHolder extends RecyclerView.ViewHolder {

        TextView tvTime, tvStatus, tvBookingCount, tvAvailabilityHint;
        ProgressBar progressCapacity;
        Switch switchActive;

        SlotViewHolder(@NonNull View itemView) {
            super(itemView);

            tvTime = itemView.findViewById(R.id.tvPickupSlotTime);
            tvStatus = itemView.findViewById(R.id.tvPickupSlotStatus);
            tvBookingCount = itemView.findViewById(
                    R.id.tvPickupSlotBookingCount);
            tvAvailabilityHint = itemView.findViewById(
                    R.id.tvPickupSlotAvailabilityHint);
            progressCapacity = itemView.findViewById(
                    R.id.progressSlotCapacity);
            switchActive = itemView.findViewById(
                    R.id.switchPickupSlotActive);
        }
    }
}
