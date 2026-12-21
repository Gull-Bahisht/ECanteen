package com.example.e_canteen;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.example.e_canteen.model.FoodCategory;
import com.example.e_canteen.model.FoodItem;
import com.example.e_canteen.repository.StaffMenuRepository;
import com.example.e_canteen.util.OrderUi;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Staff menu: add, edit, hide and delete food items and categories. */
public class StaffMenuFragment extends Fragment {

    private final List<FoodCategory> categories = new ArrayList<>();
    private final List<FoodItem> items = new ArrayList<>();

    // null = all categories
    private String selectedCategoryId = null;
    private String searchText = "";

    private LinearLayout llFilters;
    private LinearLayout llManageCategories;
    private LinearLayout llItems;
    private TextView tvCount;
    private EditText etSearch;
    private EditText etNewCategory;

    private ExecutorService executor;
    private StaffMenuRepository repository;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        View view = inflater.inflate(
                R.layout.fragment_staff_menu, container, false);

        llFilters = view.findViewById(R.id.llMenuCategoryFilters);
        llManageCategories = view.findViewById(R.id.llManageCategories);
        llItems = view.findViewById(R.id.llMenuItems);
        tvCount = view.findViewById(R.id.tvMenuItemCount);
        etSearch = view.findViewById(R.id.etMenuItemSearch);
        etNewCategory = view.findViewById(R.id.etNewCategory);

        executor = Executors.newSingleThreadExecutor();

        SharedPreferences prefs = requireActivity().getSharedPreferences(
                "ECanteenSession", Context.MODE_PRIVATE);

        String token = prefs.getString("ACCESS_TOKEN", null);

        if (token != null) {
            repository = new StaffMenuRepository(token);
        }

        view.findViewById(R.id.btnAddFoodItem).setOnClickListener(v ->
                startActivity(new Intent(requireContext(),
                        AddEditFoodItemActivity.class)));

        view.findViewById(R.id.btnAddCategory)
                .setOnClickListener(v -> addCategory());

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(
                    CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(
                    CharSequence s, int start, int before, int count) {
                searchText = s.toString().trim().toLowerCase(Locale.ROOT);
                renderItems();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        return view;
    }

    // Reload when coming back from the add / edit screen.
    @Override
    public void onResume() {
        super.onResume();
        loadAll();
    }

    // ------------------------------------------------------------------
    // Loading
    // ------------------------------------------------------------------

    private void loadAll() {

        if (repository == null || executor == null
                || executor.isShutdown()) {
            toast("Please log in again.");
            return;
        }

        executor.execute(() -> {
            try {
                List<FoodCategory> cats = repository.getCategories();
                List<FoodItem> all = repository.getAllItems();

                runOnUi(() -> {
                    categories.clear();
                    categories.addAll(cats);
                    items.clear();
                    items.addAll(all);

                    // The selected category may have been deleted.
                    if (selectedCategoryId != null
                            && findCategory(selectedCategoryId) == null) {
                        selectedCategoryId = null;
                    }

                    renderAll();
                });

            } catch (Exception e) {
                android.util.Log.e("MENU_ERROR", "Failed to load menu", e);
                runOnUi(() -> toast("Could not load the menu. "
                        + StaffMenuRepository.friendlyError(e)));
            }
        });
    }

    // ------------------------------------------------------------------
    // Rendering
    // ------------------------------------------------------------------

    private void renderAll() {
        renderFilters();
        renderCategoryList();
        renderItems();
    }

    private void renderFilters() {

        llFilters.removeAllViews();

        addFilterChip("All Items", null);

        for (FoodCategory c : categories) {
            addFilterChip(c.getCategoryName(), c.getCategoryId());
        }
    }

    private void addFilterChip(String label, @Nullable String categoryId) {

        boolean active = java.util.Objects.equals(
                categoryId, selectedCategoryId);

        TextView chip = new TextView(requireContext());
        chip.setText(label);
        chip.setGravity(android.view.Gravity.CENTER);
        chip.setTextSize(13);
        chip.setPadding(dp(20), 0, dp(20), 0);
        chip.setBackgroundResource(active
                ? R.drawable.bg_header_gradient
                : R.drawable.bg_card);
        chip.setTextColor(requireContext().getColor(active
                ? R.color.white : R.color.dark_text));

        if (active) {
            chip.setTypeface(null, android.graphics.Typeface.BOLD);
        }

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(42));
        lp.setMarginEnd(dp(9));

        chip.setOnClickListener(v -> {
            selectedCategoryId = categoryId;
            renderFilters();
            renderItems();
        });

        llFilters.addView(chip, lp);
    }

