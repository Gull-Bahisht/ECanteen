
package com.example.e_canteen.repository;

import com.example.e_canteen.SupabaseClient;
import com.example.e_canteen.model.Order;
import com.example.e_canteen.model.OrderItem;
import com.example.e_canteen.model.OrderStatus;
import com.example.e_canteen.model.PaymentStatus;

import org.json.JSONArray;
import org.json.JSONObject;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class SupabaseOrderRepository implements OrderRepository {

    private final String accessToken;

    public SupabaseOrderRepository(String accessToken) {
        this.accessToken = accessToken;
    }

    // STUDENT: Fetch only the logged-in student's orders
    @Override
    public List<Order> getStudentOrders(String studentId) throws Exception {

        String encodedStudentId = URLEncoder.encode(
                studentId, StandardCharsets.UTF_8.name());

        String endpoint = "/rest/v1/orders"
                + "?select=order_id,order_number,student_id,"
                + "pickup_slot_id,total_amount,order_status,"
                + "payment_status,order_date,is_paid"
                + "&student_id=eq." + encodedStudentId
                + "&order=order_date.desc";

        return fetchOrders(endpoint);
    }

    // STAFF: Fetch all orders
    @Override
    public List<Order> getAllOrders() throws Exception {

        String endpoint = "/rest/v1/orders"
                + "?select=order_id,order_number,student_id,"
                + "pickup_slot_id,total_amount,order_status,"
                + "payment_status,order_date,is_paid"
                + "&order=order_date.desc";

        return fetchOrders(endpoint);
    }

    // Common method to convert database records into Order objects
    private List<Order> fetchOrders(String endpoint) throws Exception {

        List<Order> orders = new ArrayList<>();

        JSONArray response = SupabaseClient.getArray(
                endpoint, accessToken);

        for (int i = 0; i < response.length(); i++) {

            JSONObject object = response.getJSONObject(i);

            String orderId = object.getString("order_id");
            String orderNumber = object.getString("order_number");
            String studentId = object.getString("student_id");

            String pickupSlotId = object.isNull("pickup_slot_id")
                    ? null
                    : object.getString("pickup_slot_id");

            Order order = new Order(
                    orderId,
                    orderNumber,
                    studentId,
                    pickupSlotId
            );

            order.updateStatus(
                    OrderStatus.valueOf(object.getString("order_status"))
            );

            order.setPaymentStatus(
                    PaymentStatus.valueOf(object.getString("payment_status"))
            );

            order.setTotalAmount(
                    new BigDecimal(object.getString("total_amount"))
            );

            // Read cash collection status
            order.setPaid(object.optBoolean("is_paid", false));

            loadOrderItems(order);
            loadPickupDetails(order, object);

            orders.add(order);
        }

        return orders;
    }

    // STAFF: Update order status in Supabase
    @Override
    public void updateOrderStatus(
            String orderId, OrderStatus status) throws Exception {

        String encodedOrderId = URLEncoder.encode(
                orderId, StandardCharsets.UTF_8.name());

        String endpoint = "/rest/v1/orders"
                + "?order_id=eq." + encodedOrderId;

        JSONObject body = new JSONObject();
        body.put("order_status", status.name());

        SupabaseClient.requestArray(
                endpoint,
                "PATCH",
                body,
                accessToken,
                "return=representation"
        );
    }

    // STAFF: Mark cash as collected
    @Override
    public void markOrderPaid(String orderId) throws Exception {

        String encodedOrderId = URLEncoder.encode(
                orderId, StandardCharsets.UTF_8.name());

        String endpoint = "/rest/v1/orders"
                + "?order_id=eq." + encodedOrderId;

        JSONObject body = new JSONObject();
        body.put("is_paid", true);

        SupabaseClient.requestArray(
                endpoint,
                "PATCH",
                body,
                accessToken,
                "return=representation"
        );
    }

    // Fetch individual items belonging to an order
    private void loadOrderItems(Order order) throws Exception {

        String encodedOrderId = URLEncoder.encode(
                order.getOrderId(),
                StandardCharsets.UTF_8.name());

        String endpoint = "/rest/v1/order_items"
                + "?select=order_item_id,item_id,item_name,"
                + "quantity,unit_price"
                + "&order_id=eq." + encodedOrderId;

        JSONArray items = SupabaseClient.getArray(
                endpoint, accessToken);

        for (int i = 0; i < items.length(); i++) {

            JSONObject itemObject = items.getJSONObject(i);

            String orderItemId =
                    itemObject.getString("order_item_id");

            String itemId = itemObject.isNull("item_id")
                    ? null
                    : itemObject.getString("item_id");

            String itemName =
                    itemObject.getString("item_name");

            int quantity = itemObject.getInt("quantity");

            BigDecimal unitPrice = new BigDecimal(
                    itemObject.getString("unit_price"));

            OrderItem item = new OrderItem(
                    orderItemId,
                    itemId,
                    itemName,
                    quantity,
                    unitPrice
            );

            order.addOrderItem(item);
        }
    }

    // Fetch pickup date and time
    private void loadPickupDetails(
            Order order, JSONObject orderObject) throws Exception {

        if (order.getPickupSlotId() == null) {

            order.setOrderDetails(
                    orderObject.getString("order_date"),
                    null,
                    null
            );

            return;
        }

        String encodedSlotId = URLEncoder.encode(
                order.getPickupSlotId(),
                StandardCharsets.UTF_8.name());

        String endpoint = "/rest/v1/pickup_slots"
                + "?select=start_time,end_time"
                + "&slot_id=eq." + encodedSlotId;

        JSONArray slots = SupabaseClient.getArray(
                endpoint, accessToken);

        String startTime = null;
        String endTime = null;

        if (slots.length() > 0) {

            JSONObject slot = slots.getJSONObject(0);

            startTime = slot.getString("start_time");
            endTime = slot.getString("end_time");
        }

        order.setOrderDetails(
                orderObject.getString("order_date"),
                startTime,
                endTime
        );
    }
}
