package com.reciclash.app.model;

import androidx.annotation.NonNull;

/** Datos fijos del profesor (equivale a {@code state.professorData} sin la lista de canjes). */
public final class ProfessorData {

    private final String department;
    private final String email;

    public ProfessorData(@NonNull String department, @NonNull String email) {
        this.department = department;
        this.email = email;
    }

    @NonNull public String getDepartment() { return department; }
    @NonNull public String getEmail() { return email; }
}
