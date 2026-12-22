package com.example.e_canteen.repository;

import com.example.e_canteen.SupabaseClient;
import com.example.e_canteen.SupabaseConfig;
import com.example.e_canteen.model.OrderSummary;
import com.example.e_canteen.model.PaymentStatus;

import org.json.JSONArray;
import org.json.JSONObject;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/**
 * Orders and payment-receipt operations against Supabase.
 * Every method is blocking: call it from a background thread.
 */
public class OrderRepository {

    public static final String RECEIPT_BUCKET = "payment-receipts";

    private static final String ORDER_SELECT =
            "order_id,order_number,student_name,total_amount,order_status,pickup_time,"
                    + "payment_status,created_at,"
                    + "order_items(item_name,quantity),"
                    + "payment_receipts(receipt_id,image_path,transaction_id,"
                    + "amount_paid,verification_status,remarks,upload_date)";

    private final String accessToken;

    public OrderRepository(String accessToken) {
        this.accessToken = accessToken;
    }

    // ------------------------------------------------------------------
    // Reading orders
    // ------------------------------------------------------------------

    /** All orders of one student, newest first. */
    public List<OrderSummary> getStudentOrders(String studentId)
            throws Exception {

        return fetch("/rest/v1/orders?student_id=eq." + studentId
                + "&select=" + ORDER_SELECT
                + "&order=created_at.desc&limit=100");
    }

    /** All orders (staff only - enforced by row level security). */
    public List<OrderSummary> getAllOrders() throws Exception {

        return fetch("/rest/v1/orders?select=" + ORDER_SELECT
                + "&order=created_at.desc&limit=300");
    }

    public OrderSummary getOrder(String orderId) throws Exception {

        List<OrderSummary> list = fetch("/rest/v1/orders?order_id=eq."
                + orderId + "&select=" + ORDER_SELECT);

        if (list.isEmpty()) {
            throw new Exception("Order not found.");
        }

        return list.get(0);
    }

    private List<OrderSummary> fetch(String endpoint) throws Exception {

        JSONArray rows = SupabaseClient.requestArray(
                endpoint, "GET", null, accessToken, null);

        List<OrderSummary> result = new ArrayList<>();

        for (int i = 0; i < rows.length(); i++) {
            result.add(parse(rows.getJSONObject(i)));
        }

        return result;
    }

    private static OrderSummary parse(JSONObject o) throws Exception {

        StringBuilder items = new StringBuilder();
        java.util.Map<String, Integer> quantities =
                new java.util.LinkedHashMap<>();
        JSONArray itemArray = o.optJSONArray("order_items");

        if (itemArray != null) {
            for (int i = 0; i < itemArray.length(); i++) {
                JSONObject item = itemArray.getJSONObject(i);

                if (items.length() > 0) {
                    items.append("\n");
                }

                String itemName = item.optString("item_name");
                Integer prev = quantities.get(itemName);
                quantities.put(itemName, (prev == null ? 0 : prev)
                        + item.optInt("quantity"));

                items.append(itemName)
                        .append(" \u00D7 ")
                        .append(item.optInt("quantity"));
            }
        }

        // Pick the most recent receipt (re-uploads after a rejection)
        JSONObject latest = null;
        JSONArray receipts = o.optJSONArray("payment_receipts");

        if (receipts != null) {
            for (int i = 0; i < receipts.length(); i++) {
                JSONObject r = receipts.getJSONObject(i);

                if (latest == null
                        || r.optString("upload_date")
                        .compareTo(latest.optString("upload_date")) > 0) {
                    latest = r;
                }
            }
        }

        return new OrderSummary(
                o.getString("order_id"),
                o.optString("order_number"),
                o.isNull("student_name") ? "" : o.optString("student_name"),
                o.optString("order_status"),
                o.optString("created_at"),
                items.toString(),
                new BigDecimal(o.optString("total_amount", "0")),
                parseStatus(o.optString("payment_status")),
                latest == null ? null : latest.getString("receipt_id"),
                latest == null ? null : latest.optString("image_path"),
                latest == null ? null : latest.optString("transaction_id"),
                latest == null || latest.isNull("amount_paid")
                        ? null
                        : new BigDecimal(latest.optString("amount_paid")),
                latest == null
                        ? null
                        : parseStatus(latest.optString("verification_status")),
                latest == null || latest.isNull("remarks")
                        ? null
                        : latest.optString("remarks"),
                o.isNull("pickup_time") ? null : o.optString("pickup_time"),
                quantities
        );
    }

    private static PaymentStatus parseStatus(String value) {
        try {
            return PaymentStatus.valueOf(value);
        } catch (Exception e) {
            return PaymentStatus.Pending;
        }
    }

