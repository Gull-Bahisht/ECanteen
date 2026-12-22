package com.example.e_canteen.repository;

import com.example.e_canteen.model.Cart;
import com.example.e_canteen.model.FoodItem;

/**
 * Every operation returns the up-to-date cart, so the screen never needs a
 * second request to refresh.
 */
public interface CartRepository {

    Cart getCart(String studentId) throws Exception;

    Cart addItem(
            String studentId,
            FoodItem foodItem,
            int quantity
    ) throws Exception;

    Cart updateQuantity(
            String studentId,
            String itemId,
            int quantity
    ) throws Exception;

    Cart removeItem(
            String studentId,
            String itemId
    ) throws Exception;
}
