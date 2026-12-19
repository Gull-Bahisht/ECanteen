
package com.example.e_canteen.repository;

import com.example.e_canteen.SupabaseClient;
import com.example.e_canteen.model.Cart;
import com.example.e_canteen.model.FoodItem;

import org.json.JSONArray;
import org.json.JSONObject;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

public class SupabaseCartRepository implements CartRepository {

    private final String accessToken;

    public SupabaseCartRepository(String accessToken) {
        this.accessToken = accessToken;
    }

    // Find the student's cart or create one if it does not exist.
    private String getOrCreateCartId(String studentId)
            throws Exception {

        String endpoint =
                "/rest/v1/carts?student_id=eq."
                        + studentId
                        + "&select=cart_id";

        JSONArray carts = SupabaseClient.getArray(
                endpoint,
                accessToken
        );

        if (carts.length() > 0) {
            return carts.getJSONObject(0).getString("cart_id");
        }

        JSONObject body = new JSONObject();
        body.put("student_id", studentId);

        JSONArray created = SupabaseClient.requestArray(
                "/rest/v1/carts",
                "POST",
                body,
                accessToken,
                "return=representation"
        );

        if (created.length() == 0) {
            throw new Exception("Could not create student cart.");
        }

        return created.getJSONObject(0).getString("cart_id");
    }

    // Load the cart and its available food items.
    @Override
    public Cart getCart(String studentId) throws Exception {

        String cartId = getOrCreateCartId(studentId);

        Cart cart = new Cart(cartId, studentId);

        JSONArray cartItems = SupabaseClient.getArray(
                "/rest/v1/cart_items?cart_id=eq."
                        + cartId
                        + "&select=cart_item_id,item_id,quantity",
                accessToken
        );

        JSONArray foodItems = SupabaseClient.getArray(
                "/rest/v1/food_items?select=item_id,category_id,"
                        + "item_name,description,price,"
                        + "preparation_time,image_url,is_available",
                accessToken
        );

        Map<String, FoodItem> foodMap = new HashMap<>();

        for (int i = 0; i < foodItems.length(); i++) {

            JSONObject object = foodItems.getJSONObject(i);

            String itemId = object.getString("item_id");

            FoodItem food = new FoodItem(
                    itemId,
                    object.optString("category_id", null),
                    object.getString("item_name"),
                    object.optString("description", ""),
                    new BigDecimal(object.getString("price")),
                    object.optInt("preparation_time", 0),
                    object.optString("image_url", null),
                    object.optBoolean("is_available", false)
            );

            foodMap.put(itemId, food);
        }

        for (int i = 0; i < cartItems.length(); i++) {

            JSONObject object = cartItems.getJSONObject(i);

            String itemId = object.getString("item_id");

            FoodItem food = foodMap.get(itemId);

            if (food != null && food.isAvailable()) {

                cart.addItem(
                        food,
                        object.getInt("quantity")
                );
            }
        }

        return cart;
    }

    // Add an item, or increase its existing quantity.
    @Override
    public void addItem(
            String studentId,
            FoodItem foodItem,
            int quantity
    ) throws Exception {

        if (foodItem == null || !foodItem.isAvailable()) {
            throw new IllegalArgumentException(
                    "This food item is unavailable."
            );
        }

        if (quantity <= 0) {
            throw new IllegalArgumentException(
                    "Quantity must be greater than zero."
            );
        }

        String cartId = getOrCreateCartId(studentId);

        String endpoint =
                "/rest/v1/cart_items?cart_id=eq."
                        + cartId
                        + "&item_id=eq."
                        + foodItem.getItemId()
                        + "&select=cart_item_id,quantity";

        JSONArray existing = SupabaseClient.getArray(
                endpoint,
                accessToken
        );

        if (existing.length() > 0) {

            JSONObject oldItem = existing.getJSONObject(0);

            int newQuantity =
                    oldItem.getInt("quantity") + quantity;

            JSONObject updateBody = new JSONObject();
            updateBody.put("quantity", newQuantity);

            String cartItemId =
                    oldItem.getString("cart_item_id");

            SupabaseClient.requestArray(
                    "/rest/v1/cart_items?cart_item_id=eq."
                            + cartItemId,
                    "PATCH",
                    updateBody,
                    accessToken,
                    "return=minimal"
            );

        } else {

            JSONObject body = new JSONObject();

            body.put("cart_id", cartId);
            body.put("item_id", foodItem.getItemId());
            body.put("quantity", quantity);

            SupabaseClient.requestArray(
                    "/rest/v1/cart_items",
                    "POST",
                    body,
                    accessToken,
                    "return=minimal"
            );
        }
    }

    // Set an item's quantity.
    @Override
    public void updateQuantity(
            String studentId,
            String itemId,
            int quantity
    ) throws Exception {

        if (quantity <= 0) {
            throw new IllegalArgumentException(
                    "Quantity must be greater than zero."
            );
        }

        String cartId = getOrCreateCartId(studentId);

        JSONObject body = new JSONObject();
        body.put("quantity", quantity);

        SupabaseClient.requestArray(
                "/rest/v1/cart_items?cart_id=eq."
                        + cartId
                        + "&item_id=eq."
                        + itemId,
                "PATCH",
                body,
                accessToken,
                "return=minimal"
        );
    }

    // Remove an item from the cart.
    @Override
    public void removeItem(
            String studentId,
            String itemId
    ) throws Exception {

        String cartId = getOrCreateCartId(studentId);

        SupabaseClient.requestArray(
                "/rest/v1/cart_items?cart_id=eq."
                        + cartId
                        + "&item_id=eq."
                        + itemId,
                "DELETE",
                null,
                accessToken,
                "return=minimal"
        );
    }
}
