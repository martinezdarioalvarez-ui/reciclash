package com.reciclash.app.data.remote;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Error al hablar con Supabase. Guarda el código técnico que devuelve el servidor
 * (por ejemplo "invalid_credentials" o "weak_password") para que la capa de UI lo
 * traduzca a un mensaje claro en español (ver ui.common.ErrorMessages).
 */
public class ApiException extends Exception {

    // Códigos propios de la app (no vienen del servidor)
    public static final String NETWORK = "network_error";
    public static final String NOT_CONFIGURED = "not_configured";
    public static final String SESSION_EXPIRED = "session_expired";
    public static final String USERNAME_TAKEN = "username_taken";
    public static final String PROFILE_MISSING = "profile_missing";
    public static final String INVALID_RESPONSE = "invalid_response";
    public static final String IMAGE_ERROR = "image_error";

    private final int httpStatus;
    @NonNull private final String errorCode;

    public ApiException(int httpStatus, @Nullable String errorCode, @Nullable String message) {
        this(httpStatus, errorCode, message, null);
    }

    public ApiException(int httpStatus, @Nullable String errorCode, @Nullable String message,
                        @Nullable Throwable cause) {
        super(message == null ? "" : message, cause);
        this.httpStatus = httpStatus;
        this.errorCode = errorCode == null ? "" : errorCode;
    }

    /** Error creado por la propia app, sin respuesta HTTP. */
    @NonNull
    public static ApiException local(@NonNull String code) {
        return new ApiException(0, code, code);
    }

    /** Código HTTP (0 si no hubo respuesta del servidor). */
    public int getHttpStatus() {
        return httpStatus;
    }

    /** Código técnico del error ("" si el servidor no mandó ninguno). */
    @NonNull
    public String getErrorCode() {
        return errorCode;
    }

    public boolean is(@NonNull String code) {
        return errorCode.equals(code);
    }
}
