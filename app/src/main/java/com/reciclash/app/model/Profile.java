package com.reciclash.app.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/** Perfil del usuario (fila de la tabla profiles). Lo llena Gson desde la respuesta de Supabase. */
public final class Profile {

    @SerializedName("id") private String id;
    @SerializedName("username") private String username;
    @SerializedName("full_name") private String fullName;
    @SerializedName("role") private String role;
    @SerializedName("career") private String career;
    @SerializedName("grade_group") private String gradeGroup;
    @SerializedName("avatar_url") private String avatarUrl;
    @SerializedName("created_at") private String createdAt;

    @NonNull public String getId() { return nonNull(id); }
    @NonNull public String getUsername() { return nonNull(username); }
    @NonNull public String getFullName() { return nonNull(fullName); }
    @NonNull public Role getRole() { return Role.fromDb(role); }
    @Nullable public String getCareer() { return career; }
    @Nullable public String getGradeGroup() { return gradeGroup; }
    @Nullable public String getAvatarUrl() { return avatarUrl; }
    @Nullable public String getCreatedAt() { return createdAt; }

    /** Inicial del nombre para el avatar circular. */
    @NonNull
    public String getInitial() {
        String name = getFullName().trim();
        return name.isEmpty() ? "" : name.substring(0, 1).toUpperCase(java.util.Locale.getDefault());
    }

    @NonNull
    private static String nonNull(@Nullable String value) {
        return value == null ? "" : value;
    }
}
