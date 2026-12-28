# Pack authors

Everything Plant Fibers uses for fiber drops, plant tags, recipes, armor repair, and rope anchors can be customized through standard Minecraft datapacks and resource packs.

## Datapack layout and `pack_format`

Datapacks in `<world>/datapacks/<pack>` (or global pack loaders) override mod assets at matching paths and merge tags additively when `"replace": false`.

| Component | 1.20.1 (Forge) | 1.21.1 (NeoForge) |
| --- | --- | --- |
| **`pack.mcmeta` (`pack_format`)** | `15` (data & resource packs) | `48` (data packs) / `34` (resource packs) |
| **Recipes** | `data/plantfiber/recipes/*.json` | `data/plantfiber/recipe/*.json` |
| **Recipe unlocks** | `data/plantfiber/advancements/recipes/<category>/*.json` | `data/plantfiber/advancement/recipes/<category>/*.json` |
| **Block loot tables** | `data/plantfiber/loot_tables/blocks/*.json` | `data/plantfiber/loot_table/blocks/*.json` |
| **Block tags** | `data/<ns>/tags/blocks/*.json` | `data/<ns>/tags/block/*.json` |
| **Item tags** | `data/<ns>/tags/items/*.json` | `data/<ns>/tags/item/*.json` |
| **Global loot modifier list** | `data/forge/loot_modifiers/global_loot_modifiers.json` | `data/neoforge/loot_modifiers/global_loot_modifiers.json` |
| **Loot modifier definition** | `data/plantfiber/loot_modifiers/plant_fiber_from_vegetation.json` | `data/plantfiber/loot_modifiers/plant_fiber_from_vegetation.json` |
| **Recipe condition key** | `"conditions"` | `"neoforge:conditions"` |

### Sample `pack.mcmeta`

**1.20.1 Forge (`pack_format: 15`):**

```json
{
  "pack": {
    "description": "Plant Fibers pack overrides (1.20.1)",
    "pack_format": 15
  }
}
```

**1.21.1 NeoForge datapack (`pack_format: 48`):**

```json
{
  "pack": {
    "description": "Plant Fibers datapack overrides (1.21.1)",
    "pack_format": 48
  }
}
```

## Registry IDs quick reference

Every registry ID is identical across **1.20.1 Forge** and **1.21.1 NeoForge** (except `plantfiber:grass` in `minecraft:armor_material`, which is a registered armor material on 1.21.1 only):

| Registry | IDs |
| --- | --- |
| **Items (12)** | `plantfiber:plant_fiber`, `plantfiber:plant_mesh`, `plantfiber:reinforced_fibers`, `plantfiber:rope`, `plantfiber:grass_bandage`, `plantfiber:grass_plaster`, `plantfiber:grass_fiber_block`, `plantfiber:grass_bed`, `plantfiber:grass_helmet`, `plantfiber:grass_chestplate`, `plantfiber:grass_leggings`, `plantfiber:grass_boots` |
| **Blocks (3)** | `plantfiber:grass_fiber_block`, `plantfiber:grass_bed`, `plantfiber:rope` |
| **Block Entities (1)** | `plantfiber:grass_bed` |
| **Entities (1)** | `plantfiber:rope_knot` |
| **Creative Tab (1)** | `plantfiber:plantfiber` |
| **Global Loot Modifier (1)** | `plantfiber:plant_fiber_from_vegetation` |
| **Recipe/Data Condition (1)** | `plantfiber:config` |
| **Armor Material (1.21.1)** | `plantfiber:grass` |

## Tags reference

### Plant Fibers block and item tags

| Tag ID | Type | Default contents | Used for |
| --- | --- | --- | --- |
| `plantfiber:vegetation` | Block | 43 vanilla plants (`minecraft:grass` in 1.20.1; `minecraft:short_grass` in 1.21.1) | Which blocks can drop `plantfiber:plant_fiber`, and which plants Rope can overwrite when `ropeCanReplacePlants = true` |
| `plantfiber:rope_anchor_blocks` | Block | *(empty)* | Extra blocks that can support a hanging Rope directly beneath them even if their bottom face is not sturdy |
| `plantfiber:rope_fence_anchors` | Block | `#minecraft:fences` | Blocks that accept a side-tied `RopeKnotEntity` when `enableFenceRopeAnchors = true` |
| `plantfiber:rope_replaceable_blocks` | Block | `minecraft:cave_air` | Blocks that Rope placement/extension may always overwrite (bypasses normal block-entity restriction) |
| `plantfiber:bandage_plants` | Item | `grass`/`short_grass`, `tall_grass`, `fern`, `large_fern`, `vine`, `kelp` | Plant ingredient accepted by `grass_bandage` and `grass_plaster` |
| `plantfiber:fibers` | Item | `plantfiber:plant_fiber` | Accepted as raw fiber in String, Grass Fiber Block, Bandage, Plaster, Plant Mesh, Reinforced Fibers, and Grass Armor repair on both editions |
| `plantfiber:reinforced_fibers` | Item | `plantfiber:reinforced_fibers` | Accepted by the `rope` recipe on both editions |

