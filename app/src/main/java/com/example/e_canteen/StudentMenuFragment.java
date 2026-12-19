
package com.example.e_canteen;

import android.app.Activity;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.e_canteen.controller.CartController;
import com.example.e_canteen.controller.MenuController;
import com.example.e_canteen.model.FoodCategory;
import com.example.e_canteen.model.FoodItem;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class StudentMenuFragment extends Fragment {

    private TextView tvMenuMessage;
    private LinearLayout categoryContainer;
    private EditText etMenuSearch;

    private FoodAdapter foodAdapter;
    private MenuController menuController;
    private CartController cartController;

    private final List<FoodItem> allFoodItems = new ArrayList<>();
    private final Map<String, String> categoryNames = new HashMap<>();

    private String selectedCategoryId = "all";

    private ExecutorService executor;

    private View rootView;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        rootView = inflater.inflate(
                R.layout.fragment_student_menu,
                container,
                false
        );

        initializeViews(rootView);
        setupRecyclerView();
        setupSearch();

        loadMenu();

        return rootView;
    }

    private void initializeViews(View view) {

        TextView tvGreeting =
                view.findViewById(R.id.tvStudentGreeting);

        etMenuSearch =
                view.findViewById(R.id.etMenuSearch);

        categoryContainer =
                view.findViewById(R.id.categoryContainer);

        tvMenuMessage =
                view.findViewById(R.id.tvMenuMessage);

        SharedPreferences preferences =
                requireActivity().getSharedPreferences(
                        "ECanteenSession",
                        Activity.MODE_PRIVATE
                );

        String name = preferences.getString("USER_NAME", "Student");

        tvGreeting.setText("Welcome, " + name + "! 👋");

        String accessToken =
                preferences.getString("ACCESS_TOKEN", null);

        String studentId =
                preferences.getString("USER_ID", null);

        Log.d("CART_DEBUG", "Student ID: " + studentId);

        Log.d("CART_DEBUG", "Token available: " +
                (accessToken != null && !accessToken.isEmpty()));

        menuController = new MenuController(accessToken);

        if (studentId != null && accessToken != null) {

            cartController = new CartController(
                    studentId,
                    accessToken
            );

        }

        if (executor != null && !executor.isShutdown()) {
            executor.shutdownNow();
        }

        executor = Executors.newSingleThreadExecutor();
    }

    private void setupRecyclerView() {

        RecyclerView recyclerView =
                rootView.findViewById(R.id.rvFoodItems);

        recyclerView.setLayoutManager(
                new LinearLayoutManager(requireContext())
        );

        foodAdapter = new FoodAdapter(
                categoryNames,
                this::addFoodToCart
        );

        recyclerView.setAdapter(foodAdapter);
        recyclerView.setNestedScrollingEnabled(false);
    }

    // ADD FOOD TO THE STUDENT'S SUPABASE CART
    private void addFoodToCart(FoodItem foodItem) {

        if (cartController == null) {

            Toast.makeText(
                    requireContext(),
                    "Please log in again to use your cart.",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        if (executor == null || executor.isShutdown()) {
            return;
        }

        executor.execute(() -> {

            try {

                cartController.addItem(foodItem, 1);

                Activity activity = getActivity();

                if (activity == null) {
                    return;
                }

                activity.runOnUiThread(() -> {

                    if (!isAdded()
                            || rootView == null
                            || getView() != rootView) {
                        return;
                    }

                    Toast.makeText(
                            requireContext(),
                            foodItem.getItemName()
                                    + " added to your cart!",
                            Toast.LENGTH_SHORT
                    ).show();

                });

            } catch (Exception e) {
                Log.e("CART_ERROR", "Failed to add food item", e);

                if (isAdded()) {
                    requireActivity().runOnUiThread(() ->
                            Toast.makeText(
                                    requireContext(),
                                    "Failed to add item: " + e.getMessage(),
                                    Toast.LENGTH_LONG
                            ).show()
                    );
                }
            }
        });
    }

    private void setupSearch() {

        etMenuSearch.addTextChangedListener(new TextWatcher() {

            @Override
            public void beforeTextChanged(
                    CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(
                    CharSequence s, int start, int before, int count) {

                applyFilters();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    private void loadMenu() {

        tvMenuMessage.setVisibility(View.VISIBLE);
        tvMenuMessage.setText("Loading menu...");

        executor.execute(() -> {

            try {

                List<FoodCategory> categories =
                        menuController.getCategories();

                List<FoodItem> foodItems =
                        menuController.getAvailableFoodItems();

                Activity activity = getActivity();

                if (activity == null) {
                    return;
                }

                activity.runOnUiThread(() -> {

                    if (!isAdded() || rootView == null
                            || getView() != rootView) {
                        return;
                    }

                    allFoodItems.clear();
                    allFoodItems.addAll(foodItems);

                    categoryNames.clear();

                    for (FoodCategory category : categories) {

                        categoryNames.put(
                                category.getCategoryId(),
                                category.getCategoryName()
                        );
                    }

                    createCategoryChips(categories);

                    applyFilters();
                });

            } catch (Exception e) {

                Activity activity = getActivity();

                if (activity != null) {

                    activity.runOnUiThread(() -> {

                        if (!isAdded() || rootView == null
                                || getView() != rootView) {
                            return;
                        }

                        tvMenuMessage.setVisibility(View.VISIBLE);

                        tvMenuMessage.setText(
                                "Couldn't load the menu.\n"
                                        + "Please check your internet "
                                        + "connection and try again."
                        );

                        Toast.makeText(
                                requireContext(),
                                e.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    });
                }
            }
        });
    }

    private void createCategoryChips(List<FoodCategory> categories) {

        categoryContainer.removeAllViews();

        addCategoryChip("All", "all");

        for (FoodCategory category : categories) {

            addCategoryChip(
                    category.getCategoryName(),
                    category.getCategoryId()
            );
        }
    }

    private void addCategoryChip(String label, String categoryId) {

        TextView chip = new TextView(requireContext());

        chip.setText(label);
        chip.setTextSize(14);
        chip.setGravity(android.view.Gravity.CENTER);

        chip.setPadding(
                dp(20),
                0,
                dp(20),
                0
        );

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        dp(40)
                );

        if (categoryContainer.getChildCount() > 0) {
            params.setMarginStart(dp(10));
        }

        chip.setLayoutParams(params);

        updateChipAppearance(chip, categoryId);

        chip.setOnClickListener(v -> {

            selectedCategoryId = categoryId;

            updateAllChipAppearances();

            applyFilters();
        });

        categoryContainer.addView(chip);
    }

    private void updateAllChipAppearances() {

        for (int i = 0; i < categoryContainer.getChildCount(); i++) {

            TextView chip =
                    (TextView) categoryContainer.getChildAt(i);

            String chipCategoryId = (String) chip.getTag();

            updateChipAppearance(chip, chipCategoryId);
        }
    }

    private void updateChipAppearance(
            TextView chip, String categoryId) {

        chip.setTag(categoryId);

        if (selectedCategoryId.equals(categoryId)) {

            chip.setBackgroundResource(R.drawable.bg_button_gradient);

            chip.setTextColor(
                    ContextCompat.getColor(
                            requireContext(),
                            android.R.color.white
                    )
            );

        } else {

            chip.setBackgroundResource(R.drawable.bg_card);

            chip.setTextColor(
                    ContextCompat.getColor(
                            requireContext(),
                            R.color.text_primary
                    )
            );
        }
    }

    private void applyFilters() {

        if (foodAdapter == null) {
            return;
        }

        String searchText =
                etMenuSearch.getText().toString().trim();

        List<FoodItem> filteredItems =
                menuController.filterFoodItems(
                        allFoodItems,
                        selectedCategoryId,
                        searchText
                );

        foodAdapter.setFoodItems(filteredItems);

        if (filteredItems.isEmpty()) {

            tvMenuMessage.setVisibility(View.VISIBLE);

            if (allFoodItems.isEmpty()) {

                tvMenuMessage.setText(
                        "No food items are available right now."
                );

            } else {

                tvMenuMessage.setText(
                        "No matching food items found."
                );
            }

        } else {

            tvMenuMessage.setVisibility(View.GONE);
        }
    }

    private int dp(int value) {

        return (int) (
                value * getResources()
                        .getDisplayMetrics()
                        .density
        );
    }

    @Override
    public void onDestroy() {
        super.onDestroy();

        if (executor != null) {
            executor.shutdownNow();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();

        rootView = null;
        tvMenuMessage = null;
        categoryContainer = null;
        etMenuSearch = null;
        foodAdapter = null;
    }
}
