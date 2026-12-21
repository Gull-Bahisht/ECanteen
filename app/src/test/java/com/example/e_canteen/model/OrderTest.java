package com.example.e_canteen.model;

import org.junit.Before;
import org.junit.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.Assert.*;

public class OrderTest {

    private Order order;

    @Before
    public void setUp() {
        order = new Order("ord-1", "ORD-1001", "stu-1", "slot-1");
    }

    // Constructor, getters & details tests

    @Test
    public void constructor_setsDefaultsAndGetters() {
        assertEquals("ord-1", order.getOrderId());
        assertEquals("ORD-1001", order.getOrderNumber());
        assertEquals("stu-1", order.getStudentId());
        assertEquals("slot-1", order.getPickupSlotId());
        assertEquals(BigDecimal.ZERO, order.getTotalAmount());
        assertEquals(OrderStatus.PendingPayment, order.getOrderStatus());
        assertEquals(PaymentStatus.Pending, order.getPaymentStatus());
        assertTrue(order.getOrderItems().isEmpty());
        assertFalse(order.isPaid());
    }

    @Test
    public void setPaid_updatesPaidFlag() {
        order.setPaid(true);
        assertTrue(order.isPaid());

        order.setPaid(false);
        assertFalse(order.isPaid());
    }

    @Test
    public void setOrderDetails_setsDateAndPickupTimes() {
        order.setOrderDetails("2026-12-20", "10:00", "10:30");

        assertEquals("2026-12-20", order.getOrderDate());
        assertEquals("10:00", order.getPickupStartTime());
        assertEquals("10:30", order.getPickupEndTime());
    }

    // addOrderItem & calculateTotal tests

    @Test(expected = IllegalArgumentException.class)
    public void addOrderItem_nullItem_throwsException() {
        order.addOrderItem(null);
    }

    @Test
    public void addOrderItem_validItems_addsAndCalculatesTotal() {
        OrderItem item1 = new OrderItem("oi-1", "f1", "Burger", 2, new BigDecimal("350.00"));
        OrderItem item2 = new OrderItem("oi-2", "f2", "Shake", 1, new BigDecimal("180.00"));

        order.addOrderItem(item1);
        order.addOrderItem(item2);

        List<OrderItem> items = order.getOrderItems();
        assertEquals(2, items.size());
        assertEquals(new BigDecimal("880.00"), order.getTotalAmount());
        assertEquals(new BigDecimal("880.00"), order.calculateTotal());
    }

    @Test
    public void calculateTotal_emptyOrder_returnsZero() {
        assertEquals(BigDecimal.ZERO, order.calculateTotal());
    }

    // confirmOrder tests

    @Test(expected = IllegalStateException.class)
    public void confirmOrder_whenPaymentPending_throwsException() {
        order.confirmOrder();
    }

    @Test
    public void confirmOrder_whenPaymentVerified_setsConfirmedStatus() {
        order.setPaymentStatus(PaymentStatus.Verified);
        order.confirmOrder();

        assertEquals(OrderStatus.Confirmed, order.getOrderStatus());
    }

    // updateStatus & setPaymentStatus tests

    @Test(expected = IllegalArgumentException.class)
    public void updateStatus_nullStatus_throwsException() {
        order.updateStatus(null);
    }

    @Test
    public void updateStatus_validStatus_updatesOrderStatus() {
        order.updateStatus(OrderStatus.Ready);
        assertEquals(OrderStatus.Ready, order.getOrderStatus());
    }

    @Test(expected = IllegalArgumentException.class)
    public void setPaymentStatus_nullStatus_throwsException() {
        order.setPaymentStatus(null);
    }

    @Test
    public void setPaymentStatus_validStatus_updatesPaymentStatus() {
        order.setPaymentStatus(PaymentStatus.Verified);
        assertEquals(PaymentStatus.Verified, order.getPaymentStatus());
    }

    // cancelOrder tests

    @Test
    public void cancelOrder_whenPendingPayment_setsCancelled() {
        order.cancelOrder();
        assertEquals(OrderStatus.Cancelled, order.getOrderStatus());
    }

    @Test(expected = IllegalStateException.class)
    public void cancelOrder_whenCompleted_throwsException() {
        order.updateStatus(OrderStatus.Completed);
        order.cancelOrder();
    }

    @Test(expected = IllegalStateException.class)
    public void cancelOrder_whenAlreadyCancelled_throwsException() {
        order.updateStatus(OrderStatus.Cancelled);
        order.cancelOrder();
    }

    // completeOrder tests

    @Test(expected = IllegalStateException.class)
    public void completeOrder_whenNotReady_throwsException() {
        order.updateStatus(OrderStatus.Confirmed);
        order.completeOrder();
    }

    @Test
    public void completeOrder_whenReady_setsCompleted() {
        order.updateStatus(OrderStatus.Ready);
        order.completeOrder();
        assertEquals(OrderStatus.Completed, order.getOrderStatus());
    }

    // setTotalAmount tests

    @Test(expected = IllegalArgumentException.class)
    public void setTotalAmount_nullAmount_throwsException() {
        order.setTotalAmount(null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void setTotalAmount_negativeAmount_throwsException() {
        order.setTotalAmount(new BigDecimal("-0.01"));
    }

    @Test
    public void setTotalAmount_zeroAndPositive_updatesTotal() {
        order.setTotalAmount(BigDecimal.ZERO);
        assertEquals(BigDecimal.ZERO, order.getTotalAmount());

        order.setTotalAmount(new BigDecimal("250.50"));
        assertEquals(new BigDecimal("250.50"), order.getTotalAmount());
    }
    @Test(expected = IllegalStateException.class)
    public void updateStatus_fromCompletedToPreparing_throwsException() {
        Order order = new Order("o1", "ORD-1", "s1", "slot-1");
        order.updateStatus(OrderStatus.Ready);
        order.completeOrder();
        order.updateStatus(OrderStatus.Preparing);
    }

    @Test(expected = IllegalStateException.class)
    public void updateStatus_fromCancelledToConfirmed_throwsException() {
        Order order = new Order("o1", "ORD-1", "s1", "slot-1");
        order.cancelOrder();
        order.updateStatus(OrderStatus.Confirmed);
    }
}