    // ------------------------------------------------------------------
    // Student actions
    // ------------------------------------------------------------------

    /**
     * Turns the student's cart into an order to be collected at the given
     * time. Returns the new order id.
     */
    public String placeOrderFromCart(Date pickupTime) throws Exception {

        SimpleDateFormat utc = new SimpleDateFormat(
                "yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US);
        utc.setTimeZone(TimeZone.getTimeZone("UTC"));

        JSONObject body = new JSONObject();
        body.put("p_pickup_time", utc.format(pickupTime));

        JSONArray result = SupabaseClient.requestArray(
                "/rest/v1/rpc/place_order_from_cart",
                "POST",
                body,
                accessToken,
                null);

        if (result.length() == 0) {
            throw new Exception("Could not place your order.");
        }

        return result.getJSONObject(0).getString("new_order_id");
    }

    /** Uploads the screenshot into the private storage bucket. */
    public void uploadReceiptImage(String path, byte[] jpegBytes)
            throws Exception {

        OkHttpClient client = SupabaseClient.http();

        Request request = new Request.Builder()
                .url(SupabaseConfig.PROJECT_URL
                        + "/storage/v1/object/" + RECEIPT_BUCKET + "/" + path)
                .addHeader("apikey", SupabaseConfig.PUBLISHABLE_KEY)
                .addHeader("Authorization", "Bearer " + accessToken)
                .post(RequestBody.create(
                        jpegBytes, MediaType.get("image/jpeg")))
                .build();

        try (Response response = client.newCall(request).execute()) {

            if (!response.isSuccessful()) {
                String body = response.body() != null
                        ? response.body().string() : "";

                throw new Exception("Upload failed. HTTP "
                        + response.code() + ": " + body);
            }
        }
    }

    /** Records the receipt and puts the order's payment back to Pending. */
    public void submitReceipt(String orderId, String imagePath,
                              String transactionId, BigDecimal amountPaid)
            throws Exception {

        JSONObject body = new JSONObject();
        body.put("p_order_id", orderId);
        body.put("p_image_path", imagePath);
        body.put("p_transaction_id", transactionId);
        body.put("p_amount_paid", amountPaid);

        SupabaseClient.requestArray(
                "/rest/v1/rpc/submit_payment_receipt",
                "POST", body, accessToken, null);
    }

    // ------------------------------------------------------------------
    // Staff action
    // ------------------------------------------------------------------

    public void reviewPayment(String receiptId, PaymentStatus status,
                              String remarks) throws Exception {

        JSONObject body = new JSONObject();
        body.put("p_receipt_id", receiptId);
        body.put("p_status", status.name());
        body.put("p_remarks", remarks == null ? "" : remarks);

        SupabaseClient.requestArray(
                "/rest/v1/rpc/review_payment",
                "POST", body, accessToken, null);
    }

    /** Staff: sends the student a reminder to upload a payment receipt. */
    public void requestPaymentReceipt(String orderId) throws Exception {

        JSONObject body = new JSONObject();
        body.put("p_order_id", orderId);

        SupabaseClient.requestArray(
                "/rest/v1/rpc/request_payment_receipt",
                "POST", body, accessToken, null);
    }

    /** Staff: cancels an unpaid order (a reason is required). */
    public void cancelUnpaidOrder(String orderId, String reason)
            throws Exception {

        JSONObject body = new JSONObject();
        body.put("p_order_id", orderId);
        body.put("p_reason", reason);

        SupabaseClient.requestArray(
                "/rest/v1/rpc/cancel_unpaid_order",
                "POST", body, accessToken, null);
    }

    /** Moves a paid order to Preparing, Ready or Completed. */
    public void updateOrderStatus(String orderId, String status)
            throws Exception {

        JSONObject body = new JSONObject();
        body.put("p_order_id", orderId);
        body.put("p_status", status);

        SupabaseClient.requestArray(
                "/rest/v1/rpc/update_order_status",
                "POST", body, accessToken, null);
    }

    // ------------------------------------------------------------------

    /** Extracts the readable message from a Supabase error. */
    public static String friendlyError(Exception e) {

        String message = e.getMessage();

        if (message == null) {
            return "Something went wrong. Please try again.";
        }

        int start = message.indexOf('{');

        if (start >= 0) {
            try {
                JSONObject json = new JSONObject(message.substring(start));
                String text = json.optString("message", "");

                if (!text.isEmpty()) {
                    return text;
                }
            } catch (Exception ignored) {
                // fall through to the raw message
            }
        }

        return message;
    }
}
