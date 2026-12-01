package com.reciclash.app.ui;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.reciclash.app.data.service.AuthService;
import com.reciclash.app.data.service.ProfileService;
import com.reciclash.app.data.service.ScanService;
import com.reciclash.app.model.Profile;
import com.reciclash.app.model.Progress;
import com.reciclash.app.model.Scan;
import com.reciclash.app.ui.common.UiState;
import com.reciclash.app.util.AppExecutors;

import java.util.List;
import java.util.concurrent.Callable;

/**
 * ViewModel compartido por todas las pantallas (vive mientras viva la Activity).
 * Guarda el perfil, el progreso y el historial del usuario con sesión, todo leído de
 * Supabase a través de los servicios. Las pantallas solo observan estos LiveData.
 */
public class SessionViewModel extends ViewModel {

    /** Cuántos escaneos se muestran en "Actividad Reciente". */
    public static final int RECENT_SCANS_LIMIT = 20;

    private final AuthService auth;
    private final ProfileService profiles;
    private final ScanService scans;

    private final MutableLiveData<UiState<Profile>> profile = new MutableLiveData<>();
    private final MutableLiveData<UiState<Progress>> progress = new MutableLiveData<>();
    private final MutableLiveData<UiState<List<Scan>>> recentScans = new MutableLiveData<>();

    public SessionViewModel() {
        this(AuthService.get(), ProfileService.get(), ScanService.get());
    }

    SessionViewModel(@NonNull AuthService auth, @NonNull ProfileService profiles, @NonNull ScanService scans) {
        this.auth = auth;
        this.profiles = profiles;
        this.scans = scans;
    }

    @NonNull public LiveData<UiState<Profile>> getProfile() { return profile; }
    @NonNull public LiveData<UiState<Progress>> getProgress() { return progress; }
    @NonNull public LiveData<UiState<List<Scan>>> getRecentScans() { return recentScans; }

    public boolean hasSession() {
        return auth.hasSession();
    }

    public boolean isConfigured() {
        return auth.isConfigured();
    }

    /** Perfil ya cargado (o {@code null}). */
    @Nullable
    public Profile currentProfile() {
        UiState<Profile> state = profile.getValue();
        return state == null ? null : state.getData();
    }

    /** Guarda el perfil obtenido al iniciar sesión o registrarse. */
    public void setProfile(@NonNull Profile value) {
        profile.setValue(UiState.success(value));
    }

    /** Descarga el perfil del usuario con sesión. */
    public void loadProfile() {
        run(profile, profiles::getMyProfile);
    }

    /** Descarga progreso (nivel, puntos, bonus, estadísticas) e historial reciente. */
    public void refreshDashboard() {
        run(progress, profiles::getMyProgress);
        run(recentScans, () -> scans.getMyScans(RECENT_SCANS_LIMIT));
    }

    /** Cierra sesión y borra de memoria los datos del usuario. */
    public void signOut() {
        profile.setValue(null);
        progress.setValue(null);
        recentScans.setValue(null);
        AppExecutors.io().execute(auth::signOut);
    }

    /**
     * Ejecuta una tarea de red en segundo plano y publica cargando → listo/error.
     * Mientras carga se conserva el dato anterior para que la pantalla no parpadee.
     */
    private static <T> void run(@NonNull MutableLiveData<UiState<T>> target, @NonNull Callable<T> task) {
        UiState<T> previous = target.getValue();
        target.setValue(UiState.loading(previous == null ? null : previous.getData()));
        AppExecutors.io().execute(() -> {
            try {
                target.postValue(UiState.success(task.call()));
            } catch (Exception e) {
                target.postValue(UiState.error(e, previous == null ? null : previous.getData()));
            }
        });
    }
}
