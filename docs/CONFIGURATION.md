# Configuration

> [!NOTE]
> **This mod adds no commands.** All tuning is done through `plantfiber-common.toml` and datapacks.

Both the **1.20.1 Forge** and **1.21.1 NeoForge** editions share the same 21 configuration keys, defaults, and valid ranges inside a single common config file.

## File location and defaults

| Property | Details |
| --- | --- |
| **File path** | `config/plantfiber-common.toml` (relative to the Minecraft instance or dedicated server root) |
| **Config type** | `COMMON` (`ModConfig.Type.COMMON`) |
| **`defaultconfigs/`** | Because `plantfiber-common.toml` is a `COMMON` file (not per-world `SERVER`), it lives in `config/` rather than `<world>/serverconfig/`. Modpack authors should ship their tuned `plantfiber-common.toml` directly in `config/` (or include a fallback copy in `defaultconfigs/` only if your pack loader copies common defaults—standard Forge/NeoForge `defaultconfigs/` applies primarily to `SERVER` specs). |
| **Disabling features safely** | Every block, item, and entity remains registered unconditionally when disabled in config, so old worlds and inventories never lose saved blocks or items. |

## Reload timing and multiplayer synchronization

Config reloads and multiplayer sync behave the same way on both editions (differing only in the login transport phase):

| Aspect | 1.20.1 Edition (Forge) | 1.21.1 Edition (NeoForge) |
| --- | --- | --- |
| **Multiplayer sync** | Syncs **all 21 settings** as an immutable `GameplayConfigSnapshot` via `plantfiber:gameplay_config` (protocol `"1"`) on login and after every live config reload. Client drops the remote snapshot on disconnect or connection close. | Syncs **all 21 settings** as an immutable `GameplayConfigSnapshot` via `plantfiber:gameplay_config` (protocol `"1"`) during login's configuration phase and after every live config reload. Client drops the remote snapshot on disconnect or connection close. |
| **Runtime edits** | Saving `plantfiber-common.toml` on a running server immediately publishes a new snapshot and re-sends all 21 settings to every connected client (updating tooltips, item usability, and durability immediately). | Saving `plantfiber-common.toml` on a running server immediately publishes a new snapshot and re-sends all 21 settings to every connected client (updating tooltips, item usability, and durability immediately). |
| **Recipe toggles** | `enableRope`, `enableReinforcedFibers`, and `enablePlantMeshPaperRecipe` gate recipes and unlock advancements via `plantfiber:config` conditions against a frozen recipe-load view captured at `AddReloadListenerEvent` (`HIGHEST` priority). Run **`/reload`** or restart the server for changes to apply. | Same: recipe conditions read a frozen recipe-load view captured at `AddReloadListenerEvent` (`HIGHEST` priority). Run **`/reload`** or restart the server for recipe/unlock-advancement visibility to update. |
| **Creative tab & tooltips** | Creative tab always lists all 12 items; disabled `grass_bandage`, `grass_plaster`, `grass_bed`, `grass_helmet`/`chestplate`/`leggings`/`boots`, and `rope` display `"Disabled by the current Plant Fiber configuration"` in red. | Creative tab always lists all 12 items; disabled `grass_bandage`, `grass_plaster`, `grass_bed`, `grass_helmet`/`chestplate`/`leggings`/`boots`, and `rope` display `"Disabled by the current Plant Fiber configuration"` in red. |

## Config keys

### `[drops]`

Controls Plant Fiber drops from blocks in `#plantfiber:vegetation`.

| Key | Type | Default | Range | Effect |
| --- | --- | --- | --- | --- |
| `enablePlantFiberDrops` | boolean | `true` | `true` / `false` | Enables or disables the global loot modifier that drops Plant Fiber from vegetation. |
| `plantFiberDropChance` | double | `0.25` | `0.0` – `1.0` | Probability (`0.25` = 25%) per broken vegetation block to append 1 Plant Fiber. At `0.0`, no fiber drops. |

### `[bandage]`

Controls **Grass Bandage** (`plantfiber:grass_bandage`).

| Key | Type | Default | Range | Effect |
| --- | --- | --- | --- | --- |
| `enableBandage` | boolean | `true` | `true` / `false` | Allows holding right-click to use Grass Bandages. Existing items stay in inventories if `false`. |
| `bandageRegenDurationTicks` | int | `200` | `0` – `1200` | Regeneration duration in ticks (`20` ticks = `1.0` second; `200` = `10.0` seconds, heals 2 hearts at Regen I; max `60` seconds). At `0`, no effect is applied and the duration tooltip line is hidden. |
| `bandageRegenAmplifier` | int | `0` | `0` – `4` | Regeneration amplifier (`0` = Regeneration I, `1` = Regeneration II, up to `4` = Regeneration V). |
| `bandageCooldownTicks` | int | `120` | `0` – `1200` | Item cooldown in ticks after finishing use (`120` = `6.0` seconds). `0` removes the cooldown. |

