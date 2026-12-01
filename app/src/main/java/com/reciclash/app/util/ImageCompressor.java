package com.reciclash.app.util;

import android.content.ContentResolver;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.exifinterface.media.ExifInterface;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * Prepara la foto del residuo antes de subirla: la endereza según la orientación de la
 * cámara, la reduce a un máximo de 1600 px por lado y la guarda como JPEG (≈ 200–600 KB).
 */
public final class ImageCompressor {

    private static final int MAX_SIDE = 1600;
    private static final int JPEG_QUALITY = 80;

    private ImageCompressor() {
    }

    @NonNull
    public static byte[] compress(@NonNull ContentResolver resolver, @NonNull Uri uri) throws IOException {
        // 1) Leer solo el tamaño para decidir cuánto reducir al decodificar (ahorra memoria)
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream in = open(resolver, uri)) {
            BitmapFactory.decodeStream(in, null, bounds);
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw new IOException("El archivo no es una imagen válida");
        }
        int sample = 1;
        while (Math.max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_SIDE) {
            sample *= 2;
        }

        // 2) Decodificar la imagen reducida
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = sample;
        Bitmap bitmap;
        try (InputStream in = open(resolver, uri)) {
            bitmap = BitmapFactory.decodeStream(in, null, options);
        }
        if (bitmap == null) throw new IOException("No se pudo leer la imagen");

        // 3) Enderezar según EXIF y ajustar al tamaño máximo
        int rotation = 0;
        try (InputStream in = open(resolver, uri)) {
            rotation = new ExifInterface(in).getRotationDegrees();
        } catch (IOException ignored) {
            // Algunas imágenes no traen EXIF: se dejan como están
        }
        float scale = Math.min(1f, (float) MAX_SIDE / Math.max(bitmap.getWidth(), bitmap.getHeight()));
        if (rotation != 0 || scale < 1f) {
            Matrix matrix = new Matrix();
            matrix.postScale(scale, scale);
            matrix.postRotate(rotation);
            Bitmap transformed = Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);
            if (transformed != bitmap) bitmap.recycle();
            bitmap = transformed;
        }

        // 4) Comprimir a JPEG
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out);
        bitmap.recycle();
        return out.toByteArray();
    }

    /** Versión pequeña de la foto para mostrarla en pantalla sin gastar mucha memoria. */
    @NonNull
    public static Bitmap decodePreview(@NonNull ContentResolver resolver, @NonNull Uri uri, int maxSide)
            throws IOException {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream in = open(resolver, uri)) {
            BitmapFactory.decodeStream(in, null, bounds);
        }
        int sample = 1;
        while (Math.max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSide) {
            sample *= 2;
        }
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = sample;
        Bitmap bitmap;
        try (InputStream in = open(resolver, uri)) {
            bitmap = BitmapFactory.decodeStream(in, null, options);
        }
        if (bitmap == null) throw new IOException("No se pudo leer la imagen");
        int rotation = 0;
        try (InputStream in = open(resolver, uri)) {
            rotation = new ExifInterface(in).getRotationDegrees();
        } catch (IOException ignored) {
            // sin EXIF
        }
        if (rotation == 0) return bitmap;
        Matrix matrix = new Matrix();
        matrix.postRotate(rotation);
        Bitmap rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);
        if (rotated != bitmap) bitmap.recycle();
        return rotated;
    }

    @NonNull
    private static InputStream open(@NonNull ContentResolver resolver, @NonNull Uri uri) throws IOException {
        InputStream in = resolver.openInputStream(uri);
        if (in == null) throw new IOException("No se pudo abrir la imagen");
        return in;
    }
}
