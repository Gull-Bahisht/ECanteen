
package com.example.e_canteen;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.e_canteen.model.CartItem;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class CartAdapter extends RecyclerView.Adapter<CartAdapter.CartViewHolder> {

    public interface CartActionListener {
        void onQuantityChanged(CartItem cartItem, int newQuantity);
        void onRemoveItem(CartItem cartItem);
    }

    private final List<CartItem> cartItems = new ArrayList<>();
    private final CartActionListener listener;

    public CartAdapter(CartActionListener listener) {
        this.listener = listener;
    }

    public void setCartItems(List<CartItem> items) {
        cartItems.clear();

        if (items != null) {
            cartItems.addAll(items);
        }

        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public CartViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent, int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_cart, parent, false);

        return new CartViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull CartViewHolder holder, int position) {

        CartItem cartItem = cartItems.get(position);

        String name = cartItem.getFoodItem().getItemName();
        BigDecimal price = cartItem.getFoodItem().getPrice();
        String imageUrl = cartItem.getFoodItem().getImageUrl();

        holder.tvName.setText(name);
        holder.tvPrice.setText(
                String.format(Locale.getDefault(), "Rs. %s", price.toPlainString())
        );
        holder.tvQuantity.setText(String.valueOf(cartItem.getQuantity()));

        Glide.with(holder.ivImage.getContext())
                .load(imageUrl)
                .placeholder(R.drawable.bg_card)
                .error(R.drawable.bg_card)
                .centerCrop()
                .into(holder.ivImage);

        holder.btnIncrease.setOnClickListener(v -> {
            if (listener != null) {
                listener.onQuantityChanged(
                        cartItem, cartItem.getQuantity() + 1
                );
            }
        });

        holder.btnDecrease.setOnClickListener(v -> {
            if (listener != null) {
                int newQuantity = cartItem.getQuantity() - 1;

                if (newQuantity >= 1) {
                    listener.onQuantityChanged(cartItem, newQuantity);
                }
            }
        });

        holder.btnRemove.setOnClickListener(v -> {
            if (listener != null) {
                listener.onRemoveItem(cartItem);
            }
        });
    }

    @Override
    public int getItemCount() {
        return cartItems.size();
    }

    static class CartViewHolder extends RecyclerView.ViewHolder {

        ImageView ivImage;
        TextView tvName, tvPrice, tvQuantity;
        TextView btnIncrease, btnDecrease, btnRemove;

        CartViewHolder(@NonNull View itemView) {
            super(itemView);

            ivImage = itemView.findViewById(R.id.ivCartFoodImage);
            tvName = itemView.findViewById(R.id.tvCartFoodName);
            tvPrice = itemView.findViewById(R.id.tvCartFoodPrice);
            tvQuantity = itemView.findViewById(R.id.tvCartItemQuantity);

            btnIncrease = itemView.findViewById(R.id.btnIncreaseCartQuantity);
            btnDecrease = itemView.findViewById(R.id.btnDecreaseCartQuantity);
            btnRemove = itemView.findViewById(R.id.btnRemoveCartItem);
        }
    }
}
