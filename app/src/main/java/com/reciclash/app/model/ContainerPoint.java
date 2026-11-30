package com.reciclash.app.model;

import androidx.annotation.NonNull;

/** Contenedor de reciclaje del mapa del campus con su instrucción de ruta. */
public final class ContainerPoint {

    private final String id;
    private final String title;
    private final String instruction;

    public ContainerPoint(@NonNull String id, @NonNull String title, @NonNull String instruction) {
        this.id = id;
        this.title = title;
        this.instruction = instruction;
    }

    @NonNull public String getId() { return id; }
    @NonNull public String getTitle() { return title; }
    @NonNull public String getInstruction() { return instruction; }
}
