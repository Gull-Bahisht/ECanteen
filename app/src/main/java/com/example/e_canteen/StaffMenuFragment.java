
package com.example.e_canteen;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import android.content.Intent;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.e_canteen.model.FoodCategory;
import com.example.e_canteen.model.FoodItem;
import com.example.e_canteen.repository.SupabaseMenuRepository;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class StaffMenuFragment extends Fragment {

    private EditText etSearch, etNewCategory;
    private Button btnAddFoodItem, btnAddCategory;

    private TextView tvItemCount, tvEmpty, tvManageCategories;
    private TextView filterAll, filterMeals, filterSnacks, filterDrinks;

    private ProgressBar progressBar;
    private RecyclerView rvFoodItems;

    private StaffFoodAdapter adapter;

    private SupabaseMenuRepository repository;

    private ExecutorService executor;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private final List<FoodItem> allFoodItems = new ArrayList<>();
    private final List<FoodCategory> categories = new ArrayList<>();

    private final Map<String, String> categoryNames = new HashMap<>();

    private String accessToken;
    private String selectedCategory = "all";
    private String searchQuery = "";

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {

        View view = inflater.inflate(
                R.layout.fragment_staff_menu,
                container,
                false
        );

        executor = Executors.newSingleThreadExecutor();

        initializeViews(view);
        initializeSession();
        setupRecyclerView();
        setupSearch();
        setupCategoryFilters();
        setupButtons();

        if (accessToken != null && !accessToken.isEmpty()) {
            repository = new SupabaseMenuRepository(accessToken);
            loadMenuData();
        } else {
            Toast.makeText(
                    requireContext(),
                    "Please log in again.",
                    Toast.LENGTH_LONG
            ).show();
        }

        return view;
    }

    private void initializeViews(View view) {

        etSearch = view.findViewById(R.id.etMenuItemSearch);
        etNewCategory = view.findViewById(R.id.etNewCategory);

        btnAddFoodItem = view.findViewById(R.id.btnAddFoodItem);
        btnAddCategory = view.findViewById(R.id.btnAddCategory);

        tvItemCount = view.findViewById(R.id.tvMenuItemCount);
        tvEmpty = view.findViewById(R.id.tvStaffMenuEmpty);
        tvManageCategories = view.findViewById(R.id.tvManageCategories);

        filterAll = view.findViewById(R.id.filterAllMenu);
        filterMeals = view.findViewById(R.id.filterMealsMenu);
        filterSnacks = view.findViewById(R.id.filterSnacksMenu);
        filterDrinks = view.findViewById(R.id.filterDrinksMenu);

        progressBar = view.findViewById(R.id.progressStaffMenu);
        rvFoodItems = view.findViewById(R.id.rvStaffFoodItems);
    }

    private void initializeSession() {

        SharedPreferences preferences =
                requireContext().getSharedPreferences(
                        "ECanteenSession",
                        android.content.Context.MODE_PRIVATE
                );

        accessToken = preferences.getString("ACCESS_TOKEN", null);
    }

    private void setupRecyclerView() {

        adapter = new StaffFoodAdapter(
                categoryNames,
                new StaffFoodAdapter.StaffFoodListener() {

                    @Override
                    public void onEdit(FoodItem item) {

                        Intent intent = new Intent(
                                requireContext(),
                                AddEditFoodItemActivity.class
                        );

                        intent.putExtra("item_id", item.getItemId());
                        intent.putExtra("category_id", item.getCategoryId());
                        intent.putExtra("item_name", item.getItemName());
                        intent.putExtra("description", item.getDescription());
                        intent.putExtra("price", item.getPrice().toPlainString());
                        intent.putExtra("preparation_time",
                                String.valueOf(item.getPreparationTime()));
                        intent.putExtra("image_url", item.getImageUrl());
                        intent.putExtra("is_available", item.isAvailable());

                        startActivity(intent);
                    }

                    @Override
                    public void onDelete(FoodItem item) {
                        confirmDelete(item);
                    }

                    @Override
                    public void onAvailabilityChanged(
                            FoodItem item,
                            boolean available
                    ) {
                        updateAvailability(item, available);
                    }
                }
        );

        rvFoodItems.setLayoutManager(
                new LinearLayoutManager(requireContext())
        );

        rvFoodItems.setAdapter(adapter);

        rvFoodItems.setNestedScrollingEnabled(false);
    }

    private void setupSearch() {

        etSearch.addTextChangedListener(new TextWatcher() {

            @Override
            public void beforeTextChanged(
                    CharSequence s,
                    int start,
                    int count,
                    int after
            ) {
            }

            @Override
            public void onTextChanged(
                    CharSequence s,
                    int start,
                    int before,
                    int count
            ) {
                searchQuery = s.toString().trim();
                applyFilters();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    private void setupCategoryFilters() {

        filterAll.setOnClickListener(v -> selectCategory("all"));

        filterMeals.setOnClickListener(v -> selectCategory("Meals"));

        filterSnacks.setOnClickListener(v -> selectCategory("Snacks"));

        filterDrinks.setOnClickListener(v -> selectCategory("Drinks"));
    }

    private void selectCategory(String category) {

        selectedCategory = category;

        updateFilterAppearance();
        applyFilters();
    }

    private void updateFilterAppearance() {

        TextView[] filters = {
                filterAll,
                filterMeals,
                filterSnacks,
                filterDrinks
        };

        String[] names = {
                "all",
                "Meals",
                "Snacks",
                "Drinks"
        };

        for (int i = 0; i < filters.length; i++) {

            boolean selected = names[i].equalsIgnoreCase(selectedCategory);

            filters[i].setBackgroundResource(
                    selected
                            ? R.drawable.bg_header_gradient
                            : R.drawable.bg_card
            );

            filters[i].setTextColor(
                    requireContext().getColor(
                            selected
                                    ? R.color.white
                                    : R.color.dark_text
                    )
            );
        }
    }

    private void setupButtons() {

        btnAddFoodItem.setOnClickListener(v -> {

            Intent intent = new Intent(
                    requireContext(),
                    AddEditFoodItemActivity.class
            );

            startActivity(intent);
        });
        btnAddCategory.setOnClickListener(v -> addCategory());
    }

    private void loadMenuData() {

        if (executor == null || executor.isShutdown()) {
            return;
        }

        progressBar.setVisibility(View.VISIBLE);
        tvEmpty.setVisibility(View.GONE);

        executor.execute(() -> {

            try {

                List<FoodCategory> loadedCategories =
                        repository.getCategories();

                List<FoodItem> loadedItems =
                        repository.getAllFoodItems();

                mainHandler.post(() -> {

                    if (!isAdded() || getView() == null) {
                        return;
                    }

                    categories.clear();
                    categories.addAll(loadedCategories);

                    categoryNames.clear();

                    for (FoodCategory category : categories) {

                        categoryNames.put(
                                category.getCategoryId(),
                                category.getCategoryName()
                        );
                    }

                    allFoodItems.clear();
                    allFoodItems.addAll(loadedItems);

                    adapter.setFoodItems(allFoodItems);

                    displayCategories();
                    applyFilters();

                    progressBar.setVisibility(View.GONE);

                });

            } catch (Exception e) {

                mainHandler.post(() -> {

                    if (!isAdded() || getView() == null) {
                        return;
                    }

                    progressBar.setVisibility(View.GONE);

                    Toast.makeText(
                            requireContext(),
                            "Could not load menu: " + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();

                });
            }
        });
    }

    private void displayCategories() {

        StringBuilder names = new StringBuilder();

        for (FoodCategory category : categories) {

            if (names.length() > 0) {
                names.append("     •     ");
            }

            names.append(category.getCategoryName());
        }

        if (names.length() == 0) {
            tvManageCategories.setText("No categories found.");
        } else {
            tvManageCategories.setText(names.toString());
        }
    }

    private void applyFilters() {

        List<FoodItem> filteredItems = new ArrayList<>();

        for (FoodItem item : allFoodItems) {

            String itemName = item.getItemName() == null
                    ? ""
                    : item.getItemName().toLowerCase();

            String categoryName = categoryNames.get(item.getCategoryId());

            if (categoryName == null) {
                categoryName = "";
            }

            boolean matchesSearch =
                    itemName.contains(searchQuery.toLowerCase());

            boolean matchesCategory =
                    selectedCategory.equalsIgnoreCase("all")
                            || categoryName.equalsIgnoreCase(selectedCategory);

            if (matchesSearch && matchesCategory) {
                filteredItems.add(item);
            }
        }

        adapter.setFoodItems(filteredItems);

        tvItemCount.setText(
                "Menu Items (" + filteredItems.size() + ")"
        );

        tvEmpty.setVisibility(
                filteredItems.isEmpty() ? View.VISIBLE : View.GONE
        );
    }

    private void addCategory() {

        String categoryName = etNewCategory.getText()
                .toString()
                .trim();

        if (categoryName.isEmpty()) {

            etNewCategory.setError("Enter a category name");
            return;
        }

        for (FoodCategory category : categories) {

            if (category.getCategoryName()
                    .equalsIgnoreCase(categoryName)) {

                etNewCategory.setError("Category already exists");
                return;
            }
        }

        JSONObject body = new JSONObject();

        try {

            body.put("category_name", categoryName);
            body.put("description", "");

        } catch (Exception e) {
            return;
        }

        btnAddCategory.setEnabled(false);

        executor.execute(() -> {

            try {

                repository.addCategory(body);

                mainHandler.post(() -> {

                    if (!isAdded() || getView() == null) {
                        return;
                    }

                    etNewCategory.setText("");
                    btnAddCategory.setEnabled(true);

                    Toast.makeText(
                            requireContext(),
                            "Category added successfully!",
                            Toast.LENGTH_SHORT
                    ).show();

                    loadMenuData();

                });

            } catch (Exception e) {

                mainHandler.post(() -> {

                    if (!isAdded() || getView() == null) {
                        return;
                    }

                    btnAddCategory.setEnabled(true);

                    Toast.makeText(
                            requireContext(),
                            "Could not add category: " + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();

                });
            }
        });
    }

    private void updateAvailability(
            FoodItem item,
            boolean available
    ) {

        JSONObject body = new JSONObject();

        try {

            body.put("is_available", available);

        } catch (Exception e) {
            return;
        }

        executor.execute(() -> {

            try {

                repository.updateFoodItem(item.getItemId(), body);

                mainHandler.post(() -> {

                    if (!isAdded() || getView() == null) {
                        return;
                    }

                    item.setAvailable(available);

                    Toast.makeText(
                            requireContext(),
                            available
                                    ? "Item is now available."
                                    : "Item is now unavailable.",
                            Toast.LENGTH_SHORT
                    ).show();

                    applyFilters();

                });

            } catch (Exception e) {

                mainHandler.post(() -> {

                    if (!isAdded() || getView() == null) {
                        return;
                    }

                    Toast.makeText(
                            requireContext(),
                            "Could not update availability: " + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();

                    loadMenuData();

                });
            }
        });
    }

    private void confirmDelete(FoodItem item) {

        new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                .setTitle("Delete Food Item")
                .setMessage(
                        "Are you sure you want to delete "
                                + item.getItemName() + "?"
                )
                .setNegativeButton("Cancel", (dialog, which) ->
                        dialog.dismiss()
                )
                .setPositiveButton("Delete", (dialog, which) ->
                        deleteFoodItem(item)
                )
                .show();
    }

    private void deleteFoodItem(FoodItem item) {

        executor.execute(() -> {

            try {

                repository.deleteFoodItem(item.getItemId());

                mainHandler.post(() -> {

                    if (!isAdded() || getView() == null) {
                        return;
                    }

                    Toast.makeText(
                            requireContext(),
                            "Food item deleted successfully.",
                            Toast.LENGTH_SHORT
                    ).show();

                    loadMenuData();

                });

            } catch (Exception e) {

                mainHandler.post(() -> {

                    if (!isAdded() || getView() == null) {
                        return;
                    }

                    Toast.makeText(
                            requireContext(),
                            "Could not delete item: " + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();

                });
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();

        if (repository != null) {
            loadMenuData();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();

        if (executor != null) {
            executor.shutdownNow();
            executor = null;
        }

        mainHandler.removeCallbacksAndMessages(null);
    }
}
