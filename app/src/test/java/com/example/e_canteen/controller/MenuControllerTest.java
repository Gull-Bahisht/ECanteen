package com.example.e_canteen.controller;

import com.example.e_canteen.model.FoodItem;

import org.junit.Before;
import org.junit.Test;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.*;

public class MenuControllerTest {

    private MenuController controller;
    private List<FoodItem> sampleItems;

    @Before
    public void setUp() {
        // Access token is not used by filterFoodItems
        controller = new MenuController("dummy-token");

        sampleItems = Arrays.asList(
                new FoodItem("f1", "cat-1", "Zinger Burger", "Crispy chicken burger", new BigDecimal("350.00"), 10, "img1", true),
                new FoodItem("f2", "cat-1", "Club Sandwich", "Grilled chicken sandwich", new BigDecimal("300.00"), 5, "img2", true),
                new FoodItem("f3", "cat-2", "Mango Shake", "Fresh mango drink", new BigDecimal("180.00"), 20, "img3", true)
        );
    }

    // Category filter tests

    @Test
    public void filterFoodItems_nullCategory_returnsAllItems() {
        List<FoodItem> result = controller.filterFoodItems(sampleItems, null, "");
        assertEquals(3, result.size());
    }

    @Test
    public void filterFoodItems_emptyCategory_returnsAllItems() {
        List<FoodItem> result = controller.filterFoodItems(sampleItems, "", "");
        assertEquals(3, result.size());
    }

    @Test
    public void filterFoodItems_allCategory_returnsAllItems() {
        List<FoodItem> result = controller.filterFoodItems(sampleItems, "all", "");
        assertEquals(3, result.size());
    }

    @Test
    public void filterFoodItems_validCategory_returnsMatchingItems() {
        List<FoodItem> result = controller.filterFoodItems(sampleItems, "cat-1", "");
        assertEquals(2, result.size());
    }

    @Test
    public void filterFoodItems_unknownCategory_returnsEmptyList() {
        List<FoodItem> result = controller.filterFoodItems(sampleItems, "cat-99", "");
        assertTrue(result.isEmpty());
    }

    // Search text tests

    @Test
    public void filterFoodItems_nullSearchText_returnsAllItems() {
        List<FoodItem> result = controller.filterFoodItems(sampleItems, "all", null);
        assertEquals(3, result.size());
    }

    @Test
    public void filterFoodItems_whitespaceSearchText_returnsAllItems() {
        List<FoodItem> result = controller.filterFoodItems(sampleItems, "all", "   ");
        assertEquals(3, result.size());
    }

    @Test
    public void filterFoodItems_matchesItemNameIgnoreCase_returnsItem() {
        List<FoodItem> result = controller.filterFoodItems(sampleItems, "all", "  zInGeR ");
        assertEquals(1, result.size());
        assertEquals("f1", result.get(0).getItemId());
    }

    @Test
    public void filterFoodItems_matchesDescription_returnsItems() {
        List<FoodItem> result = controller.filterFoodItems(sampleItems, "all", "chicken");
        assertEquals(2, result.size());
    }

    @Test
    public void filterFoodItems_noMatch_returnsEmptyList() {
        List<FoodItem> result = controller.filterFoodItems(sampleItems, "all", "pizza");
        assertTrue(result.isEmpty());
    }

    // Combined & boundary tests

    @Test
    public void filterFoodItems_categoryAndSearchCombined_returnsExactMatch() {
        List<FoodItem> result = controller.filterFoodItems(sampleItems, "cat-1", "sandwich");
        assertEquals(1, result.size());
        assertEquals("f2", result.get(0).getItemId());
    }

    @Test
    public void filterFoodItems_emptyList_returnsEmptyList() {
        List<FoodItem> result = controller.filterFoodItems(Collections.emptyList(), "cat-1", "burger");
        assertTrue(result.isEmpty());
    }
}