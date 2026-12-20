package com.example.e_canteen.controller;

import com.example.e_canteen.model.Order;
import com.example.e_canteen.model.OrderStatus;
import com.example.e_canteen.repository.OrderRepository;

import org.junit.Before;
import org.junit.Test;

import java.util.Collections;
import java.util.List;

import static org.junit.Assert.*;

public class OrderControllerTest {

    private FakeOrderRepository repository;
    private OrderController controller;

    @Before
    public void setUp() {
        repository = new FakeOrderRepository();
        controller = new OrderController("student-1", repository, Runnable::run);
    }

    // Constructor tests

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

    // Helpers

    private static class TestObserver implements OrderObserver {
        int loadedCount = 0;
        int errorCount = 0;
        int statusUpdatedCount = 0;
        String lastErrorMessage;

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
        }
    }

    private static class FakeOrderRepository implements OrderRepository {
        String lastStudentId;
        boolean shouldThrow = false;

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
            return Collections.emptyList();
        }

        @Override
        public void updateOrderStatus(String orderId, OrderStatus newStatus) throws Exception {
            if (shouldThrow) {
                throw new Exception("Network error");
            }
        }

        @Override
        public void markOrderPaid(String orderId) throws Exception {
            if (shouldThrow) {
                throw new Exception("Network error");
            }
        }
    }
}