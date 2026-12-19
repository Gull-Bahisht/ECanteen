
package com.example.e_canteen;

import android.app.DatePickerDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.View;
import android.widget.DatePicker;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import android.content.Intent;
import java.time.format.DateTimeFormatter;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.e_canteen.controller.CartController;
import com.example.e_canteen.model.Cart;
import com.example.e_canteen.model.CartItem;
import com.example.e_canteen.model.PickupSlot;
import com.example.e_canteen.repository.SupabasePickupSlotRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class PickupSelectionActivity extends AppCompatActivity {

    private TextView tvPickupOrderItems;
    private TextView tvPickupOrderTotal;
    private TextView tvSelectedPickupDate;
    private TextView btnContinueToPayment;
    private TextView btnBackToCart;

    private RadioGroup rgPickupSlots;

    private CartController cartController;
    private SupabasePickupSlotRepository slotRepository;

    private ExecutorService executor;

    private String selectedDate;
    private PickupSlot selectedPickupSlot;

    private static final ZoneId PAKISTAN_ZONE =
            ZoneId.of("Asia/Karachi");

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_pickup_selection);

        initializeViews();

        executor = Executors.newSingleThreadExecutor();

        SharedPreferences preferences = getSharedPreferences(
                "ECanteenSession",
                Context.MODE_PRIVATE
        );

        String studentId = preferences.getString("USER_ID", null);
        String accessToken = preferences.getString("ACCESS_TOKEN", null);

        if (studentId == null || accessToken == null) {

            Toast.makeText(
                    this,
                    "Please log in again.",
                    Toast.LENGTH_LONG
            ).show();

            finish();
            return;
        }

        cartController = new CartController(studentId, accessToken);
        slotRepository = new SupabasePickupSlotRepository(accessToken);

        selectedDate = LocalDate.now(PAKISTAN_ZONE).toString();

        setupBackButton();
        setupDatePicker();
        setupContinueButton();

        displaySelectedDate();

        loadCartAndSlots();
    }

    private void initializeViews() {

        tvPickupOrderItems = findViewById(R.id.tvPickupOrderItems);
        tvPickupOrderTotal = findViewById(R.id.tvPickupOrderTotal);
        tvSelectedPickupDate = findViewById(R.id.tvSelectedPickupDate);

        rgPickupSlots = findViewById(R.id.rgPickupSlots);

        btnContinueToPayment = findViewById(R.id.btnContinueToPayment);
        btnBackToCart = findViewById(R.id.btnBackToCart);
    }

    private void setupBackButton() {

        btnBackToCart.setOnClickListener(v -> finish());
    }

    private void setupDatePicker() {

        tvSelectedPickupDate.setOnClickListener(v -> {

            LocalDate date = LocalDate.parse(selectedDate);

            DatePickerDialog dialog = new DatePickerDialog(
                    this,
                    (DatePicker view, int year, int month, int day) -> {

                        selectedDate = String.format(
                                Locale.US,
                                "%04d-%02d-%02d",
                                year,
                                month + 1,
                                day
                        );

                        selectedPickupSlot = null;

                        displaySelectedDate();
                        loadSlots();
                    },
                    date.getYear(),
                    date.getMonthValue() - 1,
                    date.getDayOfMonth()
            );

            dialog.getDatePicker().setMinDate(
                    System.currentTimeMillis()
            );

            dialog.show();
        });
    }

    private void displaySelectedDate() {

        LocalDate date = LocalDate.parse(selectedDate);

        String formattedDate = date.format(
                DateTimeFormatter.ofPattern(
                        "EEEE, dd MMMM yyyy",
                        Locale.getDefault()
                )
        );

        tvSelectedPickupDate.setText(formattedDate);
    }

    private void loadCartAndSlots() {

        executor.execute(() -> {

            try {

                Cart cart = cartController.loadCart();

                List<PickupSlot> slots =
                        slotRepository.getAvailableSlots(selectedDate);

                runOnUiThread(() -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    if (cart == null || cart.getItems().isEmpty()) {

                        Toast.makeText(
                                this,
                                "Your cart is empty.",
                                Toast.LENGTH_SHORT
                        ).show();

                        finish();
                        return;
                    }

                    displayCartSummary(cart);
                    displayPickupSlots(slots);

                });

            } catch (Exception e) {

                android.util.Log.e(
                        "PICKUP_ERROR",
                        "Could not load checkout information",
                        e
                );

                runOnUiThread(() -> {

                    Toast.makeText(
                            this,
                            "Could not load checkout information.",
                            Toast.LENGTH_LONG
                    ).show();

                });
            }
        });
    }

    private void displayCartSummary(Cart cart) {

        StringBuilder itemsText = new StringBuilder();

        for (CartItem item : cart.getItems()) {

            String itemName = item.getFoodItem().getItemName();

            itemsText.append(itemName)
                    .append(" × ")
                    .append(item.getQuantity())
                    .append("\n");
        }

        tvPickupOrderItems.setText(itemsText.toString());

        BigDecimal total = cart.calculateTotal();

        tvPickupOrderTotal.setText(
                "Rs. " + total.toPlainString()
        );
    }

    private void loadSlots() {

        rgPickupSlots.removeAllViews();

        selectedPickupSlot = null;

        executor.execute(() -> {

            try {

                String requestedDate = selectedDate;

                List<PickupSlot> slots =
                        slotRepository.getAvailableSlots(requestedDate);

                runOnUiThread(() -> {

                    if (isFinishing() || isDestroyed()
                            || !requestedDate.equals(selectedDate)) {
                        return;
                    }

                    displayPickupSlots(slots);
                });

            } catch (Exception e) {

                android.util.Log.e(
                        "PICKUP_ERROR",
                        "Could not load pickup slots",
                        e
                );

                runOnUiThread(() -> {

                    if (!isFinishing() && !isDestroyed()) {

                        Toast.makeText(
                                this,
                                "Could not load pickup slots.",
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
            }
        });
    }

    private void displayPickupSlots(List<PickupSlot> slots) {

        rgPickupSlots.removeAllViews();

        selectedPickupSlot = null;

        int availableCount = 0;

        for (PickupSlot slot : slots) {

            OffsetDateTime slotStart =
                    OffsetDateTime.parse(slot.getStartTime());

            // Do not show pickup times that have already passed.
            if (!slotStart.isAfter(
                    OffsetDateTime.now(PAKISTAN_ZONE))) {
                continue;
            }

            availableCount++;

            String startTime = formatTime(slot.getStartTime());
            String endTime = formatTime(slot.getEndTime());

            int remaining = slot.getCapacity() - slot.getBookedCount();

            RadioButton radioButton = new RadioButton(this);

            radioButton.setId(View.generateViewId());

            radioButton.setText(
                    startTime + " - " + endTime
                            + "  (" + remaining + " spots left)"
            );

            radioButton.setTextSize(16);
            radioButton.setPadding(
                    dp(8),
                    dp(12),
                    dp(8),
                    dp(12)
            );

            radioButton.setButtonTintList(
                    ColorStateList.valueOf(
                            ContextCompat.getColor(
                                    this,
                                    R.color.primary
                            )
                    )
            );

            radioButton.setTag(slot);

            RadioGroup.LayoutParams params =
                    new RadioGroup.LayoutParams(
                            RadioGroup.LayoutParams.MATCH_PARENT,
                            RadioGroup.LayoutParams.WRAP_CONTENT
                    );

            params.bottomMargin = dp(6);

            rgPickupSlots.addView(radioButton, params);
        }

        rgPickupSlots.setOnCheckedChangeListener(
                (group, checkedId) -> {

                    View selectedView =
                            group.findViewById(checkedId);

                    if (selectedView != null) {

                        selectedPickupSlot =
                                (PickupSlot) selectedView.getTag();
                    }
                }
        );

        if (availableCount == 0) {

            TextView emptyMessage = new TextView(this);

            emptyMessage.setText(
                    "No available pickup slots for this date."
            );

            emptyMessage.setTextSize(15);

            emptyMessage.setPadding(
                    dp(8),
                    dp(12),
                    dp(8),
                    dp(12)
            );

            rgPickupSlots.addView(emptyMessage);
        }
    }

    private String formatTime(String timestamp) {

        OffsetDateTime dateTime =
                OffsetDateTime.parse(timestamp);

        return dateTime
                .atZoneSameInstant(PAKISTAN_ZONE)
                .format(
                        DateTimeFormatter.ofPattern(
                                "h:mm a",
                                Locale.getDefault()
                        )
                );
    }

    private void setupContinueButton() {

        btnContinueToPayment.setOnClickListener(v -> {

            if (selectedPickupSlot == null) {

                Toast.makeText(
                        this,
                        "Please select a pickup slot.",
                        Toast.LENGTH_SHORT
                ).show();

                return;
            }

            Intent intent = new Intent(
                    PickupSelectionActivity.this,
                    OrderConfirmationActivity.class
            );

            intent.putExtra("PICKUP_SLOT_ID",
                    selectedPickupSlot.getSlotId());

            intent.putExtra("PICKUP_DATE", selectedDate);

            intent.putExtra("PICKUP_START_TIME",
                    selectedPickupSlot.getStartTime());

            intent.putExtra("PICKUP_END_TIME",
                    selectedPickupSlot.getEndTime());

            startActivity(intent);
        });
    }

    private int dp(int value) {

        return (int) (
                value * getResources()
                        .getDisplayMetrics().density
        );
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        if (executor != null) {
            executor.shutdownNow();
        }
    }
}
