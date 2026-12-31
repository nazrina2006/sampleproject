package com.daycaretrack.app;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;

public class RegistrationActivity extends AppCompatActivity {
    private TextInputLayout nameLayout;
    private TextInputLayout emailLayout;
    private TextInputLayout passwordLayout;
    private TextInputLayout confirmPasswordLayout;
    private TextInputEditText nameInput;
    private TextInputEditText emailInput;
    private TextInputEditText passwordInput;
    private TextInputEditText confirmPasswordInput;
    private MaterialButton createAccountButton;
    private TextView authStatus;
    private FirebaseAuth auth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        setContentView(R.layout.activity_registration);
        applyInsets();

        auth = FirebaseAuthHelper.getConfiguredAuth(this);
        nameLayout = findViewById(R.id.name_layout);
        emailLayout = findViewById(R.id.register_email_layout);
        passwordLayout = findViewById(R.id.register_password_layout);
        confirmPasswordLayout = findViewById(R.id.confirm_password_layout);
        nameInput = findViewById(R.id.name_input);
        emailInput = findViewById(R.id.register_email_input);
        passwordInput = findViewById(R.id.register_password_input);
        confirmPasswordInput = findViewById(R.id.confirm_password_input);
        createAccountButton = findViewById(R.id.create_account_button);
        authStatus = findViewById(R.id.registration_auth_status);

        createAccountButton.setOnClickListener(view -> createAccount());
        findViewById(R.id.back_to_login).setOnClickListener(view -> finish());

        if (auth == null) {
            showStatus(getString(R.string.firebase_config_missing), true);
            createAccountButton.setEnabled(false);
        }
    }

    private void applyInsets() {
        View root = findViewById(R.id.registration_root);
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(view.getPaddingLeft(), bars.top, view.getPaddingRight(), bars.bottom);
            return windowInsets;
        });
    }

    private void createAccount() {
        String name = textOf(nameInput).trim();
        String email = textOf(emailInput).trim();
        String password = textOf(passwordInput);
        String confirmation = textOf(confirmPasswordInput);
        clearErrors();

        if (TextUtils.isEmpty(name)) {
            nameLayout.setError(getString(R.string.name_required));
            nameInput.requestFocus();
            return;
        }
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
        if (password.length() < 6) {
            passwordLayout.setError(getString(R.string.password_too_short));
            passwordInput.requestFocus();
            return;
        }
        if (!password.equals(confirmation)) {
            confirmPasswordLayout.setError(getString(R.string.passwords_dont_match));
            confirmPasswordInput.requestFocus();
            return;
        }
        if (auth == null) {
            showStatus(getString(R.string.firebase_config_missing), true);
            return;
        }

        createAccountButton.setEnabled(false);
        createAccountButton.setText(R.string.creating_account);
        auth.createUserWithEmailAndPassword(email, password).addOnCompleteListener(this, task -> {
            if (!task.isSuccessful()) {
                showStatus(FirebaseAuthHelper.getErrorMessage(this, task.getException()), true);
                restoreCreateButton();
                return;
            }

            FirebaseUser user = task.getResult() == null ? null : task.getResult().getUser();
            if (user == null) {
                showStatus(getString(R.string.auth_general_error), true);
                restoreCreateButton();
                return;
            }

            UserProfileChangeRequest profile = new UserProfileChangeRequest.Builder()
                    .setDisplayName(name)
                    .build();
            user.updateProfile(profile).addOnCompleteListener(this, profileTask -> {
                if (profileTask.isSuccessful()) {
                    Toast.makeText(this, R.string.account_created, Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(this, R.string.profile_update_failed, Toast.LENGTH_LONG).show();
                }
                openDashboard();
            });
        });
    }

    private void clearErrors() {
        nameLayout.setError(null);
        emailLayout.setError(null);
        passwordLayout.setError(null);
        confirmPasswordLayout.setError(null);
    }

    private String textOf(TextInputEditText input) {
        return input.getText() == null ? "" : input.getText().toString();
    }

    private void restoreCreateButton() {
        createAccountButton.setEnabled(true);
        createAccountButton.setText(R.string.create_account);
    }

    private void showStatus(String message, boolean isError) {
        authStatus.setText(message);
        authStatus.setTextColor(getColor(isError ? R.color.rose_ink : R.color.primary));
        authStatus.setVisibility(View.VISIBLE);
    }

    private void openDashboard() {
        startActivity(new Intent(this, MainActivity.class));
        overridePendingTransition(R.anim.fade_in, R.anim.fade_out);
        finish();
    }
}
