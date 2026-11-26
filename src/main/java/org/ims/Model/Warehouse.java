package org.ims.Model;

import org.ims.Utils.Validate;

import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class Warehouse {
    private final UUID warehouseId;
    private volatile String warehouseName;

    // MISTAKE (old code): plain HashMap. addInventory did containsKey + put (a race), and the
    // unmodifiable view over the live map threw ConcurrentModificationException during concurrent adds.
    private final Map<UUID, Inventory> inventory = new ConcurrentHashMap<>();

    public Warehouse(String warehouseName) {
        this.warehouseId = UUID.randomUUID();
        this.warehouseName = Validate.requireNonBlank(warehouseName, "warehouseName");
    }

    public UUID getWarehouseId() {
        return warehouseId;
    }

    public String getWarehouseName() {
        return warehouseName;
    }

    public void setWarehouseName(String warehouseName) {
        this.warehouseName = Validate.requireNonBlank(warehouseName, "warehouseName");
    }

    // MISTAKE (old code): callers built an Inventory themselves and passed it to addInventory(), so they
    // could create one for the wrong warehouse (or never add it). The warehouse now creates its own
    // inventories; computeIfAbsent is atomic, so two threads receiving the same new product share one Inventory.
    public void receiveStock(UUID productId, int quantity) {
        Validate.requireNonNull(productId, "productId");
        inventory.computeIfAbsent(productId, id -> new Inventory(id, warehouseId))
                .receiveStock(quantity);
    }

    public Inventory getInventory(UUID productId) {
        Inventory item = inventory.get(productId);
        if (item == null) {
            throw new NoSuchElementException("Inventory not found for product " + productId);
        }
        return item;
    }

    // MISTAKE (old code): getInventory() and getInventory(UUID) were overloads with unrelated meanings.
    // Renamed, and it returns a snapshot copy instead of a live view.
    public List<Inventory> getAllInventory() {
        return List.copyOf(inventory.values());
    }
}
