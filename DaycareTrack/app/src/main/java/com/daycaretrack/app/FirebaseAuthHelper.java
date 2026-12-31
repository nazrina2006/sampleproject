package com.daycaretrack.app;

import android.content.Context;

import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;

public final class FirebaseAuthHelper {
    private FirebaseAuthHelper() {
    }

    public static FirebaseAuth getConfiguredAuth(Context context) {
        for (FirebaseApp app : FirebaseApp.getApps(context)) {
            if (FirebaseApp.DEFAULT_APP_NAME.equals(app.getName())) {
                return FirebaseAuth.getInstance(app);
            }
        }
        return null;
    }

    public static String getErrorMessage(Context context, Exception exception) {
        if (exception instanceof FirebaseAuthUserCollisionException) {
            return context.getString(R.string.auth_email_in_use);
        }
        if (exception instanceof FirebaseAuthWeakPasswordException) {
            return context.getString(R.string.auth_weak_password);
        }
        if (exception instanceof FirebaseAuthInvalidCredentialsException) {
            return context.getString(R.string.auth_invalid_credentials);
        }
        if (exception instanceof FirebaseNetworkException) {
            return context.getString(R.string.auth_network_error);
        }
        if (exception instanceof FirebaseAuthException) {
            String code = ((FirebaseAuthException) exception).getErrorCode();
            if ("ERROR_EMAIL_ALREADY_IN_USE".equals(code)) {
                return context.getString(R.string.auth_email_in_use);
            }
            if ("ERROR_INVALID_EMAIL".equals(code)) {
                return context.getString(R.string.email_invalid);
            }
            if ("ERROR_USER_NOT_FOUND".equals(code)
                    || "ERROR_WRONG_PASSWORD".equals(code)
                    || "ERROR_INVALID_CREDENTIAL".equals(code)) {
                return context.getString(R.string.auth_invalid_credentials);
            }
            if ("ERROR_WEAK_PASSWORD".equals(code)) {
                return context.getString(R.string.auth_weak_password);
            }
            if ("ERROR_TOO_MANY_REQUESTS".equals(code)) {
                return context.getString(R.string.auth_too_many_requests);
            }
            if ("ERROR_OPERATION_NOT_ALLOWED".equals(code)) {
                return context.getString(R.string.auth_provider_disabled);
            }
        }
        return context.getString(R.string.auth_general_error);
    }
}
