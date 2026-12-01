package com.reciclash.app.data.service;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.reciclash.app.data.remote.ApiException;
import com.reciclash.app.data.remote.SessionStore;
import com.reciclash.app.data.remote.SupabaseClient;
import com.reciclash.app.model.Progress;
import com.reciclash.app.model.Role;
import com.reciclash.app.model.Scan;
import com.reciclash.app.testutil.InMemoryPrefs;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import okhttp3.OkHttpClient;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;

/**
 * Pruebas de los servicios contra un servidor HTTP falso (MockWebServer) que imita las
 * respuestas reales de Supabase. Solo existe en las pruebas; la app usa el servidor real.
 */
public class SupabaseServicesTest {

    @Rule
    public InstantTaskExecutorRule instantRule = new InstantTaskExecutorRule();

    private MockWebServer server;
    private SessionStore sessions;
    private SupabaseClient client;

    @Before
    public void setUp() throws Exception {
        server = new MockWebServer();
        server.start();
        sessions = new SessionStore(new InMemoryPrefs());
        client = new SupabaseClient(server.url("/").toString(), "anon-key", sessions, new OkHttpClient());
    }

    @After
    public void tearDown() throws Exception {
        server.shutdown();
    }

    private static String session(String accessToken, long expiresAt) {
        return "{\"access_token\":\"" + accessToken + "\",\"refresh_token\":\"refresh-1\","
                + "\"expires_in\":3600,\"expires_at\":" + expiresAt + ","
                + "\"user\":{\"id\":\"user-1\",\"email\":\"ana@test.com\"}}";
    }

    private static long inOneHour() {
        return System.currentTimeMillis() / 1000 + 3600;
    }

    private static MockResponse json(int code, String body) {
        return new MockResponse().setResponseCode(code).setHeader("Content-Type", "application/json").setBody(body);
    }

    // ---------------------------------------------------------------- Auth

    @Test
    public void loginGuardaLaSesion() throws Exception {
        server.enqueue(json(200, session("token-a", inOneHour())));

        new AuthService(client).signIn("ana@test.com", "secreto123");

        RecordedRequest req = server.takeRequest();
        assertEquals("/auth/v1/token?grant_type=password", req.getPath());
        assertEquals("anon-key", req.getHeader("apikey"));
        assertNull("sin sesión no se manda Authorization", req.getHeader("Authorization"));
        assertEquals("token-a", sessions.getAccessToken());
        assertEquals("user-1", sessions.getUserId());
    }

    @Test
    public void credencialesIncorrectasDanErrorClaro() {
        server.enqueue(json(400, "{\"code\":400,\"error_code\":\"invalid_credentials\",\"msg\":\"Invalid login credentials\"}"));
        try {
            new AuthService(client).signIn("ana@test.com", "mala");
            fail("debió fallar");
        } catch (ApiException e) {
            assertEquals("invalid_credentials", e.getErrorCode());
            assertFalse(sessions.hasSession());
        }
    }

    @Test
    public void registroMandaLosDatosDelPerfil() throws Exception {
        server.enqueue(json(200, "true"));                                    // username_available
        server.enqueue(json(200, session("token-b", inOneHour())));           // signup sin confirmación

        AuthService.SignUpResult result = new AuthService(client).signUp(new AuthService.SignUpData(
                "ana@test.com", "secreto123", "ana.r", "Ana Ruiz", Role.ALUMNO, "Ing. Sistemas", "4B"));

        assertEquals(AuthService.SignUpResult.SIGNED_IN, result);
        server.takeRequest(); // rpc
        RecordedRequest signup = server.takeRequest();
        assertEquals("/auth/v1/signup", signup.getPath());
        JsonObject body = JsonParser.parseString(signup.getBody().readUtf8()).getAsJsonObject();
        JsonObject data = body.getAsJsonObject("data");
        assertEquals("ana.r", data.get("username").getAsString());
        assertEquals("Ana Ruiz", data.get("full_name").getAsString());
        assertEquals("alumno", data.get("role").getAsString());
        assertEquals("Ing. Sistemas", data.get("career").getAsString());
    }

