
package com.example.e_canteen;
import android.util.Log;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import android.util.Base64;
import android.util.Log;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.example.e_canteen.model.FoodCategory;
import com.example.e_canteen.repository.SupabaseMenuRepository;

import org.json.JSONObject;

import java.io.InputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class AddEditFoodItemActivity extends AppCompatActivity {

    private EditText etFoodName, etFoodDescription;
    private EditText etFoodPrice, etFoodPreparationTime;
    private Spinner spFoodCategory;
    private Switch switchFoodAvailability;
    private ImageView ivFoodPreview;
    private TextView tvFoodFormTitle;
    private Button btnChooseFoodImage, btnSaveFoodItem;

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    private final OkHttpClient httpClient = new OkHttpClient();

    private final List<FoodCategory> categories = new ArrayList<>();

    private Uri selectedImageUri;
    private String existingImageUrl = "";
    private String itemId;
    private String accessToken;

    private ActivityResultLauncher<String> imagePicker;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_edit_food_item);

        initializeViews();

        accessToken = getSharedPreferences(
                "ECanteenSession", MODE_PRIVATE
        ).getString("ACCESS_TOKEN", null);

        if (accessToken == null || accessToken.isEmpty()) {
            Toast.makeText(this,
                    "Please log in again.",
                    Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        imagePicker = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> {
                    if (uri != null) {
                        selectedImageUri = uri;
                        ivFoodPreview.setImageURI(uri);
                    }
                }
        );

        btnChooseFoodImage.setOnClickListener(v ->
                imagePicker.launch("image/*"));

        findViewById(R.id.btnBackFromFoodForm)
                .setOnClickListener(v -> finish());

        itemId = getIntent().getStringExtra("item_id");

        if (itemId != null) {
            tvFoodFormTitle.setText("Edit Food Item");
            loadExistingItem();
        } else {
            tvFoodFormTitle.setText("Add Food Item");
            switchFoodAvailability.setChecked(true);
        }

        loadCategories();

        btnSaveFoodItem.setOnClickListener(v -> saveFoodItem());
    }

    private void initializeViews() {
        etFoodName = findViewById(R.id.etFoodName);
        etFoodDescription = findViewById(R.id.etFoodDescription);
        etFoodPrice = findViewById(R.id.etFoodPrice);
        etFoodPreparationTime = findViewById(
                R.id.etFoodPreparationTime);

        spFoodCategory = findViewById(R.id.spFoodCategory);
        switchFoodAvailability = findViewById(
                R.id.switchFoodAvailability);

        ivFoodPreview = findViewById(R.id.ivFoodPreview);
        tvFoodFormTitle = findViewById(R.id.tvFoodFormTitle);

        btnChooseFoodImage = findViewById(
                R.id.btnChooseFoodImage);

        btnSaveFoodItem = findViewById(R.id.btnSaveFoodItem);
    }

    private void loadExistingItem() {
        Intent intent = getIntent();

        etFoodName.setText(intent.getStringExtra("item_name"));
        etFoodDescription.setText(
                intent.getStringExtra("description"));

        etFoodPrice.setText(intent.getStringExtra("price"));

        etFoodPreparationTime.setText(
                intent.getStringExtra("preparation_time"));

        switchFoodAvailability.setChecked(
                intent.getBooleanExtra("is_available", true));

        existingImageUrl = intent.getStringExtra("image_url");

        if (existingImageUrl != null && !existingImageUrl.isEmpty()) {
            com.bumptech.glide.Glide.with(this)
                    .load(existingImageUrl)
                    .placeholder(R.drawable.ic_launcher_background)
                    .into(ivFoodPreview);
        }

    }

    private void loadCategories() {
        btnSaveFoodItem.setEnabled(false);

        executor.execute(() -> {
            try {
                SupabaseMenuRepository repository =
                        new SupabaseMenuRepository(accessToken);

                List<FoodCategory> result =
                        repository.getCategories();

                runOnUiThread(() -> {
                    categories.clear();
                    categories.addAll(result);

                    List<String> categoryNames = new ArrayList<>();

                    for (FoodCategory category : categories) {
                        categoryNames.add(
                                category.getCategoryName());
                    }

                    ArrayAdapter<String> adapter =
                            new ArrayAdapter<>(
                                    this,
                                    android.R.layout.simple_spinner_item,
                                    categoryNames
                            );

                    adapter.setDropDownViewResource(
                            android.R.layout.simple_spinner_dropdown_item);

                    spFoodCategory.setAdapter(adapter);

                    if (itemId != null) {
                        String selectedCategoryId =
                                getIntent().getStringExtra("category_id");

                        for (int i = 0; i < categories.size(); i++) {
                            if (categories.get(i).getCategoryId()
                                    .equals(selectedCategoryId)) {
                                spFoodCategory.setSelection(i);
                                break;
                            }
                        }
                    }

                    btnSaveFoodItem.setEnabled(true);

                    if (categories.isEmpty()) {
                        Toast.makeText(this,
                                "Add a category before adding food.",
                                Toast.LENGTH_LONG).show();
                    }
                });

            } catch (Exception e) {
                runOnUiThread(() -> {
                    btnSaveFoodItem.setEnabled(true);
                    Toast.makeText(this,
                            "Could not load categories: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void saveFoodItem() {

        String name = etFoodName.getText().toString().trim();
        String description =
                etFoodDescription.getText().toString().trim();
        String priceText = etFoodPrice.getText().toString().trim();
        String preparationText =
                etFoodPreparationTime.getText().toString().trim();

        if (name.isEmpty() || priceText.isEmpty()
                || preparationText.isEmpty()) {
            Toast.makeText(this,
                    "Please fill in all required fields.",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        if (categories.isEmpty() || spFoodCategory.getSelectedItemPosition() < 0) {
            Toast.makeText(this,
                    "Please select a food category.",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        BigDecimal price;
        int preparationTime;

        try {
            price = new BigDecimal(priceText);

            if (price.compareTo(BigDecimal.ZERO) <= 0) {
                etFoodPrice.setError("Enter a price greater than zero.");
                return;
            }

            preparationTime = Integer.parseInt(preparationText);

            if (preparationTime <= 0) {
                etFoodPreparationTime.setError(
                        "Enter a valid preparation time.");
                return;
            }

        } catch (NumberFormatException e) {
            Toast.makeText(this,
                    "Enter a valid price and preparation time.",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        FoodCategory selectedCategory = categories.get(
                spFoodCategory.getSelectedItemPosition());

        btnSaveFoodItem.setEnabled(false);
        btnChooseFoodImage.setEnabled(false);

        Toast.makeText(this,
                "Saving food item...",
                Toast.LENGTH_SHORT).show();

        boolean isAvailable = switchFoodAvailability.isChecked();

        executor.execute(() -> {
            try {
                String imageUrl = existingImageUrl;

                if (selectedImageUri != null) {
                    imageUrl = uploadFoodImage(selectedImageUri);
                }

                JSONObject foodItem = new JSONObject();

                foodItem.put("category_id",
                        selectedCategory.getCategoryId());
                foodItem.put("item_name", name);
                foodItem.put("description", description);
                foodItem.put("price", price);
                foodItem.put("preparation_time", preparationTime);
                foodItem.put("image_url", imageUrl);


                foodItem.put("is_available", isAvailable);

                SupabaseMenuRepository repository =
                        new SupabaseMenuRepository(accessToken);

                if (itemId == null) {
                    repository.addFoodItem(foodItem);
                } else {
                    repository.updateFoodItem(itemId, foodItem);
                }

                runOnUiThread(() -> {
                    Toast.makeText(this,
                            itemId == null
                                    ? "Food item added successfully!"
                                    : "Food item updated successfully!",
                            Toast.LENGTH_LONG).show();

                    setResult(RESULT_OK);
                    finish();
                });

            } catch (Exception e) {

                Log.e("SaveFoodItem", "Food item save failed", e);

                runOnUiThread(() -> {
                    btnSaveFoodItem.setEnabled(true);
                    btnChooseFoodImage.setEnabled(true);

                    Toast.makeText(this,
                            "Could not save food item: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private String uploadFoodImage(Uri imageUri) throws Exception {

        byte[] imageBytes;

        try (InputStream inputStream =
                     getContentResolver().openInputStream(imageUri)) {

            if (inputStream == null) {
                throw new Exception("Could not read selected image.");
            }

            java.io.ByteArrayOutputStream outputStream =
                    new java.io.ByteArrayOutputStream();

            byte[] buffer = new byte[8192];
            int bytesRead;

            while ((bytesRead = inputStream.read(buffer)) != -1) {
                outputStream.write(buffer, 0, bytesRead);
            }

            imageBytes = outputStream.toByteArray();
        }

        String mimeType = getContentResolver().getType(imageUri);

        if (mimeType == null || !mimeType.startsWith("image/")) {
            mimeType = "image/jpeg";
        }

        String extension = mimeType.equals("image/png")
                ? ".png"
                : mimeType.equals("image/webp")
                  ? ".webp"
                  : ".jpg";

        String filePath = UUID.randomUUID() + extension;

        String projectUrl = SupabaseConfig.PROJECT_URL;

        String uploadUrl = projectUrl
                + "/storage/v1/object/food-images/"
                + filePath;

        RequestBody requestBody = RequestBody.create(
                MediaType.parse(mimeType),
                imageBytes
        );
        try {
            String[] parts = accessToken.split("\\.");

            if (parts.length == 3) {
                byte[] decoded = Base64.decode(
                        parts[1],
                        Base64.URL_SAFE | Base64.NO_WRAP | Base64.NO_PADDING
                );

                JSONObject claims = new JSONObject(
                        new String(decoded, java.nio.charset.StandardCharsets.UTF_8)
                );

                Log.e("AuthTokenCheck",
                        "Role: " + claims.optString("role")
                                + " | User ID: " + claims.optString("sub")
                                + " | Expiry: " + claims.optLong("exp"));
            } else {
                Log.e("AuthTokenCheck", "Token does not have 3 JWT sections.");
            }

        } catch (Exception e) {
            Log.e("AuthTokenCheck", "Could not inspect token: " + e.getMessage());
        }

        Request checkRequest = new Request.Builder()
                .url(SupabaseConfig.PROJECT_URL
                        + "/rest/v1/rpc/is_staff_for_storage")
                .post(RequestBody.create(
                        MediaType.parse("application/json"),
                        "{}"
                ))
                .header("apikey", SupabaseConfig.PUBLISHABLE_KEY)
                .header("Authorization", "Bearer " + accessToken)
                .build();

        Log.e("FoodImageUpload", "URL: " + uploadUrl);

        Log.e("FoodImageUpload", "MIME: " + mimeType);
        Log.e("FoodImageUpload", "Image bytes: " + imageBytes.length);
        Log.e("FoodImageUpload", "Token present: "
                + (accessToken != null && !accessToken.isEmpty()));

        try (Response checkResponse =
                     httpClient.newCall(checkRequest).execute()) {

            String result = checkResponse.body() != null
                    ? checkResponse.body().string()
                    : "Empty response";

            Log.e("StaffFunctionTest",
                    "HTTP " + checkResponse.code() + " | " + result);
        }

        Request request = new Request.Builder()
                .url(uploadUrl)
                .post(requestBody)
                .header("apikey", SupabaseConfig.PUBLISHABLE_KEY)
                .header("Authorization", "Bearer " + accessToken)

                .header("Cache-Control", "3600")
                .build();



        try (Response response = httpClient.newCall(request).execute()) {

            Log.e("FoodImageUpload", "HTTP code: " + response.code());
            Log.e("FoodImageUpload", "Response headers: " + response.headers());
            Log.e("FoodImageUpload", "Response message: " + response.message());

            if (!response.isSuccessful()) {
                String errorBody = response.body() != null
                        ? response.body().string()
                        : "No error details returned";

                Log.e("FoodImageUpload",
                        "HTTP " + response.code() + " | " + errorBody);

                throw new Exception(
                        "Image upload failed (" + response.code() + "): " + errorBody
                );
            }
        }
        return projectUrl
                + "/storage/v1/object/public/food-images/"
                + filePath;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}
