package com.reciclash.app.ui.common;

import static org.junit.Assert.assertEquals;

import com.reciclash.app.R;
import com.reciclash.app.data.remote.ApiException;

import org.junit.Test;

/** Cada error del servidor se traduce al mensaje correcto en español. */
public class ErrorMessagesTest {

    private static int map(int status, String code, String message) {
        return ErrorMessages.resource(new ApiException(status, code, message));
    }

    @Test
    public void erroresDeAutenticacion() {
        assertEquals(R.string.error_email_taken, map(422, "user_already_exists", "User already registered"));
        assertEquals(R.string.error_weak_password, map(422, "weak_password", "Password should be..."));
        assertEquals(R.string.error_invalid_credentials, map(400, "invalid_credentials", "x"));
        assertEquals(R.string.error_email_not_confirmed, map(400, "email_not_confirmed", "x"));
        // Formato antiguo de Supabase: {"error":"invalid_grant","error_description":"Invalid login credentials"}
        assertEquals(R.string.error_invalid_credentials, map(400, "invalid_grant", "Invalid login credentials"));
        assertEquals(R.string.error_signup_profile, map(500, "unexpected_failure", "Database error saving new user"));
    }

    @Test
    public void erroresGenerales() {
        assertEquals(R.string.error_network, ErrorMessages.resource(ApiException.local(ApiException.NETWORK)));
        assertEquals(R.string.error_rate_limit, map(429, "", ""));
        assertEquals(R.string.error_forbidden, map(403, "42501", "new row violates row-level security policy"));
        assertEquals(R.string.error_server, map(503, "", ""));
        assertEquals(R.string.error_unexpected, ErrorMessages.resource(new IllegalStateException()));
    }
}
