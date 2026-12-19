
package com.example.e_canteen.model;

public class FoodCategory {

    private String categoryId;
    private String categoryName;
    private String description;

    public FoodCategory(String categoryId,
                        String categoryName,
                        String description) {
        this.categoryId = categoryId;
        this.categoryName = categoryName;
        this.description = description;
    }

    public String getCategoryId() {
        return categoryId;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public String getDescription() {
        return description;
    }
}
