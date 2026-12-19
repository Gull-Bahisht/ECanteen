
package com.example.e_canteen.model;

import org.junit.Test;
import java.math.BigDecimal;

import static org.junit.Assert.*;

public class CartItemTest {

    private FoodItem createFoodItem() {
        return new FoodItem(
                "food-1",
                "cat-1",
                "Burger",
                "Chicken burger",
                new BigDecimal("250.00"),
                15,
                "image-url",
                true
        );
    }

    @Test
    public void constructor_validInput_createsCartItem() {
        CartItem item = new CartItem(createFoodItem(), 1);

        assertEquals(1, item.getQuantity());
        assertNotNull(item.getFoodItem());
    }

    @Test(expected = IllegalArgumentException.class)
    public void constructor_nullFoodItem_throwsException() {
        new CartItem(null, 1);
    }

    @Test(expected = IllegalArgumentException.class)
    public void constructor_zeroQuantity_throwsException() {
        new CartItem(createFoodItem(), 0);
    }

    @Test(expected = IllegalArgumentException.class)
    public void constructor_negativeQuantity_throwsException() {
        new CartItem(createFoodItem(), -1);
    }

    @Test
    public void setQuantity_validBoundary_updatesQuantity() {
        CartItem item = new CartItem(createFoodItem(), 1);

        item.setQuantity(100);

        assertEquals(100, item.getQuantity());
    }

    @Test(expected = IllegalArgumentException.class)
    public void setQuantity_zero_throwsException() {
        CartItem item = new CartItem(createFoodItem(), 1);

        item.setQuantity(0);
    }

    @Test
    public void getSubtotal_validQuantity_returnsCorrectTotal() {
        CartItem item = new CartItem(createFoodItem(), 2);

        assertEquals(
                new BigDecimal("500.00"),
                item.getSubtotal()
        );
    }
}
