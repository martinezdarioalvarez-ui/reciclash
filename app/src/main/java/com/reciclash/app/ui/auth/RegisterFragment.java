package com.reciclash.app.ui.auth;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.textfield.TextInputLayout;
import com.reciclash.app.R;
import com.reciclash.app.data.service.AuthService;
import com.reciclash.app.databinding.FragmentRegisterBinding;
import com.reciclash.app.domain.AuthValidator;
import com.reciclash.app.model.Profile;
import com.reciclash.app.model.Role;
import com.reciclash.app.ui.SessionViewModel;
import com.reciclash.app.ui.common.ErrorMessages;
import com.reciclash.app.ui.common.UiState;
import com.reciclash.app.ui.common.UiUtils;

/**
 * Registro real. Los datos que escribe el usuario (nombre, usuario, carrera, grado, rol)
 * se guardan en su perfil de Supabase.
 */
public class RegisterFragment extends Fragment {

    private FragmentRegisterBinding binding;
    private RegisterViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentRegisterBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(this).get(RegisterViewModel.class);

        binding.backButton.setOnClickListener(v -> NavHostFragment.findNavController(this).navigateUp());

        // Carrera y Grado/Grupo solo aplican a alumnos
        binding.roleToggle.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) {
                binding.studentExtraFields.setVisibility(
                        checkedId == R.id.roleProfessor ? View.GONE : View.VISIBLE);
            }
        });
        binding.studentExtraFields.setVisibility(isProfessor() ? View.GONE : View.VISIBLE);

        binding.submitButton.setOnClickListener(v -> submit());
        viewModel.getState().observe(getViewLifecycleOwner(), this::render);
    }

    private boolean isProfessor() {
        return binding.roleToggle.getCheckedButtonId() == R.id.roleProfessor;
    }

    private void submit() {
        String fullName = text(binding.nameInput.getText());
        String username = AuthValidator.normalizeUsername(text(binding.usernameInput.getText()));
        String email = text(binding.emailInput.getText());
        String password = binding.passwordInput.getText() == null ? "" : binding.passwordInput.getText().toString();

        boolean ok = show(binding.nameLayout, AuthValidator.checkRequired(fullName));
        ok &= show(binding.usernameLayout, AuthValidator.checkUsername(username));
        ok &= show(binding.emailLayout, AuthValidator.checkEmail(email));
        ok &= show(binding.passwordLayout, AuthValidator.checkNewPassword(password));
        binding.formError.setVisibility(View.GONE);
        if (!ok) return;

        boolean professor = isProfessor();
        String career = professor ? null : emptyToNull(text(binding.careerInput.getText()));
        String grade = professor ? null : emptyToNull(text(binding.gradeInput.getText()));

        viewModel.signUp(new AuthService.SignUpData(email, password, username, fullName,
                professor ? Role.PROFESOR : Role.ALUMNO, career, grade));
    }

    /** Muestra el error del campo; devuelve {@code true} si es válido. */
    private boolean show(@NonNull TextInputLayout layout, @Nullable AuthValidator.Problem problem) {
        layout.setError(problem == null ? null : getString(messageFor(problem)));
        return problem == null;
    }

    @StringRes
    private static int messageFor(@NonNull AuthValidator.Problem problem) {
        switch (problem) {
            case INVALID_EMAIL: return R.string.error_email;
            case INVALID_USERNAME: return R.string.error_username_format;
            case WEAK_PASSWORD: return R.string.error_weak_password_local;
            case REQUIRED:
            default: return R.string.error_required;
        }
    }

    private void render(@Nullable UiState<RegisterViewModel.Outcome> state) {
        boolean loading = state != null && state.isLoading();
        binding.submitButton.setEnabled(!loading);
        binding.submitButton.setText(loading ? R.string.register_submitting : R.string.register_submit);
        if (state == null || loading) return;

        if (state.isError()) {
            binding.formError.setText(ErrorMessages.from(requireContext(), state.getError()));
            binding.formError.setVisibility(View.VISIBLE);
            viewModel.consume();
            return;
        }

        RegisterViewModel.Outcome outcome = state.getData();
        viewModel.consume();
        if (outcome == null) return;
        Profile profile = outcome.profile;
        if (profile != null) {
            // Confirmación de correo desactivada: ya hay sesión
            new ViewModelProvider(requireActivity()).get(SessionViewModel.class).setProfile(profile);
            UiUtils.showMessage(this, R.string.register_success);
            UiUtils.goToRoleHome(this, profile.getRole());
        } else {
            // Confirmación activada: hay que abrir el enlace del correo y luego iniciar sesión
            UiUtils.showMessage(this, R.string.register_confirm_email);
            NavHostFragment.findNavController(this).navigateUp();
        }
    }

    @NonNull
    private static String text(@Nullable CharSequence value) {
        return value == null ? "" : value.toString().trim();
    }

    @Nullable
    private static String emptyToNull(@NonNull String value) {
        return value.isEmpty() ? null : value;
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }
}
