
package com.example.e_canteen;

import android.os.Bundle;
import android.graphics.Typeface;
import android.view.View;
import android.widget.TextView;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.style.ForegroundColorSpan;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.FragmentManager;

import com.example.e_canteen.model.Notification;
import com.example.e_canteen.notification.NotificationCenter;
import com.example.e_canteen.notification.NotificationObserver;
import com.google.android.material.snackbar.Snackbar;

import java.util.List;
import androidx.fragment.app.Fragment;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

public class StudentMainActivity extends AppCompatActivity
        implements NotificationObserver {

    private TextView navMenu, navCart, navOrders, navProfile;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);

        setContentView(R.layout.activity_student_main);

        View root = findViewById(R.id.mainRoot);

        ViewCompat.setOnApplyWindowInsetsListener(root, (view, windowInsets) -> {

            Insets insets = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars()
            );

            view.setPadding(
                    insets.left,
                    insets.top,
                    insets.right,
                    insets.bottom
            );

            return windowInsets;
        });

        ViewCompat.requestApplyInsets(root);

        // Tell the notification subject which student is logged in.
        SharedPreferences prefs = getSharedPreferences(
                "ECanteenSession", Context.MODE_PRIVATE);

        NotificationCenter.getInstance().configure(
                prefs.getString("USER_ID", null),
                prefs.getString("ACCESS_TOKEN", null));

        navMenu = findViewById(R.id.navMenu);
        navCart = findViewById(R.id.navCart);
        navOrders = findViewById(R.id.navOrders);
        navProfile = findViewById(R.id.navProfile);

        navMenu.setOnClickListener(v ->
                openFragment(new StudentMenuFragment(), navMenu));

        navCart.setOnClickListener(v ->
                openFragment(new CartFragment(), navCart));

        navOrders.setOnClickListener(v ->
                openFragment(new StudentOrdersFragment(), navOrders));

        navProfile.setOnClickListener(v ->
                openFragment(new StudentProfileFragment(), navProfile));

        if (savedInstanceState == null) {
            openFragment(new StudentMenuFragment(), navMenu);
        }
    }

    // Observer registration follows the screen's visibility, so the
    // notification subject only checks the server while students can see it.
    @Override
    protected void onStart() {
        super.onStart();
        NotificationCenter.getInstance().registerObserver(this);
    }

    @Override
    protected void onStop() {
        super.onStop();
        NotificationCenter.getInstance().removeObserver(this);
    }

    // ---- NotificationObserver: unread badge on the Profile tab ----

    @Override
    public void onNotificationsChanged(List<Notification> notifications,
                                       int unreadCount) {

        String label = "\u2659\nProfile";

        if (unreadCount > 0) {
            String text = label + "  \u25CF";
            SpannableString span = new SpannableString(text);
            span.setSpan(new ForegroundColorSpan(getColor(R.color.error)),
                    label.length(), text.length(),
                    Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
            navProfile.setText(span);
        } else {
            navProfile.setText(label);
        }
    }

    // ---- NotificationObserver: pop-up when a new one arrives ----

    @Override
    public void onNewNotification(Notification notification) {

        Snackbar bar = Snackbar.make(
                        findViewById(R.id.mainRoot),
                        notification.getMessage(),
                        Snackbar.LENGTH_LONG)
                .setAction("View", v -> openNotifications())
                .setAnchorView((View) navMenu.getParent());

        bar.show();
    }

    /** Opens the notifications screen (from the Profile tab or the pop-up). */
    public void openNotifications() {

        FragmentManager fm = getSupportFragmentManager();

        fm.popBackStackImmediate(null,
                FragmentManager.POP_BACK_STACK_INCLUSIVE);

        fm.beginTransaction()
                .replace(R.id.studentFragmentContainer,
                        new StudentNotificationsFragment())
                .addToBackStack("notifications")
                .commit();

        updateNavigation(navProfile);
    }

    private void openFragment(Fragment fragment, TextView selectedItem) {

        // Leave the notifications screen if it is open on top.
        getSupportFragmentManager().popBackStackImmediate(null,
                FragmentManager.POP_BACK_STACK_INCLUSIVE);

        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.studentFragmentContainer, fragment)
                .commit();

        updateNavigation(selectedItem);
    }

    private void updateNavigation(TextView selectedItem) {

        TextView[] items = {
                navMenu, navCart, navOrders, navProfile
        };

        for (TextView item : items) {
            item.setTextColor(getColor(R.color.text_secondary));
            item.setTypeface(null, Typeface.NORMAL);
        }

        selectedItem.setTextColor(getColor(R.color.primary));
        selectedItem.setTypeface(null, Typeface.BOLD);
    }
}
