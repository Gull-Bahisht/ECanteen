
package com.example.e_canteen;


import com.example.e_canteen.exception.OrderException;




import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import android.content.Intent;
import org.json.JSONArray;
import org.json.JSONObject;

import androidx.appcompat.app.AppCompatActivity;

import com.example.e_canteen.controller.CartController;
import com.example.e_canteen.model.Cart;
import com.example.e_canteen.model.CartItem;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class OrderConfirmationActivity extends AppCompatActivity {

    private TextView tvConfirmOrderItems;
    private TextView tvConfirmPickupDate;
    private TextView tvConfirmPickupSlot;
    private TextView tvConfirmOrderTotal;
    private TextView btnBackFromConfirmation;
    private Button btnPlaceOrder;

    private CartController cartController;
    private ExecutorService executor;

    private String accessToken;
    private Cart currentCart;

    private String pickupSlotId;
    private String pickupDate;
    private String pickupStartTime;
    private String pickupEndTime;

    private static final ZoneId PAKISTAN_ZONE =
            ZoneId.of("Asia/Karachi");

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_order_confirmation);

        initializeViews();

        executor = Executors.newSingleThreadExecutor();

        pickupSlotId = getIntent().getStringExtra("PICKUP_SLOT_ID");
        pickupDate = getIntent().getStringExtra("PICKUP_DATE");
        pickupStartTime = getIntent().getStringExtra("PICKUP_START_TIME");
        pickupEndTime = getIntent().getStringExtra("PICKUP_END_TIME");

        if (pickupSlotId == null || pickupDate == null
                || pickupStartTime == null || pickupEndTime == null) {

            Toast.makeText(this,
                    "Pickup information is missing.",
                    Toast.LENGTH_LONG).show();

            finish();
            return;
        }

        SharedPreferences preferences = getSharedPreferences(
                "ECanteenSession",
                Context.MODE_PRIVATE
        );

        String studentId = preferences.getString("USER_ID", null);
        accessToken = preferences.getString("ACCESS_TOKEN", null);

        if (studentId == null || accessToken == null) {
            Toast.makeText(this,
                    "Please log in again.",
                    Toast.LENGTH_LONG).show();

            finish();
            return;
        }

        cartController = new CartController(studentId, accessToken);

        setupBackButton();
        setupPlaceOrderButton();

        displayPickupInformation();
        loadCart();
    }

    private void initializeViews() {

        tvConfirmOrderItems = findViewById(R.id.tvConfirmOrderItems);
        tvConfirmPickupDate = findViewById(R.id.tvConfirmPickupDate);
        tvConfirmPickupSlot = findViewById(R.id.tvConfirmPickupSlot);
        tvConfirmOrderTotal = findViewById(R.id.tvConfirmOrderTotal);

        btnBackFromConfirmation =
                findViewById(R.id.btnBackFromConfirmation);

        btnPlaceOrder = findViewById(R.id.btnPlaceOrder);
    }

    private void setupBackButton() {
        btnBackFromConfirmation.setOnClickListener(v -> finish());
    }

    private void displayPickupInformation() {

        LocalDate date = LocalDate.parse(pickupDate);

        String formattedDate = date.format(
                DateTimeFormatter.ofPattern(
                        "EEEE, dd MMMM yyyy",
                        Locale.getDefault()
                )
        );

        tvConfirmPickupDate.setText("Date: " + formattedDate);

        tvConfirmPickupSlot.setText(
                "Time: " + formatTime(pickupStartTime)
                        + " - " + formatTime(pickupEndTime)
        );
    }

    private String formatTime(String timestamp) {

        return OffsetDateTime.parse(timestamp)
                .atZoneSameInstant(PAKISTAN_ZONE)
                .format(DateTimeFormatter.ofPattern(
                        "h:mm a",
                        Locale.getDefault()
                ));
    }

    private void loadCart() {

        btnPlaceOrder.setEnabled(false);

        executor.execute(() -> {

            try {

                Cart cart = cartController.loadCart();

                runOnUiThread(() -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    if (cart == null || cart.getItems().isEmpty()) {

                        Toast.makeText(this,
                                "Your cart is empty.",
                                Toast.LENGTH_SHORT).show();

                        finish();
                        return;
                    }

                    displayCart(cart);
                    btnPlaceOrder.setEnabled(true);
                });

            } catch (Exception e) {

                android.util.Log.e(
                        "ORDER_CONFIRMATION",
                        "Could not load cart",
                        e
                );

                runOnUiThread(() -> {

                    if (!isFinishing() && !isDestroyed()) {

                        Toast.makeText(this,
                                "Could not load your order details.",
                                Toast.LENGTH_LONG).show();
                    }
                });
            }
        });
    }

    private void displayCart(Cart cart) {

        currentCart = cart;

        StringBuilder itemsText = new StringBuilder();

        for (CartItem item : cart.getItems()) {

            itemsText.append(item.getFoodItem().getItemName())
                    .append(" × ")
                    .append(item.getQuantity())
                    .append("    Rs. ")
                    .append(item.getSubtotal().toPlainString())
                    .append("\n");
        }

        tvConfirmOrderItems.setText(itemsText.toString());

        BigDecimal total = cart.calculateTotal();

        tvConfirmOrderTotal.setText(
                "Total Amount: Rs. " + total.toPlainString()
        );
    }


    private void setupPlaceOrderButton() {
        btnPlaceOrder.setOnClickListener(v -> {

            if (currentCart == null || currentCart.getItems().isEmpty()) {
                Toast.makeText(this,
                        "Your cart is empty.",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            btnPlaceOrder.setEnabled(false);

            executor.execute(() -> {
                try {
                    // Send the selected pickup slot to Supabase.
                    JSONObject requestBody = new JSONObject();
                    requestBody.put("p_pickup_slot_id", pickupSlotId);

                    JSONArray response = SupabaseClient.requestArray(
                            "/rest/v1/rpc/place_order",
                            "POST",
                            requestBody,
                            accessToken,
                            null
                    );
                    //exception
                    if (response.length() == 0) {
                        throw new OrderException(
                                "No order details were returned after placing the order."
                        );
                    }

                    JSONObject order = response.getJSONObject(0);

                    String orderNumber = order.getString("order_number");
                    String total = order.getString("total_amount");

                    // Prepare the ordered items for the receipt.
                    StringBuilder items = new StringBuilder();

                    for (CartItem item : currentCart.getItems()) {
                        items.append(item.getFoodItem().getItemName())
                                .append(" x ")
                                .append(item.getQuantity())
                                .append("    Rs. ")
                                .append(item.getSubtotal().toPlainString())
                                .append("\n");
                    }

                    String orderDate = LocalDate.now(PAKISTAN_ZONE)
                            .format(DateTimeFormatter.ofPattern(
                                    "dd MMM yyyy", Locale.getDefault()));

                    String pickupTime = formatTime(pickupStartTime)
                            + " - " + formatTime(pickupEndTime);

                    runOnUiThread(() -> {
                        if (isFinishing() || isDestroyed()) return;

                        Intent intent = new Intent(
                                OrderConfirmationActivity.this,
                                OrderReceiptActivity.class
                        );

                        intent.putExtra("ORDER_NUMBER", orderNumber);
                        intent.putExtra("ORDER_DATE", orderDate);
                        intent.putExtra("ORDER_ITEMS", items.toString());
                        intent.putExtra("ORDER_TOTAL", total);
                        intent.putExtra("PICKUP_DATE", pickupDate);
                        intent.putExtra("PICKUP_TIME", pickupTime);

                        startActivity(intent);
                        finish();
                    });

                } catch (Exception e) {
                    android.util.Log.e(
                            "ORDER_CONFIRMATION",
                            "Order placement failed",
                            e
                    );

                    runOnUiThread(() -> {
                        if (isFinishing() || isDestroyed()) return;

                        btnPlaceOrder.setEnabled(true);

                        Toast.makeText(
                                this,
                                "Could not place order: " + e.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    });
                }
            });
        });
    }


    @Override
    protected void onDestroy() {
        super.onDestroy();

        if (executor != null) {
            executor.shutdownNow();
        }
    }
}
