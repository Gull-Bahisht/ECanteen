package com.example.e_canteen;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.e_canteen.model.OrderSummary;
import com.example.e_canteen.model.PaymentStatus;
import com.example.e_canteen.repository.OrderRepository;
import com.example.e_canteen.util.OrderUi;
import com.example.e_canteen.util.ReceiptImageLoader;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Staff screen: view the uploaded screenshot, then verify or reject it. */
public class ReceiptReviewActivity extends AppCompatActivity {

    public static final String EXTRA_ORDER_ID = "ORDER_ID";

    private TextView tvOrderId;
    private TextView tvStudent;
    private TextView tvItems;
    private TextView tvTotal;
    private TextView tvPaidInfo;
    private TextView tvStatus;
    private TextView tvTransaction;
    private ImageView ivReceipt;
    private EditText etRemarks;
    private Button btnVerify;
    private Button btnReject;

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    private OrderRepository repository;
    private String accessToken;
    private OrderSummary order;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_receipt_review);

        SharedPreferences prefs = getSharedPreferences(
                "ECanteenSession", Context.MODE_PRIVATE);

        accessToken = prefs.getString("ACCESS_TOKEN", null);
        String orderId = getIntent().getStringExtra(EXTRA_ORDER_ID);

        if (accessToken == null || orderId == null) {
            Toast.makeText(this, "Please log in again.",
                    Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        repository = new OrderRepository(accessToken);

        tvOrderId = findViewById(R.id.tvReceiptOrderId);
        tvStudent = findViewById(R.id.tvReceiptStudentName);
        tvItems = findViewById(R.id.tvReceiptOrderItems);
        tvTotal = findViewById(R.id.tvReceiptOrderTotal);
        tvPaidInfo = findViewById(R.id.tvReceiptPaymentMethod);
        tvStatus = findViewById(R.id.tvReceiptPaymentStatus);
        tvTransaction = findViewById(R.id.tvReceiptTransactionId);
        ivReceipt = findViewById(R.id.ivPaymentReceipt);
        etRemarks = findViewById(R.id.etPaymentRemarks);
        btnVerify = findViewById(R.id.btnConfirmPayment);
        btnReject = findViewById(R.id.btnRejectPaymentReceipt);

        findViewById(R.id.btnBackFromReceipt)
                .setOnClickListener(v -> finish());

        btnVerify.setOnClickListener(v -> review(PaymentStatus.Verified));
        btnReject.setOnClickListener(v -> review(PaymentStatus.Rejected));

        setButtonsEnabled(false);
        loadOrder(orderId);
    }

    private void loadOrder(String orderId) {

        executor.execute(() -> {
            try {
                OrderSummary loaded = repository.getOrder(orderId);
                runOnUiThread(() -> show(loaded));

            } catch (Exception e) {
                runOnUiThread(() -> {
                    toast(OrderRepository.friendlyError(e));
                    finish();
                });
            }
        });
    }

    private void show(OrderSummary o) {

        order = o;

        tvOrderId.setText("Order ID: " + o.orderNumber);
        tvStudent.setText("Student: " + o.studentName);
        tvItems.setText(o.itemsText);
        tvTotal.setText("Total Amount: " + OrderUi.money(o.totalAmount));

        if (!o.hasReceipt()) {
            tvPaidInfo.setText("No receipt has been uploaded yet.");
            tvStatus.setText("Payment Status: Not submitted");
            tvTransaction.setText("");
            setButtonsEnabled(false);
            return;
        }

        tvPaidInfo.setText("Amount Paid: " + OrderUi.money(o.amountPaid)
                + "  (order total " + OrderUi.money(o.totalAmount) + ")");

        tvTransaction.setText("Transaction ID: " + o.transactionId);

        tvStatus.setText("Payment Status: "
                + OrderUi.paymentLabel(o.receiptStatus));

        int color = o.receiptStatus == PaymentStatus.Verified
                ? R.color.success
                : o.receiptStatus == PaymentStatus.Rejected
                ? R.color.error
                : R.color.warning;

        tvStatus.setTextColor(getColor(color));

        if (o.remarks != null && !o.remarks.isEmpty()) {
            etRemarks.setText(o.remarks);
        }

        ReceiptImageLoader.load(this, o.imagePath, accessToken, ivReceipt);

        // Only a pending receipt can be reviewed
        boolean pending = o.receiptStatus == PaymentStatus.Pending;
        setButtonsEnabled(pending);
        etRemarks.setEnabled(pending);
    }

    private void review(PaymentStatus decision) {

        if (order == null || !order.hasReceipt()) {
            return;
        }

        String remarks = etRemarks.getText().toString().trim();

        if (decision == PaymentStatus.Rejected && remarks.isEmpty()) {
            etRemarks.setError("Enter a reason for rejecting");
            return;
        }

        setButtonsEnabled(false);

        executor.execute(() -> {
            try {
                repository.reviewPayment(
                        order.receiptId, decision, remarks);

                runOnUiThread(() -> {
                    toast(decision == PaymentStatus.Verified
                            ? "Payment verified."
                            : "Payment rejected.");
                    finish();
                });

            } catch (Exception e) {
                runOnUiThread(() -> {
                    setButtonsEnabled(true);
                    toast(OrderRepository.friendlyError(e));
                });
            }
        });
    }

    private void setButtonsEnabled(boolean enabled) {
        btnVerify.setEnabled(enabled);
        btnReject.setEnabled(enabled);
        btnVerify.setAlpha(enabled ? 1f : 0.5f);
        btnReject.setAlpha(enabled ? 1f : 0.5f);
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
