
package com.example.e_canteen.controller;

import android.os.Handler;
import android.os.Looper;

import com.example.e_canteen.model.Cart;
import com.example.e_canteen.model.FoodItem;
import com.example.e_canteen.repository.CartRepository;
import com.example.e_canteen.repository.SupabaseCartRepository;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class CartController {

    private final CartRepository cartRepository;
    private final String studentId;

    private final List<CartObserver> observers =
            new CopyOnWriteArrayList<>();

    private final Handler mainHandler =
            new Handler(Looper.getMainLooper());

    public CartController(String studentId, String accessToken) {

        if (studentId == null || studentId.isEmpty()) {
            throw new IllegalArgumentException(
                    "Student ID is required."
            );
        }

        this.studentId = studentId;

        this.cartRepository =
                new SupabaseCartRepository(accessToken);
    }

    // Register a screen to receive cart updates.
    public void addObserver(CartObserver observer) {

        if (observer != null && !observers.contains(observer)) {
            observers.add(observer);
        }
    }

    // Remove a screen when it is no longer active.
    public void removeObserver(CartObserver observer) {
        observers.remove(observer);
    }

    // Load the student's cart.
    public Cart loadCart() throws Exception {

        return cartRepository.getCart(studentId);
    }

    // Add a food item.
    public Cart addItem(
            FoodItem foodItem,
            int quantity
    ) throws Exception {

        cartRepository.addItem(
                studentId,
                foodItem,
                quantity
        );

        return refreshCart();
    }

    // Change item quantity.
    public Cart updateQuantity(
            String itemId,
            int quantity
    ) throws Exception {

        if (quantity <= 0) {
            throw new IllegalArgumentException(
                    "Quantity must be greater than zero."
            );
        }

        cartRepository.updateQuantity(
                studentId,
                itemId,
                quantity
        );

        return refreshCart();
    }

    // Remove a food item.
    public Cart removeItem(String itemId) throws Exception {

        cartRepository.removeItem(
                studentId,
                itemId
        );

        return refreshCart();
    }

    // Reload and notify registered screens.
    private Cart refreshCart() throws Exception {

        Cart cart = cartRepository.getCart(studentId);

        notifyCartUpdated(cart);

        return cart;
    }

    private void notifyCartUpdated(Cart cart) {

        mainHandler.post(() -> {

            for (CartObserver observer : observers) {
                observer.onCartUpdated(cart);
            }
        });
    }

    private void notifyCartError(String message) {

        mainHandler.post(() -> {

            for (CartObserver observer : observers) {
                observer.onCartError(message);
            }
        });
    }
}
