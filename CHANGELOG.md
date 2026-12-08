# Changelog

## [1.2.3] - 2026-12-08

### Balance & Shared Fixes
- **Grass Bandage heals 2 hearts:** Increased default `bandageRegenDurationTicks` in `GameplayConfigSnapshot.DEFAULTS` from `120` to `200` ticks (10.0s of Regeneration I = 4 HP / 2 hearts)
- **Rope Knot hitbox & interaction:** Aligned `RopeKnotEntity` bounding box vertically with the rendered top-of-post collar (`[y + 0.4375, y + 1.0]`), checked `RopePlacement.resolve` on the client so blocked knot extensions return `PASS` instead of `SUCCESS`, respected `unsupportedRopeDropsItems` in `move`/`push`, and played `SoundType.VINE` break sounds in `dropItem`
- **Double-plant loot fix:** `PlantFiberLootModifier#shouldAddFiber` now skips the upper half of `DoublePlantBlock`s so tall grass, ferns, tall flowers, and tall seagrass roll once per plant instead of twice
- **Healing stat tracking:** `HealingConsumableItem#finishUsingItem` now awards `Stats.ITEM_USED`

### Parity & Docs
- Updated Forge 1.20.1 (`main`) to `1.2.3` with full feature, config-sync, tag/recipe, advancement-unlock, and bugfix parity across both editions
- Unified player/pack-author documentation (`docs/`), `CURSEFORGE.md`, `Plant_Fibers_Description.txt`, and project icons across both branches
- Expanded unit tests and GameTests (53 GameTests) covering 2-heart bandage healing, double-plant single-roll drops, dispenser armor gating, and knot bounding-box alignment

## [1.2.2] - 2026-11-01 — NeoForge 1.21.1 edition

First NeoForge build: `plantfiber-1.2.2-neoforge-1.21.1.jar`, for Minecraft 1.21.1 and NeoForge 21.1.265 or a later
21.1.x, on Java 21. The Forge 1.20.1 edition stays at 1.2.1 on `main`.

### Port
- Same mod ID, registry IDs, recipe and tag IDs, block-state properties, rope-knot save data, and
  `config/plantfiber-common.toml` keys, defaults and ranges as the Forge edition
- Data files use the 1.21.1 layout (`recipe/`, `loot_table/`, `tags/block/`, `tags/item/`,
  `neoforge:conditions`, item-stack recipe results, `data/neoforge/loot_modifiers/global_loot_modifiers.json`)
  and are produced by data generation
- `minecraft:grass` became `minecraft:short_grass` in Minecraft 1.20.3; the vegetation and bandage-plant tags use
  the new ID, since one missing ID would stop the whole tag from loading
- Grass Armor uses a registered `plantfiber:grass` armor material, and joins the vanilla head/chest/leg/foot armor
  tags so it keeps its armor, durability and curse enchantments under 1.21's data-driven enchanting. It stays
  untrimmable and undyeable, as before
- The server sends its complete gameplay configuration (all 21 settings) to each client during login and again
  after every config reload, replacing the armor-only message; clients drop it when they disconnect
- The Grass Bed respawns players through NeoForge 1.21.1's respawn hook, facing the bed as vanilla does
- Every recipe now unlocks in the recipe book when you pick up one of its ingredients; the three config-gated
  recipes' unlocks follow the same condition

### Fixes
- `ropeCanReplacePlants = false` now always stops rope from replacing tagged plants; before, an ordinary
  replaceable plant such as grass could still be replaced
- Rope no longer erases water: with waterlogging off it is not placed into water, and with it on it only takes
  still water sources and keeps the water. Lava and flowing water are refused either way
- Breaking a fence knot follows the rope support rules: nothing breaks when `ropeBreaksWhenUnsupported` is off,
  and rope that hangs from something else above keeps hanging
- A misspelled `plantfiber:config` flag is a load error naming the flag and the accepted ones, instead of
  silently enabling the recipe
