package com.example.e_canteen.exception;

import org.junit.Test;

import static org.junit.Assert.*;

public class ExceptionsTest {

    @Test
    public void orderException_storesMessage() {
        OrderException ex = new OrderException("Order failed");
        assertEquals("Order failed", ex.getMessage());
        assertTrue(ex instanceof Exception);
    }

    @Test
    public void orderException_allowsNullMessage() {
        OrderException ex = new OrderException(null);
        assertNull(ex.getMessage());
    }

    @Test
    public void paymentException_storesMessage() {
        PaymentException ex = new PaymentException("Payment failed");
        assertEquals("Payment failed", ex.getMessage());
        assertTrue(ex instanceof Exception);
    }

    @Test
    public void paymentException_allowsNullMessage() {
        PaymentException ex = new PaymentException(null);
        assertNull(ex.getMessage());
    }
}