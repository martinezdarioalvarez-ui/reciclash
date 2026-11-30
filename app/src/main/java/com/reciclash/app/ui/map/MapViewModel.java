package com.reciclash.app.ui.map;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.reciclash.app.data.ReciclashRepository;
import com.reciclash.app.model.ContainerPoint;

/** Guarda qué contenedor del mapa está seleccionado para mostrar su ruta. */
public class MapViewModel extends ViewModel {

    private final ReciclashRepository repository;

    /** {@code null} = se muestra la tarjeta por defecto del Edificio A. */
    private final MutableLiveData<ContainerPoint> selected = new MutableLiveData<>(null);

    public MapViewModel() {
        this(ReciclashRepository.getInstance());
    }

    MapViewModel(@NonNull ReciclashRepository repository) {
        this.repository = repository;
    }

    @NonNull
    public LiveData<ContainerPoint> getSelected() {
        return selected;
    }

    /** Selecciona el contenedor por su id ("A", "B" o "LIB"). */
    public void select(@NonNull String containerId) {
        ContainerPoint point = find(containerId);
        if (point != null) {
            selected.setValue(point);
        }
    }

    @Nullable
    private ContainerPoint find(@NonNull String id) {
        for (ContainerPoint point : repository.getContainers()) {
            if (point.getId().equals(id)) {
                return point;
            }
        }
        return null;
    }
}
