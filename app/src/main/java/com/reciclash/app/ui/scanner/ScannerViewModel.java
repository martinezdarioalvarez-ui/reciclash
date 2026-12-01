package com.reciclash.app.ui.scanner;

import android.content.ContentResolver;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.reciclash.app.data.remote.ApiException;
import com.reciclash.app.data.service.ProfileService;
import com.reciclash.app.data.service.ScanService;
import com.reciclash.app.model.Material;
import com.reciclash.app.model.Progress;
import com.reciclash.app.model.Scan;
import com.reciclash.app.ui.common.UiState;
import com.reciclash.app.util.AppExecutors;
import com.reciclash.app.util.ImageCompressor;

import java.io.IOException;
import java.util.List;

/**
 * Registro de un residuo: foto + material + cantidad. Al guardar, sube la foto a Storage,
 * crea el escaneo (el servidor asigna los puntos) y consulta el progreso actualizado.
 */
public class ScannerViewModel extends ViewModel {

    /** Resultado mostrado en la tarjeta verde después de guardar. */
    public static final class SaveResult {
        @NonNull public final Scan scan;
        /** Bonus que sumó este escaneo, o {@code null} si no se pudo calcular. */
        @Nullable public final Integer bonusEarned;

        SaveResult(@NonNull Scan scan, @Nullable Integer bonusEarned) {
            this.scan = scan;
            this.bonusEarned = bonusEarned;
        }
    }

    private final ScanService scans;
    private final ProfileService profiles;

    private final MutableLiveData<Uri> photo = new MutableLiveData<>(null);
    private final MutableLiveData<String> selectedMaterial = new MutableLiveData<>(null);
    private final MutableLiveData<UiState<List<Material>>> materials = new MutableLiveData<>(null);
    private final MutableLiveData<UiState<SaveResult>> saveState = new MutableLiveData<>(null);

    public ScannerViewModel() {
        this(ScanService.get(), ProfileService.get());
    }

    ScannerViewModel(@NonNull ScanService scans, @NonNull ProfileService profiles) {
        this.scans = scans;
        this.profiles = profiles;
    }

    @NonNull public LiveData<Uri> getPhoto() { return photo; }
    @NonNull public LiveData<String> getSelectedMaterial() { return selectedMaterial; }
    @NonNull public LiveData<UiState<List<Material>>> getMaterials() { return materials; }
    /** {@code null} = formulario en reposo. */
    @NonNull public LiveData<UiState<SaveResult>> getSaveState() { return saveState; }

    public void setPhoto(@Nullable Uri uri) {
        photo.setValue(uri);
    }

    public void selectMaterial(@Nullable String code) {
        selectedMaterial.setValue(code);
    }

    /** Descarga la lista de materiales (solo la primera vez o tras un error). */
    public void loadMaterials() {
        UiState<List<Material>> current = materials.getValue();
        if (current != null && !current.isError()) return;
        materials.setValue(UiState.loading(null));
        AppExecutors.io().execute(() -> {
            try {
                materials.postValue(UiState.success(scans.getMaterials()));
            } catch (Exception e) {
                materials.postValue(UiState.error(e, null));
            }
        });
    }

    /** Nombre visible del material ("Plástico"), o el código si no está en la lista. */
    @NonNull
    public String labelFor(@NonNull String code) {
        UiState<List<Material>> state = materials.getValue();
        if (state != null && state.getData() != null) {
            for (Material m : state.getData()) {
                if (m.getCode().equals(code)) return m.getLabel();
            }
        }
        return code;
    }

    /** Archivo temporal donde la app de cámara guarda la foto que se está tomando. */
    @Nullable private Uri pendingCameraUri;

    @Nullable public Uri getPendingCameraUri() { return pendingCameraUri; }
    public void setPendingCameraUri(@Nullable Uri uri) { pendingCameraUri = uri; }

    /** Puntos por pieza del material elegido (solo informativo; el servidor decide). */
    public int pointsPerItem(@Nullable String code) {
        UiState<List<Material>> state = materials.getValue();
        if (code == null || state == null || state.getData() == null) return 0;
        for (Material m : state.getData()) {
            if (m.getCode().equals(code)) return m.getPoints();
        }
        return 0;
    }

    /**
     * Guarda el escaneo en Supabase.
     *
     * @param previousBonus bonus antes de escanear, para mostrar cuánto sumó este escaneo
     */
    public void save(@NonNull ContentResolver resolver, @Nullable String description, int quantity,
                     @Nullable Double weightGrams, @Nullable Integer previousBonus) {
        Uri image = photo.getValue();
        String material = selectedMaterial.getValue();
        if (image == null || material == null) return;
        if (saveState.getValue() != null && saveState.getValue().isLoading()) return; // evita doble envío

        saveState.setValue(UiState.loading(null));
        AppExecutors.io().execute(() -> {
            try {
                byte[] jpeg;
                try {
                    jpeg = ImageCompressor.compress(resolver, image);
                } catch (IOException | RuntimeException e) {
                    throw new ApiException(0, ApiException.IMAGE_ERROR, e.getMessage(), e);
                }
                String imagePath = scans.uploadImage(jpeg);
                Scan scan = scans.createScan(material, description, quantity, weightGrams, imagePath);

                Integer bonusEarned = null;
                if (previousBonus != null) {
                    try {
                        Progress after = profiles.getMyProgress();
                        bonusEarned = Math.max(0, after.getBonusPoints() - previousBonus);
                    } catch (ApiException ignored) {
                        // El escaneo ya se guardó; solo no se pudo calcular el bonus
                    }
                }
                saveState.postValue(UiState.success(new SaveResult(scan, bonusEarned)));
            } catch (Exception e) {
                saveState.postValue(UiState.error(e, null));
            }
        });
    }

    /** Deja el formulario listo para registrar otro residuo. */
    public void resetForm() {
        photo.setValue(null);
        selectedMaterial.setValue(null);
    }

    public void consumeSaveState() {
        saveState.setValue(null);
    }
}
