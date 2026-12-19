
package com.example.e_canteen.repository;

import com.example.e_canteen.model.FoodItem;

import org.junit.Before;
import org.junit.Test;

import java.math.BigDecimal;

public class SupabaseCartRepositoryTest {

    private SupabaseCartRepository repository;

    @Before
    public void setUp() {
        repository = new SupabaseCartRepository("test-token");
    }

    private FoodItem createFood(boolean available) {
        return new FoodItem(
                "food-1",
                "cat-1",
                "Burger",
                "Chicken Burger",
                new BigDecimal("250.00"),
                15,
                "image-url",
                available
        );
    }

    @Test(expected = IllegalArgumentException.class)
    public void addItem_nullFood_throwsException() throws Exception {
        repository.addItem("student-1", null, 1);
    }

    @Test(expected = IllegalArgumentException.class)
    public void addItem_unavailableFood_throwsException() throws Exception {
        repository.addItem("student-1", createFood(false), 1);
    }

    @Test(expected = IllegalArgumentException.class)
    public void addItem_zeroQuantity_throwsException() throws Exception {
        repository.addItem("student-1", createFood(true), 0);
    }

    @Test(expected = IllegalArgumentException.class)
    public void addItem_negativeQuantity_throwsException() throws Exception {
        repository.addItem("student-1", createFood(true), -1);
    }

    @Test(expected = IllegalArgumentException.class)
    public void updateQuantity_zeroQuantity_throwsException() throws Exception {
        repository.updateQuantity("student-1", "food-1", 0);
    }

    @Test(expected = IllegalArgumentException.class)
    public void updateQuantity_negativeQuantity_throwsException() throws Exception {
        repository.updateQuantity("student-1", "food-1", -1);
    }
}
