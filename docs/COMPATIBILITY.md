# Compatibility and editions

Plant Fibers is built to drop cleanly into vanilla+ and hardcore survival modpacks on both **Minecraft 1.20.1 (Forge)** and **Minecraft 1.21.1 (NeoForge)**.

## Multiplayer and side requirements

- **Both sides required:** Plant Fibers adds blocks, items, block entities, and the `plantfiber:rope_knot` entity, so it must be installed on **both the client and the server** at the same version.
- **Protocol checks:**
  - **1.20.1 Forge:** Registers `plantfiber:gameplay_config` (protocol `"1"`, play-phase `SimpleChannel`) carrying all 21 settings on login and config reload. Clients without a matching protocol cannot join.
  - **1.21.1 NeoForge:** Declares `displayTest="MATCH_VERSION"` in `neoforge.mods.toml` and registers `plantfiber:gameplay_config` (protocol `"1"`, required `commonToClient` payload) in login's configuration phase and on config reload. Clients without the mod are rejected cleanly during login.
- **Dedicated server safety:** All rendering classes (`ClientSetup`, `RopeKnotModel`, `RopeKnotRenderer`, and client disconnect handlers) are isolated behind `Dist.CLIENT` checks and never load on dedicated servers.

## Modpack and mod interactions

### Loot modifiers (additive)

Plant Fiber drops are added through a global loot modifier (`plantfiber:plant_fiber_from_vegetation`) registered with `"replace": false`:

- **No loot table overrides:** Vanilla and modded grass/flower/crop loot tables remain completely untouched.
- **Works with modded vegetation:** Any modded block added to the `#plantfiber:vegetation` block tag automatically gains the configured fiber drop chance without touching Java code.

### Protection mods, spawn protection, and Adventure mode

- **Unified authorization (`RopePlacement.isAuthorized`):** Both placing Rope with the item and extending Rope by clicking a fence knot resolve the actual destination cell and supporting face first, then check Spectator mode, world bounds, loaded chunks, world border, server spawn protection (`ServerLevel#mayInteract`), and Adventure mode `CanPlaceOn` / `can_place_on` (`Player#mayUseItemAt`).
- **Transactional placement & rollback:**
  - **Rope:** Both direct item placement and knot-routed placement travel through Forge/NeoForge's `ItemStack#useOn` block-capture transaction. If a claims/protection mod cancels `EntityPlaceEvent`, the block is rolled back, no Rope is consumed, and no placement sound plays. Knot entity insertion similarly checks `level.addFreshEntity(...)` before consuming Rope or playing sound.
  - **Grass Bed:** Both editions check `canPlaceHeadAt` (bounds, loaded, border, spawn protection, replaceability) and place both halves atomically in `ConfigurableBedItem#placeBlock` with foot rollback if head placement fails; both halves skip neighbor shape updates during placement so cancelled-event rollback never triggers false half-breaks.
- **Block entities protected:** Rope never replaces blocks with a block entity (chests, modded planters, pedestals, etc.) unless a pack explicitly adds that block to `#plantfiber:rope_replaceable_blocks`.

### Tag-driven integration

| Integration point | Tag / convention | Notes |
| --- | --- | --- |
| **Fiber-dropping plants** | `#plantfiber:vegetation` (block) | 43 vanilla plants by default; extend via datapack for Biomes O' Plenty, Oh The Biomes We've Gone, Farmer's Delight, etc. |
| **Bandage & plaster plants** | `#plantfiber:bandage_plants` (item) | 6 vanilla plant items by default |
| **Cross-mod raw fibers** | `#plantfiber:fibers` (item) | Used by recipes and armor repair on both editions |
| **Cross-mod cords** | `#plantfiber:reinforced_fibers`, `#forge:string` / `#c:strings` | `#plantfiber:reinforced_fibers` is used by `rope` on both editions; string uses `#forge:string` on `1.20.1` and `#c:strings` on `1.21.1` |
| **Modded fences & walls** | `#plantfiber:rope_fence_anchors` (block) | Defaults to `#minecraft:fences`, so modded fences work automatically |
| **Extra overhead anchors** | `#plantfiber:rope_anchor_blocks` (block) | Empty by default; add non-sturdy blocks (leaves, slabs, custom beams) that should hold hanging Rope |
| **Climbing & hoe speed** | `#minecraft:climbable`, `#minecraft:mineable/hoe` | Rope is climbable; Grass Fiber Block mines fast with any Hoe |

