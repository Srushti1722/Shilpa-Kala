package com.shilpakala.app.model;

import javax.inject.Inject;
import javax.inject.Singleton;
import java.util.List;
import kotlinx.coroutines.Dispatchers;
import kotlinx.coroutines.flow.Flow;
import kotlinx.coroutines.flow.MutableStateFlow;

@Singleton
public class ProductRepository {
    private final ProductDao productDao;

    @Inject
    public ProductRepository(ProductDao productDao) {
        this.productDao = productDao;
    }

    public void insertProduct(ProductEntity product) {
        // We'll use Coroutines in the ViewModel, but Repository handles the DAO call
        productDao.insert(product);
    }

    public List<ProductEntity> getAllProducts() {
        return productDao.getAllProducts();
    }
}
