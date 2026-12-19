
package com.example.e_canteen;

import android.os.Bundle;
import android.graphics.Typeface;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

public class StaffMainActivity extends AppCompatActivity {

    private TextView navDashboard, navStaffOrders,
            navStaffMenu, navStaffPickupSlots, navStaffReports;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);

        setContentView(R.layout.activity_staff_main);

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

        navDashboard = findViewById(R.id.navDashboard);
        navStaffOrders = findViewById(R.id.navStaffOrders);
        navStaffMenu = findViewById(R.id.navStaffMenu);
        navStaffPickupSlots = findViewById(R.id.navStaffPickupSlots);
        navStaffReports = findViewById(R.id.navStaffReports);

        navDashboard.setOnClickListener(v ->
                openFragment(new StaffDashboardFragment(), navDashboard));

        navStaffOrders.setOnClickListener(v ->
                openFragment(new StaffOrdersFragment(), navStaffOrders));

        navStaffMenu.setOnClickListener(v ->
                openFragment(new StaffMenuFragment(), navStaffMenu));

        navStaffPickupSlots.setOnClickListener(v ->
                openFragment(new StaffPickupSlotsFragment(), navStaffPickupSlots));

        navStaffReports.setOnClickListener(v ->
                openFragment(new StaffReportsFragment(), navStaffReports));

        if (savedInstanceState == null) {
            openFragment(new StaffDashboardFragment(), navDashboard);
        }
    }

    private void openFragment(Fragment fragment, TextView selectedItem) {

        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.staffFragmentContainer, fragment)
                .commit();

        updateNavigation(selectedItem);
    }

    private void updateNavigation(TextView selectedItem) {

        TextView[] items = {
                navDashboard,
                navStaffOrders,
                navStaffMenu,
                navStaffPickupSlots,
                navStaffReports
        };

        for (TextView item : items) {
            item.setTextColor(getColor(R.color.text_secondary));
            item.setTypeface(null, Typeface.NORMAL);
        }

        selectedItem.setTextColor(getColor(R.color.primary));
        selectedItem.setTypeface(null, Typeface.BOLD);
    }
}
