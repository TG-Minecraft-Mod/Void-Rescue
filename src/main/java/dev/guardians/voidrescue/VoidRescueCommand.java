package dev.guardians.voidrescue;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** /voidrescue command handler and tab-completer. */
public final class VoidRescueCommand implements CommandExecutor, TabCompleter {
    private static final MiniMessage MM = MiniMessage.miniMessage();
    private static final List<String> ADMIN_SUBS = List.of(
        "help", "info", "setspawn", "setmode", "sety", "setsound", "enable", "disable", "test", "reload"
    );
    private static final List<String> USER_SUBS = List.of("help", "info");

    private final VoidRescuePlugin plugin;
    private final RescueService service;

    public VoidRescueCommand(VoidRescuePlugin plugin, RescueService service) {
        this.plugin = plugin;
        this.service = service;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (!sender.hasPermission("voidrescue.use")) {
            send(sender, plugin.msgNoPermission());
            return true;
        }
        if (args.length == 0 || args[0].equalsIgnoreCase("help")) {
            sendHelp(sender, label);
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        if (sub.equals("info")) {
            return handleInfo(sender, args);
        }

        if (!sender.hasPermission("voidrescue.admin")) {
            send(sender, plugin.msgNoPermission());
            return true;
        }

        return switch (sub) {
            case "reload" -> {
                plugin.reloadRules();
                send(sender, plugin.msgReloaded());
                yield true;
            }
            case "setspawn" -> handleSetSpawn(sender, args);
            case "setmode" -> handleSetMode(sender, args);
            case "sety" -> handleSetY(sender, args);
            case "setsound" -> handleSetSound(sender, args);
            case "enable" -> handleToggle(sender, args, true);
            case "disable" -> handleToggle(sender, args, false);
            case "test" -> handleTest(sender);
            default -> {
                send(sender, "<red>Unknown subcommand. Try <white>/" + label + " help</white>.</red>");
                yield true;
            }
        };
    }

    private boolean handleInfo(CommandSender sender, String[] args) {
        String worldName = args.length >= 2 ? args[1]
            : (sender instanceof Player p ? p.getWorld().getName() : "world");
        WorldRule rule = plugin.ruleFor(worldName);
        String spawnDesc = rule.spawn() == null
            ? "<gray>world spawn</gray>"
            : String.format(Locale.ROOT, "<white>%s (%.1f, %.1f, %.1f)</white>",
                rule.spawn().worldName(), rule.spawn().x(), rule.spawn().y(), rule.spawn().z());
        String soundDesc = rule.sound().isPresent() ? rule.sound().key() : "off";

        send(sender, "<aqua>World:</aqua> <white>" + worldName + "</white> "
            + (rule.enabled() ? "<green>[ENABLED]</green>" : "<red>[DISABLED]</red>"));
        sender.sendMessage(MM.deserialize(" <gray>-</gray> Mode: <yellow>" + rule.mode().id()
            + "</yellow>  <gray>|</gray> Trigger Y: <white>" + rule.triggerY() + "</white>"));
        sender.sendMessage(MM.deserialize(" <gray>-</gray> Spawn: " + spawnDesc
            + "  <gray>|</gray> Sound: <white>" + soundDesc + "</white>"));
        return true;
    }

    private boolean handleSetSpawn(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            send(sender, plugin.msgPlayerOnly());
            return true;
        }
        String targetWorld = args.length >= 2 ? args[1] : player.getWorld().getName();
        Location loc = player.getLocation();
        plugin.setWorldSpawn(targetWorld, loc);
        send(sender, String.format(Locale.ROOT,
            "<green>Saved rescue spawn for <white>%s</white> at <aqua>%s (%.1f, %.1f, %.1f)</aqua>.</green>",
            targetWorld, loc.getWorld().getName(), loc.getX(), loc.getY(), loc.getZ()));
        return true;
    }

    private boolean handleSetMode(CommandSender sender, String[] args) {
        if (args.length < 3) {
            send(sender, "<yellow>Usage: /voidrescue setmode <world> <spawn|last_safe|sky_loop|command></yellow>");
            return true;
        }
        RescueMode mode = RescueMode.parse(args[2], null);
        if (mode == null) {
            send(sender, "<red>Invalid mode. Choose: spawn, last_safe, sky_loop, command.</red>");
            return true;
        }
        plugin.setWorldValue(args[1], "mode", mode.name());
        send(sender, "<green>Mode for <white>" + args[1] + "</white> set to <yellow>" + mode.id() + "</yellow>.</green>");
        return true;
    }

    private boolean handleSetY(CommandSender sender, String[] args) {
        if (args.length < 3) {
            send(sender, "<yellow>Usage: /voidrescue sety <world> <y></yellow>");
            return true;
        }
        double y;
        try {
            y = Double.parseDouble(args[2]);
        } catch (NumberFormatException e) {
            send(sender, "<red>Invalid Y coordinate: " + args[2] + "</red>");
            return true;
        }
        plugin.setWorldValue(args[1], "trigger-y", y);
        send(sender, "<green>Trigger Y for <white>" + args[1] + "</white> set to <aqua>" + y + "</aqua>.</green>");
        return true;
    }

