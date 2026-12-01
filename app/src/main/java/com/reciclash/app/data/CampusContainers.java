package com.reciclash.app.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.reciclash.app.model.ContainerPoint;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Contenedores de reciclaje del campus que muestra el mapa. Es CONTENIDO FIJO de la app
 * (información del campus), no datos de usuarios. Si más adelante cambia seguido, se puede
 * mover a una tabla de Supabase.
 */
public final class CampusContainers {

    public static final List<ContainerPoint> ALL = Collections.unmodifiableList(Arrays.asList(
            new ContainerPoint("A", "Edificio A - Plásticos y PET",
                    "Camina 30m al norte, junto a la cafetería central."),
            new ContainerPoint("B", "Edificio B - Orgánicos y Papel",
                    "Camina 50m cruzando la plaza principal."),
            new ContainerPoint("LIB", "Biblioteca Central - Electrónicos y Cartón",
                    "A 20m de la entrada principal de biblioteca.")));

    private CampusContainers() {
    }

    @Nullable
    public static ContainerPoint find(@NonNull String id) {
        for (ContainerPoint point : ALL) {
            if (point.getId().equals(id)) return point;
        }
        return null;
    }
}
