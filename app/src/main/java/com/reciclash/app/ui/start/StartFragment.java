package com.reciclash.app.ui.start;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.reciclash.app.R;
import com.reciclash.app.data.remote.ApiException;
import com.reciclash.app.databinding.FragmentStartBinding;
import com.reciclash.app.model.Profile;
import com.reciclash.app.ui.SessionViewModel;
import com.reciclash.app.ui.common.ErrorMessages;
import com.reciclash.app.ui.common.UiState;
import com.reciclash.app.ui.common.UiUtils;

/**
 * Pantalla de arranque y "guardia" de rutas protegidas:
 * <ul>
 *   <li>Sin sesión guardada → login.</li>
 *   <li>Con sesión → descarga el perfil y entra al inicio del alumno o del profesor.</li>
 *   <li>Si la sesión ya no es válida → login. Si no hay internet → mensaje y "Reintentar".</li>
 * </ul>
 */
public class StartFragment extends Fragment {

    private FragmentStartBinding binding;
    private SessionViewModel session;
    private boolean navigated;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentStartBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        session = new ViewModelProvider(requireActivity()).get(SessionViewModel.class);

        binding.retryButton.setOnClickListener(v -> session.loadProfile());
        binding.logoutButton.setOnClickListener(v -> UiUtils.logout(this));

        if (!session.isConfigured()) {
            showError(getString(R.string.error_not_configured), false);
            return;
        }
        if (!session.hasSession()) {
            NavHostFragment.findNavController(this).navigate(R.id.action_global_login);
            return;
        }

        session.getProfile().observe(getViewLifecycleOwner(), this::render);
        session.loadProfile();
    }

    private void render(@Nullable UiState<Profile> state) {
        if (state == null || state.isLoading()) {
            binding.progress.setVisibility(View.VISIBLE);
            binding.errorText.setVisibility(View.GONE);
            binding.retryButton.setVisibility(View.GONE);
            binding.logoutButton.setVisibility(View.GONE);
            return;
        }
        if (state.isError()) {
            Throwable error = state.getError();
            if (error instanceof ApiException && ((ApiException) error).is(ApiException.SESSION_EXPIRED)) {
                NavHostFragment.findNavController(this).navigate(R.id.action_global_login);
                return;
            }
            showError(ErrorMessages.from(requireContext(), error), true);
            return;
        }
        Profile profile = state.getData();
        if (profile != null && !navigated) {
            navigated = true;
            UiUtils.goToRoleHome(this, profile.getRole());
        }
    }

    private void showError(@NonNull String message, boolean canRetry) {
        binding.progress.setVisibility(View.GONE);
        binding.errorText.setText(message);
        binding.errorText.setVisibility(View.VISIBLE);
        binding.retryButton.setVisibility(canRetry ? View.VISIBLE : View.GONE);
        binding.logoutButton.setVisibility(canRetry ? View.VISIBLE : View.GONE);
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }
}
