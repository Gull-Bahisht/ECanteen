package com.example.e_canteen.controller;

import com.example.e_canteen.model.Order;
import java.util.List;

public interface OrderObserver {

    void onOrdersLoaded(List<Order> orders);

    void onOrderError(String message);

    default void onOrderStatusUpdated(Order order) {
        // Optional callback when an order's status is updated.
    }
}