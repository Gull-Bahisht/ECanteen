package com.example.e_canteen.repository;

import com.example.e_canteen.SupabaseClient;
import com.example.e_canteen.model.Cart;
import com.example.e_canteen.model.FoodItem;

import org.json.JSONArray;
import org.json.JSONObject;

import java.math.BigDecimal;

/**
 * Cart access through database functions (see
 * supabase/performance_and_payment_fixes.sql). Each call is a single request
 * that returns the whole cart.
 */
public class SupabaseCartRepository implements CartRepository {

    private final String accessToken;

    public SupabaseCartRepository(String accessToken) {
        this.accessToken = accessToken;
    }

    @Override
    public Cart getCart(String studentId) throws Exception {
        return call("get_my_cart", null, studentId);
    }

    @Override
    public Cart addItem(
            String studentId,
            FoodItem foodItem,
            int quantity
    ) throws Exception {

        if (foodItem == null || !foodItem.isAvailable()) {
            throw new IllegalArgumentException(
                    "This food item is unavailable.");
        }

        if (quantity <= 0) {
            throw new IllegalArgumentException(
                    "Quantity must be greater than zero.");
        }

        JSONObject body = new JSONObject();
        body.put("p_item_id", foodItem.getItemId());
        body.put("p_quantity", quantity);

        return call("add_to_cart", body, studentId);
    }

    @Override
    public Cart updateQuantity(
            String studentId,
            String itemId,
            int quantity
    ) throws Exception {

        if (quantity <= 0) {
            throw new IllegalArgumentException(
                    "Quantity must be greater than zero.");
        }

        JSONObject body = new JSONObject();
        body.put("p_item_id", itemId);
        body.put("p_quantity", quantity);

        return call("set_cart_quantity", body, studentId);
    }

    @Override
    public Cart removeItem(
            String studentId,
            String itemId
    ) throws Exception {

        JSONObject body = new JSONObject();
        body.put("p_item_id", itemId);

        return call("remove_from_cart", body, studentId);
    }

    // ------------------------------------------------------------------

    private Cart call(String function, JSONObject body, String studentId)
            throws Exception {

        JSONArray rows = SupabaseClient.requestArray(
                "/rest/v1/rpc/" + function,
                "POST",
                body != null ? body : new JSONObject(),
                accessToken,
                null);

        if (rows.length() == 0) {
            throw new Exception("Could not load your cart.");
        }

        Cart cart = new Cart(
                rows.getJSONObject(0).getString("cart_id"), studentId);

        for (int i = 0; i < rows.length(); i++) {

            JSONObject o = rows.getJSONObject(i);

            // empty cart: one row without an item
            if (o.isNull("item_id") || o.isNull("item_name")) {
                continue;
            }

            if (!o.optBoolean("is_available", false)) {
                continue;
            }

            FoodItem food = new FoodItem(
                    o.getString("item_id"),
                    o.isNull("category_id") ? null : o.getString("category_id"),
                    o.getString("item_name"),
                    o.isNull("description") ? "" : o.getString("description"),
                    new BigDecimal(o.getString("price")),
                    o.optInt("preparation_time", 0),
                    o.isNull("image_url") ? null : o.getString("image_url"),
                    true);

            cart.addItem(food, o.getInt("quantity"));
        }

        return cart;
    }
}
