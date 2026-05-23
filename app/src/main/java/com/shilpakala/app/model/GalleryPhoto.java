package com.shilpakala.app.model;

import java.io.File;

/**
 * Model class representing a saved branded photo in the gallery.
 */
public class GalleryPhoto {

    private String filePath;       // Absolute path to the saved image file
    private String productName;    // Product name extracted from filename or metadata
    private long timestamp;        // When the photo was saved (System.currentTimeMillis)

    public GalleryPhoto(String filePath, String productName, long timestamp) {
        this.filePath = filePath;
        this.productName = productName;
        this.timestamp = timestamp;
    }

    public String getFilePath() {
        return filePath;
    }

    public void setFilePath(String filePath) {
        this.filePath = filePath;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    /**
     * Returns the File object for this gallery photo.
     */
    public File getFile() {
        return new File(filePath);
    }

    /**
     * Checks whether the photo file still exists on disk.
     */
    public boolean exists() {
        File f = getFile();
        return f.exists() && f.length() > 0;
    }
}
