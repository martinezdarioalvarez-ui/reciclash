package com.reciclash.app.model;

/**
 * Roles disponibles en la simulación. El texto visible coincide con el valor
 * que usaba el selector del HTML original ("Alumno" / "Profesor").
 */
public enum Role {
    ALUMNO("Alumno"),
    PROFESOR("Profesor");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
