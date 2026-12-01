package com.reciclash.app.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

import java.util.Collections;
import java.util.List;

/**
 * Progreso del usuario (fila de la vista user_progress). Todo lo calcula la base de datos
 * a partir de los escaneos reales: total, puntos, nivel, puntos al siguiente nivel, bonus
 * y escaneos por material.
 */
public final class Progress {

    @SerializedName("total_scans") private int totalScans;
    @SerializedName("total_points") private int totalPoints;
    @SerializedName("level") private Integer level;
    @SerializedName("level_min_points") private Integer levelMinPoints;
    @SerializedName("next_level") private Integer nextLevel;
    @SerializedName("next_level_min_points") private Integer nextLevelMinPoints;
    @SerializedName("points_to_next_level") private int pointsToNextLevel;
    @SerializedName("bonus_points") private int bonusPoints;
    @SerializedName("bonus_goal") private int bonusGoal;
    @SerializedName("scans_by_material") private List<MaterialStat> scansByMaterial;

    /** Total de escaneos por material. */
    public static final class MaterialStat {
        @SerializedName("material") private String material;
        @SerializedName("label") private String label;
        @SerializedName("count") private int count;
        @SerializedName("points") private int points;

        @NonNull public String getMaterial() { return material == null ? "" : material; }
        @NonNull public String getLabel() { return label == null ? getMaterial() : label; }
        public int getCount() { return count; }
        public int getPoints() { return points; }
    }

    public int getTotalScans() { return totalScans; }
    public int getTotalPoints() { return totalPoints; }

    /** Nivel actual (1 si la tabla levels no tuviera un nivel con 0 puntos). */
    public int getLevel() { return level == null ? 1 : level; }

    /** Siguiente nivel, o {@code null} si ya está en el máximo. */
    @Nullable public Integer getNextLevel() { return nextLevel; }
    public int getPointsToNextLevel() { return pointsToNextLevel; }

    /** Avance (0..100) dentro del nivel actual. */
    public int getLevelProgressPercent() {
        if (nextLevelMinPoints == null) return 100;
        int start = levelMinPoints == null ? 0 : levelMinPoints;
        int span = nextLevelMinPoints - start;
        if (span <= 0) return 100;
        return Math.max(0, Math.min(100, (totalPoints - start) * 100 / span));
    }

    public int getBonusPoints() { return bonusPoints; }

    /** Meta de la barra de bonus (configurable en app_settings). */
    public int getBonusGoal() { return bonusGoal <= 0 ? 100 : bonusGoal; }

    public boolean isBonusGoalReached() {
        return bonusPoints >= getBonusGoal();
    }

    @NonNull
    public List<MaterialStat> getScansByMaterial() {
        return scansByMaterial == null ? Collections.emptyList() : scansByMaterial;
    }
}