    private void renderCategoryList() {

        llManageCategories.removeAllViews();

        if (categories.isEmpty()) {
            TextView empty = new TextView(requireContext());
            empty.setText("No categories yet. Add one above.");
            empty.setTextColor(requireContext()
                    .getColor(R.color.secondary_text));
            empty.setTextSize(13);
            empty.setPadding(0, dp(6), 0, 0);
            llManageCategories.addView(empty);
            return;
        }

        for (FoodCategory c : categories) {

            LinearLayout row = new LinearLayout(requireContext());
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);

            TextView name = new TextView(requireContext());
            name.setText(c.getCategoryName() + "  (" + countIn(c) + ")");
            name.setTextColor(requireContext().getColor(R.color.fresh_green));
            name.setTextSize(14);

            TextView delete = new TextView(requireContext());
            delete.setText("Delete");
            delete.setTextColor(requireContext().getColor(R.color.error));
            delete.setTextSize(13);
            delete.setTypeface(null, android.graphics.Typeface.BOLD);
            delete.setGravity(android.view.Gravity.CENTER);
            delete.setPadding(dp(12), 0, 0, 0);
            delete.setOnClickListener(v -> confirmDeleteCategory(c));

            row.addView(name, new LinearLayout.LayoutParams(
                    0, dp(44), 1f));
            row.addView(delete, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, dp(44)));

