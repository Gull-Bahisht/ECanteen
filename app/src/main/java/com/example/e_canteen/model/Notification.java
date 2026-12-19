
package com.example.e_canteen.model;

public class Notification {

    private String notificationId;
    private String studentId;
    private String orderId;
    private String message;
    private NotificationType notificationType;
    private boolean isRead;

    public Notification(String notificationId,
                        String studentId,
                        String orderId,
                        String message,
                        NotificationType notificationType,
                        boolean isRead) {

        this.notificationId = notificationId;
        this.studentId = studentId;
        this.orderId = orderId;
        this.message = message;
        this.notificationType = notificationType;
        this.isRead = isRead;
    }

    public String getNotificationId() {
        return notificationId;
    }

    public String getStudentId() {
        return studentId;
    }

    public String getOrderId() {
        return orderId;
    }

    public String getMessage() {
        return message;
    }

    public NotificationType getNotificationType() {
        return notificationType;
    }

    public boolean isRead() {
        return isRead;
    }

    public void markAsRead() {
        isRead = true;
    }
}
