package com.reciclash.app.data.service;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;
import com.reciclash.app.data.remote.ApiException;
import com.reciclash.app.data.remote.SupabaseClient;
import com.reciclash.app.model.Material;
import com.reciclash.app.model.Scan;

import java.lang.reflect.Type;
import java.util.List;
import java.util.UUID;

/**
 * Escaneos del usuario: materiales disponibles, subir la foto, registrar y listar.
 * Los puntos NO se calculan aquí: los asigna la base de datos al guardar (trigger
 * set_scan_points), así que la app no puede mandarse puntos de más.
 */
public final class ScanService {

    /** Bucket privado de Storage donde se guardan las fotos. */
    public static final String IMAGE_BUCKET = "scan-images";

    private static final String SCAN_COLUMNS =
            "id,material,description,quantity,weight_grams,points,image_path,created_at,"
                    + "material_info:material_points(label)";

    private static ScanService instance;
    private final SupabaseClient client;

    @NonNull
    public static synchronized ScanService get() {
        if (instance == null) instance = new ScanService(SupabaseClient.get());
        return instance;
    }

    ScanService(@NonNull SupabaseClient client) {
        this.client = client;
    }

    /** Materiales con sus puntos, en el orden configurado en Supabase. */
    @NonNull
    public List<Material> getMaterials() throws ApiException {
        JsonElement rows = client.restGet("/material_points?select=material,label,points&order=sort_order.asc");
        Type type = new TypeToken<List<Material>>() { }.getType();
        return client.gson().fromJson(rows, type);
    }

    /** Escaneos del usuario, del más reciente al más antiguo. */
    @NonNull
    public List<Scan> getMyScans(int limit) throws ApiException {
        JsonElement rows = client.restGet("/scans?select=" + SCAN_COLUMNS
                + "&order=created_at.desc&limit=" + limit);
        Type type = new TypeToken<List<Scan>>() { }.getType();
        return client.gson().fromJson(rows, type);
    }

    /**
     * Sube la foto (JPEG ya comprimido) a la carpeta del usuario y devuelve su ruta
     * dentro del bucket, que es lo que se guarda en scans.image_path.
     */
    @NonNull
    public String uploadImage(@NonNull byte[] jpeg) throws ApiException {
        String userId = client.sessions().getUserId();
        if (userId == null) throw ApiException.local(ApiException.SESSION_EXPIRED);
        String path = userId + "/" + UUID.randomUUID() + ".jpg";
        client.storageUpload(IMAGE_BUCKET, path, jpeg, "image/jpeg");
        return path;
    }

    /** Guarda el escaneo y devuelve la fila creada (con los puntos que asignó el servidor). */
    @NonNull
    public Scan createScan(@NonNull String materialCode, @Nullable String description, int quantity,
                           @Nullable Double weightGrams, @NonNull String imagePath) throws ApiException {
        JsonObject row = new JsonObject();
        row.addProperty("material", materialCode);
        if (description != null && !description.trim().isEmpty()) {
            row.addProperty("description", description.trim());
        }
        row.addProperty("quantity", quantity);
        if (weightGrams != null) row.addProperty("weight_grams", weightGrams);
        row.addProperty("image_path", imagePath);

        JsonElement result = client.restInsert("scans", row);
        if (!result.isJsonArray() || ((JsonArray) result).isEmpty()) {
            throw ApiException.local(ApiException.INVALID_RESPONSE);
        }
        return client.gson().fromJson(((JsonArray) result).get(0), Scan.class);
    }
}
