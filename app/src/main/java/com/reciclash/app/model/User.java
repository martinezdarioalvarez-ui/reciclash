package com.reciclash.app.model;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Estado del usuario en sesión (equivale a {@code state.user} del HTML).
 * Es mutable solo dentro del repositorio; la UI recibe copias con {@link #copy()}.
 */
public final class User {

    private String username;
    private Role role;
    private String name;
    private String career;
    private String gradeGroup;
    private int expPoints;
    private int bonusPoints;
    private int scannedCountToday;
    private final List<HistoryItem> history;

    public User(@NonNull String username, @NonNull Role role, @NonNull String name,
                @NonNull String career, @NonNull String gradeGroup, int expPoints,
                int bonusPoints, int scannedCountToday, @NonNull List<HistoryItem> history) {
        this.username = username;
        this.role = role;
        this.name = name;
        this.career = career;
        this.gradeGroup = gradeGroup;
        this.expPoints = expPoints;
        this.bonusPoints = bonusPoints;
        this.scannedCountToday = scannedCountToday;
        this.history = new ArrayList<>(history);
    }

    /** Copia profunda para entregar a la capa de UI sin exponer el estado interno. */
    @NonNull
    public User copy() {
        return new User(username, role, name, career, gradeGroup, expPoints, bonusPoints,
                scannedCountToday, history);
    }

    @NonNull public String getUsername() { return username; }
    @NonNull public Role getRole() { return role; }
    @NonNull public String getName() { return name; }
    @NonNull public String getCareer() { return career; }
    @NonNull public String getGradeGroup() { return gradeGroup; }
    public int getExpPoints() { return expPoints; }
    public int getBonusPoints() { return bonusPoints; }
    public int getScannedCountToday() { return scannedCountToday; }

    /** Historial del más reciente al más antiguo (solo lectura). */
    @NonNull
    public List<HistoryItem> getHistory() {
        return Collections.unmodifiableList(history);
    }

    /** Inicial del nombre para el avatar circular. */
    @NonNull
    public String getInitial() {
        return name.isEmpty() ? "" : name.substring(0, 1);
    }

    // --- Mutadores: solo el repositorio debe llamarlos (la UI trabaja con copias) ---

    public void setUsername(@NonNull String username) { this.username = username; }
    public void setRole(@NonNull Role role) { this.role = role; }
    public void setExpPoints(int expPoints) { this.expPoints = expPoints; }
    public void setBonusPoints(int bonusPoints) { this.bonusPoints = bonusPoints; }
    public void setScannedCountToday(int scannedCountToday) { this.scannedCountToday = scannedCountToday; }
    public void addHistoryFirst(@NonNull HistoryItem item) { history.add(0, item); }
}
