package com.example.e_canteen.model;

import org.junit.Before;
import org.junit.Test;

import java.math.BigDecimal;

import static org.junit.Assert.*;

public class CartTest {

    private Cart cart;
    private FoodItem biryani;
    private FoodItem burger;
    private FoodItem unavailableFood;

    @Before
    public void setUp() {

        cart = new Cart("cart1", "student1");

        biryani = new FoodItem(
                "food1",
                "cat1",
                "Chicken Biryani",
                "Rice with chicken",
                new BigDecimal("250.00"),
                15,
                "image1",
                true
        );

        burger = new FoodItem(
                "food2",
                "cat1",
                "Zinger Burger",
                "Chicken burger",
                new BigDecimal("350.00"),
                10,
                "image2",
                true
        );

        unavailableFood = new FoodItem(
                "food3",
                "cat1",
                "Pizza",
                "Cheese pizza",
                new BigDecimal("500.00"),
                20,
                "image3",
                false
        );
    }

    @Test
    public void addItem_ValidItem_AddsToCart() {

        cart.addItem(biryani, 2);

        assertEquals(1, cart.getItems().size());
        assertEquals(2, cart.getItems().get(0).getQuantity());
    }

    @Test
    public void addItem_SameItemTwice_CombinesQuantities() {

        cart.addItem(biryani, 2);
        cart.addItem(biryani, 3);

        assertEquals(1, cart.getItems().size());
        assertEquals(5, cart.getItems().get(0).getQuantity());
    }

    @Test(expected = IllegalArgumentException.class)
    public void addItem_NullFoodItem_ThrowsException() {

        cart.addItem(null, 1);
    }

    @Test(expected = IllegalArgumentException.class)
    public void addItem_UnavailableFood_ThrowsException() {

        cart.addItem(unavailableFood, 1);
    }

    @Test(expected = IllegalArgumentException.class)
    public void addItem_ZeroQuantity_ThrowsException() {

        cart.addItem(biryani, 0);
    }

    @Test(expected = IllegalArgumentException.class)
    public void addItem_NegativeQuantity_ThrowsException() {

        cart.addItem(biryani, -2);
    }

    @Test
    public void updateQuantity_ValidQuantity_UpdatesItem() {

        cart.addItem(biryani, 2);

        cart.updateQuantity("food1", 5);

        assertEquals(5, cart.getItems().get(0).getQuantity());
    }

    @Test(expected = IllegalArgumentException.class)
    public void updateQuantity_ZeroQuantity_ThrowsException() {

        cart.addItem(biryani, 2);

        cart.updateQuantity("food1", 0);
    }

    @Test(expected = IllegalArgumentException.class)
    public void updateQuantity_ItemNotFound_ThrowsException() {

        cart.updateQuantity("unknown", 2);
    }

    @Test
    public void removeItem_ExistingItem_RemovesFromCart() {

        cart.addItem(biryani, 2);

        cart.removeItem("food1");

        assertTrue(cart.getItems().isEmpty());
    }

    @Test
    public void removeItem_NonExistingItem_CartRemainsUnchanged() {

        cart.addItem(biryani, 2);

        cart.removeItem("unknown");

        assertEquals(1, cart.getItems().size());
    }

    @Test
    public void calculateTotal_EmptyCart_ReturnsZero() {

        assertEquals(
                0,
                BigDecimal.ZERO.compareTo(cart.calculateTotal())
        );
    }

    @Test
    public void calculateTotal_MultipleItems_ReturnsCorrectTotal() {

        cart.addItem(biryani, 2);
        cart.addItem(burger, 1);

        BigDecimal expected = new BigDecimal("850.00");

        assertEquals(
                0,
                expected.compareTo(cart.calculateTotal())
        );
    }

    @Test
    public void clearCart_RemovesAllItems() {

        cart.addItem(biryani, 2);
        cart.addItem(burger, 1);

        cart.clearCart();

        assertTrue(cart.getItems().isEmpty());
    }

    @Test(expected = UnsupportedOperationException.class)
    public void getItems_ReturnedListCannotBeModified() {

        cart.addItem(biryani, 1);

        cart.getItems().clear();
    }


    @Test
    public void getCartId_returnsCorrectId() {
        Cart cart = new Cart("cart-101", "student-101");

        assertEquals("cart-101", cart.getCartId());
    }

    @Test
    public void getStudentId_returnsCorrectId() {
        Cart cart = new Cart("cart-101", "student-101");

        assertEquals("student-101", cart.getStudentId());
    }


}
