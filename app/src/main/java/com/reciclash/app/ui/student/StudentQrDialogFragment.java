package com.reciclash.app.ui.student;

import android.graphics.Typeface;
import android.os.Bundle;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;

import com.reciclash.app.R;
import com.reciclash.app.databinding.DialogStudentQrBinding;
import com.reciclash.app.model.User;
import com.reciclash.app.ui.SessionViewModel;
import com.reciclash.app.ui.common.BaseDialogFragment;
import com.reciclash.app.ui.common.UiUtils;

/** Diálogo con el QR de intercambio del alumno y el botón para simular el escaneo del profesor. */
public class StudentQrDialogFragment extends BaseDialogFragment {

    public static final String TAG = "student_qr";

    private DialogStudentQrBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = DialogStudentQrBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        SessionViewModel session = new ViewModelProvider(requireActivity()).get(SessionViewModel.class);

        User user = session.getUser().getValue();
        if (user != null) {
            binding.studentInfo.setText(buildInfo(user));
        }

        binding.simulateButton.setOnClickListener(v -> {
            // Simula que el profesor escaneó el código: drena los 100 pts y lo registra
            session.redeemBonus();
            UiUtils.showMessage(this, R.string.qr_redeemed);
            dismiss();
        });
    }

    /** "Alumno: Nombre (Carrera)" + salto + "Puntos a transferir: **100 Pts**". */
    @NonNull
    private CharSequence buildInfo(@NonNull User user) {
        SpannableStringBuilder sb = new SpannableStringBuilder();
        sb.append(getString(R.string.qr_student_info, user.getName(), user.getCareer()));
        sb.append('\n');
        sb.append(getString(R.string.qr_points_label));
        int start = sb.length();
        sb.append(getString(R.string.qr_points_value));
        sb.setSpan(new StyleSpan(Typeface.BOLD), start, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.setSpan(new ForegroundColorSpan(ContextCompat.getColor(requireContext(), R.color.emerald_600)),
                start, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return sb;
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }
}
