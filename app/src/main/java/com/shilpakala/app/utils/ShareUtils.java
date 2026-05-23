package com.shilpakala.app.utils;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.widget.Toast;

import java.io.File;

/**
 * Utility class for sharing branded product images.
 *
 * Supports:
 *  - Generic Android share sheet (all installed apps)
 *  - Direct share to WhatsApp
 *  - Direct share to Facebook
 */
public class ShareUtils {

    private static final String WHATSAPP_PACKAGE   = "com.whatsapp";
    private static final String FACEBOOK_PACKAGE   = "com.facebook.katana";
    private static final String INSTAGRAM_PACKAGE  = "com.instagram.android";

    private static final String SHARE_TEXT =
            "🌟 Beautiful handcrafted product from Karnataka!\n\n" +
            "Made with love and skill by our artisans.\n" +
            "✦ Handmade in Karnataka ✦\n\n" +
            "#ShilpaKala #HandmadeInKarnataka #KarnatakaHeritage " +
            "#IndianCraft #SupportArtisans";

    // ── Generic share sheet ────────────────────────────────────────────────

    /**
     * Opens the Android system share sheet, letting the user pick any app.
     * The image is shared as a JPEG attachment with a caption.
     *
     * @param context   Android context
     * @param imageFile The branded image file to share
     */
    public static void shareImage(Context context, File imageFile) {
        if (imageFile == null || !imageFile.exists()) {
            Toast.makeText(context, "Image not found. Please save first.", Toast.LENGTH_SHORT).show();
            return;
        }

        Uri imageUri = StorageUtils.getShareUri(context, imageFile);

        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("image/jpeg");
        shareIntent.putExtra(Intent.EXTRA_STREAM, imageUri);
        shareIntent.putExtra(Intent.EXTRA_TEXT, SHARE_TEXT);
        shareIntent.putExtra(Intent.EXTRA_SUBJECT, "Handmade Karnataka Product - Shilpa-Kala");
        shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

        context.startActivity(Intent.createChooser(shareIntent, "Share via"));
    }

    // ── WhatsApp direct share ──────────────────────────────────────────────

    /**
     * Shares the image directly to WhatsApp, bypassing the share sheet.
     * Falls back to the generic share sheet if WhatsApp is not installed.
     *
     * @param context   Android context
     * @param imageFile The branded image file
     */
    public static void shareToWhatsApp(Context context, File imageFile) {
        if (imageFile == null || !imageFile.exists()) {
            Toast.makeText(context, "Image not found. Please save first.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!isAppInstalled(context, WHATSAPP_PACKAGE)) {
            Toast.makeText(context, "WhatsApp is not installed", Toast.LENGTH_SHORT).show();
            shareImage(context, imageFile); // fallback
            return;
        }

        Uri imageUri = StorageUtils.getShareUri(context, imageFile);

        Intent whatsappIntent = new Intent(Intent.ACTION_SEND);
        whatsappIntent.setType("image/jpeg");
        whatsappIntent.setPackage(WHATSAPP_PACKAGE);
        whatsappIntent.putExtra(Intent.EXTRA_STREAM, imageUri);
        whatsappIntent.putExtra(Intent.EXTRA_TEXT, SHARE_TEXT);
        whatsappIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

        try {
            context.startActivity(whatsappIntent);
        } catch (Exception e) {
            Toast.makeText(context, "Could not open WhatsApp", Toast.LENGTH_SHORT).show();
            shareImage(context, imageFile);
        }
    }

    // ── Facebook direct share ──────────────────────────────────────────────

    /**
     * Shares the image directly to Facebook.
     * Falls back to the generic share sheet if Facebook is not installed.
     *
     * @param context   Android context
     * @param imageFile The branded image file
     */
    public static void shareToFacebook(Context context, File imageFile) {
        if (imageFile == null || !imageFile.exists()) {
            Toast.makeText(context, "Image not found. Please save first.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!isAppInstalled(context, FACEBOOK_PACKAGE)) {
            Toast.makeText(context, "Facebook is not installed", Toast.LENGTH_SHORT).show();
            shareImage(context, imageFile); // fallback
            return;
        }

        Uri imageUri = StorageUtils.getShareUri(context, imageFile);

        Intent fbIntent = new Intent(Intent.ACTION_SEND);
        fbIntent.setType("image/jpeg");
        fbIntent.setPackage(FACEBOOK_PACKAGE);
        fbIntent.putExtra(Intent.EXTRA_STREAM, imageUri);
        fbIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

        try {
            context.startActivity(fbIntent);
        } catch (Exception e) {
            Toast.makeText(context, "Could not open Facebook", Toast.LENGTH_SHORT).show();
            shareImage(context, imageFile);
        }
    }

    // ── Instagram direct share ─────────────────────────────────────────────

    /**
     * Shares the image as an Instagram story or post.
     */
    public static void shareToInstagram(Context context, File imageFile) {
        if (imageFile == null || !imageFile.exists()) {
            Toast.makeText(context, "Image not found. Please save first.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!isAppInstalled(context, INSTAGRAM_PACKAGE)) {
            Toast.makeText(context, "Instagram is not installed", Toast.LENGTH_SHORT).show();
            shareImage(context, imageFile);
            return;
        }

        Uri imageUri = StorageUtils.getShareUri(context, imageFile);

        Intent instaIntent = new Intent(Intent.ACTION_SEND);
        instaIntent.setType("image/jpeg");
        instaIntent.setPackage(INSTAGRAM_PACKAGE);
        instaIntent.putExtra(Intent.EXTRA_STREAM, imageUri);
        instaIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

        try {
            context.startActivity(instaIntent);
        } catch (Exception e) {
            Toast.makeText(context, "Could not open Instagram", Toast.LENGTH_SHORT).show();
            shareImage(context, imageFile);
        }
    }

    // ── Helper ────────────────────────────────────────────────────────────

    /**
     * Checks whether a given package (app) is installed on the device.
     */
    private static boolean isAppInstalled(Context context, String packageName) {
        try {
            context.getPackageManager().getPackageInfo(packageName, PackageManager.GET_ACTIVITIES);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }
}
