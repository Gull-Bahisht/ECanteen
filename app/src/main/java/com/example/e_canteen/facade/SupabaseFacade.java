
package com.example.e_canteen.facade;

import com.example.e_canteen.model.FoodCategory;
import com.example.e_canteen.model.FoodItem;
import com.example.e_canteen.repository.MenuRepository;
import com.example.e_canteen.repository.SupabaseMenuRepository;

import java.util.List;

public class SupabaseFacade {

    private final MenuRepository menuRepository;

    public SupabaseFacade(String accessToken) {

        this.menuRepository =
                new SupabaseMenuRepository(accessToken);
    }

    public List<FoodCategory> getCategories() throws Exception {
        return menuRepository.getCategories();
    }

    public List<FoodItem> getAvailableFoodItems() throws Exception {
        return menuRepository.getAvailableFoodItems();
    }
}
