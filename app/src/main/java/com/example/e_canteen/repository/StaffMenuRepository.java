package com.example.e_canteen.repository;

import com.example.e_canteen.SupabaseClient;
import com.example.e_canteen.SupabaseConfig;
import com.example.e_canteen.model.FoodCategory;
import com.example.e_canteen.model.FoodItem;

import org.json.JSONArray;
import org.json.JSONObject;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/**
 * Menu management for staff (add / edit / delete). Every method is
 * blocking: call it from a background thread.
 */
public class StaffMenuRepository {

    public static final String IMAGE_BUCKET = "food-images";

    private final String accessToken;

    public StaffMenuRepository(String accessToken) {
        this.accessToken = accessToken;
    }

    // ------------------------------------------------------------------
    // Reading
    // ------------------------------------------------------------------

    public List<FoodCategory> getCategories() throws Exception {
        return new SupabaseMenuRepository(accessToken).getCategories();
    }

    /** Every item, including the ones marked unavailable. */
    public List<FoodItem> getAllItems() throws Exception {

        JSONArray rows = SupabaseClient.requestArray(
                "/rest/v1/food_items"
                        + "?select=item_id,category_id,item_name,description,"
                        + "price,preparation_time,image_url,is_available"
                        + "&order=item_name.asc",
                "GET", null, accessToken, null);

        List<FoodItem> items = new ArrayList<>();

        for (int i = 0; i < rows.length(); i++) {
            JSONObject o = rows.getJSONObject(i);

            items.add(new FoodItem(
                    o.getString("item_id"),
                    o.isNull("category_id") ? null : o.getString("category_id"),
                    o.getString("item_name"),
                    o.isNull("description") ? "" : o.getString("description"),
                    new BigDecimal(o.getString("price")),
                    o.optInt("preparation_time", 15),
                    o.isNull("image_url") ? null : o.getString("image_url"),
                    o.optBoolean("is_available", true)));
        }

        return items;
    }

    // ------------------------------------------------------------------
    // Items
    // ------------------------------------------------------------------

    /** Creates the item (itemId == null) or updates an existing one. */
    public void saveItem(String itemId, String categoryId, String name,
                         String description, BigDecimal price,
                         int preparationTime, String imageUrl,
                         boolean available) throws Exception {

        JSONObject body = new JSONObject();
        body.put("item_name", name);
        body.put("category_id",
                categoryId == null ? JSONObject.NULL : categoryId);
        body.put("description", description);
        body.put("price", price);
        body.put("preparation_time", preparationTime);
        body.put("image_url", imageUrl == null ? JSONObject.NULL : imageUrl);
        body.put("is_available", available);

        if (itemId == null) {
            SupabaseClient.requestArray(
                    "/rest/v1/food_items", "POST", body, accessToken,
                    "return=representation");
        } else {
            requireChanged(SupabaseClient.requestArray(
                    "/rest/v1/food_items?item_id=eq." + itemId,
                    "PATCH", body, accessToken, "return=representation"));
        }
    }

    public void setAvailability(String itemId, boolean available)
            throws Exception {

        JSONObject body = new JSONObject();
        body.put("is_available", available);

        requireChanged(SupabaseClient.requestArray(
                "/rest/v1/food_items?item_id=eq." + itemId,
                "PATCH", body, accessToken, "return=representation"));
    }

    public void deleteItem(String itemId) throws Exception {

        JSONObject body = new JSONObject();
        body.put("p_item_id", itemId);

        SupabaseClient.requestArray(
                "/rest/v1/rpc/delete_food_item",
                "POST", body, accessToken, null);
    }

    // ------------------------------------------------------------------
    // Categories
    // ------------------------------------------------------------------

    public void addCategory(String name) throws Exception {

        JSONObject body = new JSONObject();
        body.put("category_name", name);

        SupabaseClient.requestArray(
                "/rest/v1/food_categories", "POST", body, accessToken,
                "return=representation");
    }

    public void deleteCategory(String categoryId) throws Exception {

        JSONObject body = new JSONObject();
        body.put("p_category_id", categoryId);

        SupabaseClient.requestArray(
                "/rest/v1/rpc/delete_food_category",
                "POST", body, accessToken, null);
    }

    // ------------------------------------------------------------------
    // Images
    // ------------------------------------------------------------------

    /** Uploads a JPEG and returns its public URL. */
    public String uploadFoodImage(byte[] jpegBytes) throws Exception {

        String path = UUID.randomUUID() + ".jpg";

        Request request = new Request.Builder()
                .url(SupabaseConfig.PROJECT_URL
                        + "/storage/v1/object/" + IMAGE_BUCKET + "/" + path)
                .addHeader("apikey", SupabaseConfig.PUBLISHABLE_KEY)
                .addHeader("Authorization", "Bearer " + accessToken)
                .post(RequestBody.create(
                        jpegBytes, MediaType.get("image/jpeg")))
                .build();

        try (Response response = SupabaseClient.http().newCall(request).execute()) {

            if (!response.isSuccessful()) {
                String body = response.body() != null
                        ? response.body().string() : "";

                throw new Exception("Image upload failed. HTTP "
                        + response.code() + ": " + body);
            }
        }

        return SupabaseConfig.PROJECT_URL
                + "/storage/v1/object/public/" + IMAGE_BUCKET + "/" + path;
    }

    // ------------------------------------------------------------------

    // An update blocked by row level security succeeds with 0 rows.
    private static void requireChanged(JSONArray rows) throws Exception {
        if (rows.length() == 0) {
            throw new Exception("Not allowed, or the item no longer exists. "
                    + "Make sure menu_management.sql has been run and you "
                    + "are logged in as staff.");
        }
    }

    /** Readable message for a failed menu action. */
    public static String friendlyError(Exception e) {

        String message = e.getMessage();

        if (message != null) {
            if (message.contains("23505") || message.contains("duplicate key")) {
                return "That name already exists.";
            }
            if (message.contains("42501")
                    || message.contains("row-level security")
                    || message.contains("permission denied")) {
                return "Permission denied. Run menu_management.sql in "
                        + "Supabase and log in as staff.";
            }
        }

        return OrderRepository.friendlyError(e);
    }
}
