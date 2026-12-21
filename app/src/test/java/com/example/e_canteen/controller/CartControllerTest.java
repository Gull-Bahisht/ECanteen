package com.example.e_canteen.controller;

import com.example.e_canteen.model.Cart;
import com.example.e_canteen.model.FoodItem;
import com.example.e_canteen.repository.CartRepository;

import org.junit.Before;
import org.junit.Test;

import java.math.BigDecimal;

import static org.junit.Assert.*;

public class CartControllerTest {

    private FakeCartRepository repository;
    private CartController controller;

    @Before
    public void setUp() {
        repository = new FakeCartRepository();

        controller = new CartController(
                "student-1",
                repository,
                Runnable::run
        );
    }

    // Constructor tests

    @Test(expected = IllegalArgumentException.class)
    public void constructor_nullStudentId_throwsException() {
        new CartController(null, repository, Runnable::run);
    }

    @Test(expected = IllegalArgumentException.class)
    public void constructor_emptyStudentId_throwsException() {
        new CartController("", repository, Runnable::run);
    }

    @Test(expected = IllegalArgumentException.class)
    public void constructor_whitespaceStudentId_throwsException() {
        new CartController("   ", repository, Runnable::run);
    }

    @Test(expected = IllegalArgumentException.class)
    public void constructor_nullRepository_throwsException() {
        new CartController("student-1", null, Runnable::run);
    }

    @Test(expected = IllegalArgumentException.class)
    public void constructor_nullExecutor_throwsException() {
        new CartController("student-1", repository, null);
    }

    // Observer tests

    @Test
    public void addObserver_nullObserver_doesNotThrow() throws Exception {
        controller.addObserver(null);
        Cart result = controller.addItem(createFood(), 1);
        assertNotNull(result);
    }

    @Test
    public void addObserver_duplicateObserver_receivesOneNotification() throws Exception {
        TestObserver observer = new TestObserver();

        controller.addObserver(observer);
        controller.addObserver(observer);

        controller.addItem(createFood(), 1);

        assertEquals(1, observer.updateCount);
    }

    @Test
    public void removeObserver_registeredObserver_receivesNoNotification() throws Exception {
        TestObserver observer = new TestObserver();

        controller.addObserver(observer);
        controller.removeObserver(observer);

        controller.addItem(createFood(), 1);

        assertEquals(0, observer.updateCount);
    }

    // Cart operation tests

    @Test
    public void loadCart_validStudent_returnsCart() throws Exception {
        Cart cart = controller.loadCart();

        assertNotNull(cart);
        assertEquals("student-1", cart.getStudentId());
    }

    @Test
    public void loadCart_repositoryThrows_notifiesErrorAndRethrows() {
        TestObserver observer = new TestObserver();
        controller.addObserver(observer);
        repository.shouldThrow = true;

        try {
            controller.loadCart();
            fail("Expected exception to be thrown");
        } catch (Exception e) {
            assertEquals("Cart DB error", e.getMessage());
            assertEquals(1, observer.errorCount);
            assertEquals("Cart DB error", observer.lastErrorMessage);
        }
    }

    @Test
    public void addItem_validItem_callsRepositoryAndReturnsCart() throws Exception {
        FoodItem food = createFood();

        Cart result = controller.addItem(food, 2);

        assertNotNull(result);
        assertEquals(1, repository.addCount);
        assertEquals(2, repository.lastQuantity);
        assertEquals("student-1", repository.lastStudentId);
    }

    @Test
    public void addItem_nullFoodItem_throwsAndNotifiesError() {
        TestObserver observer = new TestObserver();
        controller.addObserver(observer);

        try {
            controller.addItem(null, 1);
            fail("Expected IllegalArgumentException");
        } catch (Exception e) {
            assertTrue(e instanceof IllegalArgumentException);
            assertEquals("Food item is required.", e.getMessage());
            assertEquals(1, observer.errorCount);
        }
    }

