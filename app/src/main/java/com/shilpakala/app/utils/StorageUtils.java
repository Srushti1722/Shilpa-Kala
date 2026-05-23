package com.shilpakala.app.utils;

import android.content.Context;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.util.Log;

import androidx.core.content.FileProvider;

import com.shilpakala.app.model.GalleryPhoto;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Handles all file storage operations for Shilpa-Kala:
 *  - Creating temp image files for CameraX capture
 *  - Saving branded bitmaps to app-specific external storage
 *  - Loading the gallery (listing saved images)
 *  - Deleting individual photos
 *  - Generating share URIs via FileProvider
 */
public class StorageUtils {

    private static final String TAG = "StorageUtils";

    /** Sub-folder inside app-specific external files directory */
    private static final String FOLDER_NAME = "ShilpaKala/BrandedPhotos";

    /** Temp folder inside app cache */
    private static final String TEMP_FOLDER = "temp_images";

    /** JPEG compression quality 0-100 */
    private static final int JPEG_QUALITY = 92;

    // ─────────────────────────────────────────────────────────────────────────
    // Temp file (used by CameraX ImageCapture before branding)
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Creates a temporary file in the app cache for CameraX to write the raw capture.
     */
    public static File createTempImageFile(Context context) throws IOException {
        File tempDir = new File(context.getCacheDir(), TEMP_FOLDER);
        if (!tempDir.exists() && !tempDir.mkdirs()) {
            throw new IOException("Failed to create temp directory: " + tempDir.getAbsolutePath());
        }
        String timestamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
        return File.createTempFile("RAW_" + timestamp + "_", ".jpg", tempDir);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Permanent save (branded photo)
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Saves a branded Bitmap as a JPEG file in the app's external files directory.
     * Files persist across app restarts and are not deleted by the system unless
     * the user uninstalls the app.
     *
     * @param context     Android context
     * @param bitmap      The fully branded bitmap to save
     * @param productName Product name, used for the filename
     * @return            The saved File, or null on failure
     */
    public static File saveBrandedImage(Context context, Bitmap bitmap, String productName) {
        if (bitmap == null) {
            Log.e(TAG, "Cannot save null bitmap");
            return null;
        }

        File outputDir = getBrandedPhotosDir(context);
        if (outputDir == null) return null;

        // Generate a unique filename: ProductName_YYYYMMDD_HHmmss.jpg
        String safeProductName = productName.replaceAll("[^a-zA-Z0-9_\\- ]", "")
                .replace(" ", "_");
        if (safeProductName.isEmpty()) safeProductName = "Product";
        if (safeProductName.length() > 20) safeProductName = safeProductName.substring(0, 20);

        String timestamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
        String filename = safeProductName + "_" + timestamp + ".jpg";
        File outputFile = new File(outputDir, filename);

        try (FileOutputStream fos = new FileOutputStream(outputFile)) {
            bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, fos);
            fos.flush();
            Log.d(TAG, "Branded image saved: " + outputFile.getAbsolutePath());
            return outputFile;
        } catch (IOException e) {
            Log.e(TAG, "Failed to save branded image", e);
            return null;
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Gallery loading
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Scans the branded photos directory and returns all valid image files,
     * sorted newest-first.
     *
     * @param context Android context
     * @return        List of GalleryPhoto (may be empty, never null)
     */
    public static List<GalleryPhoto> loadGallery(Context context) {
        List<GalleryPhoto> photos = new ArrayList<>();
        File dir = getBrandedPhotosDir(context);
        if (dir == null || !dir.exists()) return photos;

        File[] files = dir.listFiles(file ->
                file.isFile() && file.getName().toLowerCase(Locale.US).endsWith(".jpg")
        );

        if (files == null || files.length == 0) return photos;

        // Sort by last-modified descending (newest first)
        Arrays.sort(files, (a, b) -> Long.compare(b.lastModified(), a.lastModified()));

        for (File file : files) {
            // Extract product name from filename (part before the timestamp)
            String name = file.getName().replace(".jpg", "");
            int underscoreIdx = name.lastIndexOf("_2"); // timestamp starts with year 2xxx
            if (underscoreIdx > 0) {
                name = name.substring(0, underscoreIdx).replace("_", " ");
            }
            photos.add(new GalleryPhoto(file.getAbsolutePath(), name, file.lastModified()));
        }

        return photos;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Delete
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Deletes a single branded photo file from storage.
     *
     * @param filePath Absolute path of the file to delete
     * @return         true if deleted successfully
     */
    public static boolean deletePhoto(String filePath) {
        File file = new File(filePath);
        if (file.exists()) {
            boolean deleted = file.delete();
            Log.d(TAG, "Delete " + filePath + " → " + deleted);
            return deleted;
        }
        return false;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // FileProvider URI (for sharing)
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Generates a content:// URI via FileProvider so the image can be shared
     * with other apps without exposing raw file paths.
     *
     * @param context  Android context
     * @param file     The image file to share
     * @return         Shareable Uri
     */
    public static Uri getShareUri(Context context, File file) {
        return FileProvider.getUriForFile(
                context,
                context.getPackageName() + ".fileprovider",
                file
        );
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Directory helpers
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Returns (and creates if necessary) the directory where branded photos are stored.
     * Uses app-specific external storage which does not require WRITE_EXTERNAL_STORAGE
     * permission on Android 10+ (API 29+).
     */
    public static File getBrandedPhotosDir(Context context) {
        File externalFiles = context.getExternalFilesDir(null);
        if (externalFiles == null) {
            // Fallback to internal storage
            externalFiles = context.getFilesDir();
        }

        File dir = new File(externalFiles, FOLDER_NAME);
        if (!dir.exists() && !dir.mkdirs()) {
            Log.e(TAG, "Failed to create branded photos directory: " + dir.getAbsolutePath());
            return null;
        }
        return dir;
    }

    /**
     * Cleans up old temp files from the cache directory.
     * Call this when the app starts to free up space.
     */
    public static void cleanupTempFiles(Context context) {
        File tempDir = new File(context.getCacheDir(), TEMP_FOLDER);
        if (!tempDir.exists()) return;
        File[] tempFiles = tempDir.listFiles();
        if (tempFiles == null) return;
        for (File f : tempFiles) {
            if (f.delete()) {
                Log.d(TAG, "Deleted temp file: " + f.getName());
            }
        }
    }

    /**
     * Returns a human-readable date string from a millisecond timestamp.
     */
    public static String formatDate(long timestamp) {
        SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH);
        return sdf.format(new Date(timestamp));
    }
}
