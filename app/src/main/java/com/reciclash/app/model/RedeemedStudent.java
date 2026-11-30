package com.reciclash.app.model;

import androidx.annotation.NonNull;

import java.util.Objects;

/** Alumno que canjeó sus 100 puntos de bonus con un profesor. Inmutable. */
public final class RedeemedStudent {

    private final String id;
    private final String name;
    private final String career;
    private final String grade;
    private final String date;
    private final int points;

    public RedeemedStudent(@NonNull String id, @NonNull String name, @NonNull String career,
                           @NonNull String grade, @NonNull String date, int points) {
        this.id = id;
        this.name = name;
        this.career = career;
        this.grade = grade;
        this.date = date;
        this.points = points;
    }

    @NonNull public String getId() { return id; }
    @NonNull public String getName() { return name; }
    @NonNull public String getCareer() { return career; }
    @NonNull public String getGrade() { return grade; }
    @NonNull public String getDate() { return date; }
    public int getPoints() { return points; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof RedeemedStudent)) return false;
        RedeemedStudent that = (RedeemedStudent) o;
        return points == that.points && id.equals(that.id) && name.equals(that.name)
                && career.equals(that.career) && grade.equals(that.grade) && date.equals(that.date);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, name, career, grade, date, points);
    }
}
