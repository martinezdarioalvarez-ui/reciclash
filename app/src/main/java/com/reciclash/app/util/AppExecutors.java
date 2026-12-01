package com.reciclash.app.util;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Hilos de trabajo para las llamadas de red. Android no permite usar internet en el hilo
 * principal (el de la pantalla), así que los ViewModels ejecutan los servicios aquí y
 * publican el resultado con LiveData.postValue().
 */
public final class AppExecutors {

    private static final ExecutorService IO = Executors.newFixedThreadPool(4);

    private AppExecutors() {
    }

    public static ExecutorService io() {
        return IO;
    }
}
