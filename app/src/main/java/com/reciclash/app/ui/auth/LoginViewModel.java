package com.reciclash.app.ui.auth;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.reciclash.app.data.service.AuthService;
import com.reciclash.app.data.service.ProfileService;
import com.reciclash.app.model.Profile;
import com.reciclash.app.ui.common.UiState;
import com.reciclash.app.util.AppExecutors;

/** Inicio de sesión: valida con Supabase Auth y luego descarga el perfil para saber el rol. */
public class LoginViewModel extends ViewModel {

    private final MutableLiveData<UiState<Profile>> state = new MutableLiveData<>(null);

    /** {@code null} = formulario en reposo. */
    @NonNull
    public LiveData<UiState<Profile>> getState() {
        return state;
    }

    public void signIn(@NonNull String email, @NonNull String password) {
        if (state.getValue() != null && state.getValue().isLoading()) return; // evita doble envío
        state.setValue(UiState.loading(null));
        AppExecutors.io().execute(() -> {
            try {
                AuthService.get().signIn(email, password);
                state.postValue(UiState.success(ProfileService.get().getMyProfile()));
            } catch (Exception e) {
                state.postValue(UiState.error(e, null));
            }
        });
    }

    /** La pantalla ya atendió el resultado (navegó o mostró el error). */
    public void consume() {
        state.setValue(null);
    }
}
