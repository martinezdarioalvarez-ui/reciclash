package com.reciclash.app.ui.scanner;

import android.graphics.Bitmap;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextWatcher;
import android.text.style.StyleSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.chip.Chip;
import com.reciclash.app.R;
import com.reciclash.app.databinding.FragmentScannerBinding;
import com.reciclash.app.model.Material;
import com.reciclash.app.model.Progress;
import com.reciclash.app.ui.SessionViewModel;
import com.reciclash.app.ui.common.ErrorMessages;
import com.reciclash.app.ui.common.UiState;
import com.reciclash.app.ui.common.UiUtils;
import com.reciclash.app.util.AppExecutors;
import com.reciclash.app.util.ImageCompressor;

import java.io.File;
import java.io.IOException;
import java.util.List;

/**
 * Escáner de residuos: el usuario toma (o elige) una foto, indica el material y la cantidad,
 * y el escaneo se guarda en Supabase con su foto. La foto queda como evidencia para que el
 * conteo de residuos sea exacto.
 */
public class ScannerFragment extends Fragment {

    private static final String STATE_CAMERA_URI = "camera_uri";
    private static final int PREVIEW_MAX_SIDE = 900;

    private FragmentScannerBinding binding;
    private ScannerViewModel viewModel;
    private SessionViewModel session;

    // Cámara del sistema: guarda la foto en un archivo temporal de la app (no requiere permisos)
    private final ActivityResultLauncher<Uri> takePicture = registerForActivityResult(
            new ActivityResultContracts.TakePicture(), saved -> {
                if (Boolean.TRUE.equals(saved) && viewModel.getPendingCameraUri() != null) {
                    viewModel.setPhoto(viewModel.getPendingCameraUri());
                }
            });

    // Galería del sistema (tampoco requiere permisos)
    private final ActivityResultLauncher<String> pickImage = registerForActivityResult(
            new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) viewModel.setPhoto(uri);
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
        session = new ViewModelProvider(requireActivity()).get(SessionViewModel.class);
        if (!UiUtils.ensureSession(this)) return; // ruta protegida

        if (savedInstanceState == null) {
            binding.quantityInput.setText(String.valueOf(1)); // cantidad por defecto: 1 pieza
        } else if (viewModel.getPendingCameraUri() == null) {
            String saved = savedInstanceState.getString(STATE_CAMERA_URI);
            if (saved != null) viewModel.setPendingCameraUri(Uri.parse(saved));
        }

        binding.header.headerTitle.setText(R.string.scanner_title);
        binding.header.headerBack.setOnClickListener(v -> UiUtils.goToStudentHome(this));
        UiUtils.startPulse(binding.cubeIcon);
        UiUtils.startPulse(binding.savingTitle);

        binding.captureButton.setOnClickListener(v -> openCamera());
        binding.uploadButton.setOnClickListener(v -> pickImage.launch("image/*"));
        binding.submitButton.setOnClickListener(v -> submit());
        binding.acceptButton.setOnClickListener(v -> UiUtils.goToStudentHome(this));

        binding.materialChips.setOnCheckedStateChangeListener((group, checkedIds) -> {
            String code = null;
            if (!checkedIds.isEmpty()) {
                View chip = group.findViewById(checkedIds.get(0));
                code = chip == null ? null : (String) chip.getTag();
            }
            viewModel.selectMaterial(code);
        });
        binding.quantityInput.addTextChangedListener(new SimpleWatcher(this::updatePointsPreview));

