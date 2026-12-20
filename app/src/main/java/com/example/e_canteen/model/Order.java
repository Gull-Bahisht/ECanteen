
package com.example.e_canteen.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Order {

    private String orderId;
    private String orderNumber;
    private String studentId;
    private String pickupSlotId;
    private BigDecimal totalAmount;
    private OrderStatus orderStatus;
    private PaymentStatus paymentStatus;
    private List<OrderItem> orderItems;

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

    public void addOrderItem(OrderItem item) {
        if (item == null) {
            throw new IllegalArgumentException(
                    "Order item cannot be null");
        }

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
        if (newStatus == null) {
            throw new IllegalArgumentException(
                    "Order status cannot be null");
        }

        orderStatus = newStatus;
    }

    public void cancelOrder() {
        if (orderStatus == OrderStatus.Completed
                || orderStatus == OrderStatus.Cancelled) {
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
        if (paymentStatus == null) {
            throw new IllegalArgumentException(
                    "Payment status cannot be null");
        }

        this.paymentStatus = paymentStatus;
    }
}
