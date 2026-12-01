package com.reciclash.app.data.service;

import androidx.annotation.NonNull;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.reciclash.app.data.remote.ApiException;
import com.reciclash.app.data.remote.SupabaseClient;
import com.reciclash.app.model.Profile;
import com.reciclash.app.model.Progress;

/**
 * Perfil y progreso del usuario con sesión. No hace falta filtrar por id: Row Level
 * Security hace que Supabase devuelva únicamente la fila del propio usuario.
 */
public final class ProfileService {

    private static ProfileService instance;
    private final SupabaseClient client;

    @NonNull
    public static synchronized ProfileService get() {
        if (instance == null) instance = new ProfileService(SupabaseClient.get());
        return instance;
    }

    ProfileService(@NonNull SupabaseClient client) {
        this.client = client;
    }

    @NonNull
    public Profile getMyProfile() throws ApiException {
        JsonElement first = firstRow(client.restGet(
                "/profiles?select=id,username,full_name,role,career,grade_group,avatar_url,created_at&limit=1"));
        return client.gson().fromJson(first, Profile.class);
    }

    @NonNull
    public Progress getMyProgress() throws ApiException {
        JsonElement first = firstRow(client.restGet("/user_progress?select=*&limit=1"));
        return client.gson().fromJson(first, Progress.class);
    }

    @NonNull
    private static JsonElement firstRow(@NonNull JsonElement result) throws ApiException {
        if (!result.isJsonArray()) throw ApiException.local(ApiException.INVALID_RESPONSE);
        JsonArray rows = result.getAsJsonArray();
        if (rows.isEmpty()) throw ApiException.local(ApiException.PROFILE_MISSING);
        return rows.get(0);
    }
}
