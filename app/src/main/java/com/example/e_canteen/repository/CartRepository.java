
package com.example.e_canteen.repository;

import com.example.e_canteen.model.Cart;
import com.example.e_canteen.model.FoodItem;

public interface CartRepository {

    Cart getCart(String studentId) throws Exception;

    void addItem(
            String studentId,
            FoodItem foodItem,
            int quantity
    ) throws Exception;

    void updateQuantity(
            String studentId,
            String itemId,
            int quantity
    ) throws Exception;

    void removeItem(
            String studentId,
            String itemId
    ) throws Exception;
}
