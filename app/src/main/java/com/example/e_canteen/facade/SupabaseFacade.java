package com.example.e_canteen.facade;

import com.example.e_canteen.model.FoodCategory;
import com.example.e_canteen.model.FoodItem;
import com.example.e_canteen.model.Order;
import com.example.e_canteen.model.OrderStatus;

import com.example.e_canteen.repository.MenuRepository;
import com.example.e_canteen.repository.SupabaseMenuRepository;
import com.example.e_canteen.repository.OrderRepository;
import com.example.e_canteen.repository.SupabaseOrderRepository;

import java.util.List;

public class SupabaseFacade {

    private final MenuRepository menuRepository;
    private final OrderRepository orderRepository;

    public SupabaseFacade(String accessToken) {
        menuRepository = new SupabaseMenuRepository(accessToken);
        orderRepository = new SupabaseOrderRepository(accessToken);
    }

    // Constructor for unit testing
    public SupabaseFacade(
            MenuRepository menuRepository,
            OrderRepository orderRepository) {

        this.menuRepository = menuRepository;
        this.orderRepository = orderRepository;
    }

    public List<FoodCategory> getCategories() throws Exception {
        return menuRepository.getCategories();
    }

    public List<FoodItem> getAvailableFoodItems() throws Exception {
        return menuRepository.getAvailableFoodItems();
    }

    public List<Order> getStudentOrders(String studentId) throws Exception {
        return orderRepository.getStudentOrders(studentId);
    }

    public List<Order> getAllOrders() throws Exception {
        return orderRepository.getAllOrders();
    }

    public void updateOrderStatus(
            String orderId, OrderStatus status) throws Exception {
        orderRepository.updateOrderStatus(orderId, status);
    }

    public void markOrderPaid(String orderId) throws Exception {
        orderRepository.markOrderPaid(orderId);
    }
}