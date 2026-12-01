package com.reciclash.app.ui.common;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Estado de un dato que viene de internet: cargando, listo o con error.
 * Las pantallas lo observan para mostrar un indicador de carga, el contenido
 * (o el mensaje de "vacío") o el error con un botón de reintentar.
 */
public final class UiState<T> {

    public enum Status { LOADING, SUCCESS, ERROR }

    @NonNull private final Status status;
    @Nullable private final T data;
    @Nullable private final Throwable error;

    private UiState(@NonNull Status status, @Nullable T data, @Nullable Throwable error) {
        this.status = status;
        this.data = data;
        this.error = error;
    }

    /** Cargando; {@code previous} permite seguir mostrando lo anterior mientras se actualiza. */
    @NonNull
    public static <T> UiState<T> loading(@Nullable T previous) {
        return new UiState<>(Status.LOADING, previous, null);
    }

    @NonNull
    public static <T> UiState<T> success(@NonNull T data) {
        return new UiState<>(Status.SUCCESS, data, null);
    }

    @NonNull
    public static <T> UiState<T> error(@NonNull Throwable error, @Nullable T previous) {
        return new UiState<>(Status.ERROR, previous, error);
    }

    @NonNull public Status getStatus() { return status; }
    @Nullable public T getData() { return data; }
    @Nullable public Throwable getError() { return error; }

    public boolean isLoading() { return status == Status.LOADING; }
    public boolean isError() { return status == Status.ERROR; }
}
