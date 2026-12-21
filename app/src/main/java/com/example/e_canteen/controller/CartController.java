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
import java.util.function.Consumer;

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
                mainThreadExecutor()
        );
    }

    // Constructor for normal repository usage.
    public CartController(String studentId, CartRepository cartRepository) {
        this(
                studentId,
                cartRepository,
                mainThreadExecutor()
        );
    }

    // Constructor for unit testing.
    public CartController(
            String studentId,
            CartRepository cartRepository,
            Executor observerExecutor
    ) {
        if (studentId == null || studentId.trim().isEmpty()) {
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
        try {
            return cartRepository.getCart(studentId);
        } catch (Exception e) {
            notifyObservers(observer -> observer.onCartError(e.getMessage()));
            throw e;
        }
    }

    public Cart addItem(FoodItem foodItem, int quantity) throws Exception {
        try {
            if (foodItem == null) {
                throw new IllegalArgumentException("Food item is required.");
            }
            requirePositiveQuantity(quantity);

            cartRepository.addItem(studentId, foodItem, quantity);
            return refreshCart();
        } catch (Exception e) {
            notifyObservers(observer -> observer.onCartError(e.getMessage()));
            throw e;
        }
    }

    public Cart updateQuantity(String itemId, int quantity) throws Exception {
        try {
            requireValidItemId(itemId);
            requirePositiveQuantity(quantity);

            cartRepository.updateQuantity(studentId, itemId, quantity);
            return refreshCart();
        } catch (Exception e) {
            notifyObservers(observer -> observer.onCartError(e.getMessage()));
            throw e;
        }
    }

    public Cart removeItem(String itemId) throws Exception {
        try {
            requireValidItemId(itemId);

            cartRepository.removeItem(studentId, itemId);
            return refreshCart();
        } catch (Exception e) {
            notifyObservers(observer -> observer.onCartError(e.getMessage()));
            throw e;
        }
    }

    private Cart refreshCart() throws Exception {
        Cart cart = cartRepository.getCart(studentId);
        notifyObservers(observer -> observer.onCartUpdated(cart));
        return cart;
    }

    private void requireValidItemId(String itemId) {
        if (itemId == null || itemId.trim().isEmpty()) {
            throw new IllegalArgumentException("Item ID is required.");
        }
    }

    private void requirePositiveQuantity(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException(
                    "Quantity must be greater than zero."
            );
        }
    }

    private void notifyObservers(Consumer<CartObserver> action) {
        observerExecutor.execute(() -> {
            for (CartObserver observer : observers) {
                action.accept(observer);
            }
        });
    }

    private static Executor mainThreadExecutor() {
        Handler handler = new Handler(Looper.getMainLooper());
        return handler::post;
    }
}