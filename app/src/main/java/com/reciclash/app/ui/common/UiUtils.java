package com.reciclash.app.ui.common;

import android.content.Context;
import android.view.View;
import android.view.animation.AnimationUtils;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.reciclash.app.R;
import com.reciclash.app.databinding.ViewStateBinding;
import com.reciclash.app.model.Role;
import com.reciclash.app.ui.SessionViewModel;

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

    /**
     * Protección de rutas: si no hay sesión, manda al login y devuelve {@code false}.
     * Si hay sesión pero el perfil no está en memoria (p. ej. Android cerró la app en
     * segundo plano y la restauró en esta pantalla), lo vuelve a descargar.
     */
    public static boolean ensureSession(@NonNull Fragment fragment) {
        SessionViewModel session = new ViewModelProvider(fragment.requireActivity()).get(SessionViewModel.class);
        if (!session.hasSession()) {
            NavHostFragment.findNavController(fragment).navigate(R.id.action_global_login);
            return false;
        }
        if (session.currentProfile() == null) {
            UiState<?> state = session.getProfile().getValue();
            if (state == null || !state.isLoading()) session.loadProfile();
        }
        return true;
    }

    /** Lleva al inicio que corresponde al rol del usuario, limpiando la pila de pantallas. */
    public static void goToRoleHome(@NonNull Fragment fragment, @NonNull Role role) {
        NavHostFragment.findNavController(fragment).navigate(
                role == Role.PROFESOR ? R.id.action_global_professorHome : R.id.action_global_studentHome);
    }

    /** Cierra la sesión en Supabase y en el teléfono, y vuelve al login. */
    public static void logout(@NonNull Fragment fragment) {
        new ViewModelProvider(fragment.requireActivity()).get(SessionViewModel.class).signOut();
        showMessage(fragment, R.string.logout_done);
        NavHostFragment.findNavController(fragment).navigate(R.id.action_global_login);
    }

    /**
     * Pinta una vista de estado (cargando / vacío / error con "Reintentar").
     * Devuelve {@code true} si hay contenido que mostrar.
     */
    public static <T> boolean bindState(@NonNull ViewStateBinding state, @Nullable UiState<T> uiState,
                                        boolean isEmpty, @StringRes int emptyMessage,
                                        @NonNull Runnable onRetry) {
        Context context = state.getRoot().getContext();
        boolean hasData = uiState != null && uiState.getData() != null && !isEmpty;
        state.stateProgress.setVisibility(View.GONE);
        state.stateRetry.setVisibility(View.GONE);
        state.stateMessage.setVisibility(View.GONE);

        if (hasData) {
            state.getRoot().setVisibility(View.GONE);
            return true;
        }
        state.getRoot().setVisibility(View.VISIBLE);
        if (uiState == null || uiState.isLoading()) {
            state.stateProgress.setVisibility(View.VISIBLE);
        } else if (uiState.isError()) {
            state.stateMessage.setText(ErrorMessages.from(context, uiState.getError()));
            state.stateMessage.setVisibility(View.VISIBLE);
            state.stateRetry.setVisibility(View.VISIBLE);
            state.stateRetry.setOnClickListener(v -> onRetry.run());
        } else {
            state.stateMessage.setText(emptyMessage);
            state.stateMessage.setVisibility(View.VISIBLE);
        }
        return false;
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