    private boolean handleSetSound(CommandSender sender, String[] args) {
        if (args.length < 3) {
            send(sender, "<yellow>Usage: /voidrescue setsound <world> <sound_key|off></yellow>");
            return true;
        }
        String normalized = SoundResolver.normalizeKey(args[2]);
        if (normalized.isEmpty()) {
            plugin.setWorldValue(args[1], "sound.key", "");
            send(sender, "<green>Disabled rescue sound for <white>" + args[1] + "</white>.</green>");
            return true;
        }
        Sound sound = SoundResolver.resolve(normalized);
        if (sound == null) {
            send(sender, "<red>Unknown sound key: <white>" + args[2] + "</white>.</red>");
            return true;
        }
        plugin.setWorldValue(args[1], "sound.key", normalized);
        send(sender, "<green>Sound for <white>" + args[1] + "</white> set to <aqua>" + normalized + "</aqua>.</green>");
        return true;
    }

    private boolean handleToggle(CommandSender sender, String[] args, boolean enabled) {
        String worldName = args.length >= 2 ? args[1]
            : (sender instanceof Player p ? p.getWorld().getName() : null);
        if (worldName == null) {
            send(sender, "<yellow>Usage: /voidrescue " + (enabled ? "enable" : "disable") + " <world></yellow>");
            return true;
        }
        plugin.setWorldValue(worldName, "enabled", enabled);
        send(sender, "<green>Void Rescue " + (enabled ? "enabled" : "disabled")
            + " in <white>" + worldName + "</white>.</green>");
        return true;
    }

    private boolean handleTest(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            send(sender, plugin.msgPlayerOnly());
            return true;
        }
        WorldRule rule = plugin.ruleFor(player.getWorld().getName());
        service.triggerRescue(player, rule, true);
        return true;
    }

    private void sendHelp(CommandSender sender, String label) {
        send(sender, "<white>Commands:</white>");
        sender.sendMessage(MM.deserialize(" <aqua>/" + label + " info [world]</aqua> <gray>- show world rescue config</gray>"));
        if (sender.hasPermission("voidrescue.admin")) {
            sender.sendMessage(MM.deserialize(" <aqua>/" + label + " setspawn [world]</aqua> <gray>- save your location as rescue spawn</gray>"));
            sender.sendMessage(MM.deserialize(" <aqua>/" + label + " setmode <world> <mode></aqua> <gray>- spawn | last_safe | sky_loop | command</gray>"));
            sender.sendMessage(MM.deserialize(" <aqua>/" + label + " sety <world> <y></aqua> <gray>- set void trigger Y</gray>"));
            sender.sendMessage(MM.deserialize(" <aqua>/" + label + " setsound <world> <key|off></aqua> <gray>- set rescue sound</gray>"));
            sender.sendMessage(MM.deserialize(" <aqua>/" + label + " enable|disable <world></aqua> <gray>- toggle per world</gray>"));
            sender.sendMessage(MM.deserialize(" <aqua>/" + label + " test</aqua> <gray>- test rescue now</gray>  <aqua>/" + label + " reload</aqua> <gray>- reload config</gray>"));
        }
    }

    private void send(CommandSender sender, String body) {
        Component msg = MM.deserialize(plugin.prefix() + body);
        sender.sendMessage(msg);
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                                @NotNull String label, @NotNull String[] args) {
        if (!sender.hasPermission("voidrescue.use")) return List.of();
        if (args.length == 1) {
            List<String> pool = sender.hasPermission("voidrescue.admin") ? ADMIN_SUBS : USER_SUBS;
            return filter(pool, args[0]);
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        if (args.length == 2 && List.of("info", "setspawn", "setmode", "sety", "setsound", "enable", "disable").contains(sub)) {
            List<String> worlds = Bukkit.getWorlds().stream().map(World::getName).toList();
            return filter(worlds, args[1]);
        }
        if (args.length == 3 && sender.hasPermission("voidrescue.admin")) {
            if (sub.equals("setmode")) {
                return filter(Arrays.stream(RescueMode.values()).map(RescueMode::id).toList(), args[2]);
            }
            if (sub.equals("sety")) {
                return filter(List.of("-64", "-32", "-16", "0", "32"), args[2]);
            }
            if (sub.equals("setsound")) {
                List<String> keys = SoundResolver.matchingKeys(args[2], 30);
                if ("off".startsWith(args[2].toLowerCase(Locale.ROOT))) {
                    java.util.ArrayList<String> withOff = new java.util.ArrayList<>(keys);
                    withOff.add(0, "off");
                    return withOff;
                }
                return keys;
            }
        }
        return List.of();
    }

    private static List<String> filter(List<String> items, String prefix) {
        String p = prefix.toLowerCase(Locale.ROOT);
        return items.stream().filter(s -> s.toLowerCase(Locale.ROOT).startsWith(p)).toList();
    }
}
