package com.example.e_canteen;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.example.e_canteen.model.OrderSummary;
import com.example.e_canteen.model.PaymentStatus;
import com.example.e_canteen.repository.OrderRepository;
import com.example.e_canteen.util.ImageUtils;
import com.example.e_canteen.util.OrderUi;

import java.math.BigDecimal;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Student screen: upload the payment screenshot for an order. */
public class PaymentReceiptActivity extends AppCompatActivity {

    public static final String EXTRA_ORDER_ID = "ORDER_ID";

    private TextView tvOrderId;
    private TextView tvItems;
    private TextView tvTotal;
    private EditText etTransactionId;
    private EditText etAmountPaid;
    private ImageView ivPreview;
    private Button btnSelect;
    private Button btnSubmit;

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    private OrderRepository repository;
    private String orderId;
    private String studentId;
    private OrderSummary order;
    private Uri selectedImage;

    private final ActivityResultLauncher<String> imagePicker =
            registerForActivityResult(
                    new ActivityResultContracts.GetContent(),
                    uri -> {
                        if (uri != null) {
                            selectedImage = uri;
                            ivPreview.setImageURI(uri);
                        }
                    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_payment_receipt);

        SharedPreferences prefs = getSharedPreferences(
                "ECanteenSession", Context.MODE_PRIVATE);

        studentId = prefs.getString("USER_ID", null);
        String token = prefs.getString("ACCESS_TOKEN", null);
        orderId = getIntent().getStringExtra(EXTRA_ORDER_ID);

        if (studentId == null || token == null || orderId == null) {
            Toast.makeText(this, "Please log in again.",
                    Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        repository = new OrderRepository(token);

        tvOrderId = findViewById(R.id.tvPaymentOrderId);
        tvItems = findViewById(R.id.tvPaymentOrderItems);
        tvTotal = findViewById(R.id.tvPaymentTotal);
        etTransactionId = findViewById(R.id.etTransactionId);
        etAmountPaid = findViewById(R.id.etAmountPaid);
        ivPreview = findViewById(R.id.ivUploadedPaymentReceipt);
        btnSelect = findViewById(R.id.btnSelectPaymentReceipt);
        btnSubmit = findViewById(R.id.btnSubmitPaymentReceipt);

        findViewById(R.id.btnBackFromPayment)
                .setOnClickListener(v -> finish());

        btnSelect.setOnClickListener(v -> imagePicker.launch("image/*"));
        btnSubmit.setOnClickListener(v -> submit());

        btnSubmit.setEnabled(false);
        loadOrder();
    }

    private void loadOrder() {

        executor.execute(() -> {
            try {
                OrderSummary loaded = repository.getOrder(orderId);

                runOnUiThread(() -> {
                    order = loaded;
                    tvOrderId.setText("Order ID: " + loaded.orderNumber);
                    tvItems.setText(loaded.itemsText);
                    tvTotal.setText("Amount to Pay: "
                            + OrderUi.money(loaded.totalAmount));

                    if (etAmountPaid.getText().length() == 0) {
                        etAmountPaid.setText(loaded.totalAmount
                                .stripTrailingZeros().toPlainString());
                    }

                    if (loaded.paymentStatus == PaymentStatus.Verified) {
                        toast("Payment for this order is already verified.");
                        finish();
                        return;
                    }

                    btnSubmit.setEnabled(true);
                });

            } catch (Exception e) {
                runOnUiThread(() -> {
                    toast(OrderRepository.friendlyError(e));
                    finish();
                });
            }
        });
    }

    private void submit() {

        String transactionId = etTransactionId.getText().toString().trim();
        String amountText = etAmountPaid.getText().toString().trim();

        if (transactionId.isEmpty()) {
            etTransactionId.setError("Enter the transaction ID");
            return;
        }

        BigDecimal amount;

        try {
            amount = new BigDecimal(amountText);

            if (amount.signum() <= 0) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException e) {
            etAmountPaid.setError("Enter a valid amount");
            return;
        }

        if (selectedImage == null) {
            toast("Please choose your payment screenshot.");
            return;
        }

        setBusy(true);

        final Uri imageUri = selectedImage;
        final BigDecimal paid = amount;

        executor.execute(() -> {
            try {
                byte[] jpeg = ImageUtils.compressForUpload(
                        getContentResolver(), imageUri, 1600);

                String path = studentId + "/" + orderId + "/"
                        + System.currentTimeMillis() + ".jpg";

                repository.uploadReceiptImage(path, jpeg);
                repository.submitReceipt(orderId, path, transactionId, paid);

                runOnUiThread(() -> {
                    toast("Payment submitted. Staff will verify it soon.");
                    finish();
                });

            } catch (Exception e) {
                runOnUiThread(() -> {
                    setBusy(false);
                    toast(OrderRepository.friendlyError(e));
                });
            }
        });
    }

    private void setBusy(boolean busy) {
        btnSubmit.setEnabled(!busy);
        btnSelect.setEnabled(!busy);
        btnSubmit.setText(busy
                ? "Uploading..."
                : "Submit Payment for Verification");
    }

    private void toast(String message) {
        if (!isFinishing()) {
            Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }
}
