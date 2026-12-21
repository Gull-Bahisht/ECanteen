package com.example.e_canteen.controller;

import com.example.e_canteen.exception.PaymentException;
import com.example.e_canteen.model.Order;
import com.example.e_canteen.model.OrderStatus;
import com.example.e_canteen.repository.OrderRepository;

import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.*;

public class OrderControllerTest {

    private FakeOrderRepository repository;
    private OrderController controller;
    private OrderController staffController;

    @Before
    public void setUp() {
        repository = new FakeOrderRepository();
        controller = new OrderController("student-1", repository, Runnable::run);
        staffController = OrderController.forStaff(repository, Runnable::run);
    }

    // Constructor & factory tests

    @Test(expected = IllegalArgumentException.class)
    public void constructor_nullStudentId_throwsException() {
        new OrderController(null, repository, Runnable::run);
    }

    @Test(expected = IllegalArgumentException.class)
    public void constructor_emptyStudentId_throwsException() {
        new OrderController("", repository, Runnable::run);
    }

    @Test(expected = IllegalArgumentException.class)
    public void constructor_whitespaceStudentId_throwsException() {
        new OrderController("   ", repository, Runnable::run);
    }

    @Test(expected = IllegalArgumentException.class)
    public void constructor_nullRepository_throwsException() {
        new OrderController("student-1", null, Runnable::run);
    }

