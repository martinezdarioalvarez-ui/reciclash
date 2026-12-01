package com.reciclash.app.ui.common;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.reciclash.app.R;
import com.reciclash.app.data.remote.ApiException;

import java.util.Locale;

/** Traduce los errores técnicos de Supabase a mensajes claros en español. */
public final class ErrorMessages {

    private ErrorMessages() {
    }

    @NonNull
    public static String from(@NonNull Context context, @Nullable Throwable error) {
        return context.getString(resource(error));
    }

    @StringRes
    static int resource(@Nullable Throwable error) {
        if (!(error instanceof ApiException)) return R.string.error_unexpected;
        ApiException e = (ApiException) error;
        String code = e.getErrorCode();
        String message = e.getMessage() == null ? "" : e.getMessage().toLowerCase(Locale.ROOT);

        switch (code) {
            case ApiException.NETWORK: return R.string.error_network;
            case ApiException.NOT_CONFIGURED: return R.string.error_not_configured;
            case ApiException.SESSION_EXPIRED: return R.string.error_session_expired;
            case ApiException.USERNAME_TAKEN: return R.string.error_username_taken;
            case ApiException.PROFILE_MISSING: return R.string.error_profile_missing;
            case ApiException.IMAGE_ERROR: return R.string.error_image;
            case "user_already_exists":
            case "email_exists": return R.string.error_email_taken;
            case "weak_password": return R.string.error_weak_password;
            case "invalid_credentials": return R.string.error_invalid_credentials;
            case "email_not_confirmed": return R.string.error_email_not_confirmed;
            case "email_address_invalid":
            case "validation_failed": return R.string.error_email;
            case "over_request_rate_limit":
            case "over_email_send_rate_limit": return R.string.error_rate_limit;
            case "signup_disabled":
            case "email_provider_disabled": return R.string.error_signup_disabled;
            default: break;
        }

        // Formato antiguo de Supabase Auth y otros casos que solo traen texto
        if (message.contains("invalid login credentials")) return R.string.error_invalid_credentials;
        if (message.contains("already registered")) return R.string.error_email_taken;
        if (message.contains("email not confirmed")) return R.string.error_email_not_confirmed;
        if (message.contains("database error saving new user")) return R.string.error_signup_profile;
        if (e.getHttpStatus() == 429) return R.string.error_rate_limit;
        if (e.getHttpStatus() == 401 || e.getHttpStatus() == 403 || "42501".equals(code)) {
            return R.string.error_forbidden;
        }
        if (e.getHttpStatus() >= 500) return R.string.error_server;
        return R.string.error_unexpected;
    }
}
