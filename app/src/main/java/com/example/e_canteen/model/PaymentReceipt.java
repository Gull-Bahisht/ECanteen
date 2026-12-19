
package com.example.e_canteen.model;

import java.math.BigDecimal;

public class PaymentReceipt {

    private String receiptId;
    private String orderId;
    private String imagePath;
    private String transactionId;
    private BigDecimal amountPaid;
    private PaymentStatus verificationStatus;
    private String remarks;

    public PaymentReceipt(String receiptId, String orderId,
                          String imagePath, String transactionId,
                          BigDecimal amountPaid,
                          PaymentStatus verificationStatus,
                          String remarks) {

        this.receiptId = receiptId;
        this.orderId = orderId;
        this.imagePath = imagePath;
        this.transactionId = transactionId;
        this.amountPaid = amountPaid;
        this.verificationStatus = verificationStatus;
        this.remarks = remarks;
    }

    public String getReceiptId() {
        return receiptId;
    }

    public String getOrderId() {
        return orderId;
    }

    public String getImagePath() {
        return imagePath;
    }

    public String getTransactionId() {
        return transactionId;
    }

    public BigDecimal getAmountPaid() {
        return amountPaid;
    }

    public PaymentStatus getVerificationStatus() {
        return verificationStatus;
    }

    public String getRemarks() {
        return remarks;
    }

    public void verifyReceipt() {
        verificationStatus = PaymentStatus.Verified;
    }

    public void rejectReceipt(String remarks) {
        verificationStatus = PaymentStatus.Rejected;
        this.remarks = remarks;
    }
}