- A missing, invalid or vertical knot `ExitDir` loads as north (logged) and is saved back as a valid value
- Rope and rope knots rotate and mirror with structures
- A cancelled rope placement can no longer leave its placement sound waiting to play at a later placement
- A Grass Bed used where beds don't work (the Nether, the End) explodes without dropping itself, as vanilla
  beds do, whichever half was used
- Placing a Grass Bed places both halves in one step: if the head cannot be placed (spawn protection, world
  border, unloaded or blocked cell, or a cancelled placement event) nothing is placed and nothing is used up
- A bed marked occupied with nobody actually asleep in it can be used again; a real sleeper keeps it
- Repairing Grass Armor after its durability multiplier was lowered removes only what the repair restores
- Bandages and plasters check that they are still enabled when use completes

### Changed presentation
- The creative tab lists every item whatever the config says; items whose use is disabled show "Disabled by
  the current Plant Fiber configuration"
- Recipe-book tabs: Grass Armor is under combat, the Grass Fiber Block under building blocks and the Grass Bed
  under decorations

### Unchanged
- Recipe results, counts, patterns and cooking times; the 25% fiber drop chance; healing values and cooldowns;
  armor defense, enchantability and durability; bed and rope behaviour; textures and models

## [1.2.1] - 2026-09-12

### Fixes
- Grass Armor is now registered with a constant durability baseline and applies the configured
  `grassArmorDurabilityMultiplier` per item stack, so item registration no longer reads the config
  before it is loaded; existing damage, enchantments and repair data are preserved when the
  multiplier changes, with only the durability bar clamped
- A joined client now uses the server's armor durability multiplier (one small login/reload message),
  and drops it again on disconnect so single-player is unaffected
- Breaking either half of a Grass Bed now drops exactly one bed in survival and none in creative:
  the head is the single loot owner and only creative foot-first destruction removes its partner
  directly, matching vanilla ordering
- Bed occupancy is written to both validated halves through one bounded helper, and a half that
  drifted out of step is corrected on use instead of leaving a permanently "occupied" bed
- Bed respawn now uses vanilla's stand-up placement ordering with an added fire/lava veto and a world
  border check, replacing the hand-written candidate list; an already-valid bed keeps working as a
  respawn point even when bed placement is disabled in config
- Rope placement resolves, authorizes and commits through one shared path for both the item and the
  fence-knot route, so spawn protection, adventure-mode and protection-mod denials block the
  placement without consuming rope or playing a sound; the placement sound now waits until the
  placement is actually accepted
- A failed rope-knot entity insertion no longer charges a rope or plays a sound, and is handled
  separately from block placement

### Metadata
- The mod, Minecraft and Forge versions live only in `gradle.properties` and are expanded into
  `mods.toml` and `pack.mcmeta` by `processResources`

## [1.2.0] - 2026-06-20

### Rope — Fence Ties & Textures
- Redrew the Rope block texture as a braided green cord matching the Rope **item**'s palette and twist (the previous texture rendered as mottled noise on the block)
- Tying Rope to a fence now wraps a **rope knot around the fence post itself** (a lightweight knot entity, leash-knot style) rather than a block beside the fence; the hanging rope then extends outward and down from it
- Documented the fence-tie behavior: side-click a fence (any block in `#minecraft:fences`) to start a Rope one block outward, then extend it downward like any other Rope

### Fixes
- Rope placement now returns `PASS` instead of `FAIL` when it cannot place at the targeted spot (and when Rope is disabled in config), so the off-hand item is still tried — e.g. Rope in the main hand no longer eats an off-hand item's use against a non-anchor surface

## [1.1.0] - 2026-06-19

### Material Progression
- Added **Plant Mesh** — press Plant Fibers and a Water Bucket into a woven sheet (`PPP` / ` W `); the bucket is returned via the vanilla crafting remainder
- Plant Mesh dries into vanilla **Paper** via furnace smelting and campfire cooking (cook time 200, 0.1 XP)
- Added **Reinforced Fibers** — 1 Plant Fiber + 1 String (shapeless)

