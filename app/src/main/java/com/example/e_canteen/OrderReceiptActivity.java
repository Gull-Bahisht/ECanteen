
package com.example.e_canteen;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class OrderReceiptActivity extends AppCompatActivity {

    private TextView tvReceiptCompletedStatus;
    private TextView tvOrderReceiptId;
    private TextView tvOrderReceiptDate;
    private TextView tvOrderReceiptStudent;
    private TextView tvOrderReceiptDepartment;
    private TextView tvOrderReceiptItems;
    private TextView tvOrderReceiptTotal;
    private TextView tvOrderReceiptPickup;

    private Button btnBackFromOrderReceipt;
    private Button btnDownloadOrderReceipt;

    private String orderNumber;
    private String receiptText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_order_receipt);

        initializeViews();
        displayReceipt();
        setupButtons();
    }

    private void initializeViews() {
        tvReceiptCompletedStatus = findViewById(R.id.tvReceiptCompletedStatus);
        tvOrderReceiptId = findViewById(R.id.tvOrderReceiptId);
        tvOrderReceiptDate = findViewById(R.id.tvOrderReceiptDate);
        tvOrderReceiptStudent = findViewById(R.id.tvOrderReceiptStudent);
        tvOrderReceiptDepartment = findViewById(R.id.tvOrderReceiptDepartment);
        tvOrderReceiptItems = findViewById(R.id.tvOrderReceiptItems);
        tvOrderReceiptTotal = findViewById(R.id.tvOrderReceiptTotal);
        tvOrderReceiptPickup = findViewById(R.id.tvOrderReceiptPickup);

        btnBackFromOrderReceipt = findViewById(R.id.btnBackFromOrderReceipt);
        btnDownloadOrderReceipt = findViewById(R.id.btnDownloadOrderReceipt);
    }

    private void displayReceipt() {
        orderNumber = getIntent().getStringExtra("ORDER_NUMBER");
        String orderDate = getIntent().getStringExtra("ORDER_DATE");
        String items = getIntent().getStringExtra("ORDER_ITEMS");
        String total = getIntent().getStringExtra("ORDER_TOTAL");
        String pickupDate = getIntent().getStringExtra("PICKUP_DATE");
        String pickupTime = getIntent().getStringExtra("PICKUP_TIME");

        if (orderNumber == null || items == null || total == null) {
            Toast.makeText(this,
                    "Order receipt information is missing.",
                    Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        tvReceiptCompletedStatus.setText("Confirmed");
        tvOrderReceiptId.setText("Order Number: " + orderNumber);
        tvOrderReceiptDate.setText("Order Date: " +
                (orderDate == null ? "—" : orderDate));

        // Student profile details can be connected separately.
        tvOrderReceiptStudent.setText("Student: —");
        tvOrderReceiptDepartment.setText("Department: —");

        tvOrderReceiptItems.setText(items);
        tvOrderReceiptTotal.setText("TOTAL AMOUNT: Rs. " + total);

        tvOrderReceiptPickup.setText(
                "Pickup: " +
                        (pickupDate == null ? "—" : pickupDate) +
                        "\nTime: " +
                        (pickupTime == null ? "—" : pickupTime)
        );

        receiptText =
                "E-CANTEEN ORDER RECEIPT\n\n" +
                        "Status: Confirmed\n" +
                        "Order Number: " + orderNumber + "\n" +
                        "Order Date: " + (orderDate == null ? "—" : orderDate) + "\n\n" +
                        "Items:\n" + items + "\n" +
                        "Total Amount: Rs. " + total + "\n\n" +
                        "Pickup: " + (pickupDate == null ? "—" : pickupDate) + "\n" +
                        "Time: " + (pickupTime == null ? "—" : pickupTime) + "\n\n" +
                        "Payment Method: Cash on Pickup";
    }

    private void setupButtons() {
        btnBackFromOrderReceipt.setOnClickListener(v -> {
            Intent intent = new Intent(this, StudentMainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP |
                    Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish();
        });

        btnDownloadOrderReceipt.setOnClickListener(v -> {
            if (receiptText == null) {
                return;
            }

            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("text/plain");
            shareIntent.putExtra(Intent.EXTRA_SUBJECT,
                    "E-Canteen Receipt - " + orderNumber);
            shareIntent.putExtra(Intent.EXTRA_TEXT, receiptText);

            startActivity(Intent.createChooser(
                    shareIntent, "Share your order receipt"));
        });
    }
}
