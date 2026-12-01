package com.reciclash.app.ui.professor;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.reciclash.app.databinding.DialogProfessorScanBinding;
import com.reciclash.app.ui.common.BaseDialogFragment;

/** Lector QR del profesor. El canje real se implementará en una fase posterior. */
public class ProfessorScanDialogFragment extends BaseDialogFragment {

    public static final String TAG = "professor_scan";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        DialogProfessorScanBinding binding = DialogProfessorScanBinding.inflate(inflater, container, false);
        binding.okButton.setOnClickListener(v -> dismiss());
        return binding.getRoot();
    }
}
