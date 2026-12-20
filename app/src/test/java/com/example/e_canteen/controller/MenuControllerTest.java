
package com.example.e_canteen.controller;

import com.example.e_canteen.facade.SupabaseFacade;
import com.example.e_canteen.model.FoodItem;

import org.junit.Before;
import org.junit.Test;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.*;

public class MenuControllerTest {

    private MenuController controller;
    private List<FoodItem> foodItems;

    @Before
    public void setUp() {

        // Filtering tests do not need Supabase.
        controller = new MenuController((SupabaseFacade) null);

        FoodItem biryani = new FoodItem(
                "1", "cat1", "Chicken Biryani",
                "Spicy chicken rice",
                new BigDecimal("350"), 20,
                "biryani.jpg", true
        );

        FoodItem burger = new FoodItem(
                "2", "cat2", "Beef Burger",
                "Juicy grilled beef burger",
                new BigDecimal("500"), 15,
                "burger.jpg", true
        );

        FoodItem pulao = new FoodItem(
                "3", "cat1", "Chicken Pulao",
                "Traditional chicken rice",
                new BigDecimal("300"), 25,
                "pulao.jpg", true
        );

        foodItems = Arrays.asList(biryani, burger, pulao);
    }

    @Test
    public void filterByCategory_shouldReturnMatchingItems() {
        List<FoodItem> result =
                controller.filterFoodItems(foodItems, "cat1", "");

        assertEquals(2, result.size());
        assertEquals("Chicken Biryani", result.get(0).getItemName());
        assertEquals("Chicken Pulao", result.get(1).getItemName());
    }

    @Test
    public void filterBySearchText_shouldMatchItemName() {
        List<FoodItem> result =
                controller.filterFoodItems(foodItems, null, "burger");

        assertEquals(1, result.size());
        assertEquals("Beef Burger", result.get(0).getItemName());
    }

    @Test
    public void filterBySearchText_shouldMatchDescription() {
        List<FoodItem> result =
                controller.filterFoodItems(foodItems, null, "spicy chicken");

        assertEquals(1, result.size());
        assertEquals("Chicken Biryani", result.get(0).getItemName());
    }

    @Test
    public void filterByAllCategory_shouldReturnAllItems() {
        List<FoodItem> result =
                controller.filterFoodItems(foodItems, "all", "");

        assertEquals(3, result.size());
    }

    @Test
    public void filterByEmptyCategory_shouldReturnAllItems() {
        List<FoodItem> result =
                controller.filterFoodItems(foodItems, "", "");

        assertEquals(3, result.size());
    }

    @Test
    public void filterByNullCategory_shouldReturnAllItems() {
        List<FoodItem> result =
                controller.filterFoodItems(foodItems, null, "");

        assertEquals(3, result.size());
    }

    @Test
    public void filterWithNullSearch_shouldReturnCategoryItems() {
        List<FoodItem> result =
                controller.filterFoodItems(foodItems, "cat1", null);

        assertEquals(2, result.size());
    }

    @Test
    public void filterWithNoMatch_shouldReturnEmptyList() {
        List<FoodItem> result =
                controller.filterFoodItems(foodItems, null, "pizza");

        assertTrue(result.isEmpty());
    }

    @Test
    public void filterWithUppercaseAndSpaces_shouldIgnoreCaseAndSpaces() {
        List<FoodItem> result =
                controller.filterFoodItems(foodItems, null, "  BIRYANI  ");

        assertEquals(1, result.size());
        assertEquals("Chicken Biryani", result.get(0).getItemName());
    }
}
