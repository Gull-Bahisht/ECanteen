
package com.example.e_canteen.controller;

import com.example.e_canteen.model.Order;
import com.example.e_canteen.model.OrderStatus;
import com.example.e_canteen.repository.OrderRepository;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Executor;

import static org.junit.Assert.*;

public class OrderControllerObserverTest {

    private final Executor directExecutor = Runnable::run;

    private OrderRepository createRepository(
            List<Order> orders,
            Exception error) {

        return new OrderRepository() {

            @Override
            public List<Order> getStudentOrders(String studentId)
                    throws Exception {
                if (error != null) throw error;
                return orders;
            }

            @Override
            public List<Order> getAllOrders() {
                return null;
            }

            @Override
            public void updateOrderStatus(
                    String orderId, OrderStatus status) {}

            @Override
            public void markOrderPaid(String orderId) {}
        };
    }

    // TEST 1: Register an observer
    @Test
    public void addObserver_shouldReceiveOrdersLoadedNotification()
            throws Exception {

        List<Order> expectedOrders = Collections.emptyList();

        OrderController controller = new OrderController(
                "student123",
                createRepository(expectedOrders, null),
                directExecutor
        );

        final boolean[] notified = {false};

        controller.addObserver(new OrderObserver() {
            @Override
            public void onOrdersLoaded(List<Order> orders) {
                notified[0] = true;
            }

            @Override
            public void onOrderError(String message) {}
        });

        controller.loadOrders();

        assertTrue(notified[0]);
    }

    // TEST 2: Remove an observer
    @Test
    public void removeObserver_shouldNotNotifyRemovedObserver()
            throws Exception {

        OrderController controller = new OrderController(
                "student123",
                createRepository(Collections.emptyList(), null),
                directExecutor
        );

        final boolean[] notified = {false};

        OrderObserver observer = new OrderObserver() {
            @Override
            public void onOrdersLoaded(List<Order> orders) {
                notified[0] = true;
            }

            @Override
            public void onOrderError(String message) {}
        };

        controller.addObserver(observer);
        controller.removeObserver(observer);

        controller.loadOrders();

        assertFalse(notified[0]);
    }

    // TEST 3: Notify multiple observers
    @Test
    public void notifyObservers_shouldNotifyAllRegisteredObservers()
            throws Exception {

        OrderController controller = new OrderController(
                "student123",
                createRepository(Collections.emptyList(), null),
                directExecutor
        );

        final int[] notificationCount = {0};

        OrderObserver observer1 = new OrderObserver() {
            @Override
            public void onOrdersLoaded(List<Order> orders) {
                notificationCount[0]++;
            }

            @Override
            public void onOrderError(String message) {}
        };

        OrderObserver observer2 = new OrderObserver() {
            @Override
            public void onOrdersLoaded(List<Order> orders) {
                notificationCount[0]++;
            }

            @Override
            public void onOrderError(String message) {}
        };

        controller.addObserver(observer1);
        controller.addObserver(observer2);

        controller.loadOrders();

        assertEquals(2, notificationCount[0]);
    }

    // TEST 4: Verify loaded orders are passed to observer
    @Test
    public void loadOrders_shouldPassOrdersToObserver()
            throws Exception {

        Order order = new Order(
                "order1",
                "EC001",
                "student123",
                "slot1"
        );

        List<Order> expectedOrders = Arrays.asList(order);

        OrderController controller = new OrderController(
                "student123",
                createRepository(expectedOrders, null),
                directExecutor
        );

        final List<Order>[] receivedOrders = new List[]{null};

        controller.addObserver(new OrderObserver() {
            @Override
            public void onOrdersLoaded(List<Order> orders) {
                receivedOrders[0] = orders;
            }

            @Override
            public void onOrderError(String message) {}
        });

        controller.loadOrders();

        assertNotNull(receivedOrders[0]);
        assertEquals(1, receivedOrders[0].size());
        assertSame(order, receivedOrders[0].get(0));
    }
    // TEST 5: Notify observer when repository fails
    @Test
    public void loadOrders_shouldNotifyObserverOnRepositoryError() {

        Exception expectedError = new Exception("Database error");

        OrderController controller = new OrderController(
                "student123",
                createRepository(null, expectedError),
                directExecutor
        );

        final String[] receivedError = {null};

        controller.addObserver(new OrderObserver() {
            @Override
            public void onOrdersLoaded(List<Order> orders) {}

            @Override
            public void onOrderError(String message) {
                receivedError[0] = message;
            }
        });

        try {
            controller.loadOrders();
            fail("Expected exception was not thrown");
        } catch (Exception actual) {
            assertSame(expectedError, actual);
        }

        assertEquals("Database error", receivedError[0]);
    }

    // TEST 6: Register null observer
    @Test
    public void addObserver_shouldIgnoreNullObserver()
            throws Exception {

        OrderController controller = new OrderController(
                "student123",
                createRepository(Collections.emptyList(), null),
                directExecutor
        );

        controller.addObserver(null);

        // No observer is registered, so loading orders should work normally.
        List<Order> result = controller.loadOrders();

        assertNotNull(result);
    }
}
