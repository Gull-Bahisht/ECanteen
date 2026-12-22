package com.example.e_canteen.util;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;

import androidx.appcompat.app.AlertDialog;

import com.example.e_canteen.WelcomeActivity;

/** Log-out helper shared by the student and staff screens. */
public final class SessionManager {

    private SessionManager() {
    }

    /** Asks for confirmation, then clears the session and returns to Welcome. */
    public static void confirmLogout(Activity activity) {

        new AlertDialog.Builder(activity)
                .setTitle("Log out")
                .setMessage("Are you sure you want to log out?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Log out", (d, w) -> logout(activity))
                .show();
    }

    public static void logout(Activity activity) {

        com.example.e_canteen.notification.NotificationCenter
                .getInstance().reset();

        activity.getSharedPreferences("ECanteenSession", Context.MODE_PRIVATE)
                .edit()
                .clear()
                .apply();

        Intent intent = new Intent(activity, WelcomeActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        activity.startActivity(intent);
        activity.finish();
    }
}