    @Test(expected = IllegalArgumentException.class)
    public void constructor_nullExecutor_throwsException() {
        new OrderController("student-1", repository, null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void forStaff_nullRepository_throwsException() {
        OrderController.forStaff(null, Runnable::run);
    }

    @Test(expected = IllegalArgumentException.class)
    public void forStaff_nullExecutor_throwsException() {
        OrderController.forStaff(repository, null);
    }

    // Observer tests

    @Test
    public void addObserver_nullObserver_doesNotThrow() throws Exception {
        controller.addObserver(null);
        List<Order> result = controller.loadOrders();
        assertNotNull(result);
    }

    @Test
    public void removeObserver_registeredObserver_receivesNoNotification() throws Exception {
        TestObserver observer = new TestObserver();
        controller.addObserver(observer);
        controller.removeObserver(observer);

        controller.loadOrders();

        assertEquals(0, observer.loadedCount);
    }

    // loadOrders tests

    @Test
    public void loadOrders_validStudent_callsRepositoryAndNotifiesObserver() throws Exception {
        TestObserver observer = new TestObserver();
        controller.addObserver(observer);

        List<Order> result = controller.loadOrders();

        assertNotNull(result);
        assertEquals("student-1", repository.lastStudentId);
        assertEquals(1, observer.loadedCount);
        assertEquals(0, observer.errorCount);
    }

    @Test
    public void loadOrders_staffMode_callsGetAllOrdersAndNotifiesObserver() throws Exception {
        TestObserver observer = new TestObserver();
        staffController.addObserver(observer);
        repository.allOrders.add(new Order("order-1", "ORD-1", "student-1", "slot-1"));

        List<Order> result = staffController.loadOrders();

        assertEquals(1, result.size());
        assertTrue(repository.getAllOrdersCalled);
        assertEquals(1, observer.loadedCount);
    }

    @Test
    public void loadOrders_repositoryThrowsException_notifiesErrorAndRethrows() {
        TestObserver observer = new TestObserver();
        controller.addObserver(observer);
        repository.shouldThrow = true;

        try {
            controller.loadOrders();
            fail("Expected exception to be thrown");
        } catch (Exception e) {
            assertEquals("Network error", e.getMessage());
            assertEquals(1, observer.errorCount);
            assertEquals("Network error", observer.lastErrorMessage);
        }
    }

    // Staff-only guard tests

    @Test
    public void updateOrderStatus_notStaffMode_throwsIllegalStateAndNotifiesError() {
        TestObserver observer = new TestObserver();
        controller.addObserver(observer);

        try {
            controller.updateOrderStatus("order-1", OrderStatus.Preparing);
            fail("Expected IllegalStateException");
        } catch (Exception e) {
            assertTrue(e instanceof IllegalStateException);
            assertEquals("Only staff can update order statuses", e.getMessage());
            assertEquals(1, observer.errorCount);
        }
    }

    @Test
    public void markOrderPaid_notStaffMode_throwsIllegalStateAndNotifiesError() {
        TestObserver observer = new TestObserver();
        controller.addObserver(observer);

        try {
            controller.markOrderPaid("order-1");
            fail("Expected IllegalStateException");
        } catch (Exception e) {
            assertTrue(e instanceof IllegalStateException);
            assertEquals("Only staff can mark orders as paid", e.getMessage());
            assertEquals(1, observer.errorCount);
        }
    }

    // Staff-mode updateOrderStatus tests

    @Test
    public void updateOrderStatus_staffMode_updatesStatusReloadsAndNotifies() throws Exception {
        TestObserver observer = new TestObserver();
        staffController.addObserver(observer);
        repository.allOrders.add(new Order("order-1", "ORD-1", "student-1", "slot-1"));

        staffController.updateOrderStatus("order-1", OrderStatus.Preparing);

        assertEquals("order-1", repository.lastUpdatedOrderId);
        assertEquals(OrderStatus.Preparing, repository.lastUpdatedStatus);
        assertEquals(1, observer.loadedCount);
        assertEquals(1, observer.statusUpdatedCount);
        assertEquals("order-1", observer.lastUpdatedOrder.getOrderId());
    }

    @Test
    public void updateOrderStatus_staffMode_orderNotFoundInReload_doesNotNotifyStatusUpdated() throws Exception {
        TestObserver observer = new TestObserver();
        staffController.addObserver(observer);
        repository.allOrders.add(new Order("order-2", "ORD-2", "student-1", "slot-1"));

        staffController.updateOrderStatus("order-missing", OrderStatus.Ready);

        assertEquals(1, observer.loadedCount);
        assertEquals(0, observer.statusUpdatedCount);
    }

    // Staff-mode markOrderPaid tests

    @Test
    public void markOrderPaid_staffMode_marksPaidAndReloads() throws Exception {
        TestObserver observer = new TestObserver();
        staffController.addObserver(observer);

        staffController.markOrderPaid("order-1");

        assertEquals("order-1", repository.lastPaidOrderId);
        assertEquals(1, observer.loadedCount);
        assertEquals(0, observer.errorCount);
    }

    @Test
    public void markOrderPaid_staffMode_nullOrderId_throwsPaymentExceptionAndNotifies() {
        TestObserver observer = new TestObserver();
        staffController.addObserver(observer);

        try {
            staffController.markOrderPaid(null);
            fail("Expected PaymentException");
        } catch (Exception e) {
            assertTrue(e instanceof PaymentException);
            assertEquals("Cannot update payment: Order ID is missing.", e.getMessage());
            assertEquals(1, observer.errorCount);
        }
    }

    @Test
    public void markOrderPaid_staffMode_blankOrderId_throwsPaymentExceptionAndNotifies() {
        TestObserver observer = new TestObserver();
        staffController.addObserver(observer);

        try {
            staffController.markOrderPaid("   ");
            fail("Expected PaymentException");
        } catch (Exception e) {
            assertTrue(e instanceof PaymentException);
            assertEquals("Cannot update payment: Order ID is missing.", e.getMessage());
            assertEquals(1, observer.errorCount);
        }
    }

    @Test
    public void markOrderPaid_staffMode_repositoryThrows_notifiesErrorAndRethrows() {
        TestObserver observer = new TestObserver();
        staffController.addObserver(observer);
        repository.shouldThrow = true;

        try {
            staffController.markOrderPaid("order-1");
            fail("Expected exception to be thrown");
        } catch (Exception e) {
            assertEquals("Network error", e.getMessage());
            assertEquals(1, observer.errorCount);
        }
    }

    // Helpers

    private static class TestObserver implements OrderObserver {
        int loadedCount = 0;
        int errorCount = 0;
        int statusUpdatedCount = 0;
        String lastErrorMessage;
        Order lastUpdatedOrder;

        @Override
        public void onOrdersLoaded(List<Order> orders) {
            loadedCount++;
        }

        @Override
        public void onOrderError(String message) {
            errorCount++;
            lastErrorMessage = message;
        }

        @Override
        public void onOrderStatusUpdated(Order order) {
            statusUpdatedCount++;
            lastUpdatedOrder = order;
        }
    }

    private static class FakeOrderRepository implements OrderRepository {
        String lastStudentId;
        String lastUpdatedOrderId;
        OrderStatus lastUpdatedStatus;
        String lastPaidOrderId;
        boolean getAllOrdersCalled = false;
        boolean shouldThrow = false;
        List<Order> allOrders = new ArrayList<>();

        @Override
        public List<Order> getStudentOrders(String studentId) throws Exception {
            if (shouldThrow) {
                throw new Exception("Network error");
            }
            lastStudentId = studentId;
            return Collections.emptyList();
        }

        @Override
        public List<Order> getAllOrders() throws Exception {
            if (shouldThrow) {
                throw new Exception("Network error");
            }
            getAllOrdersCalled = true;
            return allOrders;
        }

        @Override
        public void updateOrderStatus(String orderId, OrderStatus newStatus) throws Exception {
            if (shouldThrow) {
                throw new Exception("Network error");
            }
            lastUpdatedOrderId = orderId;
            lastUpdatedStatus = newStatus;
        }

        @Override
        public void markOrderPaid(String orderId) throws Exception {
            if (shouldThrow) {
                throw new Exception("Network error");
            }
            lastPaidOrderId = orderId;
        }
    }
}