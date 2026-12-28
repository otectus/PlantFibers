# FAQ and troubleshooting

## Gathering Plant Fiber

**Why aren't Plant Fibers dropping when I break grass?**  
By default, each block in `#plantfiber:vegetation` has a **25%** chance (`plantFiberDropChance = 0.25`) to drop 1 Plant Fiber, so breaking 3–4 blocks without a drop is normal. If nothing ever drops after dozens of plants, check `config/plantfiber-common.toml` (`enablePlantFiberDrops = true` and `plantFiberDropChance > 0`), and verify no datapack cleared `#plantfiber:vegetation` or replaced `plantfiber:plant_fiber_from_vegetation`.

**Do Fortune, Silk Touch, or Shears give more Plant Fiber?**  
No. `PlantFiberLootModifier` rolls a single flat probability (`plantFiberDropChance`) per broken vegetation block regardless of tool or enchantments.

**Does Plant Fiber replace vanilla Wheat Seeds or flowers?**  
No. The loot modifier is additive (`"replace": false`), so seeds, flowers, kelp, and other mod drops still appear normally.

**Why does breaking tall grass or a tall flower only roll once for Plant Fiber?**  
As of `1.2.3`, `PlantFiberLootModifier` skips the upper half (`DoublePlantBlock.HALF == UPPER`) of two-block plants (`tall_grass`, `large_fern`, tall flowers, `pitcher_plant`, `tall_seagrass`, `small_dripleaf`) so breaking one plant rolls at most once. Stacked plants such as `sugar_cane`, `cactus`, `kelp`, and `cave_vines` still roll once per broken block.

## Healing items and Grass Armor

**How do I collect grass, ferns, or vines for Grass Bandages and Grass Plasters without Shears?**  
You need **Shears** to collect grass, ferns, and vines as items, but **Kelp** (also in `#plantfiber:bandage_plants`) drops when broken bare-handed—making rivers and oceans the easiest early-game healing source before iron. Note that **Grass Bandage** (3 items) fits in your 2×2 inventory grid, whereas **Grass Plaster** (5 items) requires a 3×3 Crafting Table.

**My Grass Bandage or Grass Plaster won't activate when I tap right-click.**  
Both healing items use a **24-tick (1.2 second)** bow-draw use animation. **Hold** right-click until the animation finishes and the cooldown starts. Also check `enableBandage` / `enablePlaster` in `config/plantfiber-common.toml` (disabled items display a red disabled line in their tooltip).

**Why does my Grass Armor have 27/40/37/32 durability instead of leather's 55/80/75/65?**  
By default, `grassArmorDurabilityMultiplier` is **`0.5`** (half of leather). Set `grassArmorDurabilityMultiplier = 1.0` in `config/plantfiber-common.toml` if you want full leather durability.

**Why did my Grass Armor durability bar change when I joined a multiplayer server?**  
The server's gameplay config (`plantfiber:gameplay_config`) overrides your client setting while connected. Leaving the server restores your single-player config immediately without altering stored damage or enchantments.

**Can I dye Grass Armor or add Armor Trims to it?**  
No. Grass Armor is intentionally non-dyeable and excluded from `minecraft:trimmable_armor`.

**I set `enableGrassArmor = false` — why is a player still wearing Grass Armor?**  
Disabling `enableGrassArmor` blocks new player and dispenser equipping (right-click, shift-click, armor slots, dispensers) but never deletes or unequips armor already worn. Direct armor-stand interaction and mob item pickup are also unaffected.

## Grass Bed

**Why did my Grass Bed explode when I right-clicked it?**  
Like vanilla beds, Grass Beds explode (`5.0` power, fiery, no item drop) in the Nether, the End, or any dimension where `bedWorks()` is false.

**I disabled `enableGrassBed`—will players who slept in one lose their respawn point?**  
No. Setting `enableGrassBed = false` prevents placing new Grass Beds and sleeping in placed ones, while existing valid Grass Beds continue working as respawn points.

**Why did breaking the foot of a Grass Bed drop nothing in 1.20.1?**  
Update to **1.20.1 Forge `1.2.3`** (or **1.21.1 NeoForge `1.2.3`**). Earlier `1.0.x`–`1.2.0` builds removed the head unconditionally when breaking the foot; `1.2.1+` leaves survival counterpart breaking to `updateShape` so either half drops 1 Grass Bed in Survival and 0 in Creative.

## Rope and fence knots

**I right-clicked a fence with Rope and only got a knot around the post—where is the hanging Rope?**  
Fence tying is a **two-step action**:
1. **First click** (horizontal side of the fence): ties a **Rope Knot** around the post (`1 Rope`).
2. **Second click** (click the fence post or the knot again): spawns the top Rope segment one block outward (`1 Rope`).
3. **Additional clicks**: extend that column straight down (`1 Rope` each).

**Why won't my Rope place onto water or tall grass?**  
- **Water:** `ropeCanBeWaterlogged` defaults to `false`. Set `ropeCanBeWaterlogged = true` in `config/plantfiber-common.toml` to place Rope into still water source blocks. Lava and flowing water are always refused.
- **Plants:** Check `ropeCanReplacePlants = true` in config, or add the specific plant block to `#plantfiber:rope_replaceable_blocks`.

**Why didn't my Rope use my off-hand torch/shield when I clicked a block it couldn't attach to?**  
If you are on `1.2.0` or later (`1.2.3` Forge / `1.2.3` NeoForge), Rope returns `PASS` when targeting non-anchor surfaces or when disabled in config so off-hand items still trigger. Update if you are on `1.1.0`.

**Why did my whole Rope column break down one block at a time?**  
When `ropeBreaksWhenUnsupported = true`, breaking the anchor block, breaking a middle Rope segment, or breaking the supporting fence/knot causes every unsupported Rope segment below the break to collapse downward 1 block per tick (dropping items if `unsupportedRopeDropsItems = true`).

## Configuration and datapacks

**I changed `enableRope`, `enableReinforcedFibers`, or `enablePlantMeshPaperRecipe`, why is the recipe still in the crafting table?**  
Those three flags gate JSON recipes through `plantfiber:config` during datapack loading. Run **`/reload`** (with cheats/operator permissions) or restart the server/world for recipe changes to apply.

**I changed a `plantfiber:config` flag name in my custom recipe and the recipe broke.**  
The only accepted `flag` values are `enableRope`, `enableReinforcedFibers`, and `enablePlantMeshPaperRecipe`. Any typo fails decoding with an error message in the log; make sure the spelling and capitalization match exactly.

## Reporting a bug

Before opening an issue on the [Plant Fibers GitHub issue tracker](https://github.com/otectus/PlantFibers/issues), gather:

1. **Minecraft version, loader, and exact mod version** (e.g., `Minecraft 1.20.1 / Forge 47.3.0 / plantfiber 1.2.3` or `Minecraft 1.21.1 / NeoForge 21.1.265 / plantfiber 1.2.3`).
2. Whether the issue happens in **single-player** or **dedicated multiplayer** (include whether both client and server have the matching JAR).
3. Your `config/plantfiber-common.toml` and any custom datapacks affecting `plantfiber:*` tags or recipes.
4. The full `logs/latest.log` (and crash report from `crash-reports/` if applicable).
