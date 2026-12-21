package com.example.e_canteen;

import android.content.Context;
import android.content.SharedPreferences;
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

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Staff screen: add a new food item, or edit an existing one. */
public class AddEditFoodItemActivity extends AppCompatActivity {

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
    }

    private void loadCategories() {
        executor.execute(() -> {
            try {
                List<FoodCategory> loaded = repository.getCategories();

                runOnUiThread(() -> {
                    categories.clear();
                    categories.addAll(loaded);

                    List<String> names = new ArrayList<>();
                    names.add("No category");

                    int selected = 0;

                    for (int i = 0; i < categories.size(); i++) {
                        names.add(categories.get(i).getCategoryName());

                        if (categories.get(i).getCategoryId()
                                .equals(wantedCategoryId)) {
                            selected = i + 1;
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

    // ------------------------------------------------------------------

    private void save() {
        String name = etName.getText().toString().trim();
        String priceText = etPrice.getText().toString().trim();
        String prepText = etPrepTime.getText().toString().trim();

        if (name.isEmpty()) {
            etName.setError("Enter the food name");
            etName.requestFocus();
            return;
        }

        BigDecimal price;

        try {
            price = new BigDecimal(priceText);
            if (price.signum() < 0) {
                throw new NumberFormatException();
            }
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

        int position = spCategory.getSelectedItemPosition();
        String categoryId = position <= 0 || position > categories.size()
                ? null
                : categories.get(position - 1).getCategoryId();

        String description = etDescription.getText().toString().trim();
        boolean available = swAvailable.isChecked();

        final int prepMinutes = prep;
        final BigDecimal finalPrice = price;

        btnSave.setEnabled(false);
        btnSave.setAlpha(0.5f);
        btnSave.setText("Saving...");

        executor.execute(() -> {
            try {
                String imageUrl = existingImageUrl;

                if (newImage != null) {
                    byte[] jpeg = ImageUtils.compressForUpload(
                            getContentResolver(), newImage, 1024);

                    imageUrl = repository.uploadFoodImage(jpeg);
                }

                repository.saveItem(itemId, categoryId, name, description,
                        finalPrice, prepMinutes, imageUrl, available);

                runOnUiThread(() -> {
                    toast(itemId == null
                            ? "Food item added."
                            : "Food item updated.");
                    finish();
                });

            } catch (Exception e) {
                Log.e("MENU_ERROR", "Failed to save item", e);

                runOnUiThread(() -> {
                    btnSave.setEnabled(true);
                    btnSave.setAlpha(1f);
                    btnSave.setText("Save Food Item");
                    toast(StaffMenuRepository.friendlyError(e));
                });
            }
        });
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }
}