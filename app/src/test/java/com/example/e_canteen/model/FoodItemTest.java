
package com.example.e_canteen.model;

import org.junit.Test;
import java.math.BigDecimal;

import static org.junit.Assert.*;

public class FoodItemTest {

    @Test
    public void constructor_validInput_initializesAllFields() {

        FoodItem food = new FoodItem(
                "food-1",
                "cat-1",
                "Burger",
                "Chicken burger",
                new BigDecimal("250.00"),
                15,
                "image-url",
                true
        );

        assertEquals("food-1", food.getItemId());
        assertEquals("cat-1", food.getCategoryId());
        assertEquals("Burger", food.getItemName());
        assertEquals("Chicken burger", food.getDescription());
        assertEquals(new BigDecimal("250.00"), food.getPrice());
        assertEquals(15, food.getPreparationTime());
        assertEquals("image-url", food.getImageUrl());
        assertTrue(food.isAvailable());
    }

    @Test
    public void setAvailable_false_updatesAvailability() {

        FoodItem food = new FoodItem(
                "food-1", "cat-1", "Burger", "Chicken burger",
                new BigDecimal("250.00"), 15, "image-url", true
        );

        food.setAvailable(false);

        assertFalse(food.isAvailable());
    }

    @Test
    public void setAvailable_true_updatesAvailability() {

        FoodItem food = new FoodItem(
                "food-1", "cat-1", "Burger", "Chicken burger",
                new BigDecimal("250.00"), 15, "image-url", false
        );

        food.setAvailable(true);

        assertTrue(food.isAvailable());
    }
}

