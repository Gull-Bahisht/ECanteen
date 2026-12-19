
package com.example.e_canteen.model;

import java.math.BigDecimal;

public class FoodItem {

    private String itemId;
    private String categoryId;
    private String itemName;
    private String description;
    private BigDecimal price;
    private int preparationTime;
    private String imageUrl;
    private boolean available;

    public FoodItem(String itemId, String categoryId,
                    String itemName, String description,
                    BigDecimal price, int preparationTime,
                    String imageUrl, boolean available) {

        this.itemId = itemId;
        this.categoryId = categoryId;
        this.itemName = itemName;
        this.description = description;
        this.price = price;
        this.preparationTime = preparationTime;
        this.imageUrl = imageUrl;
        this.available = available;
    }

    public String getItemId() {
        return itemId;
    }

    public String getCategoryId() {
        return categoryId;
    }

    public String getItemName() {
        return itemName;
    }

    public String getDescription() {
        return description;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public int getPreparationTime() {
        return preparationTime;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public boolean isAvailable() {
        return available;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }
}
