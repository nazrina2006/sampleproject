package com.daycaretrack.app;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.splashscreen.SplashScreen;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

public class SplashActivity extends AppCompatActivity {
    private static final long SPLASH_DURATION_MS = 1700L;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable openLogin = () -> {
        if (!isFinishing()) {
            startActivity(new Intent(this, LoginActivity.class));
            overridePendingTransition(R.anim.fade_in, R.anim.fade_out);
            finish();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SplashScreen.installSplashScreen(this);
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        setContentView(R.layout.activity_splash);
        applyInsets();
        startBrandAnimation();
        handler.postDelayed(openLogin, SPLASH_DURATION_MS);
    }

    private void applyInsets() {
        View root = findViewById(R.id.splash_root);
        WindowCompat.getInsetsController(getWindow(), root).setAppearanceLightStatusBars(true);
        WindowCompat.getInsetsController(getWindow(), root).setAppearanceLightNavigationBars(true);
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(view.getPaddingLeft(), bars.top, view.getPaddingRight(), bars.bottom);
            return windowInsets;
        });
    }

    private void startBrandAnimation() {
        View logo = findViewById(R.id.splash_logo_frame);
        View name = findViewById(R.id.splash_name);
        View tagline = findViewById(R.id.splash_tagline);
        View supportingText = findViewById(R.id.splash_supporting_text);

        logo.setAlpha(0f);
        logo.setScaleX(0.82f);
        logo.setScaleY(0.82f);
        name.setAlpha(0f);
        name.setTranslationY(12f);
        tagline.setAlpha(0f);
        supportingText.setAlpha(0f);

        logo.animate().alpha(1f).scaleX(1f).scaleY(1f)
                .setDuration(650L).start();
        name.animate().alpha(1f).translationY(0f)
                .setStartDelay(180L).setDuration(520L).start();
        tagline.animate().alpha(1f)
                .setStartDelay(360L).setDuration(500L).start();
        supportingText.animate().alpha(1f)
                .setStartDelay(520L).setDuration(450L).start();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(openLogin);
        super.onDestroy();
    }
}
