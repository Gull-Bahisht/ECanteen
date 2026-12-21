package com.example.e_canteen.model;

import java.math.BigDecimal;

/**
 * Flat, read-only view of an order together with its latest payment receipt.
 * Used by the student "Orders" screen and the staff "Manage Orders" screen.
 */
public class OrderSummary {

    public final String orderId;
    public final String orderNumber;
    public final String studentName;
    public final String orderStatus;
    public final String createdAt;
    public final String itemsText;
    public final BigDecimal totalAmount;
    public final PaymentStatus paymentStatus;

    // Latest receipt (all null when the student has not uploaded one yet)
    public final String receiptId;
    public final String imagePath;
    public final String transactionId;
    public final BigDecimal amountPaid;
    public final PaymentStatus receiptStatus;
    public final String remarks;

    public OrderSummary(String orderId, String orderNumber, String studentName,
                        String orderStatus, String createdAt, String itemsText,
                        BigDecimal totalAmount, PaymentStatus paymentStatus,
                        String receiptId, String imagePath, String transactionId,
                        BigDecimal amountPaid, PaymentStatus receiptStatus,
                        String remarks) {

        this.orderId = orderId;
        this.orderNumber = orderNumber;
        this.studentName = studentName;
        this.orderStatus = orderStatus;
        this.createdAt = createdAt;
        this.itemsText = itemsText;
        this.totalAmount = totalAmount;
        this.paymentStatus = paymentStatus;
        this.receiptId = receiptId;
        this.imagePath = imagePath;
        this.transactionId = transactionId;
        this.amountPaid = amountPaid;
        this.receiptStatus = receiptStatus;
        this.remarks = remarks;
    }

    public boolean hasReceipt() {
        return receiptId != null;
    }
}
