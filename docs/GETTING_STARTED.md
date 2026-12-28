# Getting started

**Plant Fibers** (**Plant Fiber + Grass Tier**, mod ID `plantfiber`) is a lightweight early-game survival utility mod. It turns grass, flowers, vines, and coastal plants into a practical starter resource chain: gather **Plant Fiber** from vegetation, craft **String**, heal early scrapes with **Grass Bandages** and **Grass Plasters**, build a **Grass Bed** and **Grass Armor**, press **Plant Mesh** into **Paper**, and twist **Reinforced Fibers** into climbable **Rope**.

The mod adds no world generation, custom dimensions, or machines, and keeps vanilla progression intact.

## Requirements

Install Plant Fibers on **both** the client and the server when playing multiplayer.

| Requirement | 1.20.1 Edition (Forge) | 1.21.1 Edition (NeoForge) |
| --- | --- | --- |
| **Minecraft** | `1.20.1` (`[1.20.1,1.20.2)`) | `1.21.1` (`[1.21.1]`) |
| **Mod loader** | Forge `47+` (built against `47.3.0`) | NeoForge `21.1.265` or later `21.1.x` (`[21.1.265,21.2)`) |
| **Java** | Java 17 | Java 21 |
| **Mod version & file** | `1.2.3` (`plantfiber-1.2.3.jar`) | `1.2.3` (`plantfiber-1.2.3-neoforge-1.21.1.jar`) |
| **Required dependencies** | None beyond Minecraft and Forge | None beyond Minecraft and NeoForge |
| **Optional dependencies** | JEI or other recipe viewers (client) | JEI / EMI / recipe viewers (client) |
| **Installation side** | Client + Server (`plantfiber:gameplay_config` protocol `"1"` must match) | Client + Server (`displayTest="MATCH_VERSION"`, required `plantfiber:gameplay_config` payload) |

### Installing

1. Install **Minecraft Forge 47+** for `1.20.1`, or **NeoForge 21.1.265+** for `1.21.1`.
2. Download the matching `.jar` for your Minecraft version and loader from the [CurseForge project page](https://www.curseforge.com/minecraft/mc-mods/plant-fibers).
3. Place the `.jar` inside your `.minecraft/mods/` folder (and the server's `mods/` folder for multiplayer).
4. Launch the game. No additional data packs or world presets are required.

## Controls

Plant Fibers registers **zero custom keybindings** and adds no custom GUIs. Every interaction uses standard Minecraft controls:

| Action | Control | Notes |
| --- | --- | --- |
| **Gather Plant Fiber** | Break vegetation (left-click) | Drops alongside normal drops from `#plantfiber:vegetation` (25% default chance) |
| **Apply Grass Bandage / Grass Plaster** | Hold Right-Click (`Use Item`) | 1.2-second (24-tick) bow-draw animation; applies Regeneration and starts a cooldown |
| **Place / sleep in Grass Bed** | Right-Click (`Use Item/Block`) | Same controls and day/night rules as a vanilla bed |
| **Hang Rope below a block** | Right-Click (`Use Item/Block`) | Click any face of a sturdy anchor block to hang the first segment underneath it |
| **Tie Rope to a fence post** | Right-Click horizontal side of a fence | **Click 1** ties a Rope Knot around the post; **Click 2** starts the hanging Rope one block outward |
| **Extend Rope downward** | Right-Click any Rope segment or Rope Knot | Appends 1 Rope directly below the lowest connected segment in the column |
| **Climb Rope** | Move / Jump (`W` / `Space` / `Sneak`) | Works like vanilla ladders and vines via `#minecraft:climbable` |

## First 10 minutes

![Display of Plant Fiber armor set on stand, woven thatch blocks, cords, meshes, and early survival gear](/screenshots/docs/plant-fibers/plant-fiber-gear-and-thatch-blocks.webp "Early-game plant fiber cordage, woven armor, Grass Fiber Blocks, and survival gear.")

1. **Clear nearby vegetation for Plant Fiber.** Punch tall grass, short grass, ferns, flowers, vines, sugar cane, kelp, or dead bushes as you explore. Each eligible plant block has a **25%** chance to drop 1 **Plant Fiber** in addition to its normal drops (seeds, flowers, etc.). You do not need shears or any special tool.
2. **Make emergency healing items.** Gather **Kelp** bare-handed (or shear grass, ferns, or vines) and combine them shapelessly with **Plant Fiber** in your 2×2 inventory grid to make a **Grass Bandage** (`2 plants + 1 fiber`). Hold right-click for 1.2 seconds whenever you take fall or mob damage to get **Regeneration I** for 10 seconds (**2 hearts** total). Upgrade to a **Grass Plaster** (`3 plants + 2 fibers`, crafted in a 3×3 Crafting Table) for **Regeneration II** for 8 seconds (**3 hearts** total) when exploring caves.
3. **Craft early String without spiders.** Three **Plant Fibers** in a crafting grid make 1 vanilla **String**, letting you craft a **Bow** or **Fishing Rod** on day one without hunting spiders at night.
4. **Sleep through your first night on a Grass Bed.** Compress 27 fibers into 3 **Grass Fiber Blocks** (9 fibers each) and combine them above 3 wooden **Planks** in a crafting table to make a **Grass Bed**. Place it to sleep and set your respawn point.
5. **Suit up if iron is scarce.** If you harvest fiber heavily (or turn up drop rates in a pack), craft **Grass Armor** from **Grass Fiber Blocks** (24 blocks / 216 fibers for a full set). It gives the same **7 armor points** as Leather Armor at half the durability, and repairs with raw **Plant Fiber**.
6. **Make primitive Paper without sugar cane.** Once you have an iron **Water Bucket**, craft 3 **Plant Fibers** above the bucket to weave **Plant Mesh** (the empty bucket stays in your grid). Dry the mesh on a **Campfire** or in a **Furnace** for 10 seconds to get **Paper**.
7. **Craft and hang Rope for caving.** Combine 1 **Plant Fiber** + 1 **String** into **Reinforced Fibers**, then arrange 3 Reinforced Fibers vertically to craft 3 **Rope**. Hang Rope underneath any sturdy ledge—or tie it to a wooden fence post at the rim of a ravine—and right-click the Rope with more Rope in hand to extend a climbable shaft down into caves.

## Next steps

- [Fibers, healing, and grass gear](FIBER_AND_CRAFTING.md) — full recipe grids, all 43 vegetation sources, armor stats, and bed mechanics.
- [Rope and fence knots](ROPE_AND_KNOTS.md) — detailed fence-knot placement, support cascades, waterlogging, and plant replacement rules.
- [Configuration](CONFIGURATION.md) — tuning drop chances, healing timers, armor durability, and rope behavior in `config/plantfiber-common.toml`.
