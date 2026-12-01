# MimiAFK

AFK zone plugin for Minecraft 1.21 - 26.3 servers (Paper, Purpur, Spigot, and Folia). Players standing inside configured AFK zones earn Voids and timed command rewards.

SpigotMC: https://www.spigotmc.org/resources/mimiafk.137250/

## Features

- Cuboid and cylinder AFK zones with particle previews when selecting bounds
- Per-zone permissions, reward intervals, and IP limits
- Timed command rewards with percentage chance and custom messages
- Voids currency with permission-based multipliers
- Configurable Voids shop GUI (`menus/shop.yml`) with custom head textures, custom model data, and one-time upgrades
- Leaderboards GUI (`menus/tops.yml`) for Voids and total AFK time
- Configurable bossbar, enter/leave titles, persistent AFK title, action bar, and sounds
- SQLite and YAML storage
- PlaceholderAPI support

## Requirements

- Minecraft 1.21 - 26.3 (Paper, Purpur, Spigot, or Folia)
- Java 21+ (Java 25 for 26.x)
- PlaceholderAPI (optional)

## Commands

Main command: `/mimiafk` (aliases: `/ma`, `/mafk`)

Player commands:
- `/mafk voids` - Check your Voids and AFK time
- `/mafk voids pay <player> <amount>` - Send Voids to another player
- `/mafk shop` - Open the Voids shop
- `/mafk tops [voids|time]` - Open the leaderboards menu

Admin commands:
- `/mafk wand` - Get the zone selection wand
- `/mafk shape <cuboid|cylinder>` - Set the selection shape
- `/mafk create <name>` - Create a new AFK zone
- `/mafk redefine <name>` - Update the bounds of an existing zone
- `/mafk delete <name>` - Delete a zone
- `/mafk reload` - Reload configuration, messages, menus, and zones
- `/mafk voids see <player>` - Check another player's Voids
- `/mafk voids give <player> <amount>` - Give Voids to a player
- `/mafk voids remove <player> <amount>` - Remove Voids from a player
- `/mafk voids set <player> <amount>` - Set a player's Voids

## Permissions

- `mimiafk.user` - Access to player commands (default: true)
- `mimiafk.admin` - Access to admin commands (default: op)
- `mimiafk.bypass.iplimit` - Bypass the per-IP limit inside AFK zones (default: op)
- `mimiafk.multiplier.<name>` - Voids multiplier defined in `config.yml`

## Placeholders

Requires PlaceholderAPI:

- `%mimiafk_voids%` - Formatted Voids balance
- `%mimiafk_voids_raw%` - Integer Voids balance
- `%mimiafk_voids_decimal%` - Exact decimal Voids balance
- `%mimiafk_afk_time%` - Formatted total AFK time
- `%mimiafk_afk_time_seconds%` - Total AFK time in seconds
- `%mimiafk_afk_session_time%` - Formatted current session AFK time
- `%mimiafk_afk_session_seconds%` - Current session AFK time in seconds
- `%mimiafk_current_zone%` - Current AFK zone name, or `none`
- `%mimiafk_top_voids_<pos>_name%` - Player name at position `<pos>` in Voids top
- `%mimiafk_top_voids_<pos>_value%` - Formatted Voids at position `<pos>`
- `%mimiafk_top_voids_<pos>_raw%` - Raw Voids at position `<pos>`
- `%mimiafk_top_time_<pos>_name%` - Player name at position `<pos>` in AFK time top
- `%mimiafk_top_time_<pos>_value%` - Formatted AFK time at position `<pos>`
- `%mimiafk_top_time_<pos>_raw%` - AFK time in seconds at position `<pos>`

## Building from source

Requires Java 21 and Maven:

```bash
git clone https://github.com/casqilu/MimiAFK.git
cd MimiAFK
mvn clean package
```

The compiled jar will be generated in `target/MimiAFK-<version>.jar`.
