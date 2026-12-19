
package com.example.e_canteen;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;

public class WelcomeActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_welcome);

        Button btnStudent = findViewById(R.id.btnContinueAsStudent);
        Button btnStaff = findViewById(R.id.btnContinueAsStaff);

        btnStudent.setOnClickListener(v ->
                openLogin("Student"));

        btnStaff.setOnClickListener(v ->
                openLogin("Staff"));
    }

    private void openLogin(String role) {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.putExtra("USER_ROLE", role);
        startActivity(intent);
    }
}
