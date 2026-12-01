package com.reciclash.app.ui.map;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.reciclash.app.data.CampusContainers;
import com.reciclash.app.model.ContainerPoint;

/** Guarda qué contenedor del mapa está seleccionado para mostrar su ruta. */
public class MapViewModel extends ViewModel {

    /** {@code null} = se muestra la tarjeta por defecto del Edificio A. */
    private final MutableLiveData<ContainerPoint> selected = new MutableLiveData<>(null);

    @NonNull
    public LiveData<ContainerPoint> getSelected() {
        return selected;
    }

    /** Selecciona el contenedor por su id ("A", "B" o "LIB"). */
    public void select(@NonNull String containerId) {
        ContainerPoint point = CampusContainers.find(containerId);
        if (point != null) {
            selected.setValue(point);
        }
    }
}
