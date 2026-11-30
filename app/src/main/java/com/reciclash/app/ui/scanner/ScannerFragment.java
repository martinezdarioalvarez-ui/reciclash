package com.reciclash.app.ui.scanner;

import android.graphics.Typeface;
import android.os.Bundle;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.StyleSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.reciclash.app.R;
import com.reciclash.app.databinding.FragmentScannerBinding;
import com.reciclash.app.model.ScanResult;
import com.reciclash.app.ui.common.UiUtils;

/**
 * Pantalla 3: escáner "Gemini AI" simulado. No usa la cámara ni envía imágenes a ningún
 * servicio: tanto "Capturar" como "Subir imagen" lanzan el mismo análisis simulado.
 */
public class ScannerFragment extends Fragment {

    private FragmentScannerBinding binding;
    private ScannerViewModel viewModel;

    // Selector de imágenes del sistema (no requiere permisos). La imagen no se procesa:
    // al elegir una, se dispara el mismo análisis simulado que en el HTML.
    private final ActivityResultLauncher<String> pickImage = registerForActivityResult(
            new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    viewModel.startAnalysis();
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentScannerBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(this).get(ScannerViewModel.class);

        binding.header.headerTitle.setText(R.string.scanner_title);
        binding.header.headerBack.setOnClickListener(v -> UiUtils.goToStudentHome(this));

        UiUtils.startPulse(binding.cubeIcon);
        UiUtils.startPulse(binding.analyzingTitle);
        binding.resultRecommendation.setText(buildRecommendation());

        binding.captureButton.setOnClickListener(v -> viewModel.startAnalysis());
        binding.uploadButton.setOnClickListener(v -> pickImage.launch("image/*"));
        binding.acceptButton.setOnClickListener(v -> UiUtils.goToStudentHome(this));

        viewModel.isAnalyzing().observe(getViewLifecycleOwner(), analyzing -> {
            boolean busy = Boolean.TRUE.equals(analyzing);
            binding.analyzingOverlay.setVisibility(busy ? View.VISIBLE : View.GONE);
            // En el HTML la capa desenfocaba el visor; aquí se oculta el marco para que no se transparente
            binding.aimFrame.setVisibility(busy ? View.INVISIBLE : View.VISIBLE);
        });
        viewModel.getResult().observe(getViewLifecycleOwner(), this::renderResult);
    }

    private void renderResult(@Nullable ScanResult result) {
        if (result == null) {
            binding.resultCard.setVisibility(View.GONE);
            return;
        }
        binding.resultItem.setText(result.getItemName());
        binding.resultExp.setText(getString(R.string.history_exp, result.getExpEarned()));
        binding.resultBonus.setText(getString(R.string.history_bonus, result.getBonusEarned()));
        binding.resultCard.setVisibility(View.VISIBLE);
    }

    /** "**Recomendación Gemini:** Enjuaga el envase..." */
    @NonNull
    private CharSequence buildRecommendation() {
        SpannableStringBuilder sb = new SpannableStringBuilder(getString(R.string.scanner_recommendation_label));
        sb.setSpan(new StyleSpan(Typeface.BOLD), 0, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.append(' ').append(getString(R.string.scanner_recommendation));
        return sb;
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }
}
