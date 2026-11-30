package com.reciclash.app.ui.professor;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.reciclash.app.R;
import com.reciclash.app.databinding.DialogProfessorScanBinding;
import com.reciclash.app.ui.common.BaseDialogFragment;
import com.reciclash.app.ui.common.UiUtils;

/**
 * Lector QR simulado del profesor. Como en el HTML, "Simular Escaneo Exitoso" solo muestra
 * el aviso: no agrega ningún alumno a la lista.
 */
public class ProfessorScanDialogFragment extends BaseDialogFragment {

    public static final String TAG = "professor_scan";
    public static final String RESULT_KEY = "professor_scan_done";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        DialogProfessorScanBinding binding = DialogProfessorScanBinding.inflate(inflater, container, false);

        UiUtils.startPulse(binding.scanLine);

        binding.simulateButton.setOnClickListener(v -> {
            UiUtils.showMessage(this, R.string.prof_scan_success);
            getParentFragmentManager().setFragmentResult(RESULT_KEY, Bundle.EMPTY);
            dismiss();
        });
        binding.cancelButton.setOnClickListener(v -> dismiss());
        return binding.getRoot();
    }
}
