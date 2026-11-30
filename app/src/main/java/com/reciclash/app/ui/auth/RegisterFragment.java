package com.reciclash.app.ui.auth;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.textfield.TextInputLayout;
import com.reciclash.app.R;
import com.reciclash.app.databinding.FragmentRegisterBinding;
import com.reciclash.app.ui.common.UiUtils;

/**
 * Registro simulado. Igual que en el HTML, los datos capturados no se guardan:
 * solo se valida el formulario y se entra al inicio del tipo de usuario elegido.
 */
public class RegisterFragment extends Fragment {

    private FragmentRegisterBinding binding;
    private final Handler handler = new Handler(Looper.getMainLooper());

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentRegisterBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        binding.backButton.setOnClickListener(v -> NavHostFragment.findNavController(this).navigateUp());

        // Carrera y Grado/Grupo solo aplican a alumnos
        binding.roleToggle.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) {
                binding.studentExtraFields.setVisibility(
                        checkedId == R.id.roleProfessor ? View.GONE : View.VISIBLE);
            }
        });
        binding.studentExtraFields.setVisibility(
                binding.roleToggle.getCheckedButtonId() == R.id.roleProfessor ? View.GONE : View.VISIBLE);

        binding.submitButton.setOnClickListener(v -> submit());
    }

    private void submit() {
        boolean nameOk = requireFilled(binding.nameLayout);
        boolean emailOk = validateEmail();
        boolean passOk = requireFilled(binding.passwordLayout);
        if (!nameOk || !emailOk || !passOk) {
            return;
        }

        boolean isStudent = binding.roleToggle.getCheckedButtonId() != R.id.roleProfessor;
        UiUtils.showMessage(this, R.string.register_success);
        handler.postDelayed(() -> NavHostFragment.findNavController(this).navigate(
                isStudent ? R.id.action_global_studentHome : R.id.action_global_professorHome),
                LoginFragment.NAVIGATION_DELAY_MS);
    }

    private boolean requireFilled(@NonNull TextInputLayout layout) {
        boolean empty = layout.getEditText() == null || TextUtils.isEmpty(layout.getEditText().getText());
        layout.setError(empty ? getString(R.string.error_required) : null);
        return !empty;
    }

    private boolean validateEmail() {
        if (!requireFilled(binding.emailLayout)) {
            return false;
        }
        CharSequence email = binding.emailInput.getText();
        boolean valid = email != null && Patterns.EMAIL_ADDRESS.matcher(email).matches();
        binding.emailLayout.setError(valid ? null : getString(R.string.error_email));
        return valid;
    }

    @Override
    public void onDestroyView() {
        handler.removeCallbacksAndMessages(null);
        binding = null;
        super.onDestroyView();
    }
}
