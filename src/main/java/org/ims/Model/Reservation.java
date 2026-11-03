package org.ims.Model;

import java.util.UUID;

class Reservation {
    private final UUID reservationId;
    private final UUID productId;
    private final UUID warehouseId;
    private final UUID orderId;
    private final int quantity;
    private  ReservationStatus status;

    public Reservation(UUID productId, UUID warehouseId,UUID orderId, int quantity) {
        this.reservationId = UUID.randomUUID();
        this.productId = productId;
        this.warehouseId = warehouseId;
        this.orderId = orderId;
        this.quantity = quantity;
        this.status = ReservationStatus.RESERVED;
    }

    public synchronized void cancel() {
        if (status != ReservationStatus.RESERVED) {
            throw new IllegalStateException(
                    "Only active reservations can be cancelled"
            );
        }
        status = ReservationStatus.CANCELLED;
    }

    public synchronized void shipOrder() {
        if (status != ReservationStatus.RESERVED) {
            throw new IllegalStateException(
                    "Only reserved item can be shipped"
            );
        }
        status = ReservationStatus.SHIPPED;
    }

    // Getters:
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