### Vanilla and loader tags used by Plant Fibers

- `minecraft:climbable` (block): contains `plantfiber:rope`.
- `minecraft:mineable/hoe` (block): contains `plantfiber:grass_fiber_block`.
- `plantfiber:reinforced_fibers` recipe uses `#forge:string` on **1.20.1** and `#c:strings` on **1.21.1**.
- **1.21.1 only:** `minecraft:head_armor`, `minecraft:chest_armor`, `minecraft:leg_armor`, and `minecraft:foot_armor` include the four `plantfiber:grass_*` armor pieces (giving them 1.21 data-driven Protection, Unbreaking, Mending, and Curse eligibility), while `minecraft:trimmable_armor` explicitly removes all four pieces so Grass Armor stays untrimmable.

> [!WARNING]
> **Balance note for `#plantfiber:fibers`:** Never tag `plantfiber:plant_fiber` as `#forge:string`, `#c:strings`, `#minecraft:wool`, or `#plantfiber:reinforced_fibers`, and avoid adding cheap crops to `#plantfiber:fibers` unless you intend them to compress into Grass Fiber Blocks and decompress back into `plantfiber:plant_fiber` (`1 block → 9 plant_fiber`).

## Inline datapack examples

### 1. Add modded plants to `#plantfiber:vegetation` and `#plantfiber:bandage_plants`

Use `"replace": false` and optional object entries (`"required": false`) so your pack loads cleanly even if the third-party mod is absent.

File path:
- **1.20.1:** `data/plantfiber/tags/blocks/vegetation.json`
- **1.21.1:** `data/plantfiber/tags/block/vegetation.json`

```json
{
  "replace": false,
  "values": [
    { "id": "farmersdelight:wild_cabbages", "required": false },
    { "id": "biomesoplenty:clover", "required": false }
  ]
}
```

File path:
- **1.20.1:** `data/plantfiber/tags/items/bandage_plants.json`
- **1.21.1:** `data/plantfiber/tags/item/bandage_plants.json`

```json
{
  "replace": false,
  "values": [
    { "id": "farmersdelight:straw", "required": false }
  ]
}
```

### 2. Allow Rope to hang from leaves or replace multi-layer snow

*(Note: 1-layer `minecraft:snow` is already replaceable via vanilla `canBeReplaced()`; adding `"minecraft:snow"` to `#plantfiber:rope_replaceable_blocks` allows Rope to overwrite even stacked multi-layer snow.)*

File path (use `tags/blocks/` on 1.20.1, `tags/block/` on 1.21.1):
- `data/plantfiber/tags/block/rope_anchor_blocks.json`

```json
{
  "replace": false,
  "values": [
    "#minecraft:leaves"
  ]
}
```

- `data/plantfiber/tags/block/rope_replaceable_blocks.json`

```json
{
  "replace": false,
  "values": [
    "minecraft:snow"
  ]
}
```

### 3. Config-gated recipes and advancements (`plantfiber:config`)

Plant Fibers provides a custom data-load condition (`plantfiber:config`) used on both conditional recipes and their recipe-book unlock advancements (`conditions` on 1.20.1 Forge; `neoforge:conditions` on 1.21.1 NeoForge), supporting exactly three boolean config flags:

- `enableRope`
- `enableReinforcedFibers`
- `enablePlantMeshPaperRecipe`

The condition evaluates against a frozen `recipeLoad()` snapshot captured at `AddReloadListenerEvent` (`HIGHEST` priority), so changes to those three flags take effect on the next `/reload` or server restart.

> [!NOTE]
> Any other `"flag"` string fails JSON decoding/parsing with an error (`Unknown plantfiber:config flag '...'; accepted flags: enableRope, enableReinforcedFibers, enablePlantMeshPaperRecipe`).

**1.20.1 Forge example (`data/plantfiber/recipes/rope.json`):**

```json
{
  "conditions": [
    { "type": "plantfiber:config", "flag": "enableRope" }
  ],
  "type": "minecraft:crafting_shaped",
  "category": "misc",
  "pattern": [
    "R",
    "R",
    "R"
  ],
  "key": {
    "R": { "tag": "plantfiber:reinforced_fibers" }
  },
  "result": {
    "item": "plantfiber:rope",
    "count": 3
  }
}
```

**1.21.1 NeoForge example (`data/plantfiber/recipe/rope.json`):**

