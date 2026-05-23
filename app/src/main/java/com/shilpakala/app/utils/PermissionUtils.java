package com.shilpakala.app.utils;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;

import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.List;

/**
 * Centralises all runtime-permission logic for Shilpa-Kala.
 *
 * Permissions handled:
 *  - CAMERA          (required for CameraX)
 *  - READ_MEDIA_IMAGES / READ_EXTERNAL_STORAGE  (gallery access)
 *  - WRITE_EXTERNAL_STORAGE  (only needed on API < 29)
 */
public class PermissionUtils {

    // ── Request codes ──────────────────────────────────────────────────────
    public static final int REQUEST_CAMERA_PERMISSION  = 1001;
    public static final int REQUEST_STORAGE_PERMISSION = 1002;
    public static final int REQUEST_ALL_PERMISSIONS    = 1003;

    // ── Permission lists ───────────────────────────────────────────────────

    /**
     * Returns the array of permissions needed for camera use.
     */
    public static String[] getCameraPermissions() {
        return new String[]{Manifest.permission.CAMERA};
    }

    /**
     * Returns the array of permissions needed for reading/writing images,
     * adjusted for the running API level.
     */
    public static String[] getStoragePermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // Android 13+ uses granular media permissions
            return new String[]{Manifest.permission.READ_MEDIA_IMAGES};
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            // Android 10-12: app-specific external storage doesn't need WRITE,
            // but we still need READ for gallery picker scenarios.
            return new String[]{Manifest.permission.READ_EXTERNAL_STORAGE};
        } else {
            // Android 9 and below
            return new String[]{
                    Manifest.permission.READ_EXTERNAL_STORAGE,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE
            };
        }
    }

    // ── Checks ─────────────────────────────────────────────────────────────

    /** Returns true if the app has camera permission. */
    public static boolean hasCameraPermission(Context context) {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED;
    }

    /** Returns true if the app has all required storage permissions. */
    public static boolean hasStoragePermission(Context context) {
        for (String perm : getStoragePermissions()) {
            if (ContextCompat.checkSelfPermission(context, perm)
                    != PackageManager.PERMISSION_GRANTED) {
                return false;
            }
        }
        return true;
    }

    /** Returns true if BOTH camera and storage permissions are granted. */
    public static boolean hasAllPermissions(Context context) {
        return hasCameraPermission(context) && hasStoragePermission(context);
    }

    // ── Requests ───────────────────────────────────────────────────────────

    /** Requests camera permission from the given activity. */
    public static void requestCameraPermission(Activity activity) {
        ActivityCompat.requestPermissions(
                activity,
                getCameraPermissions(),
                REQUEST_CAMERA_PERMISSION
        );
    }

    /** Requests storage permissions from the given activity. */
    public static void requestStoragePermission(Activity activity) {
        ActivityCompat.requestPermissions(
                activity,
                getStoragePermissions(),
                REQUEST_STORAGE_PERMISSION
        );
    }

    /**
     * Requests all permissions the app needs at once.
     * Useful on first launch.
     */
    public static void requestAllPermissions(Activity activity) {
        List<String> needed = new ArrayList<>();
        for (String perm : getCameraPermissions()) {
            if (ContextCompat.checkSelfPermission(activity, perm)
                    != PackageManager.PERMISSION_GRANTED) {
                needed.add(perm);
            }
        }
        for (String perm : getStoragePermissions()) {
            if (ContextCompat.checkSelfPermission(activity, perm)
                    != PackageManager.PERMISSION_GRANTED) {
                needed.add(perm);
            }
        }
        if (!needed.isEmpty()) {
            ActivityCompat.requestPermissions(
                    activity,
                    needed.toArray(new String[0]),
                    REQUEST_ALL_PERMISSIONS
            );
        }
    }

    // ── Rationale helpers ──────────────────────────────────────────────────

    /**
     * Returns true if the system suggests showing a rationale for camera permission
     * (i.e., user previously denied but did not check "Don't ask again").
     */
    public static boolean shouldShowCameraRationale(Activity activity) {
        return ActivityCompat.shouldShowRequestPermissionRationale(
                activity, Manifest.permission.CAMERA);
    }

    /**
     * Opens the app's system settings page so the user can manually enable permissions.
     * Use this when the user has permanently denied a permission.
     */
    public static void openAppSettings(Context context) {
        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
        Uri uri = Uri.fromParts("package", context.getPackageName(), null);
        intent.setData(uri);
        context.startActivity(intent);
    }

    /**
     * Checks if all results in a permission callback are GRANTED.
     *
     * @param grantResults The array from onRequestPermissionsResult
     * @return             true if every permission was granted
     */
    public static boolean allGranted(int[] grantResults) {
        if (grantResults == null || grantResults.length == 0) return false;
        for (int result : grantResults) {
            if (result != PackageManager.PERMISSION_GRANTED) return false;
        }
        return true;
    }
}
