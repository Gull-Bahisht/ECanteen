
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

            categories.add(new FoodCategory(
                    object.getString("category_id"),
                    object.getString("category_name"),
                    object.optString("description", "")
            ));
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

        return parseFoodItems(
                SupabaseClient.getArray(endpoint, accessToken)
        );
    }

    // Staff can see available AND unavailable items.
    @Override
    public List<FoodItem> getAllFoodItems() throws Exception {

        String endpoint =
                "/rest/v1/food_items"
                        + "?select=item_id,category_id,item_name,description,"
                        + "price,preparation_time,image_url,is_available"
                        + "&order=item_name.asc";

        return parseFoodItems(
                SupabaseClient.getArray(endpoint, accessToken)
        );
    }

    private List<FoodItem> parseFoodItems(JSONArray response)
            throws Exception {

        List<FoodItem> foodItems = new ArrayList<>();

        for (int i = 0; i < response.length(); i++) {

            JSONObject object = response.getJSONObject(i);

            String categoryId = object.isNull("category_id")
                    ? null
                    : object.getString("category_id");

            String imageUrl = object.isNull("image_url")
                    ? null
                    : object.getString("image_url");

            FoodItem item = new FoodItem(
                    object.getString("item_id"),
                    categoryId,
                    object.getString("item_name"),
                    object.optString("description", ""),
                    new BigDecimal(object.getString("price")),
                    object.getInt("preparation_time"),
                    imageUrl,
                    object.getBoolean("is_available")
            );

            foodItems.add(item);
        }

        return foodItems;
    }

    // Add a food item.
    @Override
    public void addFoodItem(JSONObject foodItem) throws Exception {

        SupabaseClient.requestArray(
                "/rest/v1/food_items",
                "POST",
                foodItem,
                accessToken,
                "return=representation"
        );
    }

    // Update an existing food item.
    @Override
    public void updateFoodItem(
            String itemId,
            JSONObject foodItem
    ) throws Exception {

        String endpoint =
                "/rest/v1/food_items?item_id=eq." + itemId;

        SupabaseClient.requestArray(
                endpoint,
                "PATCH",
                foodItem,
                accessToken,
                "return=representation"
        );
    }

    // Delete a food item.
    @Override
    public void deleteFoodItem(String itemId) throws Exception {

        String endpoint =
                "/rest/v1/food_items?item_id=eq." + itemId;

        SupabaseClient.requestArray(
                endpoint,
                "DELETE",
                null,
                accessToken,
                "return=minimal"
        );
    }

    // Add a category.
    @Override
    public void addCategory(JSONObject category) throws Exception {

        SupabaseClient.requestArray(
                "/rest/v1/food_categories",
                "POST",
                category,
                accessToken,
                "return=representation"
        );
    }
}
