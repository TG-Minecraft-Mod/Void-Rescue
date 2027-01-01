# Void Rescue

Per-world void-fall rescue and respawn router for **Paper**, **Purpur**, and **Folia** (`1.21+`, zero NMS).

## Features

- **4 rescue modes per world:** `spawn`, `last_safe` (tracks last solid non-hazardous standing block with spawn fallback), `sky_loop` (wraps player above the world with optional Slow Falling), and `command` (`console:` / `player:` with `%player%`, `%world%`, `%x%`, `%y%`, `%z%`).
- **Instant void-damage protection:** Intercepts void crossings and `VOID` damage with fall-damage clearing and a configurable landing grace window.
- **Folia-safe & async:** Uses `teleportAsync` and entity/global schedulers with zero NMS.
- **MiniMessage & sound registry:** Per-world MiniMessage chat/actionbar/title feedback and validated `Registry.SOUNDS` keys with full tab-completion.

## Commands & Permissions

| Command | Permission | Description |
|---|---|---|
| `/vr help` | `voidrescue.use` | Show available commands |
| `/vr info [world]` | `voidrescue.use` | Show active rule for a world |
| `/vr setspawn [world]` | `voidrescue.admin` | Save your current location as rescue spawn |
| `/vr setmode <world> <mode>` | `voidrescue.admin` | Set `spawn`, `last_safe`, `sky_loop`, or `command` |
| `/vr sety <world> <y>` | `voidrescue.admin` | Set trigger Y threshold |
| `/vr setsound <world> <key\|off>` | `voidrescue.admin` | Set or disable rescue sound |
| `/vr enable\|disable <world>` | `voidrescue.admin` | Toggle Void Rescue for a world |
| `/vr test` | `voidrescue.admin` | Test rescue on yourself immediately |
| `/vr reload` | `voidrescue.admin` | Reload `config.yml` |
| *(bypass)* | `voidrescue.bypass` | Skip void rescue |

## Building

Requires JDK 25 (targets Java 21 bytecode so one JAR runs on Paper `1.21.x` and `26.x`):

```bash
./gradlew build
```

Output JAR: `build/libs/void_rescue-paper-0.1.0-mc1.21-26.4.1.jar`.

## Bugs & Credits

Report bugs on [GitHub Issues](https://github.com/TG-Minecraft-Mod/Void-Rescue/issues) or [Discord](https://discord.gg/wQ7ec6Jrbq).
Made by TG. Inspired by [VoidSpawn](https://www.spigotmc.org/resources/voidspawn.19350/) (MIT). Licensed under MIT.

NOT AN OFFICIAL MINECRAFT PRODUCT. NOT APPROVED BY OR ASSOCIATED WITH MOJANG OR MICROSOFT
