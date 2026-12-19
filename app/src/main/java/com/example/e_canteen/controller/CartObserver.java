
package com.example.e_canteen.controller;

import com.example.e_canteen.model.Cart;

public interface CartObserver {

    void onCartUpdated(Cart cart);

    void onCartError(String message);
}
