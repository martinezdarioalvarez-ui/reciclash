package com.reciclash.app.ui.common;

import android.app.Dialog;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;

import com.reciclash.app.R;

/**
 * Base de los diálogos (los "modales" de la simulación HTML): tarjeta blanca redondeada,
 * fondo oscurecido y animación de escala. Como en el HTML, tocar fuera no los cierra.
 */
public abstract class BaseDialogFragment extends DialogFragment {

    @Override
    public int getTheme() {
        return R.style.ThemeOverlay_Reciclash_Dialog;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        Dialog dialog = super.onCreateDialog(savedInstanceState);
        dialog.setCanceledOnTouchOutside(false);
        return dialog;
    }
}
