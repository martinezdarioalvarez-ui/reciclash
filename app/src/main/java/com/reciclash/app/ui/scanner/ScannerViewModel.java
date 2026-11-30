package com.reciclash.app.ui.scanner;

import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.reciclash.app.data.ReciclashRepository;
import com.reciclash.app.model.ScanResult;

/**
 * Lógica del escáner simulado: muestra la capa de "Analizando..." durante 2 segundos
 * y después registra siempre el mismo residuo (botella PET), igual que el HTML.
 */
public class ScannerViewModel extends ViewModel {

    /** Duración de la animación de análisis simulado. */
    static final long ANALYSIS_DELAY_MS = 2000L;

    private final ReciclashRepository repository;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private final MutableLiveData<Boolean> analyzing = new MutableLiveData<>(false);
    private final MutableLiveData<ScanResult> result = new MutableLiveData<>(null);

    public ScannerViewModel() {
        this(ReciclashRepository.getInstance());
    }

    ScannerViewModel(@NonNull ReciclashRepository repository) {
        this.repository = repository;
    }

    @NonNull
    public LiveData<Boolean> isAnalyzing() {
        return analyzing;
    }

    /** Último resultado mostrado en la tarjeta ({@code null} = tarjeta oculta). */
    @NonNull
    public LiveData<ScanResult> getResult() {
        return result;
    }

    /**
     * Inicia un análisis simulado. Igual que en el HTML, cada pulsación programa su propio
     * análisis y el escaneo se registra aunque el usuario salga de la pantalla antes de que termine.
     */
    public void startAnalysis() {
        analyzing.setValue(true);
        result.setValue(null);
        handler.postDelayed(() -> {
            analyzing.setValue(false);
            result.setValue(repository.registerScan());
        }, ANALYSIS_DELAY_MS);
    }
}
