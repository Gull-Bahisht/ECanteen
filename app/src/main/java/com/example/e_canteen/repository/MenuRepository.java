
package com.example.e_canteen.repository;

import com.example.e_canteen.model.FoodCategory;
import com.example.e_canteen.model.FoodItem;

import org.json.JSONObject;

import java.util.List;

public interface MenuRepository {

    List<FoodCategory> getCategories() throws Exception;

    List<FoodItem> getAvailableFoodItems() throws Exception;

    // Staff operations
    List<FoodItem> getAllFoodItems() throws Exception;

    void addFoodItem(JSONObject foodItem) throws Exception;

    void updateFoodItem(String itemId, JSONObject foodItem)
            throws Exception;

    void deleteFoodItem(String itemId) throws Exception;

    void addCategory(JSONObject category) throws Exception;
}
