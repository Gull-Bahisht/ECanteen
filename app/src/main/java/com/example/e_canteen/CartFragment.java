
package com.example.e_canteen;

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
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.e_canteen.controller.CartController;
import com.example.e_canteen.model.Cart;
import com.example.e_canteen.model.CartItem;

import java.math.BigDecimal;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class CartFragment extends Fragment {

    private RecyclerView rvCartItems;
    private LinearLayout layoutEmptyCart;
    private LinearLayout layoutPickupReminder;

    private TextView tvCartSubtotal;
    private TextView tvCartTotal;
    private TextView tvPickupFee;
    private TextView btnProceedCheckout;

    private CartAdapter cartAdapter;
    private CartController cartController;

    private ExecutorService executor;
    private View rootView;

    private Cart currentCart;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        rootView = inflater.inflate(
                R.layout.fragment_student_cart,
                container,
                false
        );

        executor = Executors.newSingleThreadExecutor();

        initializeViews(rootView);
        setupRecyclerView();
        setupCheckoutButton();

        return rootView;
    }

    private void initializeViews(View view) {

        rvCartItems = view.findViewById(R.id.rvCartItems);
        layoutEmptyCart = view.findViewById(R.id.layoutEmptyCart);
        layoutPickupReminder = view.findViewById(R.id.layoutPickupReminder);

        tvCartSubtotal = view.findViewById(R.id.tvCartSubtotal);
        tvCartTotal = view.findViewById(R.id.tvCartTotal);
        tvPickupFee = view.findViewById(R.id.tvPickupFee);

        btnProceedCheckout = view.findViewById(R.id.btnProceedCheckout);

        SharedPreferences preferences = requireActivity()
                .getSharedPreferences(
                        "ECanteenSession",
                        Context.MODE_PRIVATE
                );

        String studentId = preferences.getString("USER_ID", null);
        String accessToken = preferences.getString("ACCESS_TOKEN", null);

        if (studentId == null || accessToken == null) {

            Toast.makeText(
                    requireContext(),
                    "Please log in again.",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        cartController = new CartController(studentId, accessToken);
    }

    private void setupRecyclerView() {

        rvCartItems.setLayoutManager(
                new LinearLayoutManager(requireContext())
        );

        cartAdapter = new CartAdapter(
                new CartAdapter.CartActionListener() {

                    @Override
                    public void onQuantityChanged(
                            CartItem cartItem,
                            int newQuantity) {

                        updateCartQuantity(cartItem, newQuantity);
                    }

                    @Override
                    public void onRemoveItem(CartItem cartItem) {

                        removeCartItem(cartItem);
                    }
                }
        );

        rvCartItems.setAdapter(cartAdapter);
    }

    private void loadCart() {

        if (cartController == null || executor == null
                || executor.isShutdown()) {
            return;
        }

        executor.execute(() -> {

            try {

                Cart cart = cartController.loadCart();

                if (!isAdded()) {
                    return;
                }

                requireActivity().runOnUiThread(() -> {

                    if (rootView == null) {
                        return;
                    }

                    currentCart = cart;
                    displayCart(cart);
                });

            } catch (Exception e) {

                android.util.Log.e(
                        "CART_ERROR",
                        "Failed to load cart",
                        e
                );

                showError("Could not load your cart.");
            }
        });
    }

    private void displayCart(Cart cart) {

        if (cart == null) {
            return;
        }

        boolean isEmpty = cart.getItems().isEmpty();

        layoutEmptyCart.setVisibility(
                isEmpty ? View.VISIBLE : View.GONE
        );

        rvCartItems.setVisibility(
                isEmpty ? View.GONE : View.VISIBLE
        );

        layoutPickupReminder.setVisibility(
                isEmpty ? View.GONE : View.VISIBLE
        );

        cartAdapter.setCartItems(cart.getItems());

        BigDecimal subtotal = cart.calculateTotal();
        BigDecimal pickupFee = BigDecimal.ZERO;
        BigDecimal total = subtotal.add(pickupFee);

        tvCartSubtotal.setText("Rs. " + subtotal.toPlainString());
        tvPickupFee.setText("Rs. " + pickupFee.toPlainString());
        tvCartTotal.setText("Rs. " + total.toPlainString());

        btnProceedCheckout.setEnabled(!isEmpty);
        btnProceedCheckout.setAlpha(isEmpty ? 0.5f : 1.0f);
    }

    private void updateCartQuantity(
            CartItem cartItem,
            int newQuantity) {

        if (cartController == null || executor == null
                || executor.isShutdown()) {
            return;
        }

        String itemId = cartItem.getFoodItem().getItemId();

        executor.execute(() -> {

            try {

                Cart updatedCart = cartController.updateQuantity(
                        itemId,
                        newQuantity
                );

                if (!isAdded()) {
                    return;
                }

                requireActivity().runOnUiThread(() -> {

                    if (rootView == null) {
                        return;
                    }

                    currentCart = updatedCart;
                    displayCart(updatedCart);
                });

            } catch (Exception e) {

                android.util.Log.e(
                        "CART_ERROR",
                        "Failed to update quantity",
                        e
                );

                showError("Could not update quantity.");
            }
        });
    }

    private void removeCartItem(CartItem cartItem) {

        if (cartController == null || executor == null
                || executor.isShutdown()) {
            return;
        }

        String itemId = cartItem.getFoodItem().getItemId();

        executor.execute(() -> {

            try {

                Cart updatedCart = cartController.removeItem(itemId);

                if (!isAdded()) {
                    return;
                }

                requireActivity().runOnUiThread(() -> {

                    if (rootView == null) {
                        return;
                    }

                    currentCart = updatedCart;
                    displayCart(updatedCart);

                    Toast.makeText(
                            requireContext(),
                            "Item removed from cart.",
                            Toast.LENGTH_SHORT
                    ).show();
                });

            } catch (Exception e) {

                android.util.Log.e(
                        "CART_ERROR",
                        "Failed to remove item",
                        e
                );

                showError("Could not remove item.");
            }
        });
    }

    private void setupCheckoutButton() {

        btnProceedCheckout.setOnClickListener(v -> {

            if (currentCart == null
                    || currentCart.getItems().isEmpty()) {

                Toast.makeText(
                        requireContext(),
                        "Please add items to your cart first.",
                        Toast.LENGTH_SHORT
                ).show();

                return;
            }

            openCheckout();
        });
    }

    // Checkout: the student picks a pickup slot first; the order is placed
    // there once a slot is chosen.
    private void openCheckout() {

        startActivity(new Intent(
                requireContext(),
                PickupSelectionActivity.class
        ));
    }

    private void showError(String message) {

        if (!isAdded()) {
            return;
        }

        requireActivity().runOnUiThread(() -> {

            if (rootView != null) {

                Toast.makeText(
                        requireContext(),
                        message,
                        Toast.LENGTH_LONG
                ).show();
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        loadCart();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();

        if (executor != null) {
            executor.shutdownNow();
            executor = null;
        }

        rvCartItems = null;
        layoutEmptyCart = null;
        layoutPickupReminder = null;

        tvCartSubtotal = null;
        tvCartTotal = null;
        tvPickupFee = null;
        btnProceedCheckout = null;

        cartAdapter = null;
        rootView = null;
    }
}