    @Test
    public void registroConUsuarioOcupadoNoCreaCuenta() {
        server.enqueue(json(200, "false"));
        try {
            new AuthService(client).signUp(new AuthService.SignUpData(
                    "ana@test.com", "secreto123", "ana.r", "Ana", Role.ALUMNO, null, null));
            fail("debió fallar");
        } catch (ApiException e) {
            assertTrue(e.is(ApiException.USERNAME_TAKEN));
            assertEquals("no debe llamar a /signup", 1, server.getRequestCount());
        }
    }

    @Test
    public void registroConCorreoExistenteYConfirmacionActiva() {
        server.enqueue(json(200, "true"));
        server.enqueue(json(200, "{\"id\":\"x\",\"email\":\"ana@test.com\",\"identities\":[]}"));
        try {
            new AuthService(client).signUp(new AuthService.SignUpData(
                    "ana@test.com", "secreto123", "ana.r", "Ana", Role.ALUMNO, null, null));
            fail("debió fallar");
        } catch (ApiException e) {
            assertEquals("user_already_exists", e.getErrorCode());
        }
    }

    @Test
    public void registroConConfirmacionDeCorreo() throws Exception {
        server.enqueue(json(200, "true"));
        server.enqueue(json(200, "{\"id\":\"x\",\"email\":\"ana@test.com\",\"identities\":[{\"id\":\"i\"}]}"));
        AuthService.SignUpResult result = new AuthService(client).signUp(new AuthService.SignUpData(
                "ana@test.com", "secreto123", "ana.r", "Ana", Role.PROFESOR, null, null));
        assertEquals(AuthService.SignUpResult.CONFIRMATION_REQUIRED, result);
        assertFalse(sessions.hasSession());
    }

    // ---------------------------------------------------------------- Sesión

    @Test
    public void tokenVencidoSeRenuevaAntesDePedirDatos() throws Exception {
        sessions.save(JsonParser.parseString(session("viejo", 1)).getAsJsonObject()); // ya venció
        server.enqueue(json(200, session("nuevo", inOneHour())));                     // refresh
        server.enqueue(json(200, "[]"));                                              // GET scans

        new ScanService(client).getMyScans(20);

        assertEquals("/auth/v1/token?grant_type=refresh_token", server.takeRequest().getPath());
        RecordedRequest get = server.takeRequest();
        assertEquals("Bearer nuevo", get.getHeader("Authorization"));
        assertEquals("nuevo", sessions.getAccessToken());
    }

    @Test
    public void refreshRechazadoCierraLaSesion() {
        sessions.save(JsonParser.parseString(session("viejo", 1)).getAsJsonObject());
        server.enqueue(json(400, "{\"error_code\":\"refresh_token_not_found\",\"msg\":\"Invalid Refresh Token\"}"));
        try {
            new ScanService(client).getMyScans(20);
            fail("debió fallar");
        } catch (ApiException e) {
            assertTrue(e.is(ApiException.SESSION_EXPIRED));
            assertFalse(sessions.hasSession());
            assertEquals(Boolean.TRUE, client.sessionExpiredEvents().getValue());
        }
    }

    @Test
    public void respuesta401RenuevaYReintentaUnaVez() throws Exception {
        sessions.save(JsonParser.parseString(session("token-a", inOneHour())).getAsJsonObject());
        server.enqueue(json(401, "{\"code\":\"PGRST301\",\"message\":\"JWT expired\"}"));
        server.enqueue(json(200, session("token-b", inOneHour())));
        server.enqueue(json(200, "[]"));

        new ScanService(client).getMyScans(5);

        assertEquals(3, server.getRequestCount());
        server.takeRequest();
        server.takeRequest();
        assertEquals("Bearer token-b", server.takeRequest().getHeader("Authorization"));
    }