            llManageCategories.addView(row);
        }
    }

    private void renderItems() {

        if (llItems == null) {
            return;
        }

        llItems.removeAllViews();

        LayoutInflater inflater = LayoutInflater.from(requireContext());
        int shown = 0;

        for (FoodItem item : items) {

            if (selectedCategoryId != null
                    && !selectedCategoryId.equals(item.getCategoryId())) {
                continue;
            }

            if (!searchText.isEmpty()
                    && !item.getItemName().toLowerCase(Locale.ROOT)
                    .contains(searchText)) {
                continue;
            }

            View row = inflater.inflate(
                    R.layout.item_staff_menu, llItems, false);

            bindItem(row, item);
            llItems.addView(row);
            shown++;
        }

        tvCount.setText("Menu Items (" + shown + ")");

        if (shown == 0) {
            TextView empty = new TextView(requireContext());
            empty.setText(items.isEmpty()
                    ? "No food items yet. Tap \"Add New Food Item\"."
                    : "No items match.");
            empty.setGravity(android.view.Gravity.CENTER);
            empty.setTextColor(requireContext()
                    .getColor(R.color.secondary_text));
            empty.setPadding(0, dp(10), 0, dp(20));
            llItems.addView(empty);
        }
    }

    private void bindItem(View row, FoodItem item) {

        ((TextView) row.findViewById(R.id.tvMenuItemName))
                .setText(item.getItemName());

        FoodCategory cat = findCategory(item.getCategoryId());
        ((TextView) row.findViewById(R.id.tvMenuItemCategory))
                .setText((cat == null ? "No category" : cat.getCategoryName())
                        + "  •  " + item.getPreparationTime() + " min");

        ((TextView) row.findViewById(R.id.tvMenuItemPrice))
                .setText(OrderUi.money(item.getPrice()));

        TextView tvAvail = row.findViewById(R.id.tvMenuItemAvailability);
        tvAvail.setText(item.isAvailable() ? "● Available" : "● Unavailable");
        tvAvail.setTextColor(requireContext().getColor(item.isAvailable()
                ? R.color.success : R.color.error));

        ImageView iv = row.findViewById(R.id.ivMenuItemImage);
        String url = item.getImageUrl();

        if (url != null && !url.trim().isEmpty()) {
            Glide.with(this).load(url.trim()).into(iv);
        } else {
            iv.setImageDrawable(null);
        }

        TextView toggle = row.findViewById(R.id.btnToggleMenuItem);
        toggle.setText(item.isAvailable()
                ? "Mark unavailable" : "Mark available");
        toggle.setOnClickListener(v -> setAvailability(item));

        row.findViewById(R.id.btnEditMenuItem)
                .setOnClickListener(v -> openEditor(item));

        row.findViewById(R.id.btnDeleteMenuItem)
                .setOnClickListener(v -> confirmDeleteItem(item));
    }

    // ------------------------------------------------------------------
    // Actions
    // ------------------------------------------------------------------

    private void openEditor(FoodItem item) {

        Intent intent = new Intent(requireContext(),
                AddEditFoodItemActivity.class);

        intent.putExtra(AddEditFoodItemActivity.EXTRA_ITEM_ID,
                item.getItemId());
        intent.putExtra(AddEditFoodItemActivity.EXTRA_NAME,
                item.getItemName());
        intent.putExtra(AddEditFoodItemActivity.EXTRA_CATEGORY_ID,
                item.getCategoryId());
        intent.putExtra(AddEditFoodItemActivity.EXTRA_DESCRIPTION,
                item.getDescription());
        intent.putExtra(AddEditFoodItemActivity.EXTRA_PRICE,
                item.getPrice().stripTrailingZeros().toPlainString());
        intent.putExtra(AddEditFoodItemActivity.EXTRA_PREP_TIME,
                item.getPreparationTime());
        intent.putExtra(AddEditFoodItemActivity.EXTRA_IMAGE_URL,
                item.getImageUrl());
        intent.putExtra(AddEditFoodItemActivity.EXTRA_AVAILABLE,
                item.isAvailable());

        startActivity(intent);
    }

    private void setAvailability(FoodItem item) {

        boolean newValue = !item.isAvailable();

        runAction(() -> repository.setAvailability(
                        item.getItemId(), newValue),
                item.getItemName() + (newValue
                        ? " is now available." : " is now unavailable."));
    }

    private void confirmDeleteItem(FoodItem item) {

        new AlertDialog.Builder(requireContext())
                .setTitle("Delete item")
                .setMessage("Delete \"" + item.getItemName() + "\" from the "
                        + "menu? It will also be removed from students' "
                        + "carts. Past orders are kept.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (d, w) -> runAction(
                        () -> repository.deleteItem(item.getItemId()),
                        "\"" + item.getItemName() + "\" deleted."))
                .show();
    }

    private void addCategory() {

        String name = etNewCategory.getText().toString().trim();

        if (name.isEmpty()) {
            etNewCategory.setError("Enter a category name");
            return;
        }

        runAction(() -> repository.addCategory(name),
                "Category \"" + name + "\" added.");

        etNewCategory.setText("");
    }

    private void confirmDeleteCategory(FoodCategory category) {

        new AlertDialog.Builder(requireContext())
                .setTitle("Delete category")
                .setMessage("Delete the category \""
                        + category.getCategoryName() + "\"?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (d, w) -> runAction(
                        () -> repository.deleteCategory(
                                category.getCategoryId()),
                        "Category deleted."))
                .show();
    }

    private interface Action {
        void run() throws Exception;
    }

    /** Runs a change in the background, then reloads the list. */
    private void runAction(Action action, String successMessage) {

        if (repository == null || executor == null
                || executor.isShutdown()) {
            return;
        }

        executor.execute(() -> {
            try {
                action.run();

                runOnUi(() -> {
                    toast(successMessage);
                    loadAll();
                });

            } catch (Exception e) {
                android.util.Log.e("MENU_ERROR", "Menu action failed", e);
                runOnUi(() -> toast(StaffMenuRepository.friendlyError(e)));
            }
        });
    }

    // ------------------------------------------------------------------

    @Nullable
    private FoodCategory findCategory(@Nullable String id) {

        if (id == null) {
            return null;
        }

        for (FoodCategory c : categories) {
            if (c.getCategoryId().equals(id)) {
                return c;
            }
        }

        return null;
    }

    private int countIn(FoodCategory c) {
        int n = 0;
        for (FoodItem i : items) {
            if (c.getCategoryId().equals(i.getCategoryId())) {
                n++;
            }
        }
        return n;
    }

    private int dp(int value) {
        return Math.round(value
                * getResources().getDisplayMetrics().density);
    }

    private void toast(String message) {
        if (isAdded()) {
            Toast.makeText(requireContext(), message,
                    Toast.LENGTH_LONG).show();
        }
    }

    private void runOnUi(Runnable action) {

        if (isAdded() && getActivity() != null) {
            getActivity().runOnUiThread(() -> {
                if (isAdded() && llItems != null) {
                    action.run();
                }
            });
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();

        if (executor != null) {
            executor.shutdownNow();
            executor = null;
        }

        llFilters = null;
        llManageCategories = null;
        llItems = null;
        tvCount = null;
        etSearch = null;
        etNewCategory = null;
    }
}
