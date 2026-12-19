
package com.example.e_canteen.repository;

import com.example.e_canteen.model.FoodCategory;
import com.example.e_canteen.model.FoodItem;

import java.util.List;

public interface MenuRepository {

    List<FoodCategory> getCategories() throws Exception;

    List<FoodItem> getAvailableFoodItems() throws Exception;
}
