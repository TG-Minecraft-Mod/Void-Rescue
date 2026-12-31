package dev.guardians.voidrescue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.Sound;

/** Safe sound key resolver backed by Bukkit/Paper's Registry.SOUNDS (fixes VoidSpawn #110). */
public final class SoundResolver {
    private SoundResolver() {
    }

    /** Normalizes a user-supplied sound key such as "ENTITY_ENDERMAN_TELEPORT" or "entity.enderman.teleport". */
    public static String normalizeKey(String raw) {
        if (raw == null) return "";
        String clean = raw.trim().toLowerCase(Locale.ROOT);
        if (clean.isEmpty() || clean.equals("none") || clean.equals("off")) return "";
        if (clean.startsWith("minecraft:")) clean = clean.substring("minecraft:".length());
        if (!clean.contains(".") && clean.contains("_")) {
            clean = clean.replace('_', '.');
        }
        return clean;
    }

    public static Sound resolve(String raw) {
        String keyStr = normalizeKey(raw);
        if (keyStr.isEmpty()) return null;
        NamespacedKey key = NamespacedKey.fromString(keyStr);
        if (key == null) return null;
        return Registry.SOUNDS.get(key);
    }

    public static List<String> matchingKeys(String prefix, int limit) {
        String p = prefix == null ? "" : prefix.trim().toLowerCase(Locale.ROOT);
        List<String> out = new ArrayList<>();
        for (Sound sound : Registry.SOUNDS) {
            NamespacedKey key = Registry.SOUNDS.getKey(sound);
            if (key == null) continue;
            String shortName = key.getNamespace().equals(NamespacedKey.MINECRAFT) ? key.getKey() : key.asString();
            if (shortName.startsWith(p) || key.asString().startsWith(p)) {
                out.add(shortName);
            }
        }
        Collections.sort(out);
        return out.size() > limit ? out.subList(0, limit) : out;
    }
}
