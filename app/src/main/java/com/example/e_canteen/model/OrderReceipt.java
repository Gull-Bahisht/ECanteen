
package com.example.e_canteen.model;

import java.math.BigDecimal;

public class OrderReceipt {

    private String receiptId;
    private String orderId;
    private String generatedDate;
    private BigDecimal totalAmount;
    private String filePath;

    public OrderReceipt(String receiptId, String orderId,
                        String generatedDate,
                        BigDecimal totalAmount,
                        String filePath) {

        this.receiptId = receiptId;
        this.orderId = orderId;
        this.generatedDate = generatedDate;
        this.totalAmount = totalAmount;
        this.filePath = filePath;
    }

    public String getReceiptId() {
        return receiptId;
    }

    public String getOrderId() {
        return orderId;
    }

    public String getGeneratedDate() {
        return generatedDate;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public String getFilePath() {
        return filePath;
    }
}
