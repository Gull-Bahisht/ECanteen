
package com.example.e_canteen.controller;

import com.example.e_canteen.facade.SupabaseFacade;
import com.example.e_canteen.model.FoodCategory;
import com.example.e_canteen.model.FoodItem;

import java.util.List;
import java.util.stream.Collectors;

public class MenuController {

    private final SupabaseFacade supabaseFacade;

    public MenuController(String accessToken) {
        this.supabaseFacade = new SupabaseFacade(accessToken);
    }

    // Constructor for unit testing
    public MenuController(SupabaseFacade supabaseFacade) {
        this.supabaseFacade = supabaseFacade;
    }

    // Retrieve categories from Supabase
    public List<FoodCategory> getCategories() throws Exception {
        return supabaseFacade.getCategories();
    }

    // Retrieve available food items from Supabase
    public List<FoodItem> getAvailableFoodItems() throws Exception {
        return supabaseFacade.getAvailableFoodItems();
    }

    // Search and filter food items
    public List<FoodItem> filterFoodItems(
            List<FoodItem> foodItems,
            String categoryId,
            String searchText) {

        String search = searchText == null
                ? ""
                : searchText.trim().toLowerCase();

        return foodItems.stream()

                .filter(item ->
                        categoryId == null
                                || categoryId.isEmpty()
                                || categoryId.equals("all")
                                || categoryId.equals(item.getCategoryId())
                )

                .filter(item ->
                        item.getItemName()
                                .toLowerCase()
                                .contains(search)
                                ||
                                item.getDescription()
                                        .toLowerCase()
                                        .contains(search)
                )

                .collect(Collectors.toList());
    }
}
