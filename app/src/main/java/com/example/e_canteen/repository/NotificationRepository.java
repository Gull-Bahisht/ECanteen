package com.example.e_canteen.repository;

import com.example.e_canteen.SupabaseClient;
import com.example.e_canteen.model.Notification;
import com.example.e_canteen.model.NotificationType;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Reads and updates a student's notifications. Blocking: use a background thread. */
public class NotificationRepository {

    private final String accessToken;

    public NotificationRepository(String accessToken) {
        this.accessToken = accessToken;
    }

    /** The student's latest notifications, newest first. */
    public List<Notification> getNotifications(String studentId)
            throws Exception {

        JSONArray rows = SupabaseClient.requestArray(
                "/rest/v1/notifications?student_id=eq." + studentId
                        + "&select=notification_id,student_id,order_id,"
                        + "message,notification_type,created_at,is_read"
                        + "&order=created_at.desc&limit=50",
                "GET", null, accessToken, null);

        List<Notification> list = new ArrayList<>();

        for (int i = 0; i < rows.length(); i++) {
            JSONObject o = rows.getJSONObject(i);

            NotificationType type;

            try {
                type = NotificationType.valueOf(
                        o.getString("notification_type"));
            } catch (IllegalArgumentException e) {
                type = NotificationType.OrderReceived;
            }

            list.add(new Notification(
                    o.getString("notification_id"),
                    o.getString("student_id"),
                    o.isNull("order_id") ? null : o.getString("order_id"),
                    o.getString("message"),
                    type,
                    o.optBoolean("is_read", false),
                    o.isNull("created_at") ? null : o.getString("created_at")));
        }

        return list;
    }

    public void markAsRead(String notificationId) throws Exception {

        JSONObject body = new JSONObject();
        body.put("is_read", true);

        SupabaseClient.requestArray(
                "/rest/v1/notifications?notification_id=eq." + notificationId,
                "PATCH", body, accessToken, "return=minimal");
    }

    public void markAllAsRead(String studentId) throws Exception {

        JSONObject body = new JSONObject();
        body.put("is_read", true);

        SupabaseClient.requestArray(
                "/rest/v1/notifications?student_id=eq." + studentId
                        + "&is_read=eq.false",
                "PATCH", body, accessToken, "return=minimal");
    }
}
