package org.ims.Model;

import org.ims.Utils.Validate;

import java.util.UUID;

public class Reservation {
    private final UUID reservationId;
    private final UUID productId;
    private final UUID warehouseId;
    private final UUID orderId;
    private final int quantity;

    // MISTAKE (old code): plain field read without a lock -> a reader thread could see a stale status.
    // Writers only run under Inventory's lock; volatile makes the result visible to lock-free readers.
    private volatile ReservationStatus status;

    // MISTAKE (old code): constructor was public and unvalidated, so anyone could forge a Reservation
    // and ship/cancel it against an Inventory. Package-private: only Inventory can issue reservations.
    Reservation(UUID productId, UUID warehouseId, UUID orderId, int quantity) {
        this.reservationId = UUID.randomUUID();
        this.productId = Validate.requireNonNull(productId, "productId");
        this.warehouseId = Validate.requireNonNull(warehouseId, "warehouseId");
        this.orderId = Validate.requireNonNull(orderId, "orderId");
        Validate.requirePositive(quantity, "quantity");
        this.quantity = quantity;
        this.status = ReservationStatus.RESERVED;
    }

    // MISTAKE (old code): cancel()/shipOrder() were public. Calling reservation.cancel() directly flipped
    // the status but never released reservedQuantity, leaking stock forever. Now package-private and only
    // called by Inventory, which updates the counters in the same critical section.
    // No synchronized here: the Inventory lock already serializes every caller.
    void markCancelled() {
        if (status != ReservationStatus.RESERVED) {
            throw new IllegalStateException("Only active reservations can be cancelled");
        }
        status = ReservationStatus.CANCELLED;
    }

    void markShipped() {
        if (status != ReservationStatus.RESERVED) {
            throw new IllegalStateException("Only reserved items can be shipped");
        }
        status = ReservationStatus.SHIPPED;
    }

    public UUID getReservationId() {
        return reservationId;
    }

    public UUID getProductId() {
        return productId;
    }

    public UUID getWarehouseId() {
        return warehouseId;
    }

    public UUID getOrderId() {
        return orderId;
    }

    public int getQuantity() {
        return quantity;
    }

    public ReservationStatus getStatus() {
        return status;
    }
}
