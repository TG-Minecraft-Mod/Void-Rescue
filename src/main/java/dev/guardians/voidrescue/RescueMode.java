package dev.guardians.voidrescue;

import java.util.Locale;

/** Available rescue strategies when a player crosses a world's void threshold. */
public enum RescueMode {
    SPAWN,
    LAST_SAFE,
    SKY_LOOP,
    COMMAND;

    public static RescueMode parse(String raw, RescueMode fallback) {
        if (raw == null || raw.isBlank()) return fallback;
        String normalized = raw.trim().toUpperCase(Locale.ROOT).replace('-', '_');
        for (RescueMode mode : values()) {
            if (mode.name().equals(normalized)) return mode;
        }
        return fallback;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
