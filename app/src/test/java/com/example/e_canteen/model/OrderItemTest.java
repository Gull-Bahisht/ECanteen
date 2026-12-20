package com.example.e_canteen.model;

import org.junit.Test;

import java.math.BigDecimal;

import static org.junit.Assert.*;

public class OrderItemTest {

    // Valid construction & getters

    @Test
    public void constructor_validInputs_setsFieldsAndCalculatesSubtotal() {
        OrderItem item = new OrderItem(
                "oi-1",
                "f1",
                "Zinger Burger",
                3,
                new BigDecimal("350.00")
        );

        assertEquals("oi-1", item.getOrderItemId());
        assertEquals("f1", item.getItemId());
        assertEquals("Zinger Burger", item.getItemName());
        assertEquals(3, item.getQuantity());
        assertEquals(new BigDecimal("350.00"), item.getUnitPrice());
        assertEquals(new BigDecimal("1050.00"), item.getSubtotal());
    }

    @Test
    public void constructor_zeroUnitPrice_allowsAndSetsZeroSubtotal() {
        OrderItem item = new OrderItem(
                "oi-2",
                "f2",
                "Free Sauce",
                2,
                BigDecimal.ZERO
        );

        assertEquals(0, item.getSubtotal().compareTo(BigDecimal.ZERO));
    }

    @Test
    public void constructor_quantityOne_subtotalEqualsUnitPrice() {
        OrderItem item = new OrderItem(
                "oi-3",
                "f3",
                "Mango Shake",
                1,
                new BigDecimal("180.50")
        );

        assertEquals(new BigDecimal("180.50"), item.getSubtotal());
    }

    // Invalid quantity boundaries

    @Test(expected = IllegalArgumentException.class)
    public void constructor_zeroQuantity_throwsException() {
        new OrderItem("oi-4", "f1", "Burger", 0, new BigDecimal("200.00"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void constructor_negativeQuantity_throwsException() {
        new OrderItem("oi-5", "f1", "Burger", -2, new BigDecimal("200.00"));
    }

    // Invalid unitPrice boundaries

    @Test(expected = IllegalArgumentException.class)
    public void constructor_nullUnitPrice_throwsException() {
        new OrderItem("oi-6", "f1", "Burger", 1, null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void constructor_negativeUnitPrice_throwsException() {
        new OrderItem("oi-7", "f1", "Burger", 1, new BigDecimal("-0.01"));
    }
}