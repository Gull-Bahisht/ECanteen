package com.example.e_canteen;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.e_canteen.model.Notification;
import com.example.e_canteen.model.NotificationType;
import com.example.e_canteen.notification.NotificationCenter;
import com.example.e_canteen.notification.NotificationObserver;
import com.example.e_canteen.util.OrderUi;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Shows the student's notifications. It is an observer: it never loads
 * anything itself, it just redraws whenever the NotificationCenter tells it
 * the list changed.
 */
public class StudentNotificationsFragment extends Fragment
        implements NotificationObserver {

    private LinearLayout llNotifications;
    private TextView tvEmpty;
    private TextView tvSummary;
    private TextView btnMarkAll;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        View view = inflater.inflate(
                R.layout.fragment_student_notifications, container, false);

        llNotifications = view.findViewById(R.id.llNotifications);
        tvEmpty = view.findViewById(R.id.tvNotificationsEmpty);
        tvSummary = view.findViewById(R.id.tvNotificationsSummary);
        btnMarkAll = view.findViewById(R.id.btnMarkAllRead);

        view.findViewById(R.id.btnBackFromNotifications).setOnClickListener(
                v -> requireActivity().getOnBackPressedDispatcher()
                        .onBackPressed());

        btnMarkAll.setOnClickListener(v ->
                NotificationCenter.getInstance().markAllAsRead());

        return view;
    }

    // Register while visible, unregister when not.
    @Override
    public void onStart() {
        super.onStart();
        NotificationCenter.getInstance().registerObserver(this);
    }

    @Override
    public void onStop() {
        super.onStop();
        NotificationCenter.getInstance().removeObserver(this);
    }

    // ------------------------------------------------------------------
    // NotificationObserver
    // ------------------------------------------------------------------

    @Override
    public void onNotificationsChanged(List<Notification> notifications,
                                       int unreadCount) {

        if (!isAdded() || llNotifications == null) {
            return;
        }

        llNotifications.removeAllViews();

        tvSummary.setText(unreadCount == 0
                ? "You're all caught up"
                : unreadCount + " unread");
        btnMarkAll.setVisibility(unreadCount == 0 ? View.GONE : View.VISIBLE);

        if (notifications.isEmpty()) {
            tvEmpty.setVisibility(View.VISIBLE);
            tvEmpty.setText("No notifications yet.\n"
                    + "Updates about your orders will appear here.");
            return;
        }

        tvEmpty.setVisibility(View.GONE);

        LayoutInflater inflater = LayoutInflater.from(requireContext());
        String lastGroup = null;

        for (Notification n : notifications) {

            String group = isToday(n) ? "Today" : "Earlier";

            if (!group.equals(lastGroup)) {
                llNotifications.addView(sectionHeading(group));
                lastGroup = group;
            }

            View row = inflater.inflate(
                    R.layout.item_notification, llNotifications, false);

            bind(row, n);
            llNotifications.addView(row);
        }
    }

    @Override
    public void onNotificationError(String message) {

        if (!isAdded() || tvEmpty == null) {
            return;
        }

        if (llNotifications.getChildCount() == 0) {
            tvEmpty.setVisibility(View.VISIBLE);
            tvEmpty.setText("Could not load notifications.\n" + message);
        } else {
            Toast.makeText(requireContext(), message,
                    Toast.LENGTH_SHORT).show();
        }
    }

    // ------------------------------------------------------------------
    // Rendering
    // ------------------------------------------------------------------

    private void bind(View row, Notification n) {

        TextView label = row.findViewById(R.id.tvNotifLabel);
        label.setText("●  " + labelFor(n.getNotificationType()));
        label.setTextColor(requireContext()
                .getColor(colorFor(n.getNotificationType())));

        ((TextView) row.findViewById(R.id.tvNotifTitle))
                .setText(titleFor(n.getNotificationType()));
        ((TextView) row.findViewById(R.id.tvNotifMessage))
                .setText(n.getMessage());
        ((TextView) row.findViewById(R.id.tvNotifTime))
                .setText(timeLabel(n));

        row.findViewById(R.id.tvNotifNew).setVisibility(
                n.isRead() ? View.GONE : View.VISIBLE);
        row.setAlpha(n.isRead() ? 0.7f : 1f);

        row.setOnClickListener(v ->
                NotificationCenter.getInstance()
                        .markAsRead(n.getNotificationId()));
    }

    private TextView sectionHeading(String text) {

        TextView tv = new TextView(requireContext());
        tv.setText(text);
        tv.setTextColor(requireContext().getColor(R.color.dark_text));
        tv.setTextSize(18);
        tv.setTypeface(null, android.graphics.Typeface.BOLD);
        tv.setPadding(0, Math.round(22
                * getResources().getDisplayMetrics().density), 0, 0);
        return tv;
    }

    private static String labelFor(NotificationType t) {
        switch (t) {
            case PaymentUpdate:
                return "PAYMENT UPDATE";
            case OrderReceived:
                return "ORDER PLACED";
            default:
                return "ORDER UPDATE";
        }
    }

    private static String titleFor(NotificationType t) {
        switch (t) {
            case OrderReceived:
                return "Order placed";
            case PaymentUpdate:
                return "Payment update";
            case OrderPreparing:
                return "Your order is being prepared!";
            case OrderReady:
                return "Your order is ready for pickup!";
            case OrderCompleted:
                return "Order completed";
            default:
                return "Notification";
        }
    }

    private static int colorFor(NotificationType t) {
        switch (t) {
            case PaymentUpdate:
                return R.color.success;
            case OrderReady:
                return R.color.warning;
            default:
                return R.color.fresh_green;
        }
    }

    private static boolean isToday(Notification n) {

        Date d = OrderUi.parseIso(n.getCreatedAt());

        if (d == null) {
            return true;
        }

        Calendar a = Calendar.getInstance();
        Calendar b = Calendar.getInstance();
        b.setTime(d);

        return a.get(Calendar.YEAR) == b.get(Calendar.YEAR)
                && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR);
    }

    private static String timeLabel(Notification n) {

        Date d = OrderUi.parseIso(n.getCreatedAt());

        if (d == null) {
            return "";
        }

        return new SimpleDateFormat(
                isToday(n) ? "h:mm a" : "d MMM, h:mm a",
                Locale.getDefault()).format(d);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        llNotifications = null;
        tvEmpty = null;
        tvSummary = null;
        btnMarkAll = null;
    }
}
