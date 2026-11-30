package com.reciclash.app.ui.common;

import android.view.View;
import android.view.animation.AnimationUtils;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.reciclash.app.R;

/** Utilidades compartidas por las pantallas: avisos, navegación común y animaciones. */
public final class UiUtils {

    private UiUtils() {
    }

    // --- Avisos ---

    public static void showMessage(@NonNull Fragment fragment, @NonNull String message) {
        FragmentActivity activity = fragment.getActivity();
        if (activity instanceof MessageHost) {
            ((MessageHost) activity).showMessage(message);
        }
    }

    public static void showMessage(@NonNull Fragment fragment, @StringRes int message) {
        showMessage(fragment, fragment.getString(message));
    }

    // --- Navegación compartida ---

    /** Regresa al inicio del alumno (equivale a {@code switchScreen('student_home')}). */
    public static void goToStudentHome(@NonNull Fragment fragment) {
        NavController nav = NavHostFragment.findNavController(fragment);
        if (!nav.popBackStack(R.id.studentHomeFragment, false)) {
            nav.navigate(R.id.action_global_studentHome);
        }
    }

    /** Cierra la sesión: vuelve al login y muestra el aviso (los datos en memoria se conservan). */
    public static void logout(@NonNull Fragment fragment) {
        showMessage(fragment, R.string.logout_done);
        NavHostFragment.findNavController(fragment).navigate(R.id.action_global_login);
    }

    // --- Animaciones equivalentes a las clases de Tailwind ---

    /** "animate-bounce": salto vertical continuo. */
    public static void startBounce(@NonNull View view) {
        view.startAnimation(AnimationUtils.loadAnimation(view.getContext(), R.anim.bounce));
    }

    /** "animate-pulse": parpadeo suave de opacidad. */
    public static void startPulse(@NonNull View view) {
        view.startAnimation(AnimationUtils.loadAnimation(view.getContext(), R.anim.pulse));
    }
}
