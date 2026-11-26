package org.ims.Model;

import org.ims.Exceptions.InsufficientStockException;
import org.ims.Exceptions.ReservationNotFoundException;
import org.ims.Utils.Validate;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Stock of ONE product in ONE warehouse. This is the consistency boundary:
 * every counter and every reservation is mutated only while holding {@link #lock}.
 * Invariant: 0 <= reservedQuantity <= onHandQuantity, and reservedQuantity == sum of RESERVED reservations.
 */
public class Inventory {
    // MISTAKE (old code): inventoryId was generated but never used, so it is removed.
    private final UUID productId;
    private final UUID warehouseId;

    // MISTAKE (old code): synchronized on `this`, which any outside code can also lock on.
    // A private lock keeps the locking policy internal.
    private final Object lock = new Object();

    private int onHandQuantity;
    private int reservedQuantity;

    // MISTAKE (old code): Inventory did not remember the reservations it issued, so shipStock(Reservation)
    // trusted any object the caller passed in (forged or stale ones included).
    // Now Inventory is the owner and only accepts ids it issued.
    private final Map<UUID, Reservation> reservationsById = new HashMap<>();
    // Idempotency: one reservation per orderId, so a retried request does not reserve twice.
    private final Map<UUID, Reservation> reservationsByOrderId = new HashMap<>();

    // Package-private: only Warehouse creates inventories, so one can't exist for a foreign warehouse.
    Inventory(UUID productId, UUID warehouseId) {
        // MISTAKE (old code): used Validate.validateUUID, which was just a null check.
        this.productId = Validate.requireNonNull(productId, "productId");
        this.warehouseId = Validate.requireNonNull(warehouseId, "warehouseId");
    }

    public UUID getProductId() {
        return productId;
    }

    public UUID getWarehouseId() {
        return warehouseId;
    }

    // MISTAKE (old code): getOnHandQuantity/getReservedQuantity were unsynchronized while
    // getAvailableQuantity was synchronized: inconsistent, and the unlocked reads could be stale.
    public int getOnHandQuantity() {
        synchronized (lock) {
            return onHandQuantity;
        }
    }

    public int getReservedQuantity() {
        synchronized (lock) {
            return reservedQuantity;
        }
    }

    public int getAvailableQuantity() {
        synchronized (lock) {
            return onHandQuantity - reservedQuantity;
        }
    }

    // MISTAKE (old code): orderId was not a parameter and was replaced by UUID.randomUUID(),
    // so a reservation could never be traced back to its order (cancel-by-order, idempotency, audit).
    public Reservation reserveStock(UUID orderId, int quantity) {
        Validate.requireNonNull(orderId, "orderId");
        Validate.requirePositive(quantity, "quantity");

        synchronized (lock) {
            Reservation existing = reservationsByOrderId.get(orderId);
            if (existing != null) {
                if (existing.getQuantity() != quantity) {
                    throw new IllegalStateException(
                            "Order " + orderId + " already has a reservation with a different quantity");
                }
                return existing;
            }

            // The check and the update happen in the same critical section; this is what prevents overselling.
            if (quantity > onHandQuantity - reservedQuantity) {
                throw new InsufficientStockException(
                        "Requested " + quantity + " but only " + (onHandQuantity - reservedQuantity) + " available");
            }

            Reservation reservation = new Reservation(productId, warehouseId, orderId, quantity);
            reservedQuantity += quantity;
            reservationsById.put(reservation.getReservationId(), reservation);
            reservationsByOrderId.put(orderId, reservation);
            return reservation;
        }
    }

    public void receiveStock(int quantity) {
        Validate.requirePositive(quantity, "quantity");
        synchronized (lock) {
            onHandQuantity = Math.addExact(onHandQuantity, quantity);
        }
    }

    // MISTAKE (old code): there was no way to reduce onHand for damage/shrinkage. Any such method must
    // never cut into reserved units, otherwise the invariant reserved <= onHand breaks.
    public void removeStock(int quantity) {
        Validate.requirePositive(quantity, "quantity");
        synchronized (lock) {
            if (quantity > onHandQuantity - reservedQuantity) {
                throw new InsufficientStockException("Cannot remove reserved stock");
            }
            onHandQuantity -= quantity;
        }
    }

    // MISTAKE (old code): shipStock(Reservation) trusted the caller's object and compared UUIDs with `!=`
    // (reference comparison!). Now we look the reservation up by id in OUR map; an unknown or forged
    // reservation simply isn't found, so no UUID comparison is needed at all.
    public void shipReservation(UUID reservationId) {
        synchronized (lock) {
            Reservation reservation = findReservation(reservationId);
            // State check first: it throws before any counter is touched, so a double ship can't double-decrement.
            reservation.markShipped();
            reservedQuantity -= reservation.getQuantity();
            onHandQuantity -= reservation.getQuantity();
        }
    }

    // MISTAKE (old code): the quantity > reservedQuantity check ran before the status check, so cancelling
    // twice could fail with a misleading IllegalArgumentException instead of a state error.
    public void cancelReservation(UUID reservationId) {
        synchronized (lock) {
            Reservation reservation = findReservation(reservationId);
            reservation.markCancelled();
            reservedQuantity -= reservation.getQuantity();
        }
    }

    // Must be called with the lock held.
    private Reservation findReservation(UUID reservationId) {
        Validate.requireNonNull(reservationId, "reservationId");
        Reservation reservation = reservationsById.get(reservationId);
        if (reservation == null) {
            throw new ReservationNotFoundException("Reservation not found: " + reservationId);
        }
        return reservation;
    }
}
