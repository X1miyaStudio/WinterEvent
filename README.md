# WinterEvent

Server-side winter event plugin for **Paper / Spigot / Purpur** (`1.21+`) by **X1miyaStudio**.

Turns the Overworld into real vanilla snowfall without client mods or resource packs. Both Java and Bedrock (Geyser/Floodgate) clients render native falling snow instead of rain.

## What It Does

- **True vanilla snowfall:** Converts loaded Overworld surface biomes (`Y=48..256`) to `snowy_taiga` (configurable), leaving caves untouched.
- **Reversible biome backup:** Saves all 16 surface biome columns (`4x4` grid) per chunk to `plugins/WinterEvent/biomes_backup.txt` using atomic file writes. Run `/winter restore` when the event ends to bring original biomes back as chunks load.
- **Gradual spring thaw:** While `restore-mode` is active, `spring-thaw: true` slowly removes snow layers and converts surface `ICE` back into `WATER` (never `AIR`, leaving `PACKED_ICE` and `BLUE_ICE` untouched) around players in non-snowy biomes.
- **Periodic snowfall (optional eternal storm):** Uses natural weather cycles by default (`eternal-storm: false`), or enable `eternal-storm: true` to lock snowfall continuously.
- **Snow accumulation & water freezing:** During snowfall, piles snow layers up to `max-snow-layers` (default `4`, checking both `topY` and `topY+1`) and freezes open-sky water source blocks around players. Respects `max-block-light` so lit bases, torches, and lanterns stay clear.
- **Natural Snow Golems:** Spawns tagged Snow Golems (`x1_winter_golem`) around players with a per-area cap. Clean them up anytime with `/winter clean`.
- **Snowball combat:** Configurable snowball damage for players and golems (never nerfs vanilla Blaze damage), optional PvP toggle, Slowness effect, and snowflake hit particles.

## Commands

Requires OP or `winterevent.admin`:

- `/winter on` — enable winter, start snowfall, and convert loaded chunks.
- `/winter off` — pause winter and clear weather without restoring biomes.
- `/winter restore` — stop winter and restore backed-up biomes on loaded and future chunks.
- `/winter clean` — remove all plugin-spawned Snow Golems.
- `/winter reload` — reload `plugins/WinterEvent/config.yml`.
- `/winter status` — print active flags and backed-up chunk count.

> Already-loaded chunks around players require a quick relog or chunk reload for clients to update sky precipitation visuals.

## Configuration (`plugins/WinterEvent/config.yml`)

```yaml
enabled: true
worlds: []

convert-biomes: true
winter-biome: snowy_taiga
restore-mode: false

eternal-storm: false

accumulate-snow: true
freeze-water: true
max-snow-layers: 4
max-block-light: 11
snow-checks-per-player: 6
snow-radius: 28

spawn-snowmen: true
max-golems-near-player: 3

snowball-combat-always: false
player-snowball-damage: 2.0
golem-snowball-damage: 1.0
snowball-pvp: true
slowness-ticks: 30
slowness-amplifier: 0
snowball-particles: true
```

## Build from Source

Requires JDK 21+ and Python 3 (zero external build dependencies):

```bash
python build.py
```

Outputs `RELEASES/WinterEvent-v1.0.0.jar`.

---

X1miyaStudio · All Rights Reserved
