# Fibers, healing, and grass gear

Every progression chain in Plant Fibers starts with raw **Plant Fiber** and expands into vanilla String, storage blocks, paper, healing consumables, a custom bed, and starter armor.

## Gathering Plant Fiber

Breaking any block in the `plantfiber:vegetation` block tag triggers a global loot modifier (`plantfiber:plant_fiber_from_vegetation`) that rolls once to append **1 Plant Fiber** (`plantfiber:plant_fiber`) to the block's normal drops:

- **Default chance:** `25%` (`plantFiberDropChance = 0.25`) per block break.
- **Additive drops:** Vanilla seeds, flowers, kelp, sugar cane, and other mod drops still roll normally.
- **No tool bonuses:** Fortune, Silk Touch, shears, and plant growth stage do not change the roll.
- **Breaking multi-block plants:** Upper halves (`DoublePlantBlock.HALF == UPPER`) of two-block plants (`tall_grass`, `large_fern`, `sunflower`, `lilac`, `rose_bush`, `peony`, `pitcher_plant`, `tall_seagrass`, and `small_dripleaf`) are skipped so breaking a two-block plant rolls for Plant Fiber at most once per plant instead of twice. Stacked column plants without `DoublePlantBlock.HALF` (`sugar_cane`, `cactus`, `kelp`/`kelp_plant`, `cave_vines`/`cave_vines_plant`, and `big_dripleaf`/`big_dripleaf_stem`) roll once per broken block.

### Default vegetation sources (43 vanilla blocks)

| Category | Blocks |
| --- | --- |
| **Grasses & ferns** | `minecraft:grass` (**1.20.1**) / `minecraft:short_grass` (**1.21.1**), `tall_grass`, `fern`, `large_fern` |
| **Small flowers** | `dandelion`, `poppy`, `blue_orchid`, `allium`, `azure_bluet`, `red_tulip`, `orange_tulip`, `white_tulip`, `pink_tulip`, `oxeye_daisy`, `cornflower`, `lily_of_the_valley`, `wither_rose`, `torchflower` |
| **Tall flowers & petals** | `sunflower`, `lilac`, `rose_bush`, `peony`, `pitcher_plant`, `pink_petals` |
| **Vines, roots & cave flora** | `vine`, `glow_lichen`, `cave_vines`, `cave_vines_plant`, `spore_blossom`, `hanging_roots`, `moss_carpet` |
| **Dry & shore plants** | `dead_bush`, `sweet_berry_bush`, `cactus`, `sugar_cane`, `lily_pad`, `small_dripleaf`, `big_dripleaf`, `big_dripleaf_stem` |
| **Aquatic plants** | `seagrass`, `tall_seagrass`, `kelp`, `kelp_plant` |

> [!NOTE]
> In Minecraft 1.20.3, vanilla renamed `minecraft:grass` to `minecraft:short_grass`. Both editions ship the matching ID for their Minecraft version.

## Material progression and storage

All crafting recipes use standard crafting tables, your 2×2 inventory grid (where size fits), furnaces, or campfires. Every recipe unlocks in the vanilla recipe book when you first pick up an ingredient (and works in the **1.21.1** vanilla **Crafter**).

| Item | Registry ID | Output | Config gate |
| --- | --- | --- | --- |
| **Plant Fiber** | `plantfiber:plant_fiber` | Dropped from vegetation or unpacked from fiber blocks (`9×`) | `enablePlantFiberDrops` (drops only) |
| **String** (vanilla) | `minecraft:string` | `1×` from `3×` fiber | Always enabled |
| **Grass Fiber Block** | `plantfiber:grass_fiber_block` | `1×` from `9×` fiber (reversible `1 → 9`) | Always enabled |
| **Plant Mesh** | `plantfiber:plant_mesh` | `1×` from `3×` fiber + Water Bucket | Always enabled |
| **Paper** (vanilla) | `minecraft:paper` | `1×` from smelting/campfire-cooking Plant Mesh | `enablePlantMeshPaperRecipe` |
| **Reinforced Fibers** | `plantfiber:reinforced_fibers` | `1×` from `1×` fiber + `1×` string | `enableReinforcedFibers` |

> [!TIP]
> **Ingredient tags:** On both editions, raw-fiber inputs accept `#plantfiber:fibers` and Rope accepts `#plantfiber:reinforced_fibers`. Reinforced Fibers accepts `#forge:string` on **1.20.1 Forge** and `#c:strings` on **1.21.1 NeoForge** (while all outputs remain the canonical `plantfiber:*` items).

### String from Plant Fiber

Shapeless (fits in the 2×2 inventory grid):

- **Inputs:** `3×` Plant Fiber (`#plantfiber:fibers`)
- **Output:** `1×` String (`minecraft:string`)

### Grass Fiber Block (compression & building)

Shaped 3×3 (`grass_fiber_block`) and shapeless decompression (`plant_fiber_from_grass_fiber_block`):

