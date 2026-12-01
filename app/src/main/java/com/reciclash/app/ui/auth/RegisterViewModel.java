package com.reciclash.app.ui.auth;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.reciclash.app.data.service.AuthService;
import com.reciclash.app.data.service.ProfileService;
import com.reciclash.app.model.Profile;
import com.reciclash.app.ui.common.UiState;
import com.reciclash.app.util.AppExecutors;

/** Registro real: crea la cuenta en Supabase Auth; el perfil lo crea el trigger de la base de datos. */
public class RegisterViewModel extends ViewModel {

    /** Resultado del registro para la pantalla. */
    public static final class Outcome {
        /** Perfil ya creado si la sesión quedó iniciada; {@code null} si hay que confirmar el correo. */
        @Nullable public final Profile profile;

        Outcome(@Nullable Profile profile) {
            this.profile = profile;
        }
    }

    private final MutableLiveData<UiState<Outcome>> state = new MutableLiveData<>(null);

    @NonNull
    public LiveData<UiState<Outcome>> getState() {
        return state;
    }

    public void signUp(@NonNull AuthService.SignUpData data) {
        if (state.getValue() != null && state.getValue().isLoading()) return;
        state.setValue(UiState.loading(null));
        AppExecutors.io().execute(() -> {
            try {
                AuthService.SignUpResult result = AuthService.get().signUp(data);
                Profile profile = result == AuthService.SignUpResult.SIGNED_IN
                        ? ProfileService.get().getMyProfile()
                        : null;
                state.postValue(UiState.success(new Outcome(profile)));
            } catch (Exception e) {
                state.postValue(UiState.error(e, null));
            }
        });
    }

    public void consume() {
        state.setValue(null);
    }
}
