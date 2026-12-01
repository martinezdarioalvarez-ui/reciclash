package com.reciclash.app.data.service;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.reciclash.app.data.remote.ApiException;
import com.reciclash.app.data.remote.SupabaseClient;
import com.reciclash.app.model.Role;

/**
 * Registro, inicio y cierre de sesión con Supabase Auth (correo y contraseña).
 * Los métodos son bloqueantes: llámalos desde AppExecutors.io().
 */
public final class AuthService {

    /** Resultado del registro. */
    public enum SignUpResult {
        /** La cuenta se creó y la sesión ya está iniciada. */
        SIGNED_IN,
        /** La cuenta se creó, pero Supabase pide confirmar el correo antes de entrar. */
        CONFIRMATION_REQUIRED
    }

    /** Datos que el usuario escribe en la pantalla de registro. */
    public static final class SignUpData {
        public final String email;
        public final String password;
        public final String username;
        public final String fullName;
        public final Role role;
        @Nullable public final String career;
        @Nullable public final String gradeGroup;

        public SignUpData(@NonNull String email, @NonNull String password, @NonNull String username,
                          @NonNull String fullName, @NonNull Role role,
                          @Nullable String career, @Nullable String gradeGroup) {
            this.email = email;
            this.password = password;
            this.username = username;
            this.fullName = fullName;
            this.role = role;
            this.career = career;
            this.gradeGroup = gradeGroup;
        }
    }

    private static AuthService instance;
    private final SupabaseClient client;

    @NonNull
    public static synchronized AuthService get() {
        if (instance == null) instance = new AuthService(SupabaseClient.get());
        return instance;
    }

    AuthService(@NonNull SupabaseClient client) {
        this.client = client;
    }

    /** {@code true} si hay una sesión guardada en el teléfono (puede necesitar renovarse). */
    public boolean hasSession() {
        return client.sessions().hasSession();
    }

    /** {@code false} si todavía no se llenó el archivo .env con los datos de Supabase. */
    public boolean isConfigured() {
        return client.isConfigured();
    }

    /** Avisa cuando la sesión venció y no se pudo renovar. */
    @NonNull
    public LiveData<Boolean> sessionExpiredEvents() {
        return client.sessionExpiredEvents();
    }

    public void acknowledgeSessionExpired() {
        client.acknowledgeSessionExpired();
    }

    /**
     * Crea la cuenta. Los datos del perfil viajan como metadatos del usuario y el trigger
     * handle_new_user los copia a la tabla profiles.
     */
    @NonNull
    public SignUpResult signUp(@NonNull SignUpData data) throws ApiException {
        if (!isUsernameAvailable(data.username)) {
            throw ApiException.local(ApiException.USERNAME_TAKEN);
        }

        JsonObject meta = new JsonObject();
        meta.addProperty("username", data.username);
        meta.addProperty("full_name", data.fullName);
        meta.addProperty("role", data.role.getDbValue());
        if (data.career != null) meta.addProperty("career", data.career);
        if (data.gradeGroup != null) meta.addProperty("grade_group", data.gradeGroup);

        JsonObject body = new JsonObject();
        body.addProperty("email", data.email);
        body.addProperty("password", data.password);
        body.add("data", meta);

        JsonObject response = client.authPost("/signup", body);

        if (response.has("access_token")) {
            // Confirmación por correo desactivada: Supabase devuelve la sesión directamente
            client.sessions().save(response);
            return SignUpResult.SIGNED_IN;
        }

        // Confirmación activada: Supabase devuelve solo el usuario. Si el correo ya existía,
        // por seguridad no da error, pero manda la lista "identities" vacía.
        JsonElement identities = response.get("identities");
        if (identities != null && identities.isJsonArray() && ((JsonArray) identities).isEmpty()) {
            throw new ApiException(422, "user_already_exists", "User already registered");
        }
        return SignUpResult.CONFIRMATION_REQUIRED;
    }

    /** Inicia sesión y la guarda en el teléfono. */
    public void signIn(@NonNull String email, @NonNull String password) throws ApiException {
        JsonObject body = new JsonObject();
        body.addProperty("email", email);
        body.addProperty("password", password);
        client.sessions().save(client.authPost("/token?grant_type=password", body));
    }

    /** Cierra la sesión en el servidor y en el teléfono. */
    public void signOut() {
        client.signOutRemote();
    }

    /** Pregunta a la base de datos si el nombre de usuario está libre. */
    public boolean isUsernameAvailable(@NonNull String username) throws ApiException {
        JsonObject args = new JsonObject();
        args.addProperty("p_username", username);
        JsonElement result = client.rpcAnonymous("username_available", args);
        if (result == null || !result.isJsonPrimitive()) {
            throw ApiException.local(ApiException.INVALID_RESPONSE);
        }
        return result.getAsBoolean();
    }
}
