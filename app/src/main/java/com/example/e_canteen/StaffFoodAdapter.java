
package com.example.e_canteen;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.Switch;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.e_canteen.model.FoodItem;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class StaffFoodAdapter
        extends RecyclerView.Adapter<StaffFoodAdapter.FoodViewHolder> {

    public interface StaffFoodListener {
        void onEdit(FoodItem item);
        void onDelete(FoodItem item);
        void onAvailabilityChanged(FoodItem item, boolean available);
    }

    private final List<FoodItem> foodItems = new ArrayList<>();
    private final Map<String, String> categoryNames;
    private final StaffFoodListener listener;

    public StaffFoodAdapter(
            Map<String, String> categoryNames,
            StaffFoodListener listener
    ) {
        this.categoryNames = categoryNames;
        this.listener = listener;
    }

    public void setFoodItems(List<FoodItem> items) {
        foodItems.clear();
        foodItems.addAll(items);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public FoodViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType
    ) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_staff_food, parent, false);

        return new FoodViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull FoodViewHolder holder,
            int position
    ) {

        FoodItem item = foodItems.get(position);

        holder.tvName.setText(item.getItemName());

        String category = categoryNames.get(item.getCategoryId());

        holder.tvCategory.setText(
                category == null ? "Food" : category
        );

        holder.tvPrice.setText(
                "Rs. " + item.getPrice()
                        .stripTrailingZeros()
                        .toPlainString()
        );

        holder.tvAvailability.setText(
                item.isAvailable() ? "● Available" : "● Unavailable"
        );

        holder.tvAvailability.setTextColor(
                holder.itemView.getContext().getColor(
                        item.isAvailable()
                                ? R.color.success
                                : R.color.error
                )
        );

        holder.switchAvailability.setOnCheckedChangeListener(null);
        holder.switchAvailability.setChecked(item.isAvailable());

        String imageUrl = item.getImageUrl();

        if (imageUrl != null && !imageUrl.trim().isEmpty()) {
            Glide.with(holder.itemView.getContext())
                    .load(imageUrl.trim())
                    .placeholder(R.drawable.bg_card)
                    .error(R.drawable.bg_card)
                    .centerCrop()
                    .into(holder.ivImage);
        } else {
            Glide.with(holder.itemView.getContext())
                    .clear(holder.ivImage);
            holder.ivImage.setImageResource(R.drawable.bg_card);
        }

        holder.switchAvailability.setOnCheckedChangeListener(
                (button, checked) -> {
                    if (listener != null) {
                        listener.onAvailabilityChanged(item, checked);
                    }
                }
        );

        holder.btnEdit.setOnClickListener(v -> {
            if (listener != null) {
                listener.onEdit(item);
            }
        });

        holder.btnDelete.setOnClickListener(v -> {
            if (listener != null) {
                listener.onDelete(item);
            }
        });
    }

    @Override
    public int getItemCount() {
        return foodItems.size();
    }

    static class FoodViewHolder extends RecyclerView.ViewHolder {

        ImageView ivImage;
        TextView tvName, tvCategory, tvPrice, tvAvailability, btnEdit;
        Switch switchAvailability;
        ImageButton btnDelete;

        FoodViewHolder(@NonNull View itemView) {
            super(itemView);

            ivImage = itemView.findViewById(R.id.ivStaffFoodImage);
            tvName = itemView.findViewById(R.id.tvStaffFoodName);
            tvCategory = itemView.findViewById(R.id.tvStaffFoodCategory);
            tvPrice = itemView.findViewById(R.id.tvStaffFoodPrice);
            tvAvailability = itemView.findViewById(R.id.tvStaffFoodAvailability);
            switchAvailability = itemView.findViewById(R.id.switchStaffFoodAvailability);
            btnEdit = itemView.findViewById(R.id.btnStaffEditFood);
            btnDelete = itemView.findViewById(R.id.btnStaffDeleteFood);
        }
    }
}
