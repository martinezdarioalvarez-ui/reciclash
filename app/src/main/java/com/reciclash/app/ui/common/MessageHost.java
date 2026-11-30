package com.reciclash.app.ui.common;

import androidx.annotation.NonNull;

/** Contenedor capaz de mostrar el aviso flotante superior (implementado por MainActivity). */
public interface MessageHost {
    void showMessage(@NonNull String message);
}
