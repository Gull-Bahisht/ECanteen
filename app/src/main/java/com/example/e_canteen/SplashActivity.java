
package com.example.e_canteen;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

public class SplashActivity extends Activity {

    private final Handler handler = new Handler(Looper.getMainLooper());

    private final Runnable openWelcome = () -> {
        startActivity(new Intent(SplashActivity.this, WelcomeActivity.class));
        finish();
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_splash);

        handler.postDelayed(openWelcome, 1500);
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(openWelcome);
        super.onDestroy();
    }
}
