package com.reciclash.app;

import android.app.Application;

import com.reciclash.app.data.remote.SupabaseClient;

/** Punto de arranque de la app: prepara la conexión con Supabase antes de abrir pantallas. */
public class ReciclashApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        SupabaseClient.init(this);
    }
}
