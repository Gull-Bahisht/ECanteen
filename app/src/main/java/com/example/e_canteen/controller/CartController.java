
package com.example.e_canteen.controller;

import android.os.Handler;
import android.os.Looper;

import com.example.e_canteen.model.Cart;
import com.example.e_canteen.model.FoodItem;
import com.example.e_canteen.repository.CartRepository;
import com.example.e_canteen.repository.SupabaseCartRepository;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executor;

public class CartController {

    private final CartRepository cartRepository;
    private final String studentId;
    private final Executor observerExecutor;

    private final List<CartObserver> observers =
            new CopyOnWriteArrayList<>();

    public CartController(String studentId, String accessToken) {
        this(
                studentId,
                new SupabaseCartRepository(accessToken),
                command -> new Handler(Looper.getMainLooper()).post(command)
        );
    }

    // Constructor for normal repository usage.
    public CartController(String studentId, CartRepository cartRepository) {
        this(
                studentId,
                cartRepository,
                command -> new Handler(Looper.getMainLooper()).post(command)
        );
    }

    // Constructor for unit testing.
    public CartController(
            String studentId,
            CartRepository cartRepository,
            Executor observerExecutor
    ) {

        if (studentId == null || studentId.isEmpty()) {
            throw new IllegalArgumentException("Student ID is required.");
        }

        if (cartRepository == null) {
            throw new IllegalArgumentException("Cart repository is required.");
        }

        if (observerExecutor == null) {
            throw new IllegalArgumentException("Observer executor is required.");
        }

        this.studentId = studentId;
        this.cartRepository = cartRepository;
        this.observerExecutor = observerExecutor;
    }

    public void addObserver(CartObserver observer) {
        if (observer != null && !observers.contains(observer)) {
            observers.add(observer);
        }
    }

    public void removeObserver(CartObserver observer) {
        observers.remove(observer);
    }

    public Cart loadCart() throws Exception {
        return cartRepository.getCart(studentId);
    }

    public Cart addItem(FoodItem foodItem, int quantity) throws Exception {

        cartRepository.addItem(studentId, foodItem, quantity);

        return refreshCart();
    }

    public Cart updateQuantity(String itemId, int quantity)
            throws Exception {

        if (quantity <= 0) {
            throw new IllegalArgumentException(
                    "Quantity must be greater than zero."
            );
        }

        cartRepository.updateQuantity(studentId, itemId, quantity);

        return refreshCart();
    }

    public Cart removeItem(String itemId) throws Exception {

        cartRepository.removeItem(studentId, itemId);

        return refreshCart();
    }

    private Cart refreshCart() throws Exception {

        Cart cart = cartRepository.getCart(studentId);

        notifyCartUpdated(cart);

        return cart;
    }

    private void notifyCartUpdated(Cart cart) {

        observerExecutor.execute(() -> {
            for (CartObserver observer : observers) {
                observer.onCartUpdated(cart);
            }
        });
    }

    private void notifyCartError(String message) {

        observerExecutor.execute(() -> {
            for (CartObserver observer : observers) {
                observer.onCartError(message);
            }
        });
    }
}