## 1.20.1 Forge vs. 1.21.1 NeoForge differences

As of **`1.2.3`**, both editions share **full gameplay, config-sync, tag/recipe, and bugfix parity**: the same mod ID (`plantfiber`), all registry IDs, blockstate properties (`facing`, `part`, `occupied`, `waterlogged`, `fence_anchored`), knot NBT format (`TileX`/`TileY`/`TileZ` + `ExitDir`), recipes, 15 recipe-book unlocks, healing and durability rules, rope/knot/bed protections, and all 21 keys in `config/plantfiber-common.toml`. Remaining differences are platform/Minecraft-version conventions only:

| Area | 1.20.1 Forge (`1.2.3`) | 1.21.1 NeoForge (`1.2.3`) |
| --- | --- | --- |
| **Loader & Java** | Forge `47+` (`[47,)`, built against `47.3.0`), Java 17 | NeoForge `21.1.265+` (`[21.1.265,21.2)`), Java 21 |
| **Config synchronization delivery** | Syncs all 21 settings (`plantfiber:gameplay_config`, protocol `"1"`) via Forge `SimpleChannel` on player login and config reload. | Syncs all 21 settings (`plantfiber:gameplay_config`, protocol `"1"`) via NeoForge configuration task during login and on config reload. |
| **Recipe & repair tags** | Recipes and armor repair use `#plantfiber:fibers`, `#plantfiber:reinforced_fibers`, and `#forge:string`. | Recipes and armor repair use `#plantfiber:fibers`, `#plantfiber:reinforced_fibers`, and `#c:strings` (generated via datagen). |
| **Grass ID rename** | Uses `minecraft:grass` in `vegetation` and `bandage_plants`. | Uses `minecraft:short_grass` (vanilla 1.20.3+ rename) in `vegetation` and `bandage_plants`. |
| **Datapack folders & schema** | Plural directories (`recipes/`, `loot_tables/`, `tags/blocks/`, `tags/items/`, `advancements/recipes/`); `conditions` + `data/forge/loot_modifiers/`. | Singular directories (`recipe/`, `loot_table/`, `tags/block/`, `tags/item/`, `advancement/recipes/`); `neoforge:conditions` + `data/neoforge/loot_modifiers/`. |
| **Enchantments, trims & Crafter** | Uses Forge `ArmorItem` checks (`GRASS` material). | Uses registered `plantfiber:grass` `ArmorMaterial`, joins `minecraft:head_armor` / `chest_armor` / `leg_armor` / `foot_armor` for 1.21 data-driven enchanting, removes itself from `minecraft:trimmable_armor`, and supports the 1.21 Crafter. |
| **Armor damage storage** | Stores damage in item NBT `Damage` without max-damage clamping. | Overrides `getDamage`/`setDamage` on `DataComponents.DAMAGE` to avoid NeoForge clamping on repair after lowering the multiplier. |
| **Grass Bed respawn & Rope Knot base class** | Uses Forge `IForgeBlock#getRespawnPosition` (`Optional<Vec3>`); `RopeKnotEntity` extends `HangingEntity` (same `TileX`/`TileY`/`TileZ` + `ExitDir` NBT). | Uses NeoForge `IBlockExtension#getRespawnPosition` (`Optional<ServerPlayer.RespawnPosAngle>` facing bed head); `RopeKnotEntity` extends `BlockAttachedEntity` (same NBT). |
| **Shared `1.2.3` gameplay & fixes** | Full parity: 2-heart bandages (`200` ticks), double-plant single-roll drops, creative tab + disabled tooltips, dispenser equip gate, strict fluid/plant/block-entity rope safety, shared `RopeBlock#isSupported`, structure rotation/mirroring, aligned knot hitbox & `PASS` on blocked knot, leak-free sound markers, atomic bed placement, drop-free Nether/End explosions, real-sleeper occupancy, and strict `plantfiber:config` flag errors. | Same across all 21 settings, recipes, unlocks, blocks, items, and entities. |

> [!WARNING]
> **Cross-version world migration:** Moving an existing `1.20.1` Forge world directly to `1.21.1` NeoForge is not officially tested and involves vanilla 1.20.1→1.21.1 item/component upgrades (including `minecraft:grass` → `minecraft:short_grass` and armor durability components). Always test on a **world backup** first.
