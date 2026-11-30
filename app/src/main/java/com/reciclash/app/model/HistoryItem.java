package com.reciclash.app.model;

import androidx.annotation.NonNull;

import java.util.Objects;

/** Registro inmutable de un residuo reciclado en el historial del alumno. */
public final class HistoryItem {

    private final String item;
    private final String type;
    private final int exp;
    private final int bonus;
    private final String date;

    public HistoryItem(@NonNull String item, @NonNull String type, int exp, int bonus, @NonNull String date) {
        this.item = item;
        this.type = type;
        this.exp = exp;
        this.bonus = bonus;
        this.date = date;
    }

    @NonNull public String getItem() { return item; }
    @NonNull public String getType() { return type; }
    public int getExp() { return exp; }
    public int getBonus() { return bonus; }
    @NonNull public String getDate() { return date; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof HistoryItem)) return false;
        HistoryItem that = (HistoryItem) o;
        return exp == that.exp && bonus == that.bonus && item.equals(that.item)
                && type.equals(that.type) && date.equals(that.date);
    }

    @Override
    public int hashCode() {
        return Objects.hash(item, type, exp, bonus, date);
    }
}
