# Plant Fiber + Grass Tier

A Minecraft mod that adds plant fiber drops from vegetation, healing consumables, grass-tier blocks, grass armor, primitive paper-making, and climbable rope.

This branch (`neoforge-1.21.1`) is the **NeoForge 1.21.1** edition (`1.2.3`). The **Forge 1.20.1** edition (`1.2.3`) is maintained separately on [`main`](https://github.com/otectus/PlantFibers/tree/main); both editions share full feature, config-sync, recipe-tag, and bugfix parity.

## Features

- **Plant Fiber drops** from breaking grass and other vegetation (two-block plants roll once per plant)
- **Healing items** — Grass Bandage (10s Regeneration I = 2 hearts) and Grass Plaster (8s Regeneration II = 3 hearts) with cooldowns and dynamic tooltips
- **Grass Fiber Block** — decorative, flammable building block crafted from plant fibers
- **Grass Bed** — custom 3D grass mound bed with scattered grass overlay and pillow
- **Grass Armor** — full set of grass-tier armor (toggleable in config, including dispensers)
- **Material progression** — press Plant Fibers + a Water Bucket into **Plant Mesh** (smelts into Paper), and combine Plant Fiber + String into **Reinforced Fibers**
- **Rope** — climbable, self-supporting hanging rope crafted from Reinforced Fibers; hang it below a sturdy block, or **tie it to the side of a fence**: the first side-click ties a knot around the post (1 Rope), the next starts the rope one block outward (1 more Rope), and it then extends downward. Tag-driven anchors (`#plantfiber:rope_fence_anchors`, defaulting to `#minecraft:fences`), optional waterlogging, fluid/plant safety, and an unsupported-rope break cascade
- **Recipe book unlocks** — all 15 recipes unlock when picking up ingredients (with config conditions respected)
- **Full multiplayer config sync** — all 21 `plantfiber-common.toml` settings sync from server to client via `plantfiber:gameplay_config`; disabled items show a red tooltip

## Editions and requirements

| Edition | Minecraft | Loader | Java | Release file |
|---|---|---|---|---|
| NeoForge (this branch) | 1.21.1 | NeoForge 21.1.265 or a later 21.1.x | 21 | `plantfiber-1.2.3-neoforge-1.21.1.jar` |
| Forge (`main`) | 1.20.1 | Forge 47+ | 17 | `plantfiber-1.2.3.jar` |

NeoForge 21.1.265 is the only NeoForge version this edition has been tested on. Install the mod on **both** the client and the server, at the same version: it adds blocks, items and an entity, and the server sends its settings to clients over a required channel, so a client without the mod cannot join a server that has it.

## Installation

1. Install [NeoForge](https://neoforged.net/) 21.1.265 or newer for Minecraft 1.21.1
2. Get the mod from the [CurseForge project page](https://www.curseforge.com/minecraft/mc-mods/plant-fibers) (or download the `.jar` from GitHub Releases)
3. Place `plantfiber-1.2.3-neoforge-1.21.1.jar` in the `mods/` folder of the client and of the server
4. Launch the game

## Configuration

Every feature can be tuned or disabled in `config/plantfiber-common.toml` (same keys and defaults as the Forge edition):

- **drops** — toggle Plant Fiber drops and set the per-block drop chance (default `0.25`)
- **bandage** / **plaster** — toggle each consumable and set regeneration duration, amplifier, and cooldown
- **grass** — toggle the Grass Bed and Grass Armor, and set armor durability relative to leather
- **crafting** — toggle the Plant Mesh → Paper recipes and Reinforced Fibers crafting
- **rope** — toggle Rope, fence ties, the unsupported-rope break cascade, waterlogging, and plant replacement

**The server's file governs.** When you join a server, its settings replace your own for everything you see and do there: armor durability, tooltips, and which items can be used. Your own file applies again in single-player and as soon as you leave the server.

**When changes apply.** Saving the file on a running server applies the new settings immediately and re-sends them to every connected player. The three recipe toggles (`enableRope`, `enableReinforcedFibers`, `enablePlantMeshPaperRecipe`) are different: they decide which recipes exist, so they take effect on the next `/reload` or server restart. Reloading the config file is not a datapack reload.

Disabling a feature never removes its items or blocks. Disabled items stay in the creative tab and say so in their tooltip, existing beds keep working as respawn points, and worn armor is not taken off.

## Data packs

The 1.21.1 data layout uses singular folder names:

| Content | Location |
|---|---|
| Recipes | `data/plantfiber/recipe/` |
| Recipe-book unlocks | `data/plantfiber/advancement/recipes/` |
| Block loot tables | `data/plantfiber/loot_table/blocks/` |
| Tags | `data/<namespace>/tags/block/`, `data/<namespace>/tags/item/` |
| Fiber loot modifier | `data/plantfiber/loot_modifiers/plant_fiber_from_vegetation.json`, listed in `data/neoforge/loot_modifiers/global_loot_modifiers.json` |

Tags you can extend:

- `plantfiber:vegetation` (blocks) — what can drop Plant Fiber; 43 vanilla plants by default
- `plantfiber:bandage_plants` (items) — the plant ingredient of bandages and plasters
- `plantfiber:fibers` (items) — accepted wherever raw fiber is an ingredient (string, bandage, plaster, fiber block, plant mesh, reinforced fibers) and for repairing grass armor. Every recipe still makes Plant Fiber items; the Grass Fiber Block always decompresses into Plant Fiber.
- `plantfiber:reinforced_fibers` (items) — the rope ingredient
- `plantfiber:rope_anchor_blocks`, `plantfiber:rope_fence_anchors` (default `#minecraft:fences`), `plantfiber:rope_replaceable_blocks` (default `minecraft:cave_air`)

The string in the Reinforced Fibers recipe is `#c:strings`, which includes vanilla String.

Recipes can be gated on the three recipe toggles with the `plantfiber:config` condition:

```json
"neoforge:conditions": [
  { "type": "plantfiber:config", "flag": "enableRope" }
]
```

The accepted flags are `enableRope`, `enableReinforcedFibers` and `enablePlantMeshPaperRecipe`. Any other name is reported as a load error for that file, naming the bad flag and the accepted ones.

**Grass armor durability.** Each piece's `minecraft:max_damage` component holds its unscaled baseline (55, 80, 75 and 65, leather's values). The effective maximum is `max(1, floor(baseline × grassArmorDurabilityMultiplier))`, worked out when it is read and never written back, so changing the multiplier keeps every stack's damage and other components. A `max_damage` set by a datapack or command is treated as the baseline and scaled once. Integrations should read the effective value through `ItemStack#getMaxDamage()`.

## Documentation

Full guides for players, server owners, and modpack authors (covering both **1.20.1 Forge** and **1.21.1 NeoForge**):

- [Documentation Hub](docs/README.md) — complete index of guides
- [Getting Started](docs/GETTING_STARTED.md) — requirements, installation, controls, and First 10 Minutes walkthrough
- [Fibers, Healing & Grass Gear](docs/FIBER_AND_CRAFTING.md) — all 43 vegetation sources, recipes, healing items, Grass Bed, and Grass Armor
- [Rope & Fence Knots](docs/ROPE_AND_KNOTS.md) — hanging Rope, two-click fence knots, cascades, and fluid/plant rules
- [Configuration](docs/CONFIGURATION.md) — all 21 `plantfiber-common.toml` options and synchronization behavior
- [Compatibility & Editions](docs/COMPATIBILITY.md) — multiplayer rules, loot modifiers, protection checks, and 1.20.1 vs. 1.21.1 details
- [Pack Authors](docs/PACK_AUTHORS.md) — datapack & resource-pack formats, tags, `plantfiber:config` conditions, and inline JSON examples
- [FAQ & Troubleshooting](docs/FAQ.md) — common answers and bug-reporting checklist
- [NeoForge 1.21.1 Port Notes](docs/NEOFORGE_1.21.1_PORT.md) — migration architecture and verification notes

## Building from source

The build uses ModDevGradle and Gradle 9.2.1; Gradle provisions Java 21 if the system JDK is older.

| Command | Result |
|---|---|
| `./gradlew build` | `build/libs/plantfiber-1.2.3-neoforge-1.21.1.jar`, after the unit tests |
| `./gradlew runData` | Regenerates `src/generated/resources` (recipes, unlocks, tags, loot tables, loot modifier) |
| `./gradlew runGameTestServer` | Runs the GameTest suite on a headless server and exits |
| `./gradlew runClient` / `runServer` | Development client and server; `-PjoinServer=host:port` makes the client join a server on launch |

Tests, GameTest structures and development fixtures live in `src/gameTest` and `src/test` and are never packaged. See [docs/NEOFORGE_1.21.1_PORT.md](docs/NEOFORGE_1.21.1_PORT.md) for the port notes and verification record.

## License

All Rights Reserved
