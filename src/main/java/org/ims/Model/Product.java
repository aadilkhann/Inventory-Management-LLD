package org.ims.Model;

import org.ims.Utils.Validate;

import java.math.BigDecimal;
import java.util.UUID;

public class Product {
    private final UUID productId;
    // MISTAKE (old code): ProductCategory existed but was never attached to a Product (dead code).
    private final ProductCategory category;
    // volatile: setters can run on a different thread than readers.
    private volatile String productName;
    private volatile BigDecimal productPrice;

    public Product(String productName, BigDecimal productPrice, ProductCategory category) {
        this.productId = UUID.randomUUID();
        this.category = Validate.requireNonNull(category, "category");
        this.productName = Validate.requireNonBlank(productName, "productName");
        this.productPrice = validatePrice(productPrice);
    }

    public void setProductName(String productName) {
        this.productName = Validate.requireNonBlank(productName, "productName");
    }

    public void setProductPrice(BigDecimal productPrice) {
        this.productPrice = validatePrice(productPrice);
    }

    public UUID getProductId() {
        return productId;
    }

    public ProductCategory getCategory() {
        return category;
    }

    public String getProductName() {
        return productName;
    }

    public BigDecimal getProductPrice() {
        return productPrice;
    }

    // MISTAKE (old code): the validation was duplicated in the constructor and in each setter.
    private static BigDecimal validatePrice(BigDecimal price) {
        if (price == null || price.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Invalid product price");
        }
        return price;
    }
}