```text
 P  P  P      P = Plant Fiber (#plantfiber:fibers)
 P  P  P      Result: 1 Grass Fiber Block
 P  P  P
```

Decompressing `1×` Grass Fiber Block anywhere in a crafting grid returns `9×` `plantfiber:plant_fiber`.

- **Properties:** Hardness `0.6`, grass step/break sounds, fastest to mine with a **Hoe** (`#minecraft:mineable/hoe`).
- **Fire behavior:** Flammable (`flammability = 60`, `fireSpreadSpeed = 30`, ignited by lava).

### Plant Mesh and Paper

Press `3×` Plant Fibers over a Water Bucket in a crafting grid (`plant_mesh`):

```text
 P  P  P      P = Plant Fiber (#plantfiber:fibers)
 .  W  .      W = Water Bucket (returned empty)
              Result: 1 Plant Mesh
```

- **Water Bucket return:** Uses vanilla's crafting-remainder system, leaving the empty bucket in the grid (or ejecting it from a 1.21.1 Crafter).
- **Drying to Paper:** Cook **1 Plant Mesh** in either a **Furnace** (`paper_from_plant_mesh`) or on a **Campfire** (`paper_from_plant_mesh_campfire`) for **200 ticks (10 seconds)** to produce **1 Paper** (`0.1` XP in furnace cooking). Both cooking recipes are gated by `enablePlantMeshPaperRecipe`.

### Reinforced Fibers

Shapeless (`reinforced_fibers`, gated by `enableReinforcedFibers`):

- **Inputs:** `1×` Plant Fiber (`#plantfiber:fibers`) + `1×` String (`#forge:string` in 1.20.1 / `#c:strings` in 1.21.1)
- **Output:** `1×` Reinforced Fibers

Three Reinforced Fibers arranged in a vertical column craft **3 Rope** — see [Rope and fence knots](ROPE_AND_KNOTS.md).

## Healing consumables

Both healing items share the `#plantfiber:bandage_plants` ingredient tag, which contains 6 vanilla items by default:

- `minecraft:grass` (**1.20.1**) / `minecraft:short_grass` (**1.21.1**)
- `minecraft:tall_grass`
- `minecraft:fern`
- `minecraft:large_fern`
- `minecraft:vine`
- `minecraft:kelp`

> [!TIP]
> **Early-game plant gathering:** **Kelp** is the only default `#plantfiber:bandage_plants` item that drops when broken bare-handed—grass, ferns, and vines require **Shears** to collect as items. **Grass Bandage** (3 ingredients) fits in your 2×2 inventory grid, while **Grass Plaster** (5 ingredients) requires a 3×3 Crafting Table.

### Recipes and default stats

| Item | ID | Shapeless Recipe | Use Time | Default Effect | Default Cooldown | Config Gate |
| --- | --- | --- | --- | --- | --- | --- |
| **Grass Bandage** | `plantfiber:grass_bandage` | `2×` `#plantfiber:bandage_plants` + `1×` fiber | 24 ticks (1.2s) | **Regeneration I** (`amp 0`) for 200 ticks (`10.0s`, heals **4 HP / 2 hearts**) | 120 ticks (`6.0s`) | `enableBandage` |
| **Grass Plaster** | `plantfiber:grass_plaster` | `3×` `#plantfiber:bandage_plants` + `2×` fiber | 24 ticks (1.2s) | **Regeneration II** (`amp 1`) for 160 ticks (`8.0s`, heals **6 HP / 3 hearts**) | 200 ticks (`10.0s`) | `enablePlaster` |

### Behavior and tooltips

- Hold right-click for `1.2` seconds (bow-draw animation) to finish applying the bandage or plaster. One item is consumed in Survival and increments the item's vanilla `Stats.ITEM_USED` counter; Creative mode keeps the item.
- Cooldowns are **per item** (applying a Grass Bandage does not put Grass Plaster on cooldown, and vice versa), and vanilla effect merging applies so a weaker Regeneration effect never overwrites a stronger active one.
- Tooltips dynamically reflect the active config values:
  - `Regeneration <level> for <seconds>s` in blue (e.g., `Regeneration 1 for 10.0s`, shown when duration > 0)
  - `Cooldown: <seconds>s` in gray (e.g., `Cooldown: 6.0s`, shown when cooldown > 0)
  - Disabled items display `"Disabled by the current Plant Fiber configuration"` in red and re-check the config right as the 24-tick use finishes.
- The server's synced config governs healing duration, amplifier, cooldown, and whether the item is enabled.

## Grass Bed

A custom two-block **Grass Bed** (`plantfiber:grass_bed`) built with 3D JSON models (`minecraft:cutout`) showing a pressed-grass base, woven mat, twine straps, straw pillow, and scattered grass blades.

### Crafting

```text
 G  G  G      G = Grass Fiber Block
 P  P  P      P = Any #minecraft:planks
              Result: 1 Grass Bed (27 raw fibers total)
```

### Sleeping, respawning, and breaking rules

- **Sleeping & spawn point:** Right-click to sleep at night or during thunderstorms and set your respawn point, obeying vanilla sleep rules and events.
- **Dimensions without beds:** Using a Grass Bed in the Nether, the End, or any custom dimension where `bedWorks()` is `false` destroys both halves without dropping an item and triggers a `5.0`-power fiery explosion (matching vanilla beds).
- **Safe stand-up check (`GrassBedRespawn`):** Respawning uses vanilla's `BedBlock.findStandUpPosition` candidate order around the bed's head, wrapped with a **fire and lava veto** and a **world-border check**. If one side is burning or filled with lava, the respawn check skips that cell to pick a later safe spot instead of spawning you in fire.
- **Occupancy recovery:** Both halves store `occupied` state cleanly; if one half ever drifts out of sync (e.g., after an interrupted sleep or crash), using the bed repairs the state based on whether a sleeper is actually present.
- **Breaking drops:** The head half owns the loot table. Breaking either the head or the foot in Survival drops **1 Grass Bed** (and breaks the partner half); Creative mode breaks both halves with **0 drops**.
- **Config toggle (`enableGrassBed = false`):** Prevents placing a new Grass Bed or sleeping in one, **without** breaking existing respawn points at already-valid beds so players are never stranded.
- **Block properties:** Hardness `0.2`, grass step/break sounds, 6-pixel-high outline (`0..6` of 16), non-flammable, non-pathfindable, backed by the `plantfiber:grass_bed` block entity for sleep/respawn compatibility.
- **Two-part placement protection:** Both halves require valid bounds, world border, and build permission (`canPlaceHeadAt` places both halves atomically in `ConfigurableBedItem#placeBlock` so a denied head half never consumes the item or leaves an orphan foot).

## Grass Armor

A full starter set of grass-tier armor (`grass_helmet`, `grass_chestplate`, `grass_leggings`, `grass_boots`) that provides leather-equivalent protection without needing cows.

![Early-game thatched shelter built from woven grass blocks beside a campfire, Grass Armor stand, and rope post](/screenshots/docs/plant-fibers/thatch-shelter-and-grass-armor.webp "Build with Grass Fiber Blocks, craft a starter camp, and equip Grass Armor from gathered plant fibers.")

### Recipes (24 Grass Fiber Blocks = 216 raw fibers)

| Piece | ID | Pattern (`G = Grass Fiber Block`) | Fiber Blocks | Raw Fibers |
| --- | --- | --- | --- | --- |
| **Grass Helmet** | `plantfiber:grass_helmet` | `GGG` / `G G` | 5 | 45 |
| **Grass Chestplate** | `plantfiber:grass_chestplate` | `G G` / `GGG` / `GGG` | 8 | 72 |
| **Grass Leggings** | `plantfiber:grass_leggings` | `GGG` / `G G` / `G G` | 7 | 63 |
| **Grass Boots** | `plantfiber:grass_boots` | `G G` / `G G` | 4 | 36 |
| **Full Set** | — | — | **24** | **216** |

### Stats vs. Vanilla Leather

| Piece | Defense | Base Durability (Leather) | Default Durability (`0.5×`) | Min (`0.1×`) | Max (`1.0×`) |
| --- | --- | --- | --- | --- | --- |
| **Grass Helmet** | 1 | 55 | **27** | 5 | 55 |
| **Grass Chestplate** | 3 | 80 | **40** | 8 | 80 |
| **Grass Leggings** | 2 | 75 | **37** | 7 | 75 |
| **Grass Boots** | 1 | 65 | **32** | 6 | 65 |
| **Set Total / Properties** | **7** | Enchantability: **15**, Toughness: **0**, Knockback Res: **0** | Equip sound: Leather | Repair: **Plant Fiber** (`#plantfiber:fibers`) | Untrimmable, Undyeable |

### Dynamic durability and equip rules

- **Non-destructive scaling:** Each armor piece keeps leather's constant baseline (`55 / 80 / 75 / 65`) and applies `grassArmorDurabilityMultiplier` (`max(1, floor(baseline × multiplier))`) whenever durability is read. Raising or lowering the multiplier preserves existing stored damage, enchantments, and anvil repair data; only the durability bar display is clamped if a lowered maximum falls below existing damage (and the piece breaks on its next hit).
- **Multiplayer sync:** Both Forge (`1.20.1`) and NeoForge (`1.21.1`) synchronize the server's durability multiplier to connected clients so item bars and tooltips match what the server enforces.
- **Disabling (`enableGrassArmor = false`):** Blocks right-click equipping, inventory slot equipping, shift-clicking, and dispenser equipping. Already-worn armor is **never** confiscated from players (direct armor-stand interaction and mob item pickup do not consult these player-equip hooks).
- **Enchantments & trims:** Supports Protection, Unbreaking, Mending, slot-specific armor enchantments, and curses (on 1.21.1 via `minecraft:head_armor`, `chest_armor`, `leg_armor`, `foot_armor`). Explicitly excluded from `minecraft:trimmable_armor` on 1.21.1 and has no dye layer on either edition.
