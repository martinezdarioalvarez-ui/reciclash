package com.reciclash.app.ui.auth;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.reciclash.app.databinding.DialogPrivacyBinding;
import com.reciclash.app.ui.common.BaseDialogFragment;

/** Diálogo "Aviso de Privacidad RECICLASH". */
public class PrivacyDialogFragment extends BaseDialogFragment {

    public static final String TAG = "privacy";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        DialogPrivacyBinding binding = DialogPrivacyBinding.inflate(inflater, container, false);
        binding.okButton.setOnClickListener(v -> dismiss());
        return binding.getRoot();
    }
}
