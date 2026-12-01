package com.reciclash.app.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.TimeZone;

public class DateFormatterTest {

    private static final TimeZone MX = TimeZone.getTimeZone("America/Mexico_City");

    @Test
    public void convierteFechasDeSupabaseAHoraLocal() {
        // Postgres puede mandar 0 a 6 decimales de segundo
        assertEquals("01/12/2026 12:04", DateFormatter.format("2026-12-01T18:04:05.123456+00:00", MX));
        assertEquals("01/12/2026 12:04", DateFormatter.format("2026-12-01T18:04:05+00:00", MX));
        assertEquals("01/12/2026 12:04", DateFormatter.format("2026-12-01T18:04:05Z", MX));
    }

    @Test
    public void fechaInvalidaDevuelveVacio() {
        assertEquals("", DateFormatter.format(null, MX));
        assertEquals("", DateFormatter.format("ayer", MX));
    }
}
