
package com.example.e_canteen.repository;

import com.example.e_canteen.SupabaseClient;
import com.example.e_canteen.model.FoodCategory;
import com.example.e_canteen.model.FoodItem;

import org.json.JSONArray;
import org.json.JSONObject;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class SupabaseMenuRepository implements MenuRepository {

    private final String accessToken;

    public SupabaseMenuRepository(String accessToken) {
        this.accessToken = accessToken;
    }

    @Override
    public List<FoodCategory> getCategories() throws Exception {

        String endpoint =
                "/rest/v1/food_categories"
                        + "?select=category_id,category_name,description"
                        + "&order=category_name.asc";

        JSONArray response =
                SupabaseClient.getArray(endpoint, accessToken);

        List<FoodCategory> categories = new ArrayList<>();

        for (int i = 0; i < response.length(); i++) {

            JSONObject object = response.getJSONObject(i);

            FoodCategory category = new FoodCategory(
                    object.getString("category_id"),
                    object.getString("category_name"),
                    object.optString("description", "")
            );

            categories.add(category);
        }

        return categories;
    }

    @Override
    public List<FoodItem> getAvailableFoodItems() throws Exception {

        String endpoint =
                "/rest/v1/food_items"
                        + "?select=item_id,category_id,item_name,description,"
                        + "price,preparation_time,image_url,is_available"
                        + "&is_available=eq.true"
                        + "&order=item_name.asc";

        JSONArray response =
                SupabaseClient.getArray(endpoint, accessToken);

        List<FoodItem> foodItems = new ArrayList<>();

        for (int i = 0; i < response.length(); i++) {

            JSONObject object = response.getJSONObject(i);

            String categoryId = object.isNull("category_id")
                    ? null
                    : object.getString("category_id");

            String imageUrl = object.isNull("image_url")
                    ? null
                    : object.getString("image_url");

            FoodItem foodItem = new FoodItem(
                    object.getString("item_id"),
                    categoryId,
                    object.getString("item_name"),
                    object.optString("description", ""),
                    new BigDecimal(object.getString("price")),
                    object.getInt("preparation_time"),
                    imageUrl,
                    object.getBoolean("is_available")
            );

            foodItems.add(foodItem);
        }

        return foodItems;
    }
}
