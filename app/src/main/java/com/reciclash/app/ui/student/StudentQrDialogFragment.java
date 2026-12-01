package com.reciclash.app.ui.student;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.reciclash.app.R;
import com.reciclash.app.databinding.DialogStudentQrBinding;
import com.reciclash.app.model.Progress;
import com.reciclash.app.ui.SessionViewModel;
import com.reciclash.app.ui.common.BaseDialogFragment;
import com.reciclash.app.ui.common.UiState;

/**
 * Se abre al completar la barra de bonus. En esta fase solo informa: el canje con el
 * profesor (QR real y registro en la base de datos) se implementará en una fase posterior.
 */
public class StudentQrDialogFragment extends BaseDialogFragment {

    public static final String TAG = "student_qr";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        DialogStudentQrBinding binding = DialogStudentQrBinding.inflate(inflater, container, false);
        SessionViewModel session = new ViewModelProvider(requireActivity()).get(SessionViewModel.class);

        UiState<Progress> state = session.getProgress().getValue();
        int goal = state != null && state.getData() != null ? state.getData().getBonusGoal() : 0;
        binding.message.setText(getString(R.string.qr_coming_soon, goal));
        binding.okButton.setOnClickListener(v -> dismiss());
        return binding.getRoot();
    }
}
