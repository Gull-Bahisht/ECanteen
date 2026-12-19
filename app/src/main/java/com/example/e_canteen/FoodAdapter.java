
package com.example.e_canteen;

import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.target.Target;
import com.example.e_canteen.model.FoodItem;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class FoodAdapter extends RecyclerView.Adapter<FoodAdapter.FoodViewHolder> {

    private static final String TAG = "FOOD_IMAGE";

    public interface OnAddClickListener {
        void onAddClick(FoodItem foodItem);
    }

    private final List<FoodItem> foodItems = new ArrayList<>();
    private final Map<String, String> categoryNames;
    private final OnAddClickListener listener;

    public FoodAdapter(
            Map<String, String> categoryNames,
            OnAddClickListener listener) {

        this.categoryNames = categoryNames;
        this.listener = listener;
    }

    public void setFoodItems(List<FoodItem> newItems) {
        foodItems.clear();
        foodItems.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public FoodViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent, int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_food, parent, false);

        return new FoodViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull FoodViewHolder holder, int position) {

        FoodItem item = foodItems.get(position);

        holder.tvFoodName.setText(item.getItemName());

        String categoryName = categoryNames.get(item.getCategoryId());

        if (categoryName == null) {
            categoryName = "Food";
        }

        holder.tvFoodCategoryTime.setText(
                categoryName + " • " + item.getPreparationTime() + " min"
        );

        String price = item.getPrice()
                .stripTrailingZeros()
                .toPlainString();

        holder.tvFoodPrice.setText("Rs. " + price);

        // Load image from Supabase Storage
        String imageUrl = item.getImageUrl();

        Log.d(TAG, "Food: " + item.getItemName()
                + " | Image URL: " + imageUrl);

        if (imageUrl != null && !imageUrl.trim().isEmpty()) {

            Glide.with(holder.itemView.getContext())
                    .load(imageUrl.trim())
                    .placeholder(R.drawable.bg_card)
                    .error(R.drawable.bg_card)
                    .centerCrop()
                    .listener(new RequestListener<android.graphics.drawable.Drawable>() {

                        @Override
                        public boolean onLoadFailed(
                                GlideException e,
                                Object model,
                                Target<android.graphics.drawable.Drawable> target,
                                boolean isFirstResource) {

                            Log.e(TAG, "Image failed: " + imageUrl, e);
                            return false;
                        }

                        @Override
                        public boolean onResourceReady(
                                android.graphics.drawable.Drawable resource,
                                Object model,
                                Target<android.graphics.drawable.Drawable> target,
                                com.bumptech.glide.load.DataSource dataSource,
                                boolean isFirstResource) {

                            Log.d(TAG, "Image loaded successfully: " + imageUrl);
                            return false;
                        }
                    })
                    .into(holder.ivFoodImage);

        } else {

            Glide.with(holder.itemView.getContext())
                    .clear(holder.ivFoodImage);

            holder.ivFoodImage.setImageResource(R.drawable.bg_card);

            Log.w(TAG, "No image URL found for: " + item.getItemName());
        }

        holder.btnAddFood.setOnClickListener(v -> {
            if (listener != null) {
                listener.onAddClick(item);
            }
        });
    }

    @Override
    public int getItemCount() {
        return foodItems.size();
    }

    static class FoodViewHolder extends RecyclerView.ViewHolder {

        ImageView ivFoodImage;
        TextView tvFoodName;
        TextView tvFoodCategoryTime;
        TextView tvFoodPrice;
        TextView btnAddFood;

        FoodViewHolder(@NonNull View itemView) {
            super(itemView);

            ivFoodImage = itemView.findViewById(R.id.ivFoodImage);
            tvFoodName = itemView.findViewById(R.id.tvFoodName);
            tvFoodCategoryTime = itemView.findViewById(R.id.tvFoodCategoryTime);
            tvFoodPrice = itemView.findViewById(R.id.tvFoodPrice);
            btnAddFood = itemView.findViewById(R.id.btnAddFood);
        }
    }
}
