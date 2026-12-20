package com.example.e_canteen.model;

import org.junit.Test;

import static org.junit.Assert.*;

public class FoodCategoryTest {

    @Test
    public void constructor_validInputs_setsAllFields() {
        FoodCategory category = new FoodCategory(
                "cat-1",
                "Burgers",
                "Grilled and crispy burgers"
        );

        assertEquals("cat-1", category.getCategoryId());
        assertEquals("Burgers", category.getCategoryName());
        assertEquals("Grilled and crispy burgers", category.getDescription());
    }

    @Test
    public void constructor_nullAndEmptyFields_storedAsGiven() {
        FoodCategory category = new FoodCategory("", null, "");

        assertEquals("", category.getCategoryId());
        assertNull(category.getCategoryName());
        assertEquals("", category.getDescription());
    }
}