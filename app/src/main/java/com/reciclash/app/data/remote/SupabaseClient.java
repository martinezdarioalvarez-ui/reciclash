package com.reciclash.app.data.remote;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.reciclash.app.BuildConfig;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;

/**
 * ÚNICO punto de conexión con Supabase. Usa directamente las APIs HTTP oficiales:
 * <ul>
 *   <li>{@code /auth/v1}    → Supabase Auth (registro, login, renovar y cerrar sesión)</li>
 *   <li>{@code /rest/v1}    → base de datos (PostgREST); Row Level Security filtra por usuario</li>
 *   <li>{@code /storage/v1} → Storage, para las fotos de los escaneos</li>
 * </ul>
 * Todos los métodos son bloqueantes: llámalos fuera del hilo principal (ver AppExecutors).
 * Los componentes de UI no usan esta clase: pasan por los servicios de {@code data.service}.
 */
public final class SupabaseClient {

    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");
    /** Se renueva el token si le quedan menos de 60 s de vida. */
    private static final long REFRESH_MARGIN_SECONDS = 60;

    private static volatile SupabaseClient instance;

    private final String baseUrl;
    private final String anonKey;
    private final OkHttpClient http;
    private final SessionStore sessions;
    private final Gson gson = new Gson();
    private final Object refreshLock = new Object();
    private final MutableLiveData<Boolean> sessionExpired = new MutableLiveData<>(false);

    /** Se llama una vez al iniciar la app (ver ReciclashApp). */
    public static void init(@NonNull Context context) {
        if (instance == null) {
            synchronized (SupabaseClient.class) {
                if (instance == null) {
                    instance = new SupabaseClient(BuildConfig.SUPABASE_URL, BuildConfig.SUPABASE_ANON_KEY,
                            new SessionStore(context), defaultHttpClient());
                }
            }
        }
    }

    @NonNull
    public static SupabaseClient get() {
        if (instance == null) {
            throw new IllegalStateException("SupabaseClient.init() no se ha llamado");
        }
        return instance;
    }

    @VisibleForTesting
    public SupabaseClient(@NonNull String baseUrl, @NonNull String anonKey,
                          @NonNull SessionStore sessions, @NonNull OkHttpClient http) {
        this.baseUrl = baseUrl.trim().replaceAll("/+$", "");
        this.anonKey = anonKey.trim();
        this.sessions = sessions;
        this.http = http;
    }

    @NonNull
    private static OkHttpClient defaultHttpClient() {
        return new OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(60, TimeUnit.SECONDS) // las fotos pueden tardar en subir
                .build();
    }

    /** {@code false} si falta llenar el archivo .env. */
    public boolean isConfigured() {
        return !baseUrl.isEmpty() && !anonKey.isEmpty();
    }

    @NonNull public SessionStore sessions() { return sessions; }
    @NonNull public Gson gson() { return gson; }

    /** Emite {@code true} cuando la sesión venció y no se pudo renovar (hay que volver al login). */
    @NonNull
    public LiveData<Boolean> sessionExpiredEvents() {
        return sessionExpired;
    }

    /** Marca el aviso de sesión vencida como atendido. */
    public void acknowledgeSessionExpired() {
        sessionExpired.postValue(false);
    }

    // =============================================================================================
    // Auth (peticiones sin sesión)
    // =============================================================================================

    /** POST a Supabase Auth sin token de usuario (registro e inicio de sesión). */
    @NonNull
    public JsonObject authPost(@NonNull String pathAndQuery, @NonNull JsonObject body) throws ApiException {
        ensureConfigured();
        Request request = new Request.Builder()
                .url(baseUrl + "/auth/v1" + pathAndQuery)
                .header("apikey", anonKey)
                .post(RequestBody.create(body.toString(), JSON))
                .build();
        JsonElement result = execute(request);
        if (result == null || !result.isJsonObject()) {
            throw ApiException.local(ApiException.INVALID_RESPONSE);
        }
        return result.getAsJsonObject();
    }

