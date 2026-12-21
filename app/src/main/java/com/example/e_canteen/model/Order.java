package com.example.e_canteen.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Order {

    private final String orderId;
    private final String orderNumber;
    private final String studentId;
    private final String pickupSlotId;

    private BigDecimal totalAmount;
    private OrderStatus orderStatus;
    private PaymentStatus paymentStatus;

    private final List<OrderItem> orderItems;

    private String orderDate;
    private String pickupStartTime;
    private String pickupEndTime;

    // Cash collection tracking
    private boolean paid;

    public Order(String orderId, String orderNumber,
                 String studentId, String pickupSlotId) {

        this.orderId = orderId;
        this.orderNumber = orderNumber;
        this.studentId = studentId;
        this.pickupSlotId = pickupSlotId;

        this.orderItems = new ArrayList<>();
        this.totalAmount = BigDecimal.ZERO;
        this.orderStatus = OrderStatus.PendingPayment;
        this.paymentStatus = PaymentStatus.Pending;

        // New orders are unpaid by default
        this.paid = false;
    }

    public String getOrderId() {
        return orderId;
    }

    public String getOrderNumber() {
        return orderNumber;
    }

    public String getStudentId() {
        return studentId;
    }

    public String getOrderDate() {
        return orderDate;
    }

    public String getPickupStartTime() {
        return pickupStartTime;
    }

    public String getPickupEndTime() {
        return pickupEndTime;
    }

    public String getPickupSlotId() {
        return pickupSlotId;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public OrderStatus getOrderStatus() {
        return orderStatus;
    }

    public PaymentStatus getPaymentStatus() {
        return paymentStatus;
    }

    public List<OrderItem> getOrderItems() {
        return Collections.unmodifiableList(orderItems);
    }

    // Check whether cash has been collected
    public boolean isPaid() {
        return paid;
    }

    // Update cash collection status
    public void setPaid(boolean paid) {
        this.paid = paid;
    }

    public void addOrderItem(OrderItem item) {
        requireNonNull(item, "Order item cannot be null");

        orderItems.add(item);
        calculateTotal();
    }

    public BigDecimal calculateTotal() {
        totalAmount = BigDecimal.ZERO;

        for (OrderItem item : orderItems) {
            totalAmount = totalAmount.add(item.getSubtotal());
        }

        return totalAmount;
    }

    public void confirmOrder() {
        if (paymentStatus != PaymentStatus.Verified) {
            throw new IllegalStateException(
                    "Payment must be verified first");
        }

        orderStatus = OrderStatus.Confirmed;
    }

    public void updateStatus(OrderStatus newStatus) {
        requireNonNull(newStatus, "Order status cannot be null");

        if (isTerminalStatus(orderStatus) && orderStatus != newStatus) {
            throw new IllegalStateException(
                    "Cannot change status of a " + orderStatus + " order");
        }

        orderStatus = newStatus;
    }

    public void cancelOrder() {
        if (isTerminalStatus(orderStatus)) {
            throw new IllegalStateException(
                    "Order cannot be cancelled");
        }

        orderStatus = OrderStatus.Cancelled;
    }

    public void completeOrder() {
        if (orderStatus != OrderStatus.Ready) {
            throw new IllegalStateException(
                    "Only ready orders can be completed");
        }

        orderStatus = OrderStatus.Completed;
    }

    public void setPaymentStatus(PaymentStatus paymentStatus) {
        requireNonNull(paymentStatus, "Payment status cannot be null");

        this.paymentStatus = paymentStatus;
    }

    public void setOrderDetails(
            String orderDate,
            String pickupStartTime,
            String pickupEndTime) {

        this.orderDate = orderDate;
        this.pickupStartTime = pickupStartTime;
        this.pickupEndTime = pickupEndTime;
    }

    public void setTotalAmount(BigDecimal totalAmount) {
        if (totalAmount == null || totalAmount.signum() < 0) {
            throw new IllegalArgumentException("Invalid order total");
        }

        this.totalAmount = totalAmount;
    }

    private boolean isTerminalStatus(OrderStatus status) {
        return status == OrderStatus.Completed
                || status == OrderStatus.Cancelled;
    }

    private void requireNonNull(Object value, String message) {
        if (value == null) {
            throw new IllegalArgumentException(message);
        }
    }
}