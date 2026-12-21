package com.example.e_canteen;

<<<<<<< HEAD
import android.content.Intent;
=======
import android.content.Context;
import android.content.SharedPreferences;
>>>>>>> origin/main
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.e_canteen.model.FoodCategory;
import com.example.e_canteen.repository.StaffMenuRepository;
import com.example.e_canteen.util.ImageUtils;

<<<<<<< HEAD
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
=======
>>>>>>> origin/main
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Staff screen: add a new food item, or edit an existing one. */
public class AddEditFoodItemActivity extends AppCompatActivity {

<<<<<<< HEAD
    private static final String TAG = "AddEditFoodItem";

    private EditText etFoodName, etFoodDescription;
    private EditText etFoodPrice, etFoodPreparationTime;
    private Spinner spFoodCategory;
    private Switch switchFoodAvailability;
    private ImageView ivFoodPreview;
    private TextView tvFoodFormTitle;
    private Button btnChooseFoodImage, btnSaveFoodItem;
=======
    public static final String EXTRA_ITEM_ID = "ITEM_ID";
    public static final String EXTRA_NAME = "NAME";
    public static final String EXTRA_CATEGORY_ID = "CATEGORY_ID";
    public static final String EXTRA_DESCRIPTION = "DESCRIPTION";
    public static final String EXTRA_PRICE = "PRICE";
    public static final String EXTRA_PREP_TIME = "PREP_TIME";
    public static final String EXTRA_IMAGE_URL = "IMAGE_URL";
    public static final String EXTRA_AVAILABLE = "AVAILABLE";

    private EditText etName;
    private EditText etDescription;
    private EditText etPrice;
    private EditText etPrepTime;
    private Spinner spCategory;
    private Switch swAvailable;
    private ImageView ivPreview;
    private Button btnSave;
>>>>>>> origin/main

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    private StaffMenuRepository repository;

    private final List<FoodCategory> categories = new ArrayList<>();

    private String itemId;           // null = adding a new item
    private String existingImageUrl; // image already stored for the item
    private Uri newImage;            // image picked in this session
    private String wantedCategoryId; // category to preselect when editing

    private final ActivityResultLauncher<String> imagePicker =
            registerForActivityResult(
                    new ActivityResultContracts.GetContent(),
                    uri -> {
                        if (uri != null) {
                            newImage = uri;
                            ivPreview.setImageURI(uri);
                        }
                    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_edit_food_item);

        SharedPreferences prefs = getSharedPreferences(
                "ECanteenSession", Context.MODE_PRIVATE);

        String token = prefs.getString("ACCESS_TOKEN", null);

        if (token == null) {
            Toast.makeText(this, "Please log in again.",
                    Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        repository = new StaffMenuRepository(token);

        etName = findViewById(R.id.etFoodName);
        etDescription = findViewById(R.id.etFoodDescription);
        etPrice = findViewById(R.id.etFoodPrice);
        etPrepTime = findViewById(R.id.etFoodPreparationTime);
        spCategory = findViewById(R.id.spFoodCategory);
        swAvailable = findViewById(R.id.switchFoodAvailability);
        ivPreview = findViewById(R.id.ivFoodPreview);
        btnSave = findViewById(R.id.btnSaveFoodItem);

        findViewById(R.id.btnBackFromFoodForm)
                .setOnClickListener(v -> finish());

        findViewById(R.id.btnChooseFoodImage)
                .setOnClickListener(v -> imagePicker.launch("image/*"));

        btnSave.setOnClickListener(v -> save());

        fillFromIntent();
        loadCategories();
    }

<<<<<<< HEAD
    private void initializeViews() {
        etFoodName = findViewById(R.id.etFoodName);
        etFoodDescription = findViewById(R.id.etFoodDescription);
        etFoodPrice = findViewById(R.id.etFoodPrice);
        etFoodPreparationTime = findViewById(R.id.etFoodPreparationTime);

        spFoodCategory = findViewById(R.id.spFoodCategory);
        switchFoodAvailability = findViewById(R.id.switchFoodAvailability);

        ivFoodPreview = findViewById(R.id.ivFoodPreview);
        tvFoodFormTitle = findViewById(R.id.tvFoodFormTitle);

        btnChooseFoodImage = findViewById(R.id.btnChooseFoodImage);
        btnSaveFoodItem = findViewById(R.id.btnSaveFoodItem);
    }

    private void loadExistingItem() {
        Intent intent = getIntent();

        etFoodName.setText(intent.getStringExtra("item_name"));
        etFoodDescription.setText(intent.getStringExtra("description"));
        etFoodPrice.setText(intent.getStringExtra("price"));
        etFoodPreparationTime.setText(intent.getStringExtra("preparation_time"));
        switchFoodAvailability.setChecked(
                intent.getBooleanExtra("is_available", true));

        existingImageUrl = intent.getStringExtra("image_url");

        if (existingImageUrl != null && !existingImageUrl.isEmpty()) {
            Glide.with(this)
                    .load(existingImageUrl)
                    .placeholder(R.drawable.ic_launcher_background)
                    .into(ivFoodPreview);
        }
=======
    private void fillFromIntent() {

        itemId = getIntent().getStringExtra(EXTRA_ITEM_ID);

        if (itemId == null) {
            return;
        }

        ((TextView) findViewById(R.id.tvFoodFormTitle))
                .setText("Edit Food Item");

        etName.setText(getIntent().getStringExtra(EXTRA_NAME));
        etDescription.setText(getIntent().getStringExtra(EXTRA_DESCRIPTION));
        etPrice.setText(getIntent().getStringExtra(EXTRA_PRICE));
        etPrepTime.setText(String.valueOf(
                getIntent().getIntExtra(EXTRA_PREP_TIME, 15)));
        swAvailable.setChecked(
                getIntent().getBooleanExtra(EXTRA_AVAILABLE, true));

        wantedCategoryId = getIntent().getStringExtra(EXTRA_CATEGORY_ID);
        existingImageUrl = getIntent().getStringExtra(EXTRA_IMAGE_URL);

        if (existingImageUrl != null && !existingImageUrl.trim().isEmpty()) {
            Glide.with(this).load(existingImageUrl.trim()).into(ivPreview);
        }
>>>>>>> origin/main
    }

    private void loadCategories() {

        executor.execute(() -> {
            try {
<<<<<<< HEAD
                SupabaseMenuRepository repository =
                        new SupabaseMenuRepository(accessToken);

                List<FoodCategory> result = repository.getCategories();
=======
                List<FoodCategory> loaded = repository.getCategories();
>>>>>>> origin/main

                runOnUiThread(() -> {
                    categories.clear();
                    categories.addAll(loaded);

<<<<<<< HEAD
                    List<String> categoryNames = new ArrayList<>();
                    for (FoodCategory category : categories) {
                        categoryNames.add(category.getCategoryName());
                    }

                    ArrayAdapter<String> adapter = new ArrayAdapter<>(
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
=======
                    List<String> names = new ArrayList<>();
                    names.add("No category");

                    int selected = 0;

                    for (int i = 0; i < categories.size(); i++) {
                        names.add(categories.get(i).getCategoryName());

                        if (categories.get(i).getCategoryId()
                                .equals(wantedCategoryId)) {
                            selected = i + 1;
>>>>>>> origin/main
                        }
                    }

                    ArrayAdapter<String> adapter = new ArrayAdapter<>(
                            this,
                            android.R.layout.simple_spinner_dropdown_item,
                            names);

                    spCategory.setAdapter(adapter);
                    spCategory.setSelection(selected);
                });

            } catch (Exception e) {
                runOnUiThread(() -> toast("Could not load categories. "
                        + StaffMenuRepository.friendlyError(e)));
            }
        });
    }

<<<<<<< HEAD
    private void saveFoodItem() {
        String name = etFoodName.getText().toString().trim();
        String description = etFoodDescription.getText().toString().trim();
        String priceText = etFoodPrice.getText().toString().trim();
        String preparationText =
                etFoodPreparationTime.getText().toString().trim();

        if (name.isEmpty() || priceText.isEmpty() || preparationText.isEmpty()) {
            Toast.makeText(this,
                    "Please fill in all required fields.",
                    Toast.LENGTH_SHORT).show();
            return;
        }
=======
    // ------------------------------------------------------------------

    private void save() {

        String name = etName.getText().toString().trim();
        String priceText = etPrice.getText().toString().trim();
        String prepText = etPrepTime.getText().toString().trim();
>>>>>>> origin/main

        if (name.isEmpty()) {
            etName.setError("Enter the food name");
            etName.requestFocus();
            return;
        }

        BigDecimal price;

        try {
            price = new BigDecimal(priceText);
<<<<<<< HEAD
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
=======
            if (price.signum() < 0) {
                throw new NumberFormatException();
            }
>>>>>>> origin/main
        } catch (NumberFormatException e) {
            etPrice.setError("Enter a valid price");
            etPrice.requestFocus();
            return;
        }

        int prep = 15;

        if (!prepText.isEmpty()) {
            try {
                prep = Integer.parseInt(prepText);
                if (prep <= 0) {
                    throw new NumberFormatException();
                }
            } catch (NumberFormatException e) {
                etPrepTime.setError("Enter minutes, e.g. 15");
                etPrepTime.requestFocus();
                return;
            }
        }

<<<<<<< HEAD
        Toast.makeText(this, "Saving food item...", Toast.LENGTH_SHORT).show();
=======
        int position = spCategory.getSelectedItemPosition();
        String categoryId = position <= 0 || position > categories.size()
                ? null
                : categories.get(position - 1).getCategoryId();
>>>>>>> origin/main

        String description = etDescription.getText().toString().trim();
        boolean available = swAvailable.isChecked();

        final int prepMinutes = prep;
        final BigDecimal finalPrice = price;

        btnSave.setEnabled(false);
        btnSave.setAlpha(0.5f);
        btnSave.setText("Saving...");

        executor.execute(() -> {
            try {
<<<<<<< HEAD
                String imageUrl = selectedImageUri != null
                        ? uploadFoodImage(selectedImageUri)
                        : existingImageUrl;

                JSONObject foodItem = new JSONObject();
                foodItem.put("category_id", selectedCategory.getCategoryId());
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
=======
                String imageUrl = existingImageUrl;

                if (newImage != null) {
                    byte[] jpeg = ImageUtils.compressForUpload(
                            getContentResolver(), newImage, 1024);

                    imageUrl = repository.uploadFoodImage(jpeg);
                }

                repository.saveItem(itemId, categoryId, name, description,
                        finalPrice, prepMinutes, imageUrl, available);
>>>>>>> origin/main

                runOnUiThread(() -> {
                    toast(itemId == null
                            ? "Food item added."
                            : "Food item updated.");
                    finish();
                });

            } catch (Exception e) {
<<<<<<< HEAD
                Log.e(TAG, "Food item save failed", e);
=======

                android.util.Log.e("MENU_ERROR", "Failed to save item", e);
>>>>>>> origin/main

                runOnUiThread(() -> {
                    btnSave.setEnabled(true);
                    btnSave.setAlpha(1f);
                    btnSave.setText("Save Food Item");
                    toast(StaffMenuRepository.friendlyError(e));
                });
            }
        });
    }

<<<<<<< HEAD
    private String uploadFoodImage(Uri imageUri) throws Exception {
        byte[] imageBytes = readBytes(imageUri);

        String mimeType = getContentResolver().getType(imageUri);
        if (mimeType == null || !mimeType.startsWith("image/")) {
            mimeType = "image/jpeg";
        }

        String filePath = UUID.randomUUID() + resolveImageExtension(mimeType);
        String projectUrl = SupabaseConfig.PROJECT_URL;
        String uploadUrl = projectUrl + "/storage/v1/object/food-images/" + filePath;

        // OkHttp 4 non-deprecated overload: (byte[], MediaType)
        RequestBody requestBody = RequestBody.create(
                imageBytes,
                MediaType.parse(mimeType)
        );

        Request request = new Request.Builder()
                .url(uploadUrl)
                .post(requestBody)
                .header("apikey", SupabaseConfig.PUBLISHABLE_KEY)
                .header("Authorization", "Bearer " + accessToken)
                .header("Cache-Control", "3600")
                .build();

        try (Response response = httpClient.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                String errorBody = response.body() != null
                        ? response.body().string()
                        : "No error details returned";

                Log.e(TAG, "Image upload failed: HTTP " + response.code());
                throw new Exception(
                        "Image upload failed (" + response.code() + "): " + errorBody
                );
            }
        }

        return projectUrl + "/storage/v1/object/public/food-images/" + filePath;
    }

    private byte[] readBytes(Uri uri) throws Exception {
        try (InputStream inputStream = getContentResolver().openInputStream(uri)) {
            if (inputStream == null) {
                throw new Exception("Could not read selected image.");
            }

            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int bytesRead;

            while ((bytesRead = inputStream.read(buffer)) != -1) {
                outputStream.write(buffer, 0, bytesRead);
            }

            return outputStream.toByteArray();
        }
    }

    private String resolveImageExtension(String mimeType) {
        if ("image/png".equals(mimeType)) {
            return ".png";
        }
        if ("image/webp".equals(mimeType)) {
            return ".webp";
        }
        return ".jpg";
=======
    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
>>>>>>> origin/main
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }
}