package dev.guardians.voidrescue;

import static org.junit.jupiter.api.Assertions.*;

import java.util.UUID;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

final class VoidRescueTest {
    @Test
    void parsesModesSafely() {
        assertEquals(RescueMode.SPAWN, RescueMode.parse("spawn", RescueMode.COMMAND));
        assertEquals(RescueMode.LAST_SAFE, RescueMode.parse("last-safe", RescueMode.SPAWN));
        assertEquals(RescueMode.SKY_LOOP, RescueMode.parse("SKY_LOOP", RescueMode.SPAWN));
        assertEquals(RescueMode.COMMAND, RescueMode.parse("command", RescueMode.SPAWN));
        assertEquals(RescueMode.SPAWN, RescueMode.parse("unknown", RescueMode.SPAWN));
        assertNull(RescueMode.parse("invalid", null));
    }

    @Test
    void normalizesSoundKeysWithoutCrashing() {
        assertEquals("entity.enderman.teleport", SoundResolver.normalizeKey("ENTITY_ENDERMAN_TELEPORT"));
        assertEquals("entity.enderman.teleport", SoundResolver.normalizeKey("minecraft:entity.enderman.teleport"));
        assertEquals("", SoundResolver.normalizeKey("off"));
        assertEquals("", SoundResolver.normalizeKey("none"));
        assertEquals("", SoundResolver.normalizeKey("  "));
    }

    @Test
    void enforcesCooldownAndGraceWindow() {
        SafeSpotTracker tracker = new SafeSpotTracker();
        UUID id = UUID.randomUUID();
        assertTrue(tracker.tryClaimCooldown(id, 1000L, 1500L));
        assertFalse(tracker.tryClaimCooldown(id, 2000L, 1500L));
        assertTrue(tracker.tryClaimCooldown(id, 2600L, 1500L));

        assertFalse(tracker.inGrace(id, 3000L));
        tracker.grantGrace(id, 3000L, 2000L);
        assertTrue(tracker.inGrace(id, 4500L));
        assertFalse(tracker.inGrace(id, 5500L));
    }

    @Test
    void validatesFloorAndHeadroomMaterials() {
        assertTrue(SafeSpotTracker.isSafeFloor("STONE", true));
        assertTrue(SafeSpotTracker.isSafeFloor("OAK_PLANKS", true));
        assertFalse(SafeSpotTracker.isSafeFloor("AIR", false));
        assertFalse(SafeSpotTracker.isSafeFloor("MAGMA_BLOCK", true));
        assertFalse(SafeSpotTracker.isSafeFloor("CACTUS", true));

        assertTrue(SafeSpotTracker.isPassableAir("AIR", false));
        assertTrue(SafeSpotTracker.isPassableAir("WATER", false));
        assertFalse(SafeSpotTracker.isPassableAir("LAVA", false));
        assertFalse(SafeSpotTracker.isPassableAir("SWEET_BERRY_BUSH", false));
        assertFalse(SafeSpotTracker.isPassableAir("POWDER_SNOW", false));
        assertFalse(SafeSpotTracker.isPassableAir("STONE", true));
    }

    @Test
    void expandsCommandPlaceholders() {
        String out = RescueService.expandPlaceholders(
            "console:tp %player% 0 100 0 # from %world% %x%,%y%,%z%",
            "Alex", "world_the_end", 12, -18, -44
        );
        assertEquals("console:tp Alex 0 100 0 # from world_the_end 12,-18,-44", out);
    }
}