### `[plaster]`

Controls **Grass Plaster** (`plantfiber:grass_plaster`).

| Key | Type | Default | Range | Effect |
| --- | --- | --- | --- | --- |
| `enablePlaster` | boolean | `true` | `true` / `false` | Allows holding right-click to use Grass Plasters. |
| `plasterRegenDurationTicks` | int | `160` | `0` – `1200` | Regeneration duration in ticks (`160` = `8.0` seconds, heals `6 HP / 3 hearts` at default Regen II; max `60` seconds). At `0`, no effect is applied and the duration tooltip line is hidden. |
| `plasterRegenAmplifier` | int | `1` | `0` – `4` | Regeneration amplifier (`1` = Regeneration II, up to `4` = Regeneration V). |
| `plasterCooldownTicks` | int | `200` | `0` – `1200` | Item cooldown in ticks after finishing use (`200` = `10.0` seconds). `0` removes the cooldown. |

### `[grass]`

Controls **Grass Bed** (`plantfiber:grass_bed`) and **Grass Armor** (`plantfiber:grass_*`).

| Key | Type | Default | Range | Effect |
| --- | --- | --- | --- | --- |
| `enableGrassBed` | boolean | `true` | `true` / `false` | Enables placing new Grass Beds and sleeping in placed Grass Beds. Existing valid respawn points continue working when `false` so players are not stranded. |
| `enableGrassArmor` | boolean | `true` | `true` / `false` | Allows equipping Grass Armor via right-click, inventory slots, shift-click, or dispensers. Already-worn armor is never removed when `false` (direct armor-stand interaction and mob item pickup are unaffected). |
| `grassArmorDurabilityMultiplier` | double | `0.5` | `0.1` – `1.0` | Multiplies leather's base durability (`55 / 80 / 75 / 65`) per stack (`max(1, floor(base × multiplier))`). At `0.5`: `27 / 40 / 37 / 32`. At `1.0`: `55 / 80 / 75 / 65`. Changing this never alters stored item damage or enchantments. |

### `[crafting]`

Controls material progression recipes through `plantfiber:config` conditions (requires `/reload` or server restart after editing).

| Key | Type | Default | Range | Effect |
| --- | --- | --- | --- | --- |
| `enablePlantMeshPaperRecipe` | boolean | `true` | `true` / `false` | Gates `plantfiber:paper_from_plant_mesh` (furnace), `plantfiber:paper_from_plant_mesh_campfire` (campfire), and their recipe-book unlock advancements. Does not disable crafting Plant Mesh itself. |
| `enableReinforcedFibers` | boolean | `true` | `true` / `false` | Gates `plantfiber:reinforced_fibers` and its recipe-book unlock advancement. |

### `[rope]`

Controls **Rope** (`plantfiber:rope`) and **Rope Knots** (`plantfiber:rope_knot`).

| Key | Type | Default | Range | Effect |
| --- | --- | --- | --- | --- |
| `enableRope` | boolean | `true` | `true` / `false` | Gates the `plantfiber:rope` crafting recipe and its recipe-book unlock advancement (via `plantfiber:config`), and disables placing Rope, tying knots, or extending columns when `false`. |
| `enableFenceRopeAnchors` | boolean | `true` | `true` / `false` | Allows side-clicking blocks in `#plantfiber:rope_fence_anchors` to tie Rope Knots and extend outward fence-hung Rope (extending from an existing knot also checks this flag). |
| `ropeBreaksWhenUnsupported` | boolean | `true` | `true` / `false` | When `true`, Rope breaks (cascading downward 1 block per tick) if it loses its anchor above or its supporting fence/knot. When `false`, Rope can remain suspended without support. |
| `unsupportedRopeDropsItems` | boolean | `true` | `true` / `false` | When `true`, Rope segments (and orphaned/displaced knots) broken by losing support drop Rope items. When `false`, unsupported Rope breaks without item drops. |
| `ropeCanBeWaterlogged` | boolean | `false` | `true` / `false` | When `true`, Rope placed into a still water source becomes waterlogged and preserves the water block (and water buckets can waterlog placed Rope). When `false`, Rope refuses placement into water rather than deleting water, and existing waterlogged Rope is left intact. |
| `ropeCanReplacePlants` | boolean | `true` | `true` / `false` | Allows Rope placement/extension to overwrite blocks in `#plantfiber:vegetation` (without dropping plant items). When `false`, strictly prevents replacing any tagged vegetation. |
