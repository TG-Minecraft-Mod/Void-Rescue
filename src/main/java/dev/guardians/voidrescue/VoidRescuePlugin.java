package dev.guardians.voidrescue;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

/** Void Rescue main Paper/Purpur/Folia plugin class. */
public final class VoidRescuePlugin extends JavaPlugin {
    private final SafeSpotTracker tracker = new SafeSpotTracker();
    private final Map<String, WorldRule> rules = new ConcurrentHashMap<>();
    private WorldRule defaultRule;

    private boolean pluginEnabled = true;
    private boolean bypassCreative = false;
    private boolean bypassSpectator = true;
    private boolean protectVoidDamage = true;
    private int graceTicks = 40;

    private String prefix = "";
    private String msgNoPermission = "";
    private String msgReloaded = "";
    private String msgPlayerOnly = "";

    @Override
    public void onEnable() {
        saveDefaultConfig();
        reloadRules();

        RescueService service = new RescueService(this, tracker);
        getServer().getPluginManager().registerEvents(new VoidListener(this, tracker, service), this);

        var cmd = getCommand("voidrescue");
        if (cmd == null) {
            throw new IllegalStateException("Command 'voidrescue' missing from plugin.yml");
        }
        VoidRescueCommand executor = new VoidRescueCommand(this, service);
        cmd.setExecutor(executor);
        cmd.setTabCompleter(executor);

        getLogger().info("Void Rescue v" + getPluginMeta().getVersion() + " enabled (" + rules.size() + " configured world rule(s)).");
    }

    @Override
    public void onDisable() {
        tracker.clearAll();
        getLogger().info("Void Rescue disabled.");
    }

    public void reloadRules() {
        reloadConfig();
        FileConfiguration c = getConfig();
        pluginEnabled = c.getBoolean("enabled", true);
        bypassCreative = c.getBoolean("bypass-creative", false);
        bypassSpectator = c.getBoolean("bypass-spectator", true);
        protectVoidDamage = c.getBoolean("protect-void-damage", true);
        graceTicks = Math.max(0, c.getInt("grace-ticks", 40));

        prefix = c.getString("messages.prefix", "<aqua>Void Rescue</aqua> <gray>|</gray> ");
        msgNoPermission = c.getString("messages.no-permission", "<red>No permission.</red>");
        msgReloaded = c.getString("messages.reloaded", "<green>Configuration reloaded.</green>");
        msgPlayerOnly = c.getString("messages.player-only", "<red>Players only.</red>");

        defaultRule = readRule(c.getConfigurationSection("defaults"), null);
        rules.clear();
        ConfigurationSection worlds = c.getConfigurationSection("worlds");
        if (worlds != null) {
            for (String worldName : worlds.getKeys(false)) {
                ConfigurationSection ws = worlds.getConfigurationSection(worldName);
                if (ws != null) {
                    rules.put(worldName, readRule(ws, defaultRule));
                }
            }
        }
    }

    public WorldRule ruleFor(String worldName) {
        return rules.getOrDefault(worldName, defaultRule);
    }

    public void setWorldValue(String worldName, String key, Object value) {
        getConfig().set("worlds." + worldName + "." + key, value);
        saveConfig();
        reloadRules();
    }

    public void setWorldSpawn(String worldName, Location loc) {
        String base = "worlds." + worldName + ".spawn.";
        getConfig().set(base + "world", loc.getWorld().getName());
        getConfig().set(base + "x", loc.getX());
        getConfig().set(base + "y", loc.getY());
        getConfig().set(base + "z", loc.getZ());
        getConfig().set(base + "yaw", (double) loc.getYaw());
        getConfig().set(base + "pitch", (double) loc.getPitch());
        saveConfig();
        reloadRules();
    }

    private static WorldRule readRule(ConfigurationSection s, WorldRule base) {
        boolean defEnabled = base != null && base.enabled();
        RescueMode defMode = base != null ? base.mode() : RescueMode.SPAWN;
        double defY = base != null ? base.triggerY() : -64.0;
        long defCd = base != null ? base.cooldownMs() : 1500L;
        boolean defCancel = base == null || base.cancelFallDamage();
        double defSkyY = base != null ? base.skyLoopY() : 320.0;
        int defSlow = base != null ? base.skyLoopSlowFallingSeconds() : 4;
        WorldRule.SpawnPoint defSpawn = base != null ? base.spawn() : null;
        List<String> defCmds = base != null ? base.commands() : List.of();
        String defMsg = base != null ? base.message() : "";
        String defBar = base != null ? base.actionbar() : "";
        String defTitle = base != null ? base.title() : "";
        String defSub = base != null ? base.subtitle() : "";
        WorldRule.SoundSpec defSound = base != null ? base.sound() : new WorldRule.SoundSpec("entity.enderman.teleport", 0.8f, 1.15f);

        if (s == null) {
            return new WorldRule(defEnabled, defMode, defY, defCd, defCancel, defSkyY, defSlow,
                defSpawn, defCmds, defMsg, defBar, defTitle, defSub, defSound);
        }

        WorldRule.SpawnPoint spawn = defSpawn;
        ConfigurationSection sp = s.getConfigurationSection("spawn");
        if (sp != null && sp.isString("world")) {
            spawn = new WorldRule.SpawnPoint(
                sp.getString("world"),
                sp.getDouble("x"),
                sp.getDouble("y"),
                sp.getDouble("z"),
                (float) sp.getDouble("yaw", 0.0),
                (float) sp.getDouble("pitch", 0.0)
            );
        }

        WorldRule.SoundSpec sound = defSound;
        ConfigurationSection snd = s.getConfigurationSection("sound");
        if (snd != null) {
            sound = new WorldRule.SoundSpec(
                snd.getString("key", defSound.key()),
                (float) snd.getDouble("volume", defSound.volume()),
                (float) snd.getDouble("pitch", defSound.pitch())
            );
        }

        List<String> cmds = s.isList("commands") ? s.getStringList("commands") : defCmds;

        return new WorldRule(
            s.getBoolean("enabled", defEnabled),
            RescueMode.parse(s.getString("mode"), defMode),
            s.getDouble("trigger-y", defY),
            s.getLong("cooldown-ms", defCd),
            s.getBoolean("cancel-fall-damage", defCancel),
            s.getDouble("sky-loop-y", defSkyY),
            s.getInt("sky-loop-slow-falling-seconds", defSlow),
            spawn,
            cmds,
            s.getString("message", defMsg),
            s.getString("actionbar", defBar),
            s.getString("title", defTitle),
            s.getString("subtitle", defSub),
            sound
        );
    }

    public boolean pluginEnabled() { return pluginEnabled; }
    public boolean bypassCreative() { return bypassCreative; }
    public boolean bypassSpectator() { return bypassSpectator; }
    public boolean protectVoidDamage() { return protectVoidDamage; }
    public int graceTicks() { return graceTicks; }
    public String prefix() { return prefix; }
    public String msgNoPermission() { return msgNoPermission; }
    public String msgReloaded() { return msgReloaded; }
    public String msgPlayerOnly() { return msgPlayerOnly; }
}
