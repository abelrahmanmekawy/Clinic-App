package com.carely.hospital;

import android.Manifest;
import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Size;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * Keeps the "Additional services" pictures in the device's MediaStore, in the Pictures/Carely album.
 * The first time the services are opened, the built-in pictures are written to MediaStore; after that
 * the list reads the pictures back from MediaStore (the images the app owns there).
 */
final class ServiceGallery {
    private ServiceGallery() {}

    static final String ALBUM = "Carely";
    private static final String PREFIX = "carely_service_";

    /** One entry per service: key (used in the file name), name, price, built-in picture. */
    static final String[] KEYS = {"firstaid", "thermometer", "wheelchair", "balloons", "flowers", "blanket", "masks", "room"};
    static final String[] NAMES = {"First aid kit", "Thermometer", "Wheelchair", "Balloons", "Flowers", "Blanket", "Face masks", "Room upgrade"};
    static final int[] PRICES = {300, 100, 270, 140, 320, 130, 80, 2000};
    static final int[] DRAWABLES = {R.drawable.svc_firstaid, R.drawable.svc_thermometer, R.drawable.svc_wheelchair, R.drawable.svc_balloons,
            R.drawable.svc_flowers, R.drawable.svc_blanket, R.drawable.svc_masks, R.drawable.svc_room};

    /** Android 9 and older need storage permission to add pictures to MediaStore. */
    static boolean needsPermission(Context c) {
        return Build.VERSION.SDK_INT < 29
                && c.checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED;
    }

    /**
     * Makes sure every service picture is in MediaStore and returns key → content:// Uri.
     * Call off the main thread. Missing keys mean MediaStore could not be used for that picture.
     */
    static Map<String, Uri> loadServiceImages(Context c) {
        Map<String, Uri> found = queryServiceImages(c);
        for (int i = 0; i < KEYS.length; i++) {
            if (found.containsKey(KEYS[i])) continue;
            try {
                found.put(KEYS[i], saveDrawable(c, DRAWABLES[i], PREFIX + KEYS[i]));
            } catch (IOException | RuntimeException ignored) {
                // Leave it out; the list falls back to the built-in picture.
            }
        }
        return found;
    }

    /** Finds the service pictures already in Pictures/Carely that this app can see. */
    static Map<String, Uri> queryServiceImages(Context c) {
        Map<String, Uri> result = new HashMap<>();
        Uri collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI;
        String[] projection = {MediaStore.Images.Media._ID, MediaStore.Images.Media.DISPLAY_NAME};
        String selection;
        String[] args;
        if (Build.VERSION.SDK_INT >= 29) {
            selection = MediaStore.Images.Media.RELATIVE_PATH + " LIKE ? AND " + MediaStore.Images.Media.DISPLAY_NAME + " LIKE ?";
            args = new String[]{Environment.DIRECTORY_PICTURES + "/" + ALBUM + "%", PREFIX + "%"};
        } else {
            selection = MediaStore.Images.Media.DATA + " LIKE ? AND " + MediaStore.Images.Media.DISPLAY_NAME + " LIKE ?";
            args = new String[]{"%/" + Environment.DIRECTORY_PICTURES + "/" + ALBUM + "/%", PREFIX + "%"};
        }
        try (Cursor cursor = c.getContentResolver().query(collection, projection, selection, args,
                MediaStore.Images.Media.DATE_ADDED + " DESC")) {
            if (cursor == null) return result;
            int idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID);
            int nameCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME);
            while (cursor.moveToNext()) {
                String key = keyFromName(cursor.getString(nameCol));
                if (key != null && !result.containsKey(key)) {
                    result.put(key, ContentUris.withAppendedId(collection, cursor.getLong(idCol)));
                }
            }
        } catch (RuntimeException ignored) {
            // No permission or provider unavailable: treat as "nothing found".
        }
        return result;
    }

    /** "carely_service_flowers.jpg" or "carely_service_flowers (1).jpg" → "flowers". */
    private static String keyFromName(String displayName) {
        if (displayName == null || !displayName.startsWith(PREFIX)) return null;
        String rest = displayName.substring(PREFIX.length());
        int end = rest.length();
        int dot = rest.indexOf('.');
        int space = rest.indexOf(' ');
        if (dot >= 0) end = Math.min(end, dot);
        if (space >= 0) end = Math.min(end, space);
        String key = rest.substring(0, end);
        for (String k : KEYS) if (k.equals(key)) return key;
        return null;
    }

    /** Writes one of the app's pictures into Pictures/Carely through MediaStore. */
    private static Uri saveDrawable(Context c, int drawableRes, String baseName) throws IOException {
        Bitmap bitmap = BitmapFactory.decodeResource(c.getResources(), drawableRes);
        if (bitmap == null) throw new IOException("Could not read picture");

        String fileName = baseName + ".jpg";
        ContentValues values = new ContentValues();
        values.put(MediaStore.Images.Media.DISPLAY_NAME, fileName);
        values.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
        values.put(MediaStore.Images.Media.DATE_ADDED, System.currentTimeMillis() / 1000);
        Uri collection;
        if (Build.VERSION.SDK_INT >= 29) {
            collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY);
            values.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/" + ALBUM);
            values.put(MediaStore.Images.Media.IS_PENDING, 1);
        } else {
            collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI;
            File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), ALBUM);
            if (!dir.exists() && !dir.mkdirs()) throw new IOException("Could not create " + dir);
            values.put(MediaStore.Images.Media.DATA, new File(dir, fileName).getAbsolutePath());
        }

        ContentResolver resolver = c.getContentResolver();
        Uri uri = resolver.insert(collection, values);
        if (uri == null) throw new IOException("MediaStore did not create the picture");
        try (OutputStream out = resolver.openOutputStream(uri)) {
            if (out == null || !bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)) {
                throw new IOException("Could not write the picture");
            }
        } catch (IOException | RuntimeException e) {
            resolver.delete(uri, null, null);
            throw e;
        }
        if (Build.VERSION.SDK_INT >= 29) {
            ContentValues done = new ContentValues();
            done.put(MediaStore.Images.Media.IS_PENDING, 0);
            resolver.update(uri, done, null, null);
        }
        return uri;
    }

    /** Reads a picture back from MediaStore, sized for the list. Returns null on failure. */
    static Bitmap loadThumbnail(Context c, Uri uri, int sizePx) {
        ContentResolver resolver = c.getContentResolver();
        if (Build.VERSION.SDK_INT >= 29) {
            try {
                return resolver.loadThumbnail(uri, new Size(sizePx, sizePx), null);
            } catch (IOException | RuntimeException ignored) {
                // fall back to decoding the full picture
            }
        }
        try (InputStream in = resolver.openInputStream(uri)) {
            return BitmapFactory.decodeStream(in);
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }
}
