package dev.guardians.voidrescue;

import java.util.Collections;
import java.util.List;

/** Immutable per-world void rescue settings resolved from config.yml. */
public final class WorldRule {
    public record SpawnPoint(String worldName, double x, double y, double z, float yaw, float pitch) {
    }

    public record SoundSpec(String key, float volume, float pitch) {
        public boolean isPresent() {
            return key != null && !key.isBlank() && volume > 0.0f;
        }
    }

    private final boolean enabled;
    private final RescueMode mode;
    private final double triggerY;
    private final long cooldownMs;
    private final boolean cancelFallDamage;
    private final double skyLoopY;
    private final int skyLoopSlowFallingSeconds;
    private final SpawnPoint spawn;
    private final List<String> commands;
    private final String message;
    private final String actionbar;
    private final String title;
    private final String subtitle;
    private final SoundSpec sound;

    public WorldRule(
        boolean enabled,
        RescueMode mode,
        double triggerY,
        long cooldownMs,
        boolean cancelFallDamage,
        double skyLoopY,
        int skyLoopSlowFallingSeconds,
        SpawnPoint spawn,
        List<String> commands,
        String message,
        String actionbar,
        String title,
        String subtitle,
        SoundSpec sound
    ) {
        this.enabled = enabled;
        this.mode = mode;
        this.triggerY = triggerY;
        this.cooldownMs = Math.max(0L, cooldownMs);
        this.cancelFallDamage = cancelFallDamage;
        this.skyLoopY = skyLoopY;
        this.skyLoopSlowFallingSeconds = Math.max(0, skyLoopSlowFallingSeconds);
        this.spawn = spawn;
        this.commands = commands == null ? List.of() : Collections.unmodifiableList(commands);
        this.message = message == null ? "" : message;
        this.actionbar = actionbar == null ? "" : actionbar;
        this.title = title == null ? "" : title;
        this.subtitle = subtitle == null ? "" : subtitle;
        this.sound = sound == null ? new SoundSpec("", 0.0f, 1.0f) : sound;
    }

    public boolean enabled() { return enabled; }
    public RescueMode mode() { return mode; }
    public double triggerY() { return triggerY; }
    public long cooldownMs() { return cooldownMs; }
    public boolean cancelFallDamage() { return cancelFallDamage; }
    public double skyLoopY() { return skyLoopY; }
    public int skyLoopSlowFallingSeconds() { return skyLoopSlowFallingSeconds; }
    public SpawnPoint spawn() { return spawn; }
    public List<String> commands() { return commands; }
    public String message() { return message; }
    public String actionbar() { return actionbar; }
    public String title() { return title; }
    public String subtitle() { return subtitle; }
    public SoundSpec sound() { return sound; }
}
