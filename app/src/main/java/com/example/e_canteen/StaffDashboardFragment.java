
package com.example.e_canteen;

import android.app.Activity;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.e_canteen.util.SessionManager;

public class StaffDashboardFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {

        View view = inflater.inflate(
                R.layout.fragment_staff_dashboard,
                container,
                false
        );

        TextView tvGreeting =
                view.findViewById(R.id.tvStaffGreeting);

        SharedPreferences preferences =
                requireActivity().getSharedPreferences(
                        "ECanteenSession",
                        Activity.MODE_PRIVATE
                );

        String name = preferences.getString(
                "USER_NAME",
                "Staff"
        );

        tvGreeting.setText("Welcome back, " + name + "! 👋");

        view.findViewById(R.id.btnStaffLogout).setOnClickListener(v ->
                SessionManager.confirmLogout(requireActivity()));

        return view;
    }
}
