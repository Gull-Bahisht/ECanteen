
package com.example.e_canteen.model;

import java.math.BigDecimal;

public class OrderItem {

    private String orderItemId;
    private String itemId;
    private String itemName;
    private int quantity;
    private BigDecimal unitPrice;
    private BigDecimal subtotal;

    public OrderItem(String orderItemId, String itemId,
                     String itemName, int quantity,
                     BigDecimal unitPrice) {

        if (quantity <= 0) {
            throw new IllegalArgumentException(
                    "Quantity must be greater than zero");
        }

        if (unitPrice == null || unitPrice.signum() < 0) {
            throw new IllegalArgumentException(
                    "Invalid unit price");
        }

        this.orderItemId = orderItemId;
        this.itemId = itemId;
        this.itemName = itemName;
        this.quantity = quantity;
        this.unitPrice = unitPrice;

        this.subtotal = unitPrice.multiply(
                BigDecimal.valueOf(quantity));
    }

    public String getOrderItemId() {
        return orderItemId;
    }

    public String getItemId() {
        return itemId;
    }

    public String getItemName() {
        return itemName;
    }

    public int getQuantity() {
        return quantity;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }
}
