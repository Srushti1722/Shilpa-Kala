package com.shilpakala.app.model;

import java.io.Serializable;

/**
 * Model class holding all product details entered by the artisan.
 * Implements Serializable so it can be passed between Activities via Intents.
 */
public class ProductInfo implements Serializable {

    private String productName;
    private String woodType;
    private String price;
    private String artisanName;

    // Default constructor
    public ProductInfo() {}

    // Full constructor
    public ProductInfo(String productName, String woodType, String price, String artisanName) {
        this.productName = productName;
        this.woodType = woodType;
        this.price = price;
        this.artisanName = artisanName;
    }

    // --- Getters ---

    public String getProductName() {
        return productName != null ? productName : "";
    }

    public String getWoodType() {
        return woodType != null ? woodType : "";
    }

    public String getPrice() {
        return price != null ? price : "0";
    }

    public String getArtisanName() {
        return artisanName != null ? artisanName : "";
    }

    // --- Setters ---

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public void setWoodType(String woodType) {
        this.woodType = woodType;
    }

    public void setPrice(String price) {
        this.price = price;
    }

    public void setArtisanName(String artisanName) {
        this.artisanName = artisanName;
    }

    /**
     * Validates that all required fields are filled in.
     */
    public boolean isValid() {
        return productName != null && !productName.trim().isEmpty()
                && woodType != null && !woodType.trim().isEmpty()
                && price != null && !price.trim().isEmpty()
                && artisanName != null && !artisanName.trim().isEmpty();
    }

    @Override
    public String toString() {
        return "ProductInfo{" +
                "productName='" + productName + '\'' +
                ", woodType='" + woodType + '\'' +
                ", price='" + price + '\'' +
                ", artisanName='" + artisanName + '\'' +
                '}';
    }
}
