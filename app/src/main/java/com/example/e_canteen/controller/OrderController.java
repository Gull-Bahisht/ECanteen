
package com.example.e_canteen.controller;

import android.os.Handler;
import android.os.Looper;

import com.example.e_canteen.exception.PaymentException;

import com.example.e_canteen.facade.SupabaseFacade;
import com.example.e_canteen.model.Order;
import com.example.e_canteen.model.OrderStatus;
import com.example.e_canteen.repository.OrderRepository;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executor;

public class OrderController {

    private final String studentId;
    private final boolean staffMode;

    private final SupabaseFacade facade;
    private final OrderRepository repository;

    private final Executor observerExecutor;

    private final List<OrderObserver> observers =
            new CopyOnWriteArrayList<>();

    // Student constructor: uses Supabase Facade
    public OrderController(String studentId, String accessToken) {

        if (studentId == null || studentId.trim().isEmpty()) {
            throw new IllegalArgumentException("Student ID cannot be empty");
        }

        this.studentId = studentId;
        this.staffMode = false;
        this.facade = new SupabaseFacade(accessToken);
        this.repository = null;
        this.observerExecutor = mainThreadExecutor();
    }

    // Staff constructor: use this factory to load all orders
    public static OrderController forStaff(String accessToken) {

        return new OrderController(accessToken, true);
    }

    private OrderController(String accessToken, boolean staffMode) {

        this.studentId = null;
        this.staffMode = staffMode;
        this.facade = new SupabaseFacade(accessToken);
        this.repository = null;
        this.observerExecutor = mainThreadExecutor();
    }

    // Repository injection constructor (useful for testing)
    public OrderController(String studentId, OrderRepository repository) {

        this(studentId, repository, mainThreadExecutor());
    }

    public OrderController(
            String studentId,
            OrderRepository repository,
            Executor observerExecutor) {

        if (studentId == null || studentId.trim().isEmpty()) {
            throw new IllegalArgumentException("Student ID cannot be empty");
        }

        if (repository == null || observerExecutor == null) {
            throw new IllegalArgumentException(
                    "Repository and executor cannot be null");
        }

        this.studentId = studentId;
        this.staffMode = false;
        this.facade = null;
        this.repository = repository;
        this.observerExecutor = observerExecutor;
    }

    // Register an Observer
    public void addObserver(OrderObserver observer) {
        if (observer != null) {
            observers.add(observer);
        }
    }

    // Remove an Observer
    public void removeObserver(OrderObserver observer) {
        observers.remove(observer);
    }

    // Load student orders or all staff orders
    public List<Order> loadOrders() throws Exception {

        try {

            List<Order> orders;

            if (facade != null) {

                if (staffMode) {
                    orders = facade.getAllOrders();
                } else {
                    orders = facade.getStudentOrders(studentId);
                }

            } else {

                orders = repository.getStudentOrders(studentId);
            }

            notifyOrdersLoaded(orders);

            return orders;

        } catch (Exception e) {

            notifyOrderError(e.getMessage());
            throw e;
        }
    }

    // Update an order's status (Staff operation)
    public void updateOrderStatus(
            String orderId,
            OrderStatus newStatus) throws Exception {

        try {

            if (!staffMode) {
                throw new IllegalStateException(
                        "Only staff can update order statuses");
            }

            if (facade != null) {
                facade.updateOrderStatus(orderId, newStatus);
            } else {
                repository.updateOrderStatus(orderId, newStatus);
            }

            // Reload orders so the UI receives the latest data
            List<Order> updatedOrders = loadOrders();

            for (Order order : updatedOrders) {

                if (order.getOrderId().equals(orderId)) {
                    notifyOrderStatusUpdated(order);
                    break;
                }
            }

        } catch (Exception e) {

            notifyOrderError(e.getMessage());
            throw e;
        }
    }

    // Mark cash as collected (Staff operation)
    public void markOrderPaid(String orderId) throws Exception {

        try {

            if (!staffMode) {
                throw new IllegalStateException(
                        "Only staff can mark orders as paid");
            }

            if (facade == null) {
                throw new IllegalStateException(
                        "Staff Facade is not available");
            }
            //exception
            if (orderId == null || orderId.trim().isEmpty()) {
                throw new PaymentException(
                        "Cannot update payment: Order ID is missing.");
            }

            // Update cash collection status in Supabase
            facade.markOrderPaid(orderId);

            // Reload orders to get the latest payment information
            loadOrders();

        } catch (Exception e) {

            notifyOrderError(e.getMessage());
            throw e;
        }
    }

    private void notifyOrdersLoaded(List<Order> orders) {

        observerExecutor.execute(() -> {

            for (OrderObserver observer : observers) {
                observer.onOrdersLoaded(orders);
            }
        });
    }

    private void notifyOrderError(String message) {

        observerExecutor.execute(() -> {

            for (OrderObserver observer : observers) {
                observer.onOrderError(message);
            }
        });
    }

    private void notifyOrderStatusUpdated(Order order) {

        observerExecutor.execute(() -> {

            for (OrderObserver observer : observers) {
                observer.onOrderStatusUpdated(order);
            }
        });
    }

    private static Executor mainThreadExecutor() {

        Handler handler = new Handler(Looper.getMainLooper());

        return command -> handler.post(command);
    }
}