```json
{
  "neoforge:conditions": [
    {
      "type": "plantfiber:config",
      "flag": "enableRope"
    }
  ],
  "type": "minecraft:crafting_shaped",
  "category": "misc",
  "key": {
    "R": {
      "tag": "plantfiber:reinforced_fibers"
    }
  },
  "pattern": [
    "R",
    "R",
    "R"
  ],
  "result": {
    "count": 3,
    "id": "plantfiber:rope"
  }
}
```

### 4. Global loot modifier (`plant_fiber_from_vegetation`)

The mod's global loot modifier file contains an empty `conditions` array because all block-tag, chance, and config checks run inside `PlantFiberLootModifier#doApply`:

- **1.20.1 list:** `data/forge/loot_modifiers/global_loot_modifiers.json`
- **1.21.1 list:** `data/neoforge/loot_modifiers/global_loot_modifiers.json`

```json
{
  "replace": false,
  "entries": [
    "plantfiber:plant_fiber_from_vegetation"
  ]
}
```

To gate Plant Fiber drops on a tool, biome, or loot condition (or disable them via datapack instead of `plantfiber-common.toml`), override `data/plantfiber/loot_modifiers/plant_fiber_from_vegetation.json` with vanilla loot conditions:

```json
{
  "type": "plantfiber:plant_fiber_from_vegetation",
  "conditions": [
    {
      "condition": "minecraft:match_tool",
      "predicate": {
        "tag": "minecraft:hoes"
      }
    }
  ]
}
```

*(Note: in 1.21.1 `match_tool` predicates, use `"items": "#minecraft:hoes"` instead of `"tag"`.)*

### 5. Customizing Grass Armor durability on 1.21.1

On **1.21.1 NeoForge**, each Grass Armor item carries `minecraft:max_damage` as its unscaled baseline (`55`, `80`, `75`, `65`). `GrassArmorItem#getMaxDamage` multiplies whatever `minecraft:max_damage` component sits on that `ItemStack` by `grassArmorDurabilityMultiplier` (`max(1, floor(baseline × multiplier))`). Custom loot tables, commands, or KubeJS/datapack recipes that override the `minecraft:max_damage` component will scale smoothly with the server config rather than being overwritten.

## Resource packs

All client assets (19 textures total and 17 localization keys) live under `assets/plantfiber/`:

| Asset type | Paths | Specs / notes |
| --- | --- | --- |
| **Localization** | `assets/plantfiber/lang/en_us.json` | 13 item/block/entity keys (`12` items/blocks + `entity.plantfiber.rope_knot`), `itemGroup.plantfiber`, `tooltip.plantfiber.regen`, `tooltip.plantfiber.cooldown`, and `tooltip.plantfiber.disabled` |
| **Item textures** | `assets/plantfiber/textures/item/*.png` | 16×16 (`plant_fiber`, `plant_mesh`, `reinforced_fibers`, `grass_bandage`, `grass_plaster`, `grass_helmet`, `grass_chestplate`, `grass_leggings`, `grass_boots`, `rope`) |
| **Block textures** | `assets/plantfiber/textures/block/*.png` | 16×16 (`grass_bed_mat`, `grass_bed_pillow`, `grass_blade`, `grass_block_side`, `grass_block_top`, `rope`) |
| **Armor layers** | `assets/plantfiber/textures/models/armor/grass_layer_1.png`, `grass_layer_2.png` | 64×32 vanilla armor atlas layout |
| **Rope knot texture** | `assets/plantfiber/textures/entity/rope_knot.png` | 32×32 entity atlas used by `RopeKnotModel` |
| **Blockstates & models** | `assets/plantfiber/blockstates/*.json`, `models/block/*.json`, `models/item/*.json` | `grass_bed` uses `grass_bed_head` / `grass_bed_foot` JSON models with `minecraft:cutout`; `rope` uses `rope` and `rope_fence_anchored` |

## Adding to existing worlds, upgrading, and removing

- **Adding mid-playthrough:** Safe. Plant Fibers adds no world generation, ores, or structures; existing chunks already contain vanilla vegetation that drops Plant Fiber immediately.
- **Updating within a Minecraft version:** Safe. No registry IDs, blockstate properties, or knot NBT tags (`TileX`, `TileY`, `TileZ`, `ExitDir`) changed across `1.0.x`–`1.2.3`.
- **Removing the mod:** Back up your world first. Any placed `plantfiber:grass_fiber_block`, `plantfiber:grass_bed`, `plantfiber:rope`, `plantfiber:rope_knot` entities, and inventory items from `plantfiber:*` will vanish when Minecraft loads the save without the mod. If a player's respawn point was set on a Grass Bed, Minecraft will fall back to world spawn on death.
