# WinterEvent

<p align="left">
  <img src="https://img.shields.io/badge/Language-English-00FF88?style=flat-square" alt="English" />
  <a href="README_RU.md">
    <img src="https://img.shields.io/badge/%D0%AF%D0%B7%D1%8B%D0%BA-%D0%A0%D1%83%D1%81%D1%81%D0%BA%D0%B8%D0%B9-0D1117?style=flat-square&logo=googletranslate&logoColor=white" alt="Русская версия" />
  </a>
</p>

![WinterEvent Cover](media/cover_en.png)

Server-side winter event plugin for **Paper / Spigot / Purpur (`1.21+`)** by **X1miyaStudio**.

Turns the Overworld into real vanilla snowfall, blizzards, frost, snowdrifts, and animated 3D Santa sleigh deliveries without client mods or resource packs. Works identically on Java Edition and Bedrock Edition (via Geyser / Floodgate).

## Features

- **Reversible vanilla snowfall:** Converts loaded Overworld surface biomes (`Y=48..256`) to `snowy_taiga` (configurable), leaving caves untouched. All 16 surface columns (`4x4`) per chunk are saved atomically to `plugins/WinterEvent/biomes_backup.txt` and restored with `/winter restore`.
- **Automatic weather cycle & Blizzards:** Alternates calm snowfalls (`8 min`) and clear winter skies (`16 min`) by default, with a configurable `30%` chance for an intense **Blizzard** (dense sweeping `SNOWFLAKE` + `WHITE_SMOKE` gale, howling wind sound, mild slowness and wind push outdoors, 2x snowdrifts & frost buildup; full leather armor protects you). Can also be triggered manually via `/winter blizzard`.
- **Multi-layer snowdrifts & water freezing:** Piles snow up to `max-snow-layers` with two-way sync to the vanilla `snow_accumulation_height` gamerule and freezes open-sky water sources while respecting `max-block-light` so lit bases stay clear.
- **Spring thaw & instant local clear:** `/winter restore` gradually melts snow layers and turns surface `ICE` back into `WATER` (never `AIR`, leaving `PACKED_ICE` and `BLUE_ICE` intact) and resets `snowy=true` grass/podzol/mycelium states. Use `/winter thaw [radius]` to clear snow and ice around you instantly.
- **Frost vignette & cold breath:** Players standing outdoors during snowfall gradually gain vanilla frost vignette (`setFreezeTicks`), warming up indoors, near torches/campfires/lanterns, or in leather armor. Includes subtle 3-puff directional `WHITE_SMOKE` cold breath outdoors.
- **3D Santa Claus sleigh & wish letters:**
  - Players send wishes via `/wish <message>` or by placing a book (`WRITABLE_BOOK` / `WRITTEN_BOOK`) titled with a Santa keyword into **any chest, double chest, barrel, or shulker box** and closing it.
  - Santa picks up the letter, waits until **night** (`night-only: true`) with a suspenseful random delay (`45–120s`), and flies down in a **28-part `BlockDisplay` 3D sleigh pulled by 2 flying reindeer with reins** (zero blocks modified or broken).
  - Santa sits inside the sleigh during flight, dismounts on landing, walks up to deliver the gift (into the player's container or inventory), walks back to the sleigh, and blasts off into the night sky.
  - Nearby wishes within `100` blocks are batched into **one Santa visit** — he walks between close players or hops the sleigh across the village.
  - Uses the signed `Santa` skin on Paper `1.21.9+ / 26.x` Mannequins (falls back cleanly on older `1.21` servers), persists `24h` cooldowns across restarts in `cooldowns.txt`, and optionally connects to **Gemini AI** (`santa.ai-enabled: true`) to read letters and pick balanced gifts under strict item blacklists and stack limits.
- **Natural Snow Golems & snowball combat:** Spawns tagged Snow Golems (`x1_winter_golem`, removable via `/winter clean`) and adds configurable snowball damage, Slowness, fire extinguishing (puts out burning players/mobs and fire blocks with steam particles), and snowflake impact particles (never nerfs vanilla Blaze damage).
- **Built-in `EN` + `RU` localization:** Switch all chat messages, Santa nameplates, and AI prompts via `language: en` or `language: ru` in `config.yml`.

## Screenshots

| 3D Santa Sleigh Arrival | Snowball Fights & Winter Village |
|---|---|
| ![3D Santa Sleigh Arrival](media/gallery/01_santa_sleigh_arrival.png) | ![Snowball Fights](media/gallery/02_snowball_fight_village.png) |

| Wish Letters & Gift Delivery | 100% Reversible Thaw |
|---|---|
| ![Santa Presents](media/gallery/04_santa_presents_tree.png) | ![Sunset Reversible Thaw](media/gallery/05_sunset_reversible_thaw.png) |

## Commands

Admin commands require OP or `winterevent.admin`:

- `/winter on` — enable winter, start snowfall, and convert loaded chunks.
- `/winter off` — pause winter and clear weather without restoring biomes.
- `/winter restore` — stop winter, restore original biomes, and activate gradual spring thaw.
- `/winter thaw [1-64]` — immediately remove snow layers, reset `snowy` grass, and thaw surface ice to water around you.
- `/winter blizzard [on|off|minutes]` — start or stop a Blizzard manually.
- `/winter santa [player]` — trigger an immediate 3D sleigh visit for a player.
- `/winter wishes` — view recent letters and Santa's logged replies/gifts.
- `/winter clean` — remove all plugin-spawned Snow Golems and Santa entities.
- `/winter reload` — reload `plugins/WinterEvent/config.yml`.
- `/winter status` — display active settings and backed-up chunk count.

Player command:

- `/wish <message>` — send a wish letter to Santa (or run `/wish` while holding a Santa book).

> Already-loaded chunks around players require a quick relog or chunk reload after `/winter on` for clients to refresh sky precipitation visuals.

## Installation

1. Drop `WinterEvent-v1.0.0.jar` into your server's `plugins/` folder and restart.
2. Edit `plugins/WinterEvent/config.yml` (`language: en` or `ru`, blizzard settings, Santa cooldowns, optional Gemini API key) and run `/winter reload`.
3. If you use `CommandWhitelist`, add `wish` to your default player group.

## Build from Source

Requires JDK 21+ and Python 3 (zero external build dependencies):

```bash
python build.py
```

Outputs `RELEASES/WinterEvent-v1.0.0.jar`.

## License

Copyright (c) 2026 X1miyaStudio — All Rights Reserved. See [LICENSE](LICENSE) for details.
