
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

public class StudentMainActivity extends AppCompatActivity {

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

    private void openFragment(Fragment fragment, TextView selectedItem) {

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
