package com.shilpakala.app.model;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface ProductDao {
    @Insert
    void insert(ProductEntity product);

    @Query("SELECT * FROM products ORDER BY timestamp DESC")
    List<ProductEntity> getAllProducts();

    @Query("DELETE FROM products WHERE id = :id")
    void deleteById(int id);
}
