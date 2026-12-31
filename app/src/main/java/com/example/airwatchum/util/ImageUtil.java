package com.example.airwatchum.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.util.Base64;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

/** Makes a photo small enough to store inside a Firestore report. */
public class ImageUtil {

    private static final int MAX_SIDE = 1024;     // longest edge in pixels
    private static final int MAX_CHARS = 400_000; // Firestore rules reject 700,000 or more

    /** Loads the chosen photo at a reduced size, the right way up. */
    public static Bitmap loadBitmap(Context context, Uri uri) throws IOException {
        // First pass reads only the width and height, not the pixels.
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            BitmapFactory.decodeStream(in, null, options);
        }

        // Second pass loads a smaller copy so big photos don't run out of memory.
        int longest = Math.max(options.outWidth, options.outHeight);
        options.inSampleSize = 1;
        while (longest / options.inSampleSize > MAX_SIDE) options.inSampleSize *= 2;
        options.inJustDecodeBounds = false;

        Bitmap bitmap;
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            bitmap = BitmapFactory.decodeStream(in, null, options);
        }
        if (bitmap == null) throw new IOException("Not a readable image");

        // Cameras often save photos sideways and note the rotation separately (EXIF).
        int degrees = 0;
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            int orientation = new ExifInterface(in).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            if (orientation == ExifInterface.ORIENTATION_ROTATE_90) degrees = 90;
            if (orientation == ExifInterface.ORIENTATION_ROTATE_180) degrees = 180;
            if (orientation == ExifInterface.ORIENTATION_ROTATE_270) degrees = 270;
        }
        if (degrees == 0) return bitmap;

        Matrix matrix = new Matrix();
        matrix.postRotate(degrees);
        return Bitmap.createBitmap(bitmap, 0, 0,
                bitmap.getWidth(), bitmap.getHeight(), matrix, true);
    }

    /** Compresses to JPEG text, lowering quality and then size until it fits. */
    public static String toBase64(Bitmap bitmap) {
        int quality = 80;
        while (true) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out);
            String text = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP);
            if (text.length() < MAX_CHARS) return text;

            if (quality > 40) {
                quality -= 10;
            } else {
                bitmap = Bitmap.createScaledBitmap(bitmap,
                        Math.max(1, bitmap.getWidth() / 2),
                        Math.max(1, bitmap.getHeight() / 2), true);
            }
        }
    }
}
