
package com.example.e_canteen.facade;

import com.example.e_canteen.model.FoodCategory;
import com.example.e_canteen.model.FoodItem;
import com.example.e_canteen.model.Order;
import com.example.e_canteen.model.OrderStatus;

import com.example.e_canteen.repository.MenuRepository;
import com.example.e_canteen.repository.OrderRepository;

import org.json.JSONObject;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.*;

public class SupabaseFacadeTest {

    // Helper method: creates a fake MenuRepository
    private MenuRepository createMenuRepository(
            List<FoodCategory> categories,
            List<FoodItem> foodItems,
            Exception error) {

        return new MenuRepository() {

            @Override
            public List<FoodCategory> getCategories() throws Exception {
                if (error != null) throw error;
                return categories;
            }

            @Override
            public List<FoodItem> getAvailableFoodItems() throws Exception {
                if (error != null) throw error;
                return foodItems;
            }

            @Override
            public List<FoodItem> getAllFoodItems() {
                return null;
            }

            @Override
            public void addFoodItem(JSONObject item) {}

            @Override
            public void updateFoodItem(String itemId, JSONObject item) {}

            @Override
            public void deleteFoodItem(String itemId) {}

            @Override
            public void addCategory(JSONObject category) {}
        };
    }

    // Helper method: creates a fake OrderRepository
    private OrderRepository createOrderRepository(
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

    // TEST 1: Get food categories
    @Test
    public void getCategories_shouldReturnCategoryList()
            throws Exception {

        FoodCategory category = new FoodCategory(
                "cat1", "Meals", "Available meals");

        List<FoodCategory> expected =
                Arrays.asList(category);

        SupabaseFacade facade = new SupabaseFacade(
                createMenuRepository(expected, null, null),
                createOrderRepository(null, null)
        );

        List<FoodCategory> result = facade.getCategories();

        assertNotNull(result);
        assertEquals(1, result.size());
        assertSame(category, result.get(0));
    }

    // TEST 2: Get available food items
    @Test
    public void getAvailableFoodItems_shouldReturnFoodItemList()
            throws Exception {

        List<FoodItem> expected = Collections.emptyList();

        SupabaseFacade facade = new SupabaseFacade(
                createMenuRepository(null, expected, null),
                createOrderRepository(null, null)
        );

        List<FoodItem> result = facade.getAvailableFoodItems();

        assertNotNull(result);
        assertEquals(expected, result);
    }

    // TEST 3: Get orders for a student
    @Test
    public void getStudentOrders_shouldReturnStudentOrders()
            throws Exception {

        String studentId = "student123";
        List<Order> expected = Collections.emptyList();

        SupabaseFacade facade = new SupabaseFacade(
                createMenuRepository(null, null, null),
                createOrderRepository(expected, null)
        );

        List<Order> result = facade.getStudentOrders(studentId);

        assertNotNull(result);
        assertEquals(expected, result);
    }

    // TEST 4: Categories repository failure
    @Test
    public void getCategories_shouldPropagateException() {

        Exception expected = new Exception("Categories unavailable");

        SupabaseFacade facade = new SupabaseFacade(
                createMenuRepository(null, null, expected),
                createOrderRepository(null, null)
        );

        try {
            facade.getCategories();
            fail("Expected exception was not thrown");
        } catch (Exception actual) {
            assertSame(expected, actual);
        }
    }

    // TEST 5: Available food items repository failure
    @Test
    public void getAvailableFoodItems_shouldPropagateException() {

        Exception expected = new Exception("Food items unavailable");

        SupabaseFacade facade = new SupabaseFacade(
                createMenuRepository(null, null, expected),
                createOrderRepository(null, null)
        );

        try {
            facade.getAvailableFoodItems();
            fail("Expected exception was not thrown");
        } catch (Exception actual) {
            assertSame(expected, actual);
        }
    }

    // TEST 6: Student orders repository failure
    @Test
    public void getStudentOrders_shouldPropagateException() {

        Exception expected = new Exception("Orders unavailable");

        SupabaseFacade facade = new SupabaseFacade(
                createMenuRepository(null, null, null),
                createOrderRepository(null, expected)
        );

        try {
            facade.getStudentOrders("student123");
            fail("Expected exception was not thrown");
        } catch (Exception actual) {
            assertSame(expected, actual);
        }
    }
}
