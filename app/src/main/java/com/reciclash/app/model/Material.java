package com.reciclash.app.model;

import androidx.annotation.NonNull;

import com.google.gson.annotations.SerializedName;

/**
 * Tipo de material reciclable con sus puntos por pieza (fila de la tabla material_points).
 * La lista se descarga de Supabase, así que se puede editar sin publicar otra versión de la app.
 */
public final class Material {

    @SerializedName("material") private String code;
    @SerializedName("label") private String label;
    @SerializedName("points") private int points;

    public Material() {
    }

    public Material(@NonNull String code, @NonNull String label, int points) {
        this.code = code;
        this.label = label;
        this.points = points;
    }

    @NonNull public String getCode() { return code == null ? "" : code; }
    @NonNull public String getLabel() { return label == null ? getCode() : label; }
    public int getPoints() { return points; }
}
