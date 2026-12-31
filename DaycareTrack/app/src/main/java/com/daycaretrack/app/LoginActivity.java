package com.daycaretrack.app;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;

public class LoginActivity extends AppCompatActivity {
    private TextInputLayout emailLayout;
    private TextInputLayout passwordLayout;
    private TextInputEditText emailInput;
    private TextInputEditText passwordInput;
    private MaterialButton signInButton;
    private TextView authStatus;
    private FirebaseAuth auth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        setContentView(R.layout.activity_login);
        applyInsets();

        auth = FirebaseAuthHelper.getConfiguredAuth(this);
        emailLayout = findViewById(R.id.email_layout);
        passwordLayout = findViewById(R.id.password_layout);
        emailInput = findViewById(R.id.email_input);
        passwordInput = findViewById(R.id.password_input);
        signInButton = findViewById(R.id.sign_in_button);
        authStatus = findViewById(R.id.auth_status);

        signInButton.setOnClickListener(view -> signIn());
        findViewById(R.id.forgot_password).setOnClickListener(view -> sendPasswordReset());
        findViewById(R.id.register_link).setOnClickListener(view -> openRegistration());

        if (auth == null) {
            showStatus(getString(R.string.firebase_config_missing), true);
            signInButton.setEnabled(false);
            findViewById(R.id.forgot_password).setEnabled(false);
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (auth != null && auth.getCurrentUser() != null) {
            openDashboard();
        }
    }

    private void applyInsets() {
        View root = findViewById(R.id.login_root);
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(view.getPaddingLeft(), bars.top, view.getPaddingRight(), bars.bottom);
            return windowInsets;
        });
    }

    private void signIn() {
        String email = emailInput.getText() == null ? "" : emailInput.getText().toString().trim();
        String password = passwordInput.getText() == null ? "" : passwordInput.getText().toString();
        emailLayout.setError(null);
        passwordLayout.setError(null);

        if (TextUtils.isEmpty(email)) {
            emailLayout.setError(getString(R.string.email_required));
            emailInput.requestFocus();
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailLayout.setError(getString(R.string.email_invalid));
            emailInput.requestFocus();
            return;
        }
        if (TextUtils.isEmpty(password)) {
            passwordLayout.setError(getString(R.string.password_required));
            passwordInput.requestFocus();
            return;
        }
        if (auth == null) {
            showStatus(getString(R.string.firebase_config_missing), true);
            return;
        }

        setLoading(true, R.string.signing_in);
        auth.signInWithEmailAndPassword(email, password).addOnCompleteListener(this, task -> {
            setLoading(false, R.string.sign_in);
            if (task.isSuccessful()) {
                openDashboard();
            } else {
                showStatus(FirebaseAuthHelper.getErrorMessage(this, task.getException()), true);
            }
        });
    }

    private void sendPasswordReset() {
        String email = emailInput.getText() == null ? "" : emailInput.getText().toString().trim();
        emailLayout.setError(null);
        if (TextUtils.isEmpty(email)) {
            emailLayout.setError(getString(R.string.email_required));
            emailInput.requestFocus();
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailLayout.setError(getString(R.string.email_invalid));
            emailInput.requestFocus();
            return;
        }
        if (auth == null) {
            showStatus(getString(R.string.firebase_config_missing), true);
            return;
        }

        View forgotPassword = findViewById(R.id.forgot_password);
        forgotPassword.setEnabled(false);
        auth.sendPasswordResetEmail(email).addOnCompleteListener(this, task -> {
            forgotPassword.setEnabled(true);
            if (task.isSuccessful()) {
                showStatus(getString(R.string.password_reset_sent), false);
            } else {
                showStatus(FirebaseAuthHelper.getErrorMessage(this, task.getException()), true);
            }
        });
    }

    private void openRegistration() {
        startActivity(new Intent(this, RegistrationActivity.class));
        overridePendingTransition(R.anim.fade_in, R.anim.fade_out);
    }

    private void openDashboard() {
        startActivity(new Intent(this, MainActivity.class));
        overridePendingTransition(R.anim.fade_in, R.anim.fade_out);
        finish();
    }

    private void setLoading(boolean loading, int buttonText) {
        signInButton.setEnabled(!loading);
        signInButton.setText(buttonText);
    }

    private void showStatus(String message, boolean isError) {
        authStatus.setText(message);
        authStatus.setTextColor(getColor(isError ? R.color.rose_ink : R.color.primary));
        authStatus.setVisibility(View.VISIBLE);
    }
}
