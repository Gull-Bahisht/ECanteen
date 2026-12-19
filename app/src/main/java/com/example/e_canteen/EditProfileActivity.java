
package com.example.e_canteen;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class EditProfileActivity extends AppCompatActivity {

    private EditText etFullName, etEmail, etPhone;
    private Button btnSave, btnCancel;

    private ExecutorService executor;

    private String userId;
    private String accessToken;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_profile);

        etFullName = findViewById(R.id.etEditFullName);
        etEmail = findViewById(R.id.etEditEmail);
        etPhone = findViewById(R.id.etEditPhone);

        btnSave = findViewById(R.id.btnSaveProfile);
        btnCancel = findViewById(R.id.btnCancelEditProfile);

        executor = Executors.newSingleThreadExecutor();

        SharedPreferences preferences =
                getSharedPreferences(
                        "ECanteenSession",
                        MODE_PRIVATE
                );

        userId = preferences.getString("USER_ID", null);
        accessToken = preferences.getString("ACCESS_TOKEN", null);

        btnSave.setOnClickListener(v -> saveProfile());

        btnCancel.setOnClickListener(v -> finish());

        loadProfile();
    }

    // LOAD EXISTING STUDENT INFORMATION
    private void loadProfile() {

        if (userId == null || accessToken == null
                || accessToken.isEmpty()) {

            Toast.makeText(
                    this,
                    "Please log in again.",
                    Toast.LENGTH_LONG
            ).show();

            finish();
            return;
        }

        btnSave.setEnabled(false);

        executor.execute(() -> {

            try {

                JSONObject profile = SupabaseClient.getUserProfile(
                        userId,
                        accessToken
                );

                String name = profile.optString(
                        "full_name",
                        ""
                );

                String email = profile.optString(
                        "email",
                        ""
                );

                String phone = profile.isNull("phone_number")
                        ? ""
                        : profile.optString("phone_number", "");

                runOnUiThread(() -> {

                    if (isFinishing() || isDestroyed()) return;

                    etFullName.setText(name);
                    etEmail.setText(email);
                    etPhone.setText(phone);

                    btnSave.setEnabled(true);
                });

            } catch (Exception e) {

                runOnUiThread(() -> {

                    if (isFinishing() || isDestroyed()) return;

                    Toast.makeText(
                            this,
                            "Unable to load profile: " + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();

                    btnSave.setEnabled(true);
                });
            }
        });
    }

    // SAVE UPDATED PROFILE TO SUPABASE
    private void saveProfile() {

        String name = etFullName.getText()
                .toString()
                .trim();

        String phone = etPhone.getText()
                .toString()
                .trim();

        if (name.isEmpty()) {

            etFullName.setError("Please enter your name");
            etFullName.requestFocus();
            return;
        }

        if (name.length() < 2) {

            etFullName.setError("Name must contain at least 2 characters");
            etFullName.requestFocus();
            return;
        }

        if (!phone.isEmpty() && phone.length() < 7) {

            etPhone.setError("Please enter a valid phone number");
            etPhone.requestFocus();
            return;
        }

        btnSave.setEnabled(false);
        btnSave.setText("Saving...");

        executor.execute(() -> {

            try {

                JSONObject updateBody = new JSONObject();

                updateBody.put("full_name", name);
                updateBody.put("phone_number", phone);

                String endpoint =
                        "/rest/v1/profiles?id=eq." + userId;

                JSONArray result = SupabaseClient.requestArray(
                        endpoint,
                        "PATCH",
                        updateBody,
                        accessToken,
                        "return=representation"
                );

                if (result.length() == 0) {
                    throw new Exception(
                            "Profile was not updated. Please check your permissions."
                    );
                }

                runOnUiThread(() -> {

                    if (isFinishing() || isDestroyed()) return;

                    Toast.makeText(
                            this,
                            "Profile updated successfully!",
                            Toast.LENGTH_SHORT
                    ).show();

                    finish();
                });

            } catch (Exception e) {

                runOnUiThread(() -> {

                    if (isFinishing() || isDestroyed()) return;

                    Toast.makeText(
                            this,
                            "Update failed: " + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();

                    btnSave.setEnabled(true);
                    btnSave.setText("Save Changes");
                });
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        if (executor != null) {
            executor.shutdownNow();
        }
    }
}
