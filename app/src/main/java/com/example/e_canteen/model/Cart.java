
package com.example.e_canteen.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Cart {

    private String cartId;
    private String studentId;
    private List<CartItem> items;

    public Cart(String cartId, String studentId) {
        this.cartId = cartId;
        this.studentId = studentId;
        this.items = new ArrayList<>();
    }

    public String getCartId() {
        return cartId;
    }

    public String getStudentId() {
        return studentId;
    }

    public List<CartItem> getItems() {
        return Collections.unmodifiableList(items);
    }

    public void addItem(FoodItem foodItem, int quantity) {

        if (foodItem == null || !foodItem.isAvailable()) {
            throw new IllegalArgumentException(
                    "Food item is unavailable");
        }

        if (quantity <= 0) {
            throw new IllegalArgumentException(
                    "Quantity must be greater than zero");
        }

        for (CartItem item : items) {

            if (item.getFoodItem().getItemId()
                    .equals(foodItem.getItemId())) {

                item.setQuantity(
                        item.getQuantity() + quantity);
                return;
            }
        }

        items.add(new CartItem(foodItem, quantity));
    }

    public void removeItem(String itemId) {

        items.removeIf(item ->
                item.getFoodItem().getItemId().equals(itemId));
    }

    public void updateQuantity(String itemId, int quantity) {

        if (quantity <= 0) {
            throw new IllegalArgumentException(
                    "Quantity must be greater than zero");
        }

        for (CartItem item : items) {

            if (item.getFoodItem().getItemId()
                    .equals(itemId)) {

                item.setQuantity(quantity);
                return;
            }
        }

        throw new IllegalArgumentException(
                "Item not found in cart");
    }

    public BigDecimal calculateTotal() {

        BigDecimal total = BigDecimal.ZERO;

        for (CartItem item : items) {
            total = total.add(item.getSubtotal());
        }

        return total;
    }

    public void clearCart() {
        items.clear();
    }
}
