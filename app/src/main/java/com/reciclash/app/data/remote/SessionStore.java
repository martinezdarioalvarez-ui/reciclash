package com.reciclash.app.data.remote;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.JsonObject;

/**
 * Guarda la sesión de Supabase en el almacenamiento privado de la app (SharedPreferences
 * en modo privado: otras apps no pueden leerlo). Gracias a esto, si cierras y vuelves a
 * abrir la app, sigues con la sesión iniciada.
 */
public class SessionStore {

    private static final String PREFS = "reciclash_session";
    private static final String KEY_ACCESS = "access_token";
    private static final String KEY_REFRESH = "refresh_token";
    private static final String KEY_EXPIRES_AT = "expires_at";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_EMAIL = "email";

    private final SharedPreferences prefs;

    public SessionStore(@NonNull Context context) {
        this(context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE));
    }

    public SessionStore(@NonNull SharedPreferences prefs) {
        this.prefs = prefs;
    }

    /** Guarda la sesión que devuelve Supabase Auth (respuesta de login, registro o renovación). */
    public synchronized void save(@NonNull JsonObject session) {
        long expiresAt;
        if (session.has("expires_at") && !session.get("expires_at").isJsonNull()) {
            expiresAt = session.get("expires_at").getAsLong();
        } else {
            expiresAt = System.currentTimeMillis() / 1000 + session.get("expires_in").getAsLong();
        }
        JsonObject user = session.getAsJsonObject("user");
        prefs.edit()
                .putString(KEY_ACCESS, session.get("access_token").getAsString())
                .putString(KEY_REFRESH, session.get("refresh_token").getAsString())
                .putLong(KEY_EXPIRES_AT, expiresAt)
                .putString(KEY_USER_ID, user.get("id").getAsString())
                .putString(KEY_EMAIL, user.has("email") && !user.get("email").isJsonNull()
                        ? user.get("email").getAsString() : "")
                .apply();
    }

    public synchronized void clear() {
        prefs.edit().clear().apply();
    }

    public synchronized boolean hasSession() {
        return getRefreshToken() != null;
    }

    @Nullable public synchronized String getAccessToken() { return prefs.getString(KEY_ACCESS, null); }
    @Nullable public synchronized String getRefreshToken() { return prefs.getString(KEY_REFRESH, null); }
    @Nullable public synchronized String getUserId() { return prefs.getString(KEY_USER_ID, null); }
    @Nullable public synchronized String getEmail() { return prefs.getString(KEY_EMAIL, null); }

    /** Momento (segundos Unix) en que vence el token de acceso. */
    public synchronized long getExpiresAt() {
        return prefs.getLong(KEY_EXPIRES_AT, 0);
    }
}
