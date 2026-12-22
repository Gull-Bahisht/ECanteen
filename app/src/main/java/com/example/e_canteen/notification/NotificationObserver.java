package com.example.e_canteen.notification;

import com.example.e_canteen.model.Notification;

import java.util.List;

/**
 * Observer in the Observer pattern. Anything that wants to react to the
 * student's notifications (a screen, a badge, a pop-up) implements this and
 * registers with the {@link NotificationSubject}.
 *
 * All callbacks arrive on the main (UI) thread.
 */
public interface NotificationObserver {

    /** The full list changed (newest first). Also called right after registering. */
    void onNotificationsChanged(List<Notification> notifications,
                                int unreadCount);

    /** A notification that was not seen before has just arrived. */
    default void onNewNotification(Notification notification) {
    }

    /** Loading or updating notifications failed. */
    default void onNotificationError(String message) {
    }
}