    @Test
    public void addItem_zeroQuantity_throwsAndNotifiesError() {
        TestObserver observer = new TestObserver();
        controller.addObserver(observer);

        try {
            controller.addItem(createFood(), 0);
            fail("Expected IllegalArgumentException");
        } catch (Exception e) {
            assertTrue(e instanceof IllegalArgumentException);
            assertEquals("Quantity must be greater than zero.", e.getMessage());
            assertEquals(1, observer.errorCount);
        }
    }

    @Test
    public void updateQuantity_validQuantity_callsRepository() throws Exception {
        Cart result = controller.updateQuantity("food-1", 3);

        assertNotNull(result);
        assertEquals(1, repository.updateCount);
        assertEquals(3, repository.lastQuantity);
        assertEquals("food-1", repository.lastItemId);
    }

    @Test(expected = IllegalArgumentException.class)
    public void updateQuantity_blankItemId_throwsException() throws Exception {
        controller.updateQuantity("   ", 2);
    }

    @Test(expected = IllegalArgumentException.class)
    public void updateQuantity_zeroQuantity_throwsException() throws Exception {
        controller.updateQuantity("food-1", 0);
    }

    @Test(expected = IllegalArgumentException.class)
    public void updateQuantity_negativeQuantity_throwsException() throws Exception {
        controller.updateQuantity("food-1", -1);
    }

    @Test
    public void removeItem_validItem_callsRepository() throws Exception {
        Cart result = controller.removeItem("food-1");

        assertNotNull(result);
        assertEquals(1, repository.removeCount);
        assertEquals("food-1", repository.lastItemId);
    }

    @Test
    public void removeItem_nullItemId_throwsAndNotifiesError() {
        TestObserver observer = new TestObserver();
        controller.addObserver(observer);

        try {
            controller.removeItem(null);
            fail("Expected IllegalArgumentException");
        } catch (Exception e) {
            assertTrue(e instanceof IllegalArgumentException);
            assertEquals("Item ID is required.", e.getMessage());
            assertEquals(1, observer.errorCount);
        }
    }

    // Helper methods

    private FoodItem createFood() {
        return new FoodItem(
                "food-1",
                "cat-1",
                "Burger",
                "Chicken Burger",
                new BigDecimal("250.00"),
                15,
                "image-url",
                true
        );
    }

    private static class TestObserver implements CartObserver {

        int updateCount = 0;
        int errorCount = 0;
        String lastErrorMessage;

        @Override
        public void onCartUpdated(Cart cart) {
            updateCount++;
        }

        @Override
        public void onCartError(String message) {
            errorCount++;
            lastErrorMessage = message;
        }
    }

    private static class FakeCartRepository implements CartRepository {

        int addCount = 0;
        int updateCount = 0;
        int removeCount = 0;

        int lastQuantity;
        String lastItemId;
        String lastStudentId;
        boolean shouldThrow = false;

        @Override
        public Cart getCart(String studentId) throws Exception {
            if (shouldThrow) {
                throw new Exception("Cart DB error");
            }
            lastStudentId = studentId;
            return new Cart("cart-1", studentId);
        }

        @Override
        public void addItem(String studentId, FoodItem foodItem, int quantity) throws Exception {
            if (shouldThrow) {
                throw new Exception("Cart DB error");
            }
            addCount++;
            lastStudentId = studentId;
            lastQuantity = quantity;
        }

        @Override
        public void updateQuantity(String studentId, String itemId, int quantity) throws Exception {
            if (shouldThrow) {
                throw new Exception("Cart DB error");
            }
            updateCount++;
            lastStudentId = studentId;
            lastItemId = itemId;
            lastQuantity = quantity;
        }

        @Override
        public void removeItem(String studentId, String itemId) throws Exception {
            if (shouldThrow) {
                throw new Exception("Cart DB error");
            }
            removeCount++;
            lastStudentId = studentId;
            lastItemId = itemId;
        }
    }
}