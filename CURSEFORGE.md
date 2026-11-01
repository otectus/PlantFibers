# Plant Fiber + Grass Tier

**Plant Fiber + Grass Tier** is a lightweight survival utility mod for **Minecraft 1.21.1 (NeoForge)** and **Minecraft 1.20.1 (Forge)**. It enriches the early game with plant-based crafting: harvest fiber from vegetation, patch yourself up with grass bandages, work your way up a primitive material chain into paper and rope, and sleep on a custom grass bed — all without overhauling vanilla. Everything is tag-driven, data-pack friendly, and toggleable in config.

## Features

### 🌿 Plant Fiber
Breaking grass and other vegetation has a chance (default **25%**) to drop **Plant Fiber**. The source list is the `plantfiber:vegetation` block tag, so modpacks and data packs can add or remove plants freely. Fiber is the backbone of every recipe in the mod.

### ❤️ Healing Consumables
- **Grass Bandage** — hold right-click briefly to apply **Regeneration I** for 6 seconds, with a 6-second cooldown.
- **Grass Plaster** — a stronger patch granting **Regeneration II** for 8 seconds, with a 10-second cooldown.

Both items show their regeneration level, duration, and cooldown in the tooltip, and every value is configurable.

### 🧱 Grass Fiber Block
A decorative, flammable building block crafted from 9 Plant Fibers. Mineable with a hoe and fully reversible — break one block back down into **9 Plant Fiber**.

### 🛏️ Grass Bed
A custom **3D grass-mound bed** built from JSON block models (no vanilla bed renderer). It features a scattered horizontal grass overlay, a raised pillow hump on the head, and a dedicated hand-held item model. Sleeps and sets your spawn just like a vanilla bed — and, like one, explodes where beds don't work.

### 🛡️ Grass Armor
A full grass-tier armor set (helmet, chestplate, leggings, boots) — leather-level protection (7 armor points for the set) at half of leather's durability by default, repairable with Plant Fiber and enchantable like other armor. Disposable starter gear that gets you moving toward iron. Toggleable in config.

### 🧵 Material Progression
- **Plant Mesh** — press Plant Fibers around a **Water Bucket** (`PPP` / ` W `) into a woven sheet; the bucket is returned. Plant Mesh dries into vanilla **Paper** via furnace smelting or campfire cooking.
- **Reinforced Fibers** — combine **Plant Fiber + String** into a sturdier cord, the ingredient for Rope.

### 🪢 Rope
A climbable, self-supporting hanging Rope crafted vertically from **3 Reinforced Fibers** (yields 3 Rope):
- **Climbable** like a ladder or vine (via `#minecraft:climbable`) — no solid block needed behind each segment.
- **Extend downward** by right-clicking an existing Rope with Rope in hand; the column grows to the bottom of the connected chain.
- **Tie it to a fence** — side-click any block in `#minecraft:fences` to wrap a **rope knot** around the post (costs 1 Rope); side-click again, or use Rope on the knot, to start the Rope one block outward (1 more Rope) and then extend it downward.
- **Support cascade** — Rope must hang from a valid anchor or connected Rope; lose support and the unsupported Rope below breaks, cascading downward.
- Optional **waterlogging** (it keeps the water it was placed in), flammable, destroyed by pistons, and drops itself. Rope never goes into lava.

## Configuration

Every feature can be tuned or disabled in the mod's common config (`config/plantfiber-common.toml`):

- **drops** — enable Plant Fiber drops; set the per-block drop chance (default `0.25`).
- **bandage** — enable; regeneration duration, amplifier, and cooldown.
- **plaster** — enable; regeneration duration, amplifier, and cooldown.
- **grass** — enable the Grass Bed; enable Grass Armor; armor durability multiplier vs. leather (default `0.5`).
- **crafting** — enable the Plant Mesh → Paper recipes; enable Reinforced Fibers crafting.
- **rope** — enable Rope; allow fence ties; break unsupported Rope; whether broken Rope drops; allow waterlogging; allow Rope to replace plants when extending.

On the **NeoForge** edition the server's settings apply to every player on it, including armor durability and tooltips, and a saved config change reaches connected players immediately. The crafting toggles control which recipes exist and apply after `/reload` or a restart. Disabled items stay in the creative inventory and say they are disabled in their tooltip.

## Compatibility

- **Tag-driven** — vegetation sources (`plantfiber:vegetation`), fence anchors (`#minecraft:fences`), and climbing (`#minecraft:climbable`) are all tags you can extend from a data pack. Add items to `plantfiber:fibers` to use them as fiber in recipes and armor repair.
- **Plays nice with other mods** — fiber drops use a global loot modifier with `replace: false`, so it stacks alongside other mods' loot modifiers instead of overriding loot tables.
- **Server-safe** — all rendering code is client-only; the mod runs cleanly on dedicated servers.
- **Update-safe** — registry IDs, recipes, tags, loot tables and the config file keep the same names in both editions.

## Requirements

| | NeoForge edition | Forge edition |
|---|---|---|
| Minecraft | **1.21.1** | **1.20.1** |
| Loader | **NeoForge 21.1.265** or a later 21.1.x | **Forge 47+** |
| Java | 21 | 17 |
| File | `plantfiber-1.2.2-neoforge-1.21.1.jar` | `plantfiber-1.2.1.jar` |

Install the mod on both the client and the server.

## Installation

1. Install [NeoForge](https://neoforged.net/) for 1.21.1, or [Minecraft Forge](https://files.minecraftforge.net/) for 1.20.1.
2. Get the matching file through the **CurseForge app**, or download the `.jar` from the Files tab.
3. Place the `.jar` in your `.minecraft/mods/` folder (and the server's `mods/` folder).
4. Launch the game.

## License

All Rights Reserved.
