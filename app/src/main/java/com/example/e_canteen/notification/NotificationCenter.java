package com.example.e_canteen.notification;

import android.os.Handler;
import android.os.Looper;

import com.example.e_canteen.model.Notification;
import com.example.e_canteen.repository.NotificationRepository;
import com.example.e_canteen.repository.OrderRepository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * The concrete subject. A single instance holds the logged-in student's
 * notifications and tells every registered {@link NotificationObserver}
 * whenever they change.
 *
 * It checks the server every few seconds, but only while at least one
 * observer is registered, so nothing runs in the background when the student
 * screens are not visible.
 */
public final class NotificationCenter implements NotificationSubject {

    private static final long POLL_SECONDS = 10;

    private static final NotificationCenter INSTANCE =
            new NotificationCenter();

    public static NotificationCenter getInstance() {
        return INSTANCE;
    }

    private final List<NotificationObserver> observers =
            new CopyOnWriteArrayList<>();

    private final Handler mainHandler =
            new Handler(Looper.getMainLooper());

    private ScheduledExecutorService scheduler;

    // --- state (guarded by "this") ---
    private String studentId;
    private String token;
    private List<Notification> notifications = new ArrayList<>();
    private final Set<String> knownIds = new HashSet<>();
    private boolean loadedOnce = false;

    private NotificationCenter() {
    }

    // ------------------------------------------------------------------
    // Session
    // ------------------------------------------------------------------

    /** Call when a student is logged in. Switching student clears old data. */
    public synchronized void configure(String studentId, String token) {

        boolean sameStudent = studentId != null
                && studentId.equals(this.studentId);

        this.studentId = studentId;
        this.token = token;

        if (!sameStudent) {
            clearState();
        }
    }

    /** Call on logout. */
    public synchronized void reset() {
        stopPolling();
        this.studentId = null;
        this.token = null;
        clearState();
    }

    private void clearState() {
        notifications = new ArrayList<>();
        knownIds.clear();
        loadedOnce = false;
    }

    // ------------------------------------------------------------------
    // Subject
    // ------------------------------------------------------------------

    @Override
    public synchronized void registerObserver(NotificationObserver observer) {

        if (observer == null || observers.contains(observer)) {
            return;
        }

        observers.add(observer);

        // Give the newcomer what we already have.
        if (loadedOnce) {
            final List<Notification> snapshot = snapshot();
            final int unread = unreadCount(snapshot);
            mainHandler.post(() -> {
                if (observers.contains(observer)) {
                    observer.onNotificationsChanged(snapshot, unread);
                }
            });
        }

        if (observers.size() == 1) {
            startPolling();
        }
    }

    @Override
    public synchronized void removeObserver(NotificationObserver observer) {

        observers.remove(observer);

        if (observers.isEmpty()) {
            stopPolling();
        }
    }

    private void startPolling() {

        if (scheduler != null && !scheduler.isShutdown()) {
            return;
        }

        scheduler = Executors.newSingleThreadScheduledExecutor();
        scheduler.scheduleWithFixedDelay(
                this::poll, 0, POLL_SECONDS, TimeUnit.SECONDS);
    }

    private void stopPolling() {

        if (scheduler != null) {
            scheduler.shutdownNow();
            scheduler = null;
        }
    }

    // ------------------------------------------------------------------
    // Loading
    // ------------------------------------------------------------------

    /** Checks the server now (e.g. pull to refresh). */
    public synchronized void refresh() {

        if (scheduler != null && !scheduler.isShutdown()) {
            scheduler.execute(this::poll);
        }
    }

    private void poll() {

        final String id;
        final String accessToken;

        synchronized (this) {
            id = studentId;
            accessToken = token;
        }

        if (id == null || accessToken == null) {
            return;
        }

        try {
            List<Notification> fresh =
                    new NotificationRepository(accessToken)
                            .getNotifications(id);

            final List<Notification> added = new ArrayList<>();
            final List<Notification> snapshot;
            final int unread;

            synchronized (this) {

                // The student may have logged out / switched while loading.
                if (!id.equals(studentId)) {
                    return;
                }

                // Don't let a poll overwrite a read-mark that is in flight.
                for (Notification n : fresh) {
                    Notification old = find(notifications, n.getNotificationId());
                    if (old != null && old.isRead() && !n.isRead()) {
                        n.markAsRead();
                    }
                }

                if (loadedOnce) {
                    for (Notification n : fresh) {
                        if (!knownIds.contains(n.getNotificationId())
                                && !n.isRead()) {
                            added.add(n);
                        }
                    }
                }

                for (Notification n : fresh) {
                    knownIds.add(n.getNotificationId());
                }

                notifications = fresh;
                loadedOnce = true;

                snapshot = snapshot();
                unread = unreadCount(snapshot);
            }

            Collections.reverse(added); // oldest first
            notifyChanged(snapshot, unread, added);

        } catch (Exception e) {
            android.util.Log.e("NOTIF_ERROR", "Failed to load", e);
            notifyError(OrderRepository.friendlyError(e));
        }
    }

    // ------------------------------------------------------------------
    // Actions
    // ------------------------------------------------------------------

    public void markAsRead(String notificationId) {

        final String accessToken;
        final List<Notification> snapshot;
        final int unread;

        synchronized (this) {
            Notification n = find(notifications, notificationId);

            if (n == null || n.isRead()) {
                return;
            }

            n.markAsRead();
            accessToken = token;
            snapshot = snapshot();
            unread = unreadCount(snapshot);
        }

        notifyChanged(snapshot, unread, Collections.emptyList());

        runInBackground(() -> {
            try {
                new NotificationRepository(accessToken)
                        .markAsRead(notificationId);
            } catch (Exception e) {
                notifyError(OrderRepository.friendlyError(e));
            }
        });
    }

    public void markAllAsRead() {

        final String accessToken;
        final String id;
        final List<Notification> snapshot;

        synchronized (this) {
            boolean any = false;

            for (Notification n : notifications) {
                if (!n.isRead()) {
                    n.markAsRead();
                    any = true;
                }
            }

            if (!any) {
                return;
            }

            accessToken = token;
            id = studentId;
            snapshot = snapshot();
        }

        notifyChanged(snapshot, 0, Collections.emptyList());

        runInBackground(() -> {
            try {
                new NotificationRepository(accessToken).markAllAsRead(id);
            } catch (Exception e) {
                notifyError(OrderRepository.friendlyError(e));
            }
        });
    }

    // ------------------------------------------------------------------
    // Notifying observers (always on the main thread)
    // ------------------------------------------------------------------

    private void notifyChanged(List<Notification> snapshot, int unread,
                               List<Notification> added) {

        mainHandler.post(() -> {
            for (NotificationObserver o : observers) {
                o.onNotificationsChanged(snapshot, unread);

                for (Notification n : added) {
                    o.onNewNotification(n);
                }
            }
        });
    }

    private void notifyError(String message) {

        mainHandler.post(() -> {
            for (NotificationObserver o : observers) {
                o.onNotificationError(message);
            }
        });
    }

    // ------------------------------------------------------------------

    private void runInBackground(Runnable r) {
        new Thread(r, "notification-update").start();
    }

    private List<Notification> snapshot() {
        return new ArrayList<>(notifications);
    }

    private static int unreadCount(List<Notification> list) {
        int n = 0;
        for (Notification x : list) {
            if (!x.isRead()) {
                n++;
            }
        }
        return n;
    }

    private static Notification find(List<Notification> list, String id) {
        for (Notification n : list) {
            if (n.getNotificationId().equals(id)) {
                return n;
            }
        }
        return null;
    }
}
