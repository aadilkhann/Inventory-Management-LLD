package org.ims.Model;

import org.ims.Utils.Validate;

import java.util.Map;
import java.util.NoSuchElementException;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class ProductCatalog {
    // MISTAKE (old code): HashMap with containsKey + put (racy), and shared across threads.
    private final Map<UUID, Product> products = new ConcurrentHashMap<>();

    public void addProduct(Product product) {
        Validate.requireNonNull(product, "product");
        // putIfAbsent is one atomic step, replacing the check-then-put.
        if (products.putIfAbsent(product.getProductId(), product) != null) {
            throw new IllegalStateException("Product already exists");
        }
    }

    public Product getProduct(UUID productId) {
        Product product = products.get(productId);
        if (product == null) {
            throw new NoSuchElementException("Product not found: " + productId);
        }
        return product;
    }
}
