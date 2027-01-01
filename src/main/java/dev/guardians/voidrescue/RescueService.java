package dev.guardians.voidrescue;

import java.time.Duration;
import java.util.List;
import java.util.Locale;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

/** Executes void rescues safely on Paper, Purpur, and Folia using async teleports. */
public final class RescueService {
    private static final MiniMessage MM = MiniMessage.miniMessage();

    private final VoidRescuePlugin plugin;
    private final SafeSpotTracker tracker;

    public RescueService(VoidRescuePlugin plugin, SafeSpotTracker tracker) {
        this.plugin = plugin;
        this.tracker = tracker;
    }

    public boolean shouldBypass(Player player) {
        if (player.hasPermission("voidrescue.bypass")) return true;
        GameMode gm = player.getGameMode();
        if (gm == GameMode.SPECTATOR && plugin.bypassSpectator()) return true;
        return gm == GameMode.CREATIVE && plugin.bypassCreative();
    }

    public boolean triggerRescue(Player player, WorldRule rule, boolean ignoreCooldown) {
        long now = System.currentTimeMillis();
        if (!ignoreCooldown && !tracker.tryClaimCooldown(player.getUniqueId(), now, rule.cooldownMs())) {
            return false;
        }

        if (rule.cancelFallDamage()) {
            tracker.grantGrace(player.getUniqueId(), now, plugin.graceTicks() * 50L);
            player.setFallDistance(0.0f);
            player.setVelocity(new Vector(0, 0, 0));
        }

        Location origin = player.getLocation().clone();
        if (rule.mode() == RescueMode.COMMAND) {
            boolean dispatched = runCommands(player, origin, rule.commands());
            if (rule.spawn() != null || !dispatched) {
                teleportSafe(player, resolveSpawn(origin.getWorld(), rule), rule, false);
            } else {
                sendFeedback(player, rule);
            }
            return true;
        }

        Location destination = resolveDestination(player, rule);
        if (destination == null) {
            plugin.getLogger().warning("No valid destination for void rescue in world " + player.getWorld().getName());
            return false;
        }

        boolean applySlowFalling = rule.mode() == RescueMode.SKY_LOOP && rule.skyLoopSlowFallingSeconds() > 0;
        teleportSafe(player, destination, rule, applySlowFalling);
        return true;
    }

    private void teleportSafe(Player player, Location target, WorldRule rule, boolean slowFalling) {
        player.teleportAsync(target).thenAccept(success -> {
            if (!Boolean.TRUE.equals(success) || !player.isOnline()) return;
            runOnEntity(player, () -> {
                if (rule.cancelFallDamage()) {
                    player.setFallDistance(0.0f);
                    player.setVelocity(new Vector(0, 0, 0));
                }
                if (slowFalling) {
                    player.addPotionEffect(new PotionEffect(
                        PotionEffectType.SLOW_FALLING,
                        rule.skyLoopSlowFallingSeconds() * 20,
                        0,
                        true,
                        false,
                        true
                    ));
                }
                sendFeedback(player, rule);
            });
        });
    }

    private Location resolveDestination(Player player, WorldRule rule) {
        World world = player.getWorld();
        return switch (rule.mode()) {
            case LAST_SAFE -> {
                Location saved = tracker.getSafe(player.getUniqueId(), world);
                if (saved != null && SafeSpotTracker.isLocationSafe(saved)) {
                    yield centered(saved, player.getLocation().getYaw(), player.getLocation().getPitch());
                }
                yield resolveSpawn(world, rule);
            }
            case SKY_LOOP -> {
                Location loc = player.getLocation().clone();
                double maxY = Math.min(rule.skyLoopY(), world.getMaxHeight() - 2.0);
                loc.setY(Math.max(world.getMinHeight() + 10.0, maxY));
                yield loc;
            }
            case SPAWN, COMMAND -> resolveSpawn(world, rule);
        };
    }

    public Location resolveSpawn(World fallbackWorld, WorldRule rule) {
        WorldRule.SpawnPoint sp = rule.spawn();
        if (sp != null) {
            World targetWorld = Bukkit.getWorld(sp.worldName());
            if (targetWorld != null) {
                return new Location(targetWorld, sp.x(), sp.y(), sp.z(), sp.yaw(), sp.pitch());
            }
        }
        return fallbackWorld.getSpawnLocation().clone().add(0.5, 0.1, 0.5);
    }

    private static Location centered(Location loc, float yaw, float pitch) {
        return new Location(
            loc.getWorld(),
            loc.getBlockX() + 0.5,
            loc.getBlockY() + 0.05,
            loc.getBlockZ() + 0.5,
            yaw,
            pitch
        );
    }

    private boolean runCommands(Player player, Location origin, List<String> commands) {
        boolean dispatched = false;
        for (String raw : commands) {
            String expanded = expandPlaceholders(raw, player.getName(), origin.getWorld().getName(),
                origin.getBlockX(), origin.getBlockY(), origin.getBlockZ());
            if (expanded.isBlank()) continue;
            if (expanded.toLowerCase(Locale.ROOT).startsWith("player:")) {
                String cmd = expanded.substring("player:".length()).trim();
                if (!cmd.isEmpty()) {
                    player.performCommand(cmd);
                    dispatched = true;
                }
            } else {
                String cmd = expanded.toLowerCase(Locale.ROOT).startsWith("console:")
                    ? expanded.substring("console:".length()).trim()
                    : expanded.trim();
                if (!cmd.isEmpty()) {
                    runGlobal(() -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd));
                    dispatched = true;
                }
            }
        }
        return dispatched;
    }

    public static String expandPlaceholders(String template, String playerName, String worldName, int x, int y, int z) {
        if (template == null) return "";
        return template
            .replace("%player%", playerName)
            .replace("%world%", worldName)
            .replace("%x%", Integer.toString(x))
            .replace("%y%", Integer.toString(y))
            .replace("%z%", Integer.toString(z));
    }

    private void sendFeedback(Player player, WorldRule rule) {
        if (!rule.message().isBlank()) {
            player.sendMessage(MM.deserialize(plugin.prefix() + rule.message()));
        }
        if (!rule.actionbar().isBlank()) {
            player.sendActionBar(MM.deserialize(rule.actionbar()));
        }
        if (!rule.title().isBlank() || !rule.subtitle().isBlank()) {
            Component t = rule.title().isBlank() ? Component.empty() : MM.deserialize(rule.title());
            Component s = rule.subtitle().isBlank() ? Component.empty() : MM.deserialize(rule.subtitle());
            player.showTitle(Title.title(t, s, Title.Times.times(
                Duration.ofMillis(200), Duration.ofMillis(1600), Duration.ofMillis(400)
            )));
        }
        if (rule.sound().isPresent()) {
            Sound sound = SoundResolver.resolve(rule.sound().key());
            if (sound != null) {
                player.playSound(player.getLocation(), sound, rule.sound().volume(), rule.sound().pitch());
            }
        }
    }

    private void runOnEntity(Player player, Runnable action) {
        player.getScheduler().run(plugin, task -> action.run(), null);
    }

    private void runGlobal(Runnable action) {
        Bukkit.getGlobalRegionScheduler().run(plugin, task -> action.run());
    }
}
