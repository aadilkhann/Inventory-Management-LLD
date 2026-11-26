package org.ims.Service;

import org.ims.Model.Inventory;
import org.ims.Model.ProductCatalog;
import org.ims.Model.Reservation;
import org.ims.Model.Warehouse;
import org.ims.Utils.Validate;

import java.util.Map;
import java.util.NoSuchElementException;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class InventoryManager {
    // MISTAKE (old code): the constructor stored a caller-owned mutable Map, so outsiders could change our
    // state behind our back. The manager now owns the map and exposes registerWarehouse().
    private final Map<UUID, Warehouse> warehouses = new ConcurrentHashMap<>();
    private final ProductCatalog catalog;

    // The catalog is injected so stock can only be received for products that exist.
    public InventoryManager(ProductCatalog catalog) {
        this.catalog = Validate.requireNonNull(catalog, "catalog");
    }

    public void registerWarehouse(Warehouse warehouse) {
        Validate.requireNonNull(warehouse, "warehouse");
        if (warehouses.putIfAbsent(warehouse.getWarehouseId(), warehouse) != null) {
            throw new IllegalStateException("Warehouse already registered");
        }
    }

    public void receiveStock(UUID warehouseId, UUID productId, int quantity) {
        catalog.getProduct(productId); // throws if the product is unknown
        getWarehouse(warehouseId).receiveStock(productId, quantity);
    }

    // MISTAKES (old code):
    //  1. Did not compile: no return statement, and the created Reservation was thrown away.
    //  2. Returned null for bad input / unknown warehouse but threw for an unknown product.
    //     null as an error signal hides the cause; one consistent style is to throw.
    //  3. orderId was accepted but never passed to Inventory.
    public Reservation reserveStock(UUID productId, UUID warehouseId, int quantity, UUID orderId) {
        return resolveInventory(warehouseId, productId).reserveStock(orderId, quantity);
    }

    // The Reservation carries warehouseId/productId, so no extra index is needed to route the call.
    // A forged or unknown reservation fails inside Inventory with ReservationNotFoundException.
    public void shipReservation(Reservation reservation) {
        Validate.requireNonNull(reservation, "reservation");
        resolveInventory(reservation.getWarehouseId(), reservation.getProductId())
                .shipReservation(reservation.getReservationId());
    }

    public void cancelReservation(Reservation reservation) {
        Validate.requireNonNull(reservation, "reservation");
        resolveInventory(reservation.getWarehouseId(), reservation.getProductId())
                .cancelReservation(reservation.getReservationId());
    }

    private Inventory resolveInventory(UUID warehouseId, UUID productId) {
        Validate.requireNonNull(productId, "productId");
        return getWarehouse(warehouseId).getInventory(productId);
    }

    private Warehouse getWarehouse(UUID warehouseId) {
        Validate.requireNonNull(warehouseId, "warehouseId");
        Warehouse warehouse = warehouses.get(warehouseId);
        if (warehouse == null) {
            throw new NoSuchElementException("Warehouse not found: " + warehouseId);
        }
        return warehouse;
    }
}
