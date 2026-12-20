
package com.example.e_canteen;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;
import android.content.Intent;
import android.content.Context;
import android.widget.Button;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class StudentProfileFragment extends Fragment {

    private static final String TAG = "StudentProfile";

    private Button btnStudentLogout;
    private TextView tvProfileName, tvProfileEmail;
    private TextView tvFullName, tvEmail, tvPhone, tvAvatar;

    private Button btnEditProfile;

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

        tvProfileName = view.findViewById(R.id.tvStudentProfileName);
        tvProfileEmail = view.findViewById(R.id.tvStudentProfileEmail);

        tvFullName = view.findViewById(R.id.tvStudentFullName);
        tvEmail = view.findViewById(R.id.tvStudentEmail);
        tvPhone = view.findViewById(R.id.tvStudentPhone);
        tvAvatar = view.findViewById(R.id.tvStudentAvatar);

        btnEditProfile = view.findViewById(R.id.btnEditStudentProfile);

        btnEditProfile.setOnClickListener(v -> {
            Intent intent = new Intent(
                    requireContext(),
                    EditProfileActivity.class
            );
            startActivity(intent);
        });

        btnStudentLogout = view.findViewById(R.id.btnStudentLogout);

        btnStudentLogout.setOnClickListener(v -> logoutStudent());

        executor = Executors.newSingleThreadExecutor();

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();

        if (executor != null && !executor.isShutdown()) {
            loadStudentProfile();
        }
    }

    private void loadStudentProfile() {

        SharedPreferences preferences =
                requireContext().getSharedPreferences(
                        "ECanteenSession",
                        Context.MODE_PRIVATE
                );

        String userId = preferences.getString("USER_ID", null);
        String accessToken = preferences.getString("ACCESS_TOKEN", null);

        if (userId == null || accessToken == null || accessToken.isEmpty()) {
            Toast.makeText(
                    requireContext(),
                    "Please log in again to view your profile.",
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        executor.execute(() -> {

            try {

                String endpoint =
                        "/rest/v1/profiles?select=full_name,email,student_id,department,phone_number"
                                + "&id=eq." + userId;

                JSONArray result = SupabaseClient.getArray(
                        endpoint,
                        accessToken
                );

                if (result.length() == 0) {
                    throw new Exception("Student profile not found.");
                }

                JSONObject profile = result.getJSONObject(0);

                String name = profile.optString("full_name", "Student");
                String email = profile.optString("email", "Not available");

                String phone = profile.isNull("phone_number")
                        ? ""
                        : profile.optString("phone_number", "");

                if (name.trim().isEmpty()) {
                    name = "Student";
                }

                if (email.trim().isEmpty()) {
                    email = "Not available";
                }

                final String finalName = name;
                final String finalEmail = email;
                final String finalPhone =
                        phone.trim().isEmpty() ? "Not added" : phone;

                if (isAdded()) {
                    requireActivity().runOnUiThread(() -> {

                        if (!isAdded()) return;

                        tvProfileName.setText(finalName);
                        tvProfileEmail.setText(finalEmail);

                        tvFullName.setText(finalName);
                        tvEmail.setText(finalEmail);
                        tvPhone.setText(finalPhone);

                        tvAvatar.setText(
                                finalName.substring(0, 1).toUpperCase()
                        );
                    });
                }

            } catch (Exception e) {

                Log.e(TAG, "Failed to load student profile", e);

                if (isAdded()) {
                    requireActivity().runOnUiThread(() -> {

                        if (!isAdded()) return;

                        Toast.makeText(
                                requireContext(),
                                "Unable to load profile: " + e.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    });
                }
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();

        if (executor != null) {
            executor.shutdownNow();
            executor = null;
        }
    }

    private void logoutStudent() {

        new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                .setTitle("Log Out")
                .setMessage("Are you sure you want to log out?")
                .setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss())
                .setPositiveButton("Log Out", (dialog, which) -> {

                    SharedPreferences preferences =
                            requireContext().getSharedPreferences(
                                    "ECanteenSession",
                                    android.content.Context.MODE_PRIVATE
                            );

                    // Clear the saved student session
                    preferences.edit().clear().apply();

                    // Return to Welcome screen
                    Intent intent = new Intent(
                            requireContext(),
                            WelcomeActivity.class
                    );

                    intent.setFlags(
                            Intent.FLAG_ACTIVITY_NEW_TASK |
                                    Intent.FLAG_ACTIVITY_CLEAR_TASK
                    );

                    startActivity(intent);
                    requireActivity().finish();

                })
                .show();
    }
}