    /** Cierra la sesión en el servidor (si falla, la sesión local se borra igual). */
    public void signOutRemote() {
        String token = sessions.getAccessToken();
        sessions.clear();
        if (token == null || !isConfigured()) return;
        Request request = new Request.Builder()
                .url(baseUrl + "/auth/v1/logout")
                .header("apikey", anonKey)
                .header("Authorization", "Bearer " + token)
                .post(RequestBody.create(new byte[0], null))
                .build();
        try (Response ignored = http.newCall(request).execute()) {
            // No importa la respuesta: localmente ya no hay sesión
        } catch (IOException ignored) {
            // Sin internet: el token expirará solo en el servidor
        }
    }

    // =============================================================================================
    // Base de datos (PostgREST) y RPC
    // =============================================================================================

    /** GET a la base de datos con la sesión del usuario. Ejemplo: {@code "/scans?select=*"}. */
    @NonNull
    public JsonElement restGet(@NonNull String pathAndQuery) throws ApiException {
        Request.Builder builder = new Request.Builder().url(baseUrl + "/rest/v1" + pathAndQuery).get();
        return nonNull(executeAuthorized(builder));
    }

    /** POST (insertar) a la base de datos y devuelve las filas creadas. */
    @NonNull
    public JsonElement restInsert(@NonNull String table, @NonNull JsonObject row) throws ApiException {
        Request.Builder builder = new Request.Builder()
                .url(baseUrl + "/rest/v1/" + table)
                .header("Prefer", "return=representation")
                .post(RequestBody.create(row.toString(), JSON));
        return nonNull(executeAuthorized(builder));
    }

    /** Llama una función SQL expuesta como RPC sin sesión (solo para funciones públicas). */
    @Nullable
    public JsonElement rpcAnonymous(@NonNull String function, @NonNull JsonObject args) throws ApiException {
        ensureConfigured();
        Request request = new Request.Builder()
                .url(baseUrl + "/rest/v1/rpc/" + function)
                .header("apikey", anonKey)
                .post(RequestBody.create(args.toString(), JSON))
                .build();
        return execute(request);
    }

    // =============================================================================================
    // Storage
    // =============================================================================================

    /** Sube un archivo a un bucket privado de Storage con la sesión del usuario. */
    public void storageUpload(@NonNull String bucket, @NonNull String objectPath, @NonNull byte[] bytes,
                              @NonNull String contentType) throws ApiException {
        Request.Builder builder = new Request.Builder()
                .url(baseUrl + "/storage/v1/object/" + bucket + "/" + objectPath)
                .header("x-upsert", "false")
                .post(RequestBody.create(bytes, MediaType.get(contentType)));
        executeAuthorized(builder);
    }

    // =============================================================================================
    // Sesión
    // =============================================================================================

    /** Devuelve un token de acceso vigente, renovándolo si está por vencer. */
    @NonNull
    public String requireAccessToken() throws ApiException {
        ensureConfigured();
        if (!sessions.hasSession()) {
            throw ApiException.local(ApiException.SESSION_EXPIRED);
        }
        long now = System.currentTimeMillis() / 1000;
        if (sessions.getExpiresAt() - REFRESH_MARGIN_SECONDS <= now) {
            refreshSession(sessions.getAccessToken());
        }
        String token = sessions.getAccessToken();
        if (token == null) {
            throw ApiException.local(ApiException.SESSION_EXPIRED);
        }
        return token;
    }

