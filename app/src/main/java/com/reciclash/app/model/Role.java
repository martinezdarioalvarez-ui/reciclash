package com.reciclash.app.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** Tipo de usuario. {@code dbValue} es el texto guardado en la columna profiles.role. */
public enum Role {
    ALUMNO("alumno"),
    PROFESOR("profesor");

    private final String dbValue;

    Role(String dbValue) {
        this.dbValue = dbValue;
    }

    @NonNull
    public String getDbValue() {
        return dbValue;
    }

    /** Convierte el valor de la base de datos; cualquier valor desconocido se trata como alumno. */
    @NonNull
    public static Role fromDb(@Nullable String value) {
        return PROFESOR.dbValue.equals(value) ? PROFESOR : ALUMNO;
    }
}