        viewModel.getPhoto().observe(getViewLifecycleOwner(), this::renderPhoto);
        viewModel.getMaterials().observe(getViewLifecycleOwner(), this::renderMaterials);
        viewModel.getSelectedMaterial().observe(getViewLifecycleOwner(), code -> updatePointsPreview());
        viewModel.getSaveState().observe(getViewLifecycleOwner(), this::renderSave);
        viewModel.loadMaterials();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (viewModel != null && viewModel.getPendingCameraUri() != null) {
            outState.putString(STATE_CAMERA_URI, viewModel.getPendingCameraUri().toString());
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Foto
    // ---------------------------------------------------------------------------------------------

    private void openCamera() {
        try {
            File dir = new File(requireContext().getCacheDir(), "scan_photos");
            if (!dir.exists() && !dir.mkdirs()) throw new IOException("No se pudo crear la carpeta");
            File file = File.createTempFile("scan_", ".jpg", dir);
            Uri uri = FileProvider.getUriForFile(requireContext(),
                    requireContext().getPackageName() + ".fileprovider", file);
            viewModel.setPendingCameraUri(uri);
            takePicture.launch(uri);
        } catch (IOException | IllegalArgumentException | android.content.ActivityNotFoundException e) {
            showFormError(getString(R.string.error_image));
        }
    }

    private void renderPhoto(@Nullable Uri uri) {
        binding.captureButton.setText(uri == null ? R.string.scanner_take_photo : R.string.scanner_retake_photo);
        if (uri == null) {
            binding.photoPreview.setImageDrawable(null);
            binding.photoPreview.setVisibility(View.GONE);
            binding.aimFrame.setVisibility(View.VISIBLE);
            return;
        }
        hideFormError();
        // Se decodifica una versión reducida en segundo plano para no trabar la pantalla
        android.content.ContentResolver resolver = requireContext().getContentResolver();
        AppExecutors.io().execute(() -> {
            Bitmap preview;
            try {
                preview = ImageCompressor.decodePreview(resolver, uri, PREVIEW_MAX_SIDE);
            } catch (IOException | RuntimeException e) {
                preview = null;
            }
            Bitmap result = preview;
            View root = getView();
            if (root == null) return;
            root.post(() -> {
                if (binding == null) return;
                if (result == null) {
                    viewModel.setPhoto(null);
                    showFormError(getString(R.string.error_image));
                    return;
                }
                binding.photoPreview.setImageBitmap(result);
                binding.photoPreview.setVisibility(View.VISIBLE);
                binding.aimFrame.setVisibility(View.GONE);
            });
        });
    }

    // ---------------------------------------------------------------------------------------------
    // Materiales
    // ---------------------------------------------------------------------------------------------

    private void renderMaterials(@Nullable UiState<List<Material>> state) {
        List<Material> list = state == null ? null : state.getData();
        boolean hasData = UiUtils.bindState(binding.materialsState, state, list == null || list.isEmpty(),
                R.string.error_unexpected, () -> viewModel.loadMaterials());
        binding.materialChips.setVisibility(hasData ? View.VISIBLE : View.GONE);
        if (!hasData || binding.materialChips.getChildCount() == list.size()) return;

        binding.materialChips.removeAllViews();
        String selected = viewModel.getSelectedMaterial().getValue();
        LayoutInflater inflater = getLayoutInflater();
        for (Material material : list) {
            Chip chip = (Chip) inflater.inflate(R.layout.item_material_chip, binding.materialChips, false);
            chip.setId(View.generateViewId());
            chip.setTag(material.getCode());
            chip.setText(material.getLabel());
            binding.materialChips.addView(chip);
            if (material.getCode().equals(selected)) chip.setChecked(true);
        }
    }

    private void updatePointsPreview() {
        if (binding == null) return;
        int perItem = viewModel.pointsPerItem(viewModel.getSelectedMaterial().getValue());
        Integer quantity = parseQuantity();
        if (perItem <= 0 || quantity == null) {
            binding.pointsPreview.setVisibility(View.GONE);
            return;
        }
        binding.pointsPreview.setText(getString(R.string.scanner_points_preview, perItem * quantity));
        binding.pointsPreview.setVisibility(View.VISIBLE);
    }

    // ---------------------------------------------------------------------------------------------
    // Guardar
    // ---------------------------------------------------------------------------------------------

    private void submit() {
        binding.quantityLayout.setError(null);
        binding.weightLayout.setError(null);
        if (viewModel.getPhoto().getValue() == null) {
            showFormError(getString(R.string.scanner_need_photo));
            return;
        }
        if (viewModel.getSelectedMaterial().getValue() == null) {
            showFormError(getString(R.string.scanner_need_material));
            return;
        }
        Integer quantity = parseQuantity();
        if (quantity == null) {
            binding.quantityLayout.setError(getString(R.string.scanner_quantity_error));
            return;
        }
        Double weight = null;
        String weightText = text(binding.weightInput.getText());
        if (!weightText.isEmpty()) {
            try {
                weight = Double.parseDouble(weightText.replace(',', '.'));
            } catch (NumberFormatException ignored) {
                weight = -1.0;
            }
            if (weight <= 0) {
                binding.weightLayout.setError(getString(R.string.scanner_weight_error));
                return;
            }
        }
        hideFormError();

        UiState<Progress> progress = session.getProgress().getValue();
        Integer previousBonus = progress != null && progress.getData() != null
                ? progress.getData().getBonusPoints() : null;
        viewModel.save(requireContext().getContentResolver(), text(binding.descriptionInput.getText()),
                quantity, weight, previousBonus);
    }

    private void renderSave(@Nullable UiState<ScannerViewModel.SaveResult> state) {
        boolean saving = state != null && state.isLoading();
        binding.savingOverlay.setVisibility(saving ? View.VISIBLE : View.GONE);
        binding.submitButton.setEnabled(!saving);
        binding.captureButton.setEnabled(!saving);
        binding.uploadButton.setEnabled(!saving);
        if (state == null || saving) return;

        if (state.isError()) {
            showFormError(ErrorMessages.from(requireContext(), state.getError()));
            viewModel.consumeSaveState();
            return;
        }

        ScannerViewModel.SaveResult result = state.getData();
        if (result == null) return;
        String code = result.scan.getMaterial();
        binding.resultBadge.setText(viewModel.labelFor(code));
        binding.resultItem.setText(result.scan.getDescription() != null
                ? result.scan.getDescription() : viewModel.labelFor(code));
        binding.resultExp.setText(getString(R.string.history_exp, result.scan.getPoints()));
        if (result.bonusEarned != null) {
            binding.resultBonus.setText(getString(R.string.scanner_bonus, result.bonusEarned));
            binding.resultBonus.setVisibility(View.VISIBLE);
        } else {
            binding.resultBonus.setVisibility(View.GONE);
        }
        binding.resultRecommendation.setText(buildRecommendation(code));
        binding.formSection.setVisibility(View.GONE);
        binding.captureButton.setVisibility(View.GONE);
        binding.uploadButton.setVisibility(View.GONE);
        binding.resultCard.setVisibility(View.VISIBLE);
        binding.scroll.post(() -> {
            if (binding != null) binding.scroll.smoothScrollTo(0, binding.resultCard.getTop());
        });

        // El nivel, los puntos y el historial se actualizan con los datos reales del servidor
        session.refreshDashboard();
        if (!state.equals(lastAnnounced)) {
            lastAnnounced = state;
            UiUtils.showMessage(this, R.string.scanner_saved);
        }
    }

    @Nullable private UiState<ScannerViewModel.SaveResult> lastAnnounced;

    /** "**Recomendación:** ..." según el material y los contenedores del campus. */
    @NonNull
    private CharSequence buildRecommendation(@NonNull String materialCode) {
        @StringRes int text;
        switch (materialCode) {
            case "plastico": text = R.string.recommend_plastico; break;
            case "papel_carton": text = R.string.recommend_papel_carton; break;
            case "organico": text = R.string.recommend_organico; break;
            case "electronico": text = R.string.recommend_electronico; break;
            default: text = R.string.recommend_default; break;
        }
        SpannableStringBuilder sb = new SpannableStringBuilder(getString(R.string.scanner_recommendation_label));
        sb.setSpan(new StyleSpan(Typeface.BOLD), 0, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.append(' ').append(getString(text));
        return sb;
    }

    // ---------------------------------------------------------------------------------------------
    // Utilidades
    // ---------------------------------------------------------------------------------------------

    /** Cantidad válida (1 a 50) o {@code null}. */
    @Nullable
    private Integer parseQuantity() {
        try {
            int value = Integer.parseInt(text(binding.quantityInput.getText()));
            return value >= 1 && value <= 50 ? value : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private void showFormError(@NonNull String message) {
        binding.formError.setText(message);
        binding.formError.setVisibility(View.VISIBLE);
    }

    private void hideFormError() {
        binding.formError.setVisibility(View.GONE);
    }

    @NonNull
    private static String text(@Nullable CharSequence value) {
        return value == null ? "" : value.toString().trim();
    }

    private static final class SimpleWatcher implements TextWatcher {
        private final Runnable onChange;

        SimpleWatcher(@NonNull Runnable onChange) {
            this.onChange = onChange;
        }

        @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
        @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }
        @Override public void afterTextChanged(Editable s) { onChange.run(); }
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }
}