    /**
     * Pide un token nuevo con el refresh token. Si otro hilo ya lo renovó mientras esperábamos,
     * no se repite. Si el servidor rechaza el refresh token, la sesión se cierra.
     */
    private void refreshSession(@Nullable String staleAccessToken) throws ApiException {
        synchronized (refreshLock) {
            String current = sessions.getAccessToken();
            if (current != null && !current.equals(staleAccessToken)) {
                return; // ya lo renovó otro hilo
            }
            String refreshToken = sessions.getRefreshToken();
            if (refreshToken == null) {
                throw expireSession();
            }
            JsonObject body = new JsonObject();
            body.addProperty("refresh_token", refreshToken);
            try {
                sessions.save(authPost("/token?grant_type=refresh_token", body));
            } catch (ApiException e) {
                if (e.is(ApiException.NETWORK)) {
                    throw e; // sin internet: se conserva la sesión para reintentar luego
                }
                throw expireSession();
            }
        }
    }

    @NonNull
    private ApiException expireSession() {
        sessions.clear();
        sessionExpired.postValue(true);
        return ApiException.local(ApiException.SESSION_EXPIRED);
    }

    /** Ejecuta con el token del usuario; si el servidor responde 401, renueva y reintenta una vez. */
    @Nullable
    private JsonElement executeAuthorized(@NonNull Request.Builder builder) throws ApiException {
        String token = requireAccessToken();
        try {
            return execute(withAuth(builder, token).build());
        } catch (ApiException e) {
            if (e.getHttpStatus() != 401) throw e;
            refreshSession(token);
            return execute(withAuth(builder, requireAccessToken()).build());
        }
    }

    @NonNull
    private Request.Builder withAuth(@NonNull Request.Builder builder, @NonNull String token) {
        return builder.header("apikey", anonKey).header("Authorization", "Bearer " + token);
    }

    // =============================================================================================
    // HTTP
    // =============================================================================================

    @Nullable
    private JsonElement execute(@NonNull Request request) throws ApiException {
        try (Response response = http.newCall(request).execute()) {
            ResponseBody body = response.body();
            String text = body == null ? "" : body.string();
            if (!response.isSuccessful()) {
                throw parseError(response.code(), text);
            }
            if (text.isEmpty()) return null;
            return JsonParser.parseString(text);
        } catch (IOException e) {
            throw new ApiException(0, ApiException.NETWORK, e.getMessage(), e);
        } catch (JsonParseException | IllegalStateException e) {
            throw new ApiException(0, ApiException.INVALID_RESPONSE, e.getMessage(), e);
        }
    }

    /**
     * Convierte la respuesta de error en ApiException. Supabase usa varios formatos:
     * Auth nuevo {@code {"error_code":"weak_password","msg":"..."}}, Auth antiguo
     * {@code {"error":"invalid_grant","error_description":"..."}} y PostgREST/Storage
     * {@code {"code":"23505","message":"..."}}.
     */
    @NonNull
    @VisibleForTesting
    static ApiException parseError(int status, @NonNull String text) {
        String code = null;
        String message = text;
        try {
            JsonElement parsed = JsonParser.parseString(text);
            if (parsed.isJsonObject()) {
                JsonObject o = parsed.getAsJsonObject();
                code = firstString(o, "error_code", "code", "error", "statusCode");
                message = firstString(o, "msg", "message", "error_description", "error");
            }
        } catch (JsonParseException ignored) {
            // cuerpo que no es JSON: se usa tal cual
        }
        return new ApiException(status, code, message);
    }

    @Nullable
    private static String firstString(@NonNull JsonObject o, @NonNull String... keys) {
        for (String key : keys) {
            JsonElement value = o.get(key);
            if (value != null && value.isJsonPrimitive()) {
                JsonPrimitive p = value.getAsJsonPrimitive();
                if (p.isString()) return p.getAsString();
            }
        }
        return null;
    }

    private void ensureConfigured() throws ApiException {
        if (!isConfigured()) {
            throw ApiException.local(ApiException.NOT_CONFIGURED);
        }
    }

    @NonNull
    private static JsonElement nonNull(@Nullable JsonElement element) throws ApiException {
        if (element == null) throw ApiException.local(ApiException.INVALID_RESPONSE);
        return element;
    }
}
