package com.example.e_canteen;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.e_canteen.model.Notification;
import com.example.e_canteen.notification.NotificationCenter;
import com.example.e_canteen.notification.NotificationObserver;
import com.example.e_canteen.util.SessionManager;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class StudentProfileFragment extends Fragment
        implements NotificationObserver {

    private TextView tvAvatar;
    private TextView tvHeaderName;
    private TextView tvHeaderEmail;
    private TextView tvFullName;
    private TextView tvEmail;
    private TextView tvPhone;
    private TextView btnNotifications;

    private ExecutorService executor;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        View view = inflater.inflate(
                R.layout.fragment_student_profile,
                container,
                false
        );

        tvAvatar = view.findViewById(R.id.tvStudentAvatar);
        tvHeaderName = view.findViewById(R.id.tvStudentProfileName);
        tvHeaderEmail = view.findViewById(R.id.tvStudentProfileEmail);
        tvFullName = view.findViewById(R.id.tvStudentFullName);
        tvEmail = view.findViewById(R.id.tvStudentEmail);
        tvPhone = view.findViewById(R.id.tvStudentPhone);

        btnNotifications = view.findViewById(R.id.btnStudentNotifications);
        btnNotifications.setOnClickListener(v -> {
            if (getActivity() instanceof StudentMainActivity) {
                ((StudentMainActivity) getActivity()).openNotifications();
            }
        });

        view.findViewById(R.id.btnStudentLogout).setOnClickListener(v ->
                SessionManager.confirmLogout(requireActivity()));

        SharedPreferences prefs = requireActivity().getSharedPreferences(
                "ECanteenSession", Context.MODE_PRIVATE);

        // Show the logged-in account straight away...
        show(prefs.getString("USER_NAME", ""),
                prefs.getString("USER_EMAIL", ""),
                null);

        // ...then fill in the rest (phone number) from the profile row.
        String userId = prefs.getString("USER_ID", null);
        String token = prefs.getString("ACCESS_TOKEN", null);

        if (userId != null && token != null) {
            executor = Executors.newSingleThreadExecutor();

            executor.execute(() -> {
                try {
                    JSONArray rows = SupabaseClient.requestArray(
                            "/rest/v1/profiles?id=eq." + userId
                                    + "&select=full_name,email,phone_number",
                            "GET", null, token, null);

                    if (rows.length() == 0) {
                        return;
                    }

                    JSONObject p = rows.getJSONObject(0);
                    String name = p.optString("full_name", "").trim();
                    String email = p.optString("email", "").trim();
                    String phone = p.isNull("phone_number")
                            ? null : p.optString("phone_number", "").trim();

                    if (!isAdded() || getActivity() == null) {
                        return;
                    }

                    getActivity().runOnUiThread(() -> {
                        if (tvFullName == null) {
                            return;
                        }
                        show(name.isEmpty()
                                        ? prefs.getString("USER_NAME", "")
                                        : name,
                                email.isEmpty()
                                        ? prefs.getString("USER_EMAIL", "")
                                        : email,
                                phone);
                    });

                } catch (Exception e) {
                    android.util.Log.e("PROFILE_ERROR",
                            "Failed to load profile", e);
                }
            });
        }

        return view;
    }

    private void show(String name, String email, @Nullable String phone) {

        tvHeaderName.setText(name);
        tvFullName.setText(name);
        tvHeaderEmail.setText(email);
        tvEmail.setText(email);

        tvAvatar.setText(name.isEmpty()
                ? "?"
                : name.substring(0, 1).toUpperCase(Locale.ROOT));

        if (phone != null) {
            tvPhone.setText(phone.isEmpty() ? "Not added" : phone);
        }
    }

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

    // Observer: show how many notifications are unread on the row.
    @Override
    public void onNotificationsChanged(List<Notification> notifications,
                                       int unreadCount) {

        if (btnNotifications == null) {
            return;
        }

        btnNotifications.setText(unreadCount > 0
                ? "Notifications  (" + unreadCount + " new)               ›"
                : "Notifications                         ›");
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();

        if (executor != null) {
            executor.shutdownNow();
            executor = null;
        }

        tvAvatar = null;
        tvHeaderName = null;
        tvHeaderEmail = null;
        tvFullName = null;
        tvEmail = null;
        tvPhone = null;
        btnNotifications = null;
    }
}
