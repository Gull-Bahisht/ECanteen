
package com.example.e_canteen;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class RegisterActivity extends Activity {

    private EditText etName, etEmail, etPassword, etConfirmPassword;
    private EditText etStudentId, etDepartment;
    private EditText etEmployeeId, etPhone;

    private View studentFields, staffFields;
    private String userRole;

    private Button btnRegister;

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        userRole = getIntent().getStringExtra("USER_ROLE");

        if (userRole == null) {
            userRole = "Student";
        }

        etName = findViewById(R.id.etRegisterName);
        etEmail = findViewById(R.id.etRegisterEmail);
        etPassword = findViewById(R.id.etRegisterPassword);
        etConfirmPassword = findViewById(R.id.etConfirmPassword);

        etStudentId = findViewById(R.id.etStudentId);
        etDepartment = findViewById(R.id.etStudentDepartment);

        etEmployeeId = findViewById(R.id.etEmployeeId);
        etPhone = findViewById(R.id.etRegisterPhone);

        studentFields = findViewById(R.id.studentFields);
        staffFields = findViewById(R.id.staffFields);

        TextView tvRole = findViewById(R.id.tvRegisterRole);
        TextView btnBack = findViewById(R.id.btnBackFromRegister);

        btnRegister = findViewById(R.id.btnRegister);

        tvRole.setText(userRole + " Registration");

        if (userRole.equalsIgnoreCase("Student")) {
            studentFields.setVisibility(View.VISIBLE);
            staffFields.setVisibility(View.GONE);
        } else {
            studentFields.setVisibility(View.GONE);
            staffFields.setVisibility(View.VISIBLE);
        }

        btnBack.setOnClickListener(v -> finish());

        btnRegister.setOnClickListener(v -> validateRegistration());
    }

    private void validateRegistration() {

        if (!userRole.equalsIgnoreCase("Student")) {
            Toast.makeText(
                    this,
                    "Staff accounts must be created by an authorized administrator.",
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        String name = etName.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString();
        String confirmPassword =
                etConfirmPassword.getText().toString();

        String studentId =
                etStudentId.getText().toString().trim();

        String department =
                etDepartment.getText().toString().trim();

        if (name.isEmpty()) {
            etName.setError("Enter your name");
            etName.requestFocus();
            return;
        }

        if (email.isEmpty()) {
            etEmail.setError("Enter your email");
            etEmail.requestFocus();
            return;
        }

        if (!android.util.Patterns.EMAIL_ADDRESS
                .matcher(email).matches()) {
            etEmail.setError("Enter a valid email address");
            etEmail.requestFocus();
            return;
        }

        if (password.length() < 8) {
            etPassword.setError(
                    "Password must contain at least 8 characters"
            );
            etPassword.requestFocus();
            return;
        }

        if (!password.equals(confirmPassword)) {
            etConfirmPassword.setError("Passwords do not match");
            etConfirmPassword.requestFocus();
            return;
        }

        if (studentId.isEmpty()) {
            etStudentId.setError("Enter your student ID");
            etStudentId.requestFocus();
            return;
        }

        if (department.isEmpty()) {
            etDepartment.setError("Enter your department");
            etDepartment.requestFocus();
            return;
        }

        registerWithSupabase(
                name,
                email,
                password,
                studentId,
                department
        );
    }

    private void registerWithSupabase(
            String name,
            String email,
            String password,
            String studentId,
            String department
    ) {

        btnRegister.setEnabled(false);
        btnRegister.setText("Creating Account...");

        executor.execute(() -> {

            try {

                JSONObject result =
                        SupabaseClient.registerStudent(
                                name,
                                email,
                                password,
                                studentId,
                                department
                        );

                runOnUiThread(() -> {

                    Toast.makeText(
                            RegisterActivity.this,
                            "Your account has been created successfully. Please log in to continue.",
                            Toast.LENGTH_LONG
                    ).show();

                    Intent intent = new Intent(
                            RegisterActivity.this,
                            LoginActivity.class
                    );

                    intent.putExtra("USER_ROLE", "Student");

                    startActivity(intent);
                    finish();
                });

            } catch (Exception e) {

                runOnUiThread(() -> {

                    btnRegister.setEnabled(true);
                    btnRegister.setText("Register");

                    Toast.makeText(
                            RegisterActivity.this,
                            "Registration failed: " + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();

                });
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }
}
