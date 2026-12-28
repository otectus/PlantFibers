# Plant Fiber + Grass Tier

A Minecraft mod that adds plant fiber drops from vegetation, healing consumables, grass-tier blocks, grass armor, primitive paper-making, and climbable rope.

This branch (`main`) is the **Forge 1.20.1** edition (`1.2.3`). The **NeoForge 1.21.1** edition (`1.2.3`) is maintained on [`neoforge-1.21.1`](https://github.com/otectus/PlantFibers/tree/neoforge-1.21.1); both editions share full feature, config-sync, recipe-tag, and bugfix parity.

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
| --- | --- | --- | --- | --- |
| Forge (`main`) | 1.20.1 | Forge 47+ | 17 | `plantfiber-1.2.3.jar` |
| NeoForge (`neoforge-1.21.1`) | 1.21.1 | NeoForge 21.1.265+ | 21 | `plantfiber-1.2.3-neoforge-1.21.1.jar` |

## Installation

1. Install [Minecraft Forge](https://files.minecraftforge.net/) for 1.20.1 (or [NeoForge](https://neoforged.net/) for 1.21.1 on `neoforge-1.21.1`)
2. Get the mod from the [CurseForge project page](https://www.curseforge.com/minecraft/mc-mods/plant-fibers) (or download the `.jar` from GitHub Releases)
3. Place the `.jar` in your `.minecraft/mods/` folder (and server `mods/` folder for multiplayer)
4. Launch the game

## Configuration

Every feature can be tuned or disabled in `config/plantfiber-common.toml`:

- **drops** — toggle Plant Fiber drops and set the per-block drop chance (default `0.25`)
- **bandage** / **plaster** — toggle each consumable and set regeneration duration, amplifier, and cooldown
- **grass** — toggle the Grass Bed and Grass Armor, and set armor durability relative to leather
- **crafting** — toggle the Plant Mesh → Paper recipes and Reinforced Fibers crafting
- **rope** — toggle Rope, fence ties, the unsupported-rope break cascade, waterlogging, and plant replacement

See [CURSEFORGE.md](CURSEFORGE.md) for the full feature and configuration breakdown.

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

## License

All Rights Reserved