### Rope
- Added **Rope**, a climbable, self-supporting hanging block crafted vertically from 3 Reinforced Fibers (yields 3 Rope)
- Climbable like a ladder/vine (via `#minecraft:climbable`) without needing a solid block behind every segment
- Right-click an existing Rope with Rope in hand to extend the column downward to the bottom of the connected chain
- Tie Rope to the side of a fence (any block in `#minecraft:fences`): side-click a fence to start a Rope one block outward (`fence_anchored` state, facing back toward the fence); it is supported by the fence and breaks when the fence is removed
- Support validation: Rope must hang from a valid anchor (sturdy face above or `#plantfiber:rope_anchor_blocks`) or from connected Rope; losing support breaks unsupported Rope below, cascading downward
- Waterloggable (opt-in via config), flammable, destroyed by pistons, drops itself

### Tags
- Reused the existing `plantfiber:vegetation` tag as the plant-fiber source list
- Added `plantfiber:fibers`, `plantfiber:reinforced_fibers`, `plantfiber:rope_anchor_blocks`, `plantfiber:rope_replaceable_blocks`, `plantfiber:rope_fence_anchors` (defaults to `#minecraft:fences`), and registered Rope in `minecraft:climbable`

### Config
- Added `crafting` toggles: `enablePlantMeshPaperRecipe`, `enableReinforcedFibers` (gate recipes via a `plantfiber:config` recipe condition)
- Added `rope` group: `enableRope`, `enableFenceRopeAnchors`, `ropeBreaksWhenUnsupported`, `unsupportedRopeDropsItems`, `ropeCanBeWaterlogged`, `ropeCanReplacePlants`

### Compatibility
- No existing registry IDs, recipes, tags, or loot tables changed — old worlds load unaffected

## [1.0.2] - 2026-03-23

### Custom Grass Bed
- Replaced vanilla BedBlock with custom GrassBedBlock using JSON block models instead of BedRenderer
- Grass Bed now renders as a 3D grass mound with scattered horizontal grass overlay planes
- Head block features a raised pillow hump at the far end
- Grass strands lay flat across the surface with subtle tilt for natural depth
- Dedicated 3D hand-held item model with proper display transforms for all views
- Eliminated all reflection hacks (ModSetup validBlocks, ClientSetup BED_MATERIALS)
- Added custom BlockEntity and BlockEntityType for bed sleep/respawn compatibility
- Registered cutout render type for proper grass texture transparency

### Bug Fixes
- Fixed crash caused by invalid ResourceLocation `.*:blocks/.*` in loot modifier condition — reverted to empty conditions with Java-side filtering

## [1.0.1] - 2026-03-23

### Bug Fixes
- Fixed grass armor being equippable via shift-click or dispenser when disabled in config by overriding `canEquip()`

### Corrections
- Renamed "Grass Block" to "Grass Fiber Block" in localization to avoid conflict with vanilla's Grass Block
- Added missing `minecraft:kelp_plant`, `minecraft:cave_vines`, and `minecraft:cave_vines_plant` to vegetation tag
- Made Grass Fiber Block flammable (ignitedByLava, flammability 60, fire spread 30)

### Enhancements
- Added `minecraft:mineable/hoe` tag for Grass Fiber Block
- Changed bandage/plaster use animation from EAT to BOW
- Expanded vegetation tag with 13 additional plant blocks (dead bush, lily pad, spore blossom, dripleaf, hanging roots, moss carpet, pitcher plant, torchflower, pink petals)
- Added tooltips to healing items showing regeneration level, duration, and cooldown
- Added decomposition recipe: 1 Grass Fiber Block -> 9 Plant Fiber

### Repo Setup
- Added proper `.gitignore` for Forge mod projects
- Removed platform-specific Java home path from `gradle.properties`
