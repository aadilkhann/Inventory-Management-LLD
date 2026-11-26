package org.ims;

import org.ims.Exceptions.InsufficientStockException;
import org.ims.Model.Product;
import org.ims.Model.ProductCatalog;
import org.ims.Model.ProductCategory;
import org.ims.Model.Reservation;
import org.ims.Model.Warehouse;
import org.ims.Service.InventoryManager;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class Main {
    public static void main(String[] args) throws InterruptedException {
        ProductCatalog catalog = new ProductCatalog();
        Product phone = new Product("Phone", new BigDecimal("499.99"), ProductCategory.TECH);
        catalog.addProduct(phone);

        InventoryManager manager = new InventoryManager(catalog);
        Warehouse warehouse = new Warehouse("Mumbai");
        manager.registerWarehouse(warehouse);
        manager.receiveStock(warehouse.getWarehouseId(), phone.getProductId(), 10);

        // Idempotency: the same order retried returns the same reservation.
        UUID orderId = UUID.randomUUID();
        Reservation first = manager.reserveStock(phone.getProductId(), warehouse.getWarehouseId(), 2, orderId);
        Reservation retry = manager.reserveStock(phone.getProductId(), warehouse.getWarehouseId(), 2, orderId);
        System.out.println("Same reservation on retry: " + (first == retry));

        manager.shipReservation(first);
        try {
            manager.shipReservation(first);
        } catch (IllegalStateException e) {
            System.out.println("Double ship rejected: " + e.getMessage());
        }

        // Concurrency: 100 threads race for the 8 remaining units; exactly 8 must succeed.
        AtomicInteger success = new AtomicInteger();
        ExecutorService pool = Executors.newFixedThreadPool(16);
        for (int i = 0; i < 100; i++) {
            pool.submit(() -> {
                try {
                    manager.reserveStock(phone.getProductId(), warehouse.getWarehouseId(), 1, UUID.randomUUID());
                    success.incrementAndGet();
                } catch (InsufficientStockException ignored) {
                    // expected for the losers
                }
            });
        }
        pool.shutdown();
        pool.awaitTermination(10, TimeUnit.SECONDS);

        var inventory = warehouse.getInventory(phone.getProductId());
        System.out.println("Successful reservations: " + success.get()
                + ", onHand=" + inventory.getOnHandQuantity()
                + ", reserved=" + inventory.getReservedQuantity()
                + ", available=" + inventory.getAvailableQuantity());
    }
}
