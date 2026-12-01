package com.reciclash.app.util;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Convierte las fechas que devuelve Supabase (ISO 8601, p. ej. "2026-12-01T18:04:05.123456+00:00")
 * a texto legible en la zona horaria del teléfono: "01/12/2026 12:04".
 */
public final class DateFormatter {

    private static final Locale ES_MX = Locale.forLanguageTag("es-MX");

    private DateFormatter() {
    }

    @Nullable
    public static Date parse(@Nullable String iso) {
        if (iso == null || iso.isEmpty()) return null;
        // Quitar fracciones de segundo (Postgres manda de 0 a 6 dígitos) y normalizar "Z"
        String clean = iso.replaceFirst("\\.\\d+", "").replace("Z", "+00:00");
        SimpleDateFormat parser = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.ROOT);
        try {
            return parser.parse(clean);
        } catch (ParseException e) {
            return null;
        }
    }

    @NonNull
    public static String format(@Nullable String iso) {
        return format(iso, TimeZone.getDefault());
    }

    @NonNull
    public static String format(@Nullable String iso, @NonNull TimeZone zone) {
        Date date = parse(iso);
        if (date == null) return "";
        SimpleDateFormat out = new SimpleDateFormat("dd/MM/yyyy HH:mm", ES_MX);
        out.setTimeZone(zone);
        return out.format(date);
    }
}
