package com.reciclash.app.ui.auth;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.reciclash.app.R;
import com.reciclash.app.databinding.FragmentLoginBinding;
import com.reciclash.app.domain.AuthValidator;
import com.reciclash.app.model.Profile;
import com.reciclash.app.ui.SessionViewModel;
import com.reciclash.app.ui.common.ErrorMessages;
import com.reciclash.app.ui.common.UiState;
import com.reciclash.app.ui.common.UiUtils;

/**
 * Inicio de sesión real con Supabase Auth (correo y contraseña). El rol ya no se elige aquí:
 * se lee del perfil guardado en la base de datos.
 */
public class LoginFragment extends Fragment {

    private FragmentLoginBinding binding;
    private LoginViewModel viewModel;
    private SessionViewModel session;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentLoginBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(this).get(LoginViewModel.class);
        session = new ViewModelProvider(requireActivity()).get(SessionViewModel.class);

        binding.passwordInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                submit();
                return true;
            }
            return false;
        });
        binding.submitButton.setOnClickListener(v -> submit());
        binding.createAccountButton.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.action_login_to_register));
        binding.privacyButton.setOnClickListener(v ->
                new PrivacyDialogFragment().show(getChildFragmentManager(), PrivacyDialogFragment.TAG));

        viewModel.getState().observe(getViewLifecycleOwner(), this::render);
    }

    private void submit() {
        String email = text(binding.emailInput.getText());
        String password = binding.passwordInput.getText() == null ? "" : binding.passwordInput.getText().toString();

        AuthValidator.Problem emailProblem = AuthValidator.checkEmail(email);
        AuthValidator.Problem passProblem = AuthValidator.checkRequired(password);
        binding.emailLayout.setError(emailProblem == null ? null : getString(
                emailProblem == AuthValidator.Problem.REQUIRED ? R.string.error_required : R.string.error_email));
        binding.passwordLayout.setError(passProblem == null ? null : getString(R.string.error_required));
        binding.formError.setVisibility(View.GONE);
        if (emailProblem != null || passProblem != null) return;

        viewModel.signIn(email, password);
    }

    private void render(@Nullable UiState<Profile> state) {
        boolean loading = state != null && state.isLoading();
        binding.submitButton.setEnabled(!loading);
        binding.submitButton.setText(loading ? R.string.login_submitting : R.string.login_submit);
        binding.emailInput.setEnabled(!loading);
        binding.passwordInput.setEnabled(!loading);
        if (state == null || loading) return;

        if (state.isError()) {
            binding.formError.setText(ErrorMessages.from(requireContext(), state.getError()));
            binding.formError.setVisibility(View.VISIBLE);
            viewModel.consume();
            return;
        }

        Profile profile = state.getData();
        if (profile != null) {
            viewModel.consume();
            session.setProfile(profile);
            UiUtils.showMessage(this, getString(R.string.login_welcome, profile.getFullName()));
            UiUtils.goToRoleHome(this, profile.getRole());
        }
    }

    @NonNull
    private static String text(@Nullable CharSequence value) {
        return value == null ? "" : value.toString().trim();
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }
}
