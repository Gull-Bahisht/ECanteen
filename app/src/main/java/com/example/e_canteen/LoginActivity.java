
package com.example.e_canteen;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class LoginActivity extends Activity {

    private EditText etEmail, etPassword;
    private String userRole;
    private TextView btnLogin;

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        userRole = getIntent().getStringExtra("USER_ROLE");

        if (userRole == null) {
            userRole = "Student";
        }

        TextView tvRole = findViewById(R.id.tvLoginRole);

        etEmail = findViewById(R.id.etLoginEmail);
        etPassword = findViewById(R.id.etLoginPassword);

        TextView btnBack = findViewById(R.id.btnBackFromLogin);
        btnLogin = findViewById(R.id.btnLogin);
        TextView btnRegister = findViewById(R.id.btnGoToRegister);

        tvRole.setText(userRole + " Login");

        btnBack.setOnClickListener(v -> finish());

        btnRegister.setOnClickListener(v -> {

            Intent intent = new Intent(
                    this,
                    RegisterActivity.class
            );

            intent.putExtra("USER_ROLE", userRole);
            startActivity(intent);
        });

        btnLogin.setOnClickListener(v -> validateLogin());
    }

    private void validateLogin() {

        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString();

        if (email.isEmpty()) {
            etEmail.setError("Please enter your email");
            etEmail.requestFocus();
            return;
        }

        if (!android.util.Patterns.EMAIL_ADDRESS
                .matcher(email).matches()) {
            etEmail.setError("Enter a valid email address");
            etEmail.requestFocus();
            return;
        }

        if (password.isEmpty()) {
            etPassword.setError("Please enter your password");
            etPassword.requestFocus();
            return;
        }

        loginWithSupabase(email, password);
    }

    private void loginWithSupabase(
            String email,
            String password
    ) {

        btnLogin.setEnabled(false);
        btnLogin.setText("Logging in...");

        executor.execute(() -> {

            try {

                JSONObject authResponse =
                        SupabaseClient.login(email, password);

                String accessToken =
                        authResponse.getString("access_token");

                String refreshToken =
                        authResponse.optString("refresh_token");

                JSONObject user =
                        authResponse.getJSONObject("user");

                String userId = user.getString("id");

                // Fetch role and full name from profiles table
                JSONObject profile =
                        SupabaseClient.getUserProfile(
                                userId,
                                accessToken
                        );

                String actualRole =
                        profile.getString("role");

                String fullName =
                        profile.optString("full_name", "").trim();

                // Fallback if profile name is empty
                if (fullName.isEmpty()) {
                    JSONObject metadata =
                            user.optJSONObject("user_metadata");

                    if (metadata != null) {
                        fullName = metadata.optString(
                                "full_name",
                                ""
                        ).trim();
                    }
                }

                if (fullName.isEmpty()) {
                    fullName = email.split("@")[0];
                }

                // Check whether the selected login role matches
                // the actual role stored in Supabase
                if (!actualRole.equalsIgnoreCase(userRole)) {
                    throw new Exception(
                            "This account is not registered as "
                                    + userRole + "."
                    );
                }

                // Save session information
                SharedPreferences preferences =
                        getSharedPreferences(
                                "ECanteenSession",
                                MODE_PRIVATE
                        );

                preferences.edit()
                        .putString("ACCESS_TOKEN", accessToken)
                        .putString("REFRESH_TOKEN", refreshToken)
                        .putString("USER_ID", userId)
                        .putString("USER_ROLE", actualRole)
                        .putString("USER_EMAIL", email)
                        .putString("USER_NAME", fullName)
                        .apply();

                runOnUiThread(() -> {

                    Toast.makeText(
                            LoginActivity.this,
                            "Login successful!",
                            Toast.LENGTH_SHORT
                    ).show();

                    openDashboard(actualRole);
                });

            } catch (Exception e) {

                runOnUiThread(() -> {

                    btnLogin.setEnabled(true);
                    btnLogin.setText("Login");

                    Toast.makeText(
                            LoginActivity.this,
                            "Login failed: " + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
            }
        });
    }

    private void openDashboard(String role) {

        Intent intent;

        if (role.equalsIgnoreCase("Student")) {
            intent = new Intent(
                    this,
                    StudentMainActivity.class
            );
        } else {
            intent = new Intent(
                    this,
                    StaffMainActivity.class
            );
        }

        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);
        finish();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }
}
