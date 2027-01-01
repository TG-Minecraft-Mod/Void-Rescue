package dev.guardians.voidrescue;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;

/** Tracks last safe standing locations, rescue cooldowns, and post-rescue fall-damage grace windows. */
public final class SafeSpotTracker {
    private final Map<UUID, Location> lastSafe = new ConcurrentHashMap<>();
    private final Map<UUID, Long> lastRescueMs = new ConcurrentHashMap<>();
    private final Map<UUID, Long> graceUntilMs = new ConcurrentHashMap<>();

    public void recordSafe(UUID playerId, Location location) {
        if (playerId == null || location == null || location.getWorld() == null) return;
        lastSafe.put(playerId, location.clone());
    }

    public Location getSafe(UUID playerId, World expectedWorld) {
        Location saved = lastSafe.get(playerId);
        if (saved == null || saved.getWorld() == null) return null;
        if (expectedWorld != null && !saved.getWorld().getUID().equals(expectedWorld.getUID())) return null;
        return saved.clone();
    }

    public boolean tryClaimCooldown(UUID playerId, long nowMs, long cooldownMs) {
        Long prev = lastRescueMs.get(playerId);
        if (prev != null && (nowMs - prev) < cooldownMs) return false;
        lastRescueMs.put(playerId, nowMs);
        return true;
    }

    public void grantGrace(UUID playerId, long nowMs, long durationMs) {
        if (durationMs <= 0L) return;
        graceUntilMs.put(playerId, nowMs + durationMs);
    }

    public boolean inGrace(UUID playerId, long nowMs) {
        Long until = graceUntilMs.get(playerId);
        return until != null && nowMs <= until;
    }

    public void clear(UUID playerId) {
        lastSafe.remove(playerId);
        lastRescueMs.remove(playerId);
        graceUntilMs.remove(playerId);
    }

    public void clearAll() {
        lastSafe.clear();
        lastRescueMs.clear();
        graceUntilMs.clear();
    }

    /** Verifies a world location has solid non-hazardous ground and two passable headroom blocks. */
    public static boolean isLocationSafe(Location loc) {
        if (loc == null || loc.getWorld() == null) return false;
        World w = loc.getWorld();
        int bx = loc.getBlockX();
        int by = loc.getBlockY();
        int bz = loc.getBlockZ();
        if (by <= w.getMinHeight() + 1 || by >= w.getMaxHeight() - 2) return false;

        Block below = w.getBlockAt(bx, by - 1, bz);
        Block feet = w.getBlockAt(bx, by, bz);
        Block head = w.getBlockAt(bx, by + 1, bz);
        return isSafeFloor(below.getType()) && isPassableAir(feet.getType()) && isPassableAir(head.getType());
    }

    public static boolean isSafeFloor(Material m) {
        if (m == null) return false;
        return isSafeFloor(m.name(), m.isSolid());
    }

    static boolean isSafeFloor(String name, boolean solid) {
        if (!solid || name == null) return false;
        return !name.equals("MAGMA_BLOCK")
            && !name.equals("CACTUS")
            && !name.equals("CAMPFIRE")
            && !name.equals("SOUL_CAMPFIRE")
            && !name.equals("SWEET_BERRY_BUSH")
            && !name.equals("POWDER_SNOW");
    }

    public static boolean isPassableAir(Material m) {
        if (m == null) return false;
        return isPassableAir(m.name(), m.isSolid());
    }

    static boolean isPassableAir(String name, boolean solid) {
        if (solid || name == null) return false;
        return !name.equals("LAVA")
            && !name.equals("POWDER_SNOW")
            && !name.equals("SWEET_BERRY_BUSH")
            && !name.equals("FIRE")
            && !name.equals("SOUL_FIRE")
            && !name.equals("WITHER_ROSE");
    }
}
