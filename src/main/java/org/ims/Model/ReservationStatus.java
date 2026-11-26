package org.ims.Model;

// MISTAKE (old code): PENDING was never used and had no defined meaning. Dead states confuse readers.
// Legal transitions: RESERVED -> SHIPPED, RESERVED -> CANCELLED. Both are terminal.
public enum ReservationStatus {
    RESERVED, SHIPPED, CANCELLED
}
