package com.example.e_canteen.repository;

import com.example.e_canteen.model.Order;
import com.example.e_canteen.model.OrderStatus;

import java.util.List;

public interface OrderRepository {

    // Existing student functionality
    List<Order> getStudentOrders(String studentId) throws Exception;

    // Staff: fetch all student orders
    List<Order> getAllOrders() throws Exception;

    // Staff: update an order's status
    void updateOrderStatus(String orderId, OrderStatus status) throws Exception;

    void markOrderPaid(String orderId) throws Exception;
}