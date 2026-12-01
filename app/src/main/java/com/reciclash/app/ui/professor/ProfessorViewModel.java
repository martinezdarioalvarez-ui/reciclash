package com.reciclash.app.ui.professor;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.reciclash.app.model.RedeemedStudent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Panel docente: lista de canjes filtrada por el texto de búsqueda (nombre o carrera).
 * En esta fase todavía no existen canjes en la base de datos, así que la lista empieza
 * vacía; la fase de canjes conectará aquí una tabla "redemptions" mediante un servicio.
 */
public class ProfessorViewModel extends ViewModel {

    private final MutableLiveData<List<RedeemedStudent>> redeemed =
            new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<String> query = new MutableLiveData<>("");
    private final MediatorLiveData<List<RedeemedStudent>> filtered = new MediatorLiveData<>();

    public ProfessorViewModel() {
        filtered.addSource(redeemed, list -> recompute());
        filtered.addSource(query, q -> recompute());
    }

    /** Lista completa (para el contador de "Alumnos Canjeados"). */
    @NonNull
    public LiveData<List<RedeemedStudent>> getAllRedeemed() {
        return redeemed;
    }

    /** Lista filtrada que se muestra en pantalla. */
    @NonNull
    public LiveData<List<RedeemedStudent>> getFilteredRedeemed() {
        return filtered;
    }

    public void setQuery(@NonNull String text) {
        if (!text.equals(query.getValue())) {
            query.setValue(text);
        }
    }

    private void recompute() {
        List<RedeemedStudent> all = redeemed.getValue();
        if (all == null) {
            filtered.setValue(Collections.emptyList());
            return;
        }
        String q = query.getValue() == null ? "" : query.getValue().toLowerCase(Locale.ROOT);
        List<RedeemedStudent> result = new ArrayList<>();
        for (RedeemedStudent s : all) {
            if (s.getName().toLowerCase(Locale.ROOT).contains(q)
                    || s.getCareer().toLowerCase(Locale.ROOT).contains(q)) {
                result.add(s);
            }
        }
        filtered.setValue(result);
    }
}
