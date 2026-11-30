package com.reciclash.app.ui.auth;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.textfield.TextInputLayout;
import com.reciclash.app.R;
import com.reciclash.app.databinding.FragmentLoginBinding;
import com.reciclash.app.model.Role;
import com.reciclash.app.ui.SessionViewModel;
import com.reciclash.app.ui.common.UiUtils;

/**
 * Pantalla 1: inicio de sesión simulado. No valida credenciales: solo exige que los campos
 * no estén vacíos (como el atributo "required" del HTML) y entra según el rol elegido.
 */
public class LoginFragment extends Fragment {

    /** Pausa entre el mensaje de bienvenida y el cambio de pantalla (igual que el HTML). */
    static final long NAVIGATION_DELAY_MS = 800L;

    private FragmentLoginBinding binding;
    private SessionViewModel session;
    private final Handler handler = new Handler(Looper.getMainLooper());

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentLoginBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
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
    }

    private void submit() {
        boolean userOk = requireFilled(binding.userLayout);
        boolean passOk = requireFilled(binding.passwordLayout);
        if (!userOk || !passOk) {
            return;
        }

        Role role = binding.roleToggle.getCheckedButtonId() == R.id.roleProfessor
                ? Role.PROFESOR : Role.ALUMNO;
        String username = session.login(String.valueOf(binding.userInput.getText()), role);
        UiUtils.showMessage(this, getString(R.string.login_welcome, username));

        handler.postDelayed(() -> NavHostFragment.findNavController(this).navigate(
                role == Role.ALUMNO ? R.id.action_global_studentHome : R.id.action_global_professorHome),
                NAVIGATION_DELAY_MS);
    }

    /** Marca el campo como obligatorio si está vacío. */
    private boolean requireFilled(@NonNull TextInputLayout layout) {
        boolean empty = layout.getEditText() == null || TextUtils.isEmpty(layout.getEditText().getText());
        layout.setError(empty ? getString(R.string.error_required) : null);
        return !empty;
    }

    @Override
    public void onDestroyView() {
        handler.removeCallbacksAndMessages(null);
        binding = null;
        super.onDestroyView();
    }
}
