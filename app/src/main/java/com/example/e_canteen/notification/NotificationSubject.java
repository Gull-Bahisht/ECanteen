package com.example.e_canteen.notification;

/** Subject in the Observer pattern: observers register to be told about changes. */
public interface NotificationSubject {

    void registerObserver(NotificationObserver observer);

    void removeObserver(NotificationObserver observer);
}
