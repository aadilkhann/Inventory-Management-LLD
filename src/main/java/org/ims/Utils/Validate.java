package org.ims.Utils;

import java.util.Objects;

public final class Validate {
    private Validate() {
    }

    // MISTAKE (old validateUUID): UUID.fromString(String.valueOf(uuid)) can never fail for a
    // non-null UUID, so it was only a null check in disguise. Say what you mean.
    public static <T> T requireNonNull(T value, String name) {
        return Objects.requireNonNull(value, name + " cannot be null");
    }

    // Replaces the "if (quantity <= 0) throw ..." block that was copy-pasted in every Inventory method.
    public static void requirePositive(int value, String name) {
        if (value <= 0) {
            throw new IllegalArgumentException(name + " must be positive");
        }
    }

    public static String requireNonBlank(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " cannot be blank");
        }
        return value;
    }
}
