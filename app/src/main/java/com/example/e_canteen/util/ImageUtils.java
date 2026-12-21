package com.example.e_canteen.util;

import android.content.ContentResolver;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

public final class ImageUtils {

    private ImageUtils() {
    }

    /**
     * Reads an image the user picked, shrinks it so the longest side is at
     * most {@code maxSide} pixels and returns it as JPEG bytes.
     * Call from a background thread.
     */
    public static byte[] compressForUpload(
            ContentResolver resolver, Uri uri, int maxSide)
            throws IOException {

        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;

        try (InputStream in = resolver.openInputStream(uri)) {
            BitmapFactory.decodeStream(in, null, bounds);
        }

        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw new IOException("Could not read the selected image.");
        }

        int sample = 1;

        while (bounds.outWidth / sample > maxSide * 2
                || bounds.outHeight / sample > maxSide * 2) {
            sample *= 2;
        }

        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = sample;

        Bitmap bitmap;

        try (InputStream in = resolver.openInputStream(uri)) {
            bitmap = BitmapFactory.decodeStream(in, null, options);
        }

        if (bitmap == null) {
            throw new IOException("Could not read the selected image.");
        }

        float scale = Math.min(1f,
                (float) maxSide
                        / Math.max(bitmap.getWidth(), bitmap.getHeight()));

        int rotation = readRotation(resolver, uri);

        if (scale < 1f || rotation != 0) {
            Matrix matrix = new Matrix();
            matrix.postScale(scale, scale);
            matrix.postRotate(rotation);

            bitmap = Bitmap.createBitmap(
                    bitmap, 0, 0,
                    bitmap.getWidth(), bitmap.getHeight(),
                    matrix, true);
        }

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out);

        return out.toByteArray();
    }

    private static int readRotation(ContentResolver resolver, Uri uri) {

        try (InputStream in = resolver.openInputStream(uri)) {

            if (in == null) {
                return 0;
            }

            int orientation = new ExifInterface(in).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL);

            switch (orientation) {
                case ExifInterface.ORIENTATION_ROTATE_90:
                    return 90;
                case ExifInterface.ORIENTATION_ROTATE_180:
                    return 180;
                case ExifInterface.ORIENTATION_ROTATE_270:
                    return 270;
                default:
                    return 0;
            }

        } catch (Exception e) {
            return 0;
        }
    }
}
