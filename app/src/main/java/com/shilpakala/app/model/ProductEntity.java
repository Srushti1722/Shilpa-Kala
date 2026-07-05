package com.shilpakala.app.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

/**
 * Room Entity for storing product data securely.
 */
@Entity(tableName = "products")
public class ProductEntity {
    @PrimaryKey(autoGenerate = true)
    public int id;

    public String productName;
    public String woodType;
    public String price;
    public String artisanName;
    public long timestamp;

    public ProductEntity(String productName, String woodType, String price, String artisanName, long timestamp) {
        this.productName = productName;
        this.woodType = woodType;
        this.price = price;
        this.artisanName = artisanName;
        this.timestamp = timestamp;
    }
}
