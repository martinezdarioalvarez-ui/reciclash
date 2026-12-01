package com.reciclash.app.domain;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.regex.Pattern;

/**
 * Validaciones de los formularios de registro e inicio de sesión. Son las mismas reglas
 * que exige la base de datos, para avisar al usuario antes de enviar nada.
 */
public final class AuthValidator {

    /** Resultado de validar un campo: {@code null} = correcto. */
    public enum Problem { REQUIRED, INVALID_EMAIL, INVALID_USERNAME, WEAK_PASSWORD }

    public static final int PASSWORD_MIN_LENGTH = 8;

    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]{2,}$");
    /** Igual que el CHECK de profiles.username: 3 a 20 caracteres a-z, 0-9, _ o punto. */
    private static final Pattern USERNAME = Pattern.compile("^[a-z0-9_.]{3,20}$");

    private AuthValidator() {
    }

    @Nullable
    public static Problem checkEmail(@Nullable String email) {
        if (isBlank(email)) return Problem.REQUIRED;
        return EMAIL.matcher(email.trim()).matches() ? null : Problem.INVALID_EMAIL;
    }

    /** Normaliza el nombre de usuario como lo guarda la base de datos (minúsculas, sin espacios). */
    @NonNull
    public static String normalizeUsername(@Nullable String username) {
        return username == null ? "" : username.trim().toLowerCase(java.util.Locale.ROOT);
    }

    @Nullable
    public static Problem checkUsername(@Nullable String username) {
        String normalized = normalizeUsername(username);
        if (normalized.isEmpty()) return Problem.REQUIRED;
        return USERNAME.matcher(normalized).matches() ? null : Problem.INVALID_USERNAME;
    }

    /** Contraseña nueva: mínimo 8 caracteres con al menos una letra y un número. */
    @Nullable
    public static Problem checkNewPassword(@Nullable String password) {
        if (password == null || password.isEmpty()) return Problem.REQUIRED;
        boolean hasLetter = false;
        boolean hasDigit = false;
        for (char c : password.toCharArray()) {
            if (Character.isLetter(c)) hasLetter = true;
            if (Character.isDigit(c)) hasDigit = true;
        }
        return password.length() >= PASSWORD_MIN_LENGTH && hasLetter && hasDigit ? null : Problem.WEAK_PASSWORD;
    }

    @Nullable
    public static Problem checkRequired(@Nullable String value) {
        return isBlank(value) ? Problem.REQUIRED : null;
    }

    private static boolean isBlank(@Nullable String value) {
        return value == null || value.trim().isEmpty();
    }
}
