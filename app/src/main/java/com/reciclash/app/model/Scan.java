package com.reciclash.app.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/** Escaneo guardado (fila de la tabla scans, con el nombre del material incluido). */
public final class Scan {

    @SerializedName("id") private String id;
    @SerializedName("material") private String material;
    @SerializedName("description") private String description;
    @SerializedName("quantity") private int quantity;
    @SerializedName("weight_grams") private Double weightGrams;
    @SerializedName("points") private int points;
    @SerializedName("image_path") private String imagePath;
    @SerializedName("created_at") private String createdAt;
    /** Relación con material_points: Supabase la devuelve como objeto anidado {"label": "..."}. */
    @SerializedName("material_info") private MaterialInfo materialInfo;

    private static final class MaterialInfo {
        @SerializedName("label") String label;
    }

    @NonNull public String getId() { return id == null ? "" : id; }
    @NonNull public String getMaterial() { return material == null ? "" : material; }
    @Nullable public String getDescription() { return description; }
    public int getQuantity() { return quantity; }
    @Nullable public Double getWeightGrams() { return weightGrams; }
    public int getPoints() { return points; }
    @Nullable public String getImagePath() { return imagePath; }
    @Nullable public String getCreatedAt() { return createdAt; }

    /** Nombre del material para mostrar ("Plástico"); si no vino, el código. */
    @NonNull
    public String getMaterialLabel() {
        return materialInfo != null && materialInfo.label != null ? materialInfo.label : getMaterial();
    }

    /** Título del escaneo: lo que escribió el usuario o, si no escribió nada, el material. */
    @NonNull
    public String getTitle() {
        return description != null && !description.trim().isEmpty() ? description.trim() : getMaterialLabel();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Scan)) return false;
        Scan other = (Scan) o;
        return getId().equals(other.getId()) && points == other.points && quantity == other.quantity
                && getMaterial().equals(other.getMaterial());
    }

    @Override
    public int hashCode() {
        return getId().hashCode();
    }
}
