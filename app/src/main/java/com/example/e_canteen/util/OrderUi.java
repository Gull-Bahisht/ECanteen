package com.example.e_canteen.util;

import com.example.e_canteen.model.PaymentStatus;

import java.math.BigDecimal;

/** Small helpers for showing orders and payments as text. */
public final class OrderUi {

    private OrderUi() {
    }

    public static String money(BigDecimal amount) {

        if (amount == null) {
            return "Rs. 0";
        }

        return "Rs. " + amount.stripTrailingZeros().toPlainString();
    }

    public static String orderStatusLabel(String status) {

        if (status == null) {
            return "";
        }

        switch (status) {
            case "PendingPayment":
                return "Pending payment";
            case "Ready":
                return "Ready for pickup";
            default:
                return status;
        }
    }

    public static String paymentLabel(PaymentStatus status) {

        if (status == null) {
            return "Pending";
        }

        switch (status) {
            case Verified:
                return "Verified";
            case Rejected:
                return "Rejected";
            default:
                return "Pending verification";
        }
    }

    /** "2026-12-20T10:05:33.12+00:00" -> "2026-12-20 10:05" */
    public static String shortDate(String iso) {

        if (iso == null || iso.length() < 16) {
            return iso == null ? "" : iso;
        }

        return iso.substring(0, 16).replace('T', ' ');
    }
}
