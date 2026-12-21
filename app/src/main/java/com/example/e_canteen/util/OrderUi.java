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

    /** Parses Supabase timestamps such as 2026-12-20T10:05:33.12+00:00. */
    public static java.util.Date parseIso(String iso) {

        if (iso == null) {
            return null;
        }

        try {
            String cleaned = iso.replaceAll("\\.\\d+", "");
            java.text.SimpleDateFormat f = new java.text.SimpleDateFormat(
                    "yyyy-MM-dd'T'HH:mm:ssXXX", java.util.Locale.US);
            return f.parse(cleaned);
        } catch (Exception e) {
            return null;
        }
    }

    /** "10:30 AM" for today, "21 Dec, 10:30 AM" for another day. */
    public static String pickupLabel(String iso) {

        java.util.Date d = parseIso(iso);

        if (d == null) {
            return "";
        }

        java.util.Calendar a = java.util.Calendar.getInstance();
        java.util.Calendar b = java.util.Calendar.getInstance();
        b.setTime(d);

        boolean today = a.get(java.util.Calendar.YEAR)
                == b.get(java.util.Calendar.YEAR)
                && a.get(java.util.Calendar.DAY_OF_YEAR)
                == b.get(java.util.Calendar.DAY_OF_YEAR);

        return new java.text.SimpleDateFormat(
                today ? "h:mm a" : "d MMM, h:mm a",
                java.util.Locale.getDefault()).format(d);
    }
}