    // ---------------------------------------------------------------- Escaneos y progreso

    @Test
    public void escaneoNoMandaPuntosNiUsuario() throws Exception {
        sessions.save(JsonParser.parseString(session("token-a", inOneHour())).getAsJsonObject());
        server.enqueue(json(201, "[{\"id\":\"s1\",\"material\":\"plastico\",\"description\":\"Botella\","
                + "\"quantity\":2,\"points\":20,\"image_path\":\"user-1/f.jpg\",\"created_at\":\"2026-12-01T10:00:00+00:00\"}]"));

        Scan scan = new ScanService(client).createScan("plastico", " Botella ", 2, null, "user-1/f.jpg");

        RecordedRequest req = server.takeRequest();
        assertEquals("/rest/v1/scans", req.getPath());
        assertEquals("return=representation", req.getHeader("Prefer"));
        JsonObject body = JsonParser.parseString(req.getBody().readUtf8()).getAsJsonObject();
        assertFalse("los puntos los asigna el servidor", body.has("points"));
        assertFalse("el usuario lo asigna el servidor", body.has("user_id"));
        assertEquals("Botella", body.get("description").getAsString());
        assertEquals(20, scan.getPoints());
        assertEquals("Botella", scan.getTitle());
    }

    @Test
    public void fotoSeSubeALaCarpetaDelUsuario() throws Exception {
        sessions.save(JsonParser.parseString(session("token-a", inOneHour())).getAsJsonObject());
        server.enqueue(json(200, "{\"Key\":\"scan-images/user-1/x.jpg\"}"));

        String path = new ScanService(client).uploadImage(new byte[]{1, 2, 3});

        assertTrue(path.startsWith("user-1/") && path.endsWith(".jpg"));
        RecordedRequest req = server.takeRequest();
        assertEquals("/storage/v1/object/scan-images/" + path, req.getPath());
        assertEquals("image/jpeg", req.getHeader("Content-Type"));
    }

    @Test
    public void progresoSeLeeDeLaVista() throws Exception {
        sessions.save(JsonParser.parseString(session("token-a", inOneHour())).getAsJsonObject());
        server.enqueue(json(200, "[{\"user_id\":\"user-1\",\"total_scans\":4,\"total_points\":72,\"level\":1,"
                + "\"level_min_points\":0,\"next_level\":2,\"next_level_min_points\":100,\"points_to_next_level\":28,"
                + "\"bonus_points\":14,\"bonus_goal\":100,\"scans_by_material\":[{\"material\":\"plastico\","
                + "\"label\":\"Plástico\",\"count\":1,\"points\":20}]}]"));

        Progress p = new ProfileService(client).getMyProgress();

        assertEquals(72, p.getTotalPoints());
        assertEquals(1, p.getLevel());
        assertEquals(Integer.valueOf(2), p.getNextLevel());
        assertEquals(28, p.getPointsToNextLevel());
        assertEquals(72, p.getLevelProgressPercent());
        assertEquals(14, p.getBonusPoints());
        assertFalse(p.isBonusGoalReached());
        assertEquals("Plástico", p.getScansByMaterial().get(0).getLabel());
    }

    @Test
    public void sinPerfilDaErrorEspecifico() {
        sessions.save(JsonParser.parseString(session("token-a", inOneHour())).getAsJsonObject());
        server.enqueue(json(200, "[]"));
        try {
            new ProfileService(client).getMyProfile();
            fail("debió fallar");
        } catch (ApiException e) {
            assertTrue(e.is(ApiException.PROFILE_MISSING));
        }
    }

    @Test
    public void sinConfigurarNoHaceLlamadas() {
        SupabaseClient empty = new SupabaseClient("", "", sessions, new OkHttpClient());
        try {
            new AuthService(empty).signIn("a@b.com", "x");
            fail("debió fallar");
        } catch (ApiException e) {
            assertTrue(e.is(ApiException.NOT_CONFIGURED));
        }
    }
}
