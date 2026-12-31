package dev.guardians.voidrescue;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/** Listens for void crossings, safe-block steps, and post-rescue fall damage. */
public final class VoidListener implements Listener {
    private final VoidRescuePlugin plugin;
    private final SafeSpotTracker tracker;
    private final RescueService service;

    public VoidListener(VoidRescuePlugin plugin, SafeSpotTracker tracker, RescueService service) {
        this.plugin = plugin;
        this.tracker = tracker;
        this.service = service;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        if (!plugin.pluginEnabled()) return;
        Location to = event.getTo();
        if (to == null || to.getWorld() == null) return;

        Player player = event.getPlayer();
        WorldRule rule = plugin.ruleFor(to.getWorld().getName());
        if (!rule.enabled()) return;

        // Track last safe ground spot for LAST_SAFE mode (only when block coordinates change).
        Location from = event.getFrom();
        boolean blockChanged = from.getBlockX() != to.getBlockX()
            || from.getBlockY() != to.getBlockY()
            || from.getBlockZ() != to.getBlockZ();
        if (rule.mode() == RescueMode.LAST_SAFE && blockChanged && SafeSpotTracker.isLocationSafe(to)) {
            tracker.recordSafe(player.getUniqueId(), to);
        }

        if (to.getY() <= rule.triggerY() && !service.shouldBypass(player)) {
            service.triggerRescue(player, rule, false);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (!plugin.pluginEnabled()) return;
        if (!(event.getEntity() instanceof Player player)) return;

        if (event.getCause() == EntityDamageEvent.DamageCause.VOID && plugin.protectVoidDamage()) {
            WorldRule rule = plugin.ruleFor(player.getWorld().getName());
            if (rule.enabled() && !service.shouldBypass(player)) {
                event.setCancelled(true);
                service.triggerRescue(player, rule, false);
            }
            return;
        }

        if (event.getCause() == EntityDamageEvent.DamageCause.FALL) {
            if (tracker.inGrace(player.getUniqueId(), System.currentTimeMillis())) {
                event.setCancelled(true);
                player.setFallDistance(0.0f);
            }
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        tracker.clear(event.getPlayer().getUniqueId());
    }
}
