package com.example.e_canteen.util;

import android.app.Activity;
import android.text.InputType;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.example.e_canteen.model.OrderSummary;
import com.example.e_canteen.repository.OrderRepository;

/**
 * Staff actions for an unpaid order: remind the student to upload a receipt,
 * or cancel the order. Shared by the Orders tab and the dashboard.
 */
public final class StaffOrderActions {

    private StaffOrderActions() {
    }

    /** True for an order that is waiting for payment and has nothing to review. */
    public static boolean needsReceipt(OrderSummary o) {

        if (!"PendingPayment".equals(o.orderStatus)) {
            return false;
        }

        // A receipt that is waiting for review is handled on the review screen.
        return !(o.hasReceipt()
                && o.receiptStatus == com.example.e_canteen.model
                .PaymentStatus.Pending);
    }

    public static void requestReceipt(
            Activity activity, String token, OrderSummary o,
            Runnable onDone) {

        new AlertDialog.Builder(activity)
                .setTitle("Request payment receipt")
                .setMessage("Send " + o.studentName + " a notification asking "
                        + "them to upload the payment receipt for "
                        + o.orderNumber + "?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Send request", (d, w) -> run(
                        activity,
                        () -> new OrderRepository(token)
                                .requestPaymentReceipt(o.orderId),
                        "Request sent to " + o.studentName + ".",
                        onDone))
                .show();
    }

    public static void cancelOrder(
            Activity activity, String token, OrderSummary o,
            Runnable onDone) {

        EditText reason = new EditText(activity);
        reason.setHint("Reason (shown to the student)");
        reason.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                | InputType.TYPE_TEXT_FLAG_MULTI_LINE);

        int pad = Math.round(20
                * activity.getResources().getDisplayMetrics().density);

        android.widget.FrameLayout box = new android.widget.FrameLayout(activity);
        box.setPadding(pad, pad / 2, pad, 0);
        box.addView(reason);

        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setTitle("Cancel order " + o.orderNumber)
                .setMessage("This order has no verified payment. The student "
                        + "will be notified.")
                .setView(box)
                .setNegativeButton("Keep order", null)
                .setPositiveButton("Cancel order", null)
                .create();

        dialog.show();

        // Keep the dialog open until a reason has been typed.
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {

            String text = reason.getText().toString().trim();

            if (text.isEmpty()) {
                reason.setError("Please enter a reason");
                return;
            }

            dialog.dismiss();

            run(activity,
                    () -> new OrderRepository(token)
                            .cancelUnpaidOrder(o.orderId, text),
                    o.orderNumber + " cancelled.",
                    onDone);
        });
    }

    // ------------------------------------------------------------------

    private interface Action {
        void run() throws Exception;
    }

    private static void run(Activity activity, Action action,
                            String success, Runnable onDone) {

        new Thread(() -> {
            try {
                action.run();

                activity.runOnUiThread(() -> {
                    Toast.makeText(activity, success,
                            Toast.LENGTH_SHORT).show();

                    if (onDone != null) {
                        onDone.run();
                    }
                });

            } catch (Exception e) {
                activity.runOnUiThread(() -> Toast.makeText(activity,
                        OrderRepository.friendlyError(e),
                        Toast.LENGTH_LONG).show());
            }
        }, "staff-order-action").start();
    }
}
