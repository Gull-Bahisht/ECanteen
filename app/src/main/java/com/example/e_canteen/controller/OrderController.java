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
import java.util.function.Consumer;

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

    // Staff factory: production (uses Supabase Facade)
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

    // Staff factory: repository injection (testable offline)
    public static OrderController forStaff(
            OrderRepository repository,
            Executor observerExecutor) {

        if (repository == null || observerExecutor == null) {
            throw new IllegalArgumentException(
                    "Repository and executor cannot be null");
        }

        return new OrderController(repository, observerExecutor, true);
    }

    private OrderController(
            OrderRepository repository,
            Executor observerExecutor,
            boolean staffMode) {

        this.studentId = null;
        this.staffMode = staffMode;
        this.facade = null;
        this.repository = repository;
        this.observerExecutor = observerExecutor;
    }

    // Repository injection constructor (Student mode, useful for testing)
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
                orders = staffMode
                        ? facade.getAllOrders()
                        : facade.getStudentOrders(studentId);
            } else {
                orders = staffMode
                        ? repository.getAllOrders()
                        : repository.getStudentOrders(studentId);
            }

            notifyObservers(observer -> observer.onOrdersLoaded(orders));
            return orders;

        } catch (Exception e) {
            notifyObservers(observer -> observer.onOrderError(e.getMessage()));
            throw e;
        }
    }

    // Update an order's status (Staff operation)
    public void updateOrderStatus(
            String orderId,
            OrderStatus newStatus) throws Exception {

        try {
            requireStaffMode("Only staff can update order statuses");

            if (facade != null) {
                facade.updateOrderStatus(orderId, newStatus);
            } else {
                repository.updateOrderStatus(orderId, newStatus);
            }

            // Reload orders so the UI receives the latest data
            List<Order> updatedOrders = loadOrders();

            for (Order order : updatedOrders) {
                if (orderId != null && orderId.equals(order.getOrderId())) {
                    notifyObservers(observer -> observer.onOrderStatusUpdated(order));
                    break;
                }
            }

        } catch (Exception e) {
            notifyObservers(observer -> observer.onOrderError(e.getMessage()));
            throw e;
        }
    }

    // Mark cash as collected (Staff operation)
    public void markOrderPaid(String orderId) throws Exception {
        try {
            requireStaffMode("Only staff can mark orders as paid");

            if (orderId == null || orderId.trim().isEmpty()) {
                throw new PaymentException(
                        "Cannot update payment: Order ID is missing.");
            }

            if (facade != null) {
                facade.markOrderPaid(orderId);
            } else {
                repository.markOrderPaid(orderId);
            }

            // Reload orders to get the latest payment information
            loadOrders();

        } catch (Exception e) {
            notifyObservers(observer -> observer.onOrderError(e.getMessage()));
            throw e;
        }
    }

    private void requireStaffMode(String message) {
        if (!staffMode) {
            throw new IllegalStateException(message);
        }
    }

    private void notifyObservers(Consumer<OrderObserver> action) {
        observerExecutor.execute(() -> {
            for (OrderObserver observer : observers) {
                action.accept(observer);
            }
        });
    }

    private static Executor mainThreadExecutor() {
        Handler handler = new Handler(Looper.getMainLooper());
        return handler::post;
    }
}