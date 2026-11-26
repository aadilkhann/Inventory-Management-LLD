package org.ims.Exceptions;

// MISTAKE (old code): "not enough stock" was an IllegalArgumentException, so callers could not
// tell a normal business outcome (out of stock) from a programming bug (bad argument).
public class InsufficientStockException extends RuntimeException {
    public InsufficientStockException(String message) {
        super(message);
    }
}
