package com.example.e_canteen;

import android.app.TimePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.e_canteen.controller.CartController;
import com.example.e_canteen.model.Cart;
import com.example.e_canteen.model.CartItem;
import com.example.e_canteen.repository.OrderRepository;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Checkout step: the student enters the time they want to collect the
 * order, then the cart is turned into an order and the payment screen opens.
 * There is no limit on how many orders can share a pickup time.
 */
public class PickupSelectionActivity extends AppCompatActivity {

    private static final int DEFAULT_PREP_MINUTES = 15;

    private TextView tvItems;
    private TextView tvTotal;
    private TextView tvHint;
    private TextView tvSelectedTime;
    private Button btnContinue;

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    private OrderRepository orderRepository;
    private CartController cartController;

    private boolean cartHasItems = false;
    private boolean placingOrder = false;

    /** Longest preparation time in the cart - the earliest sensible pickup. */
    private int prepMinutes = DEFAULT_PREP_MINUTES;

    private Date pickupTime = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pickup_selection);

        SharedPreferences prefs = getSharedPreferences(
                "ECanteenSession", Context.MODE_PRIVATE);

        String studentId = prefs.getString("USER_ID", null);
        String token = prefs.getString("ACCESS_TOKEN", null);

        if (studentId == null || token == null) {
            Toast.makeText(this, "Please log in again.",
                    Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        orderRepository = new OrderRepository(token);
        cartController = new CartController(studentId, token);

        tvItems = findViewById(R.id.tvPickupOrderItems);
        tvTotal = findViewById(R.id.tvPickupOrderTotal);
        tvHint = findViewById(R.id.tvPickupHint);
        tvSelectedTime = findViewById(R.id.tvSelectedPickupTime);
        btnContinue = findViewById(R.id.btnContinueToPayment);

        findViewById(R.id.btnBackToCart).setOnClickListener(v -> finish());

        tvSelectedTime.setOnClickListener(v -> showTimePicker());
        btnContinue.setOnClickListener(v -> placeOrder());

        updateContinueState();
        loadCart();
    }

    // ------------------------------------------------------------------
    // Cart summary
    // ------------------------------------------------------------------

    private void loadCart() {

        executor.execute(() -> {

            try {
                Cart cart = cartController.loadCart();
                runOnUiThread(() -> showCart(cart));

            } catch (Exception e) {

                android.util.Log.e("PICKUP_ERROR",
                        "Failed to load cart", e);

                runOnUiThread(() -> Toast.makeText(this,
                        "Could not load your cart.",
                        Toast.LENGTH_LONG).show());
            }
        });
    }

    private void showCart(Cart cart) {

        StringBuilder sb = new StringBuilder();
        int prep = DEFAULT_PREP_MINUTES;

        for (CartItem item : cart.getItems()) {
            if (sb.length() > 0) {
                sb.append("\n");
            }
            sb.append(item.getFoodItem().getItemName())
                    .append("  \u00D7  ")
                    .append(item.getQuantity());

            prep = Math.max(prep, item.getFoodItem().getPreparationTime());
        }

        cartHasItems = !cart.getItems().isEmpty();
        prepMinutes = prep;

        tvItems.setText(cartHasItems ? sb.toString() : "Your cart is empty.");
        tvTotal.setText("Rs. " + cart.calculateTotal().toPlainString());
        tvHint.setText("Choose the time you want to collect your order today. "
                + "Your order needs about " + prepMinutes + " minutes to prepare.");

        updateContinueState();
    }

    // ------------------------------------------------------------------
    // Time selection
    // ------------------------------------------------------------------

    private Date earliestPickup() {
        Calendar c = Calendar.getInstance();
        c.add(Calendar.MINUTE, prepMinutes);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTime();
    }

    private void showTimePicker() {

        Calendar start = Calendar.getInstance();
        start.setTime(pickupTime != null ? pickupTime : earliestPickup());

        new TimePickerDialog(
                this,
                (view, hour, minute) -> onTimeChosen(hour, minute),
                start.get(Calendar.HOUR_OF_DAY),
                start.get(Calendar.MINUTE),
                false
        ).show();
    }

    private void onTimeChosen(int hour, int minute) {

        Calendar chosen = Calendar.getInstance();
        chosen.set(Calendar.HOUR_OF_DAY, hour);
        chosen.set(Calendar.MINUTE, minute);
        chosen.set(Calendar.SECOND, 0);
        chosen.set(Calendar.MILLISECOND, 0);

        if (chosen.getTime().before(earliestPickup())) {

            SimpleDateFormat f = new SimpleDateFormat(
                    "h:mm a", Locale.getDefault());

            Toast.makeText(this,
                    "Please choose " + f.format(earliestPickup())
                            + " or later - your order needs about "
                            + prepMinutes + " minutes to prepare.",
                    Toast.LENGTH_LONG).show();
            return;
        }

        pickupTime = chosen.getTime();

        SimpleDateFormat f = new SimpleDateFormat(
                "h:mm a", Locale.getDefault());

        tvSelectedTime.setText("🕒     Today, " + f.format(pickupTime)
                + "       ›");

        updateContinueState();
    }

    // ------------------------------------------------------------------
    // Placing the order
    // ------------------------------------------------------------------

    private void placeOrder() {

        if (pickupTime == null) {
            Toast.makeText(this, "Please select a pickup time.",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        if (placingOrder) {
            return;
        }

        // The time may have passed while the screen was open.
        if (pickupTime.before(earliestPickup())) {
            pickupTime = null;
            tvSelectedTime.setText("🕒     Tap to select a time       ›");
            updateContinueState();
            Toast.makeText(this,
                    "That time is too soon. Please choose a later time.",
                    Toast.LENGTH_LONG).show();
            return;
        }

        placingOrder = true;
        updateContinueState();

        Date time = pickupTime;

        executor.execute(() -> {

            try {
                String orderId = orderRepository.placeOrderFromCart(time);

                runOnUiThread(() -> {
                    Intent intent = new Intent(this,
                            PaymentReceiptActivity.class);
                    intent.putExtra(
                            PaymentReceiptActivity.EXTRA_ORDER_ID, orderId);
                    startActivity(intent);
                    finish();
                });

            } catch (Exception e) {

                android.util.Log.e("PICKUP_ERROR",
                        "Failed to place order", e);

                String message = OrderRepository.friendlyError(e);

                runOnUiThread(() -> {
                    placingOrder = false;
                    updateContinueState();
                    Toast.makeText(this, message,
                            Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void updateContinueState() {
        boolean enabled = cartHasItems && pickupTime != null && !placingOrder;
        btnContinue.setEnabled(enabled);
        btnContinue.setAlpha(enabled ? 1.0f : 0.5f);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }
}
