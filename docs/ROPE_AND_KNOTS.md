# Rope and fence knots

**Rope** (`plantfiber:rope`) is a climbable, self-supporting hanging block designed for cliff descents, ravines, caves, and multi-floor camps. Unlike vanilla ladders, Rope does not require solid blocks behind every segment—only a valid anchor at the top.

## Crafting Rope

First craft **Reinforced Fibers** (1 Plant Fiber + 1 String, shapeless; gated by `enableReinforcedFibers`), then arrange 3 Reinforced Fibers vertically (`rope`, gated by `enableRope`):

```text
 .  R  .      R = Reinforced Fibers (#plantfiber:reinforced_fibers)
 .  R  .      Result: 3 Rope
 .  R  .
```

- **Climbing:** Rope belongs to `#minecraft:climbable`, so players and climbable mobs ascend and descend it just like vanilla ladders and vines.
- **Collision & hitbox:** Non-solid collision (`noCollission`) so you can pass around and onto it smoothly. Centered segments use a `4×4`-pixel outline (`6..10` on X/Z); fence-anchored segments hug the outer face of their supporting fence (`4×4` flush against that post face).
- **Fire & pistons:** Flammable (`flammability = 60`, `fireSpreadSpeed = 30`, ignited by lava) and breaks (`PushReaction.DESTROY`) if pushed by a piston.

## Placement modes

All rope placement paths—normal underside hanging, column extension, and fence-post tying—share a single resolver (`RopePlacement.resolve`) and authorization check (`RopePlacement.isAuthorized`).

### 1. Hanging beneath a sturdy block

Right-click any face of a valid normal anchor block with Rope in hand to place the first Rope segment directly **below** that block:

- A block is a valid normal anchor if its bottom face is sturdy (`isFaceSturdy(..., Direction.DOWN)`) or if it belongs to `#plantfiber:rope_anchor_blocks`.
- Normal underside segments have `fence_anchored = false` and hang centered in the block space.

### 2. Extending a hanging column

Right-click **any segment** of an existing Rope column with Rope in hand:

- The mod walks straight down the connected Rope column to the cell directly below the lowest segment and places 1 new Rope there.
- New segments inherit the column's `fence_anchored` state and `facing`, keeping fence-hung columns flush against the fence's side all the way down.
- Because clicking the top segment extends the bottom, you can deploy a long rope down a dark pit without leaning over the edge.

### 3. Two-click fence tying (Rope Knots)

You can tie Rope to the side of any block in `#plantfiber:rope_fence_anchors` (defaults to `#minecraft:fences`), as long as `enableFenceRopeAnchors` is `true`:

1. **Click 1 — Tie the knot:** Right-click the horizontal side (North, South, East, or West) of an unknotted fence post with Rope in hand. This wraps a **Rope Knot** (`plantfiber:rope_knot`) around the post itself—leaving the fence block intact so any modded fence works—and consumes **1 Rope**. The knot records the outward `ExitDir` facing away from the clicked post side.
2. **Click 2 — Start the outward Rope:** Right-click the fence post again, **or** right-click the Rope Knot directly, with Rope in hand. This places the top `fence_anchored = true` Rope segment **one block outward** in the knot's `ExitDir` (hugging the fence side) and consumes **1 Rope**.
3. **Click 3+ — Extend downward:** Subsequent right-clicks on the fence, the knot, or any Rope segment in that column extend the column downward one segment per Rope.

> [!TIP]
> Clicking the **top** or **bottom** face of a fence post does not tie a fence knot—horizontal faces only. When targeting a non-anchor surface (or when `enableRope` is `false`), Rope returns `PASS` so an item in your off-hand (such as a torch or shield) still activates instead of being eaten.

## Support rules and break cascades

Whether Rope stays hanging is governed by `ropeBreaksWhenUnsupported` (default `true`) and `unsupportedRopeDropsItems` (default `true`):

| Situation | `ropeBreaksWhenUnsupported = true` | `ropeBreaksWhenUnsupported = false` |
| --- | --- | --- |
| **Normal Rope loses anchor above** | Breaks 1 tick later; triggers a **1-block-per-tick downward cascade** through all unsupported segments below | Stays suspended in mid-air |
| **Cut the middle of a Rope column** | Segments **above** the cut keep hanging; every segment **below** the cut cascades and breaks downward | Lower half stays suspended |
| **Fence-anchored Rope loses its fence or knot** | Shares `RopeBlock#isSupported`: if the top outward segment also has a sturdy block or Rope directly above it, it stays supported; otherwise it breaks and cascades downward. | Knot removal leaves the Rope intact. |
| **Item drops from support loss** | Drops Rope items when `unsupportedRopeDropsItems = true`; destroys without drops when `false` | Only breaks when mined directly |
| **Chunk unloading / dimension change** | Unloaded chunks do **not** break Rope or trigger knot cleanup (`reason.shouldDestroy()` check; defers support checks across unloaded chunk boundaries) | Safe across unloads |

- **Breaking a Rope Knot directly:** Attacking or breaking the knot entity in Survival refunds **1 Rope** (subject to `doEntityDrops` and `unsupportedRopeDropsItems` when support is lost). In Creative mode, breaking a knot refunds nothing.

## Fluids, plants, and permissions

- **Waterlogging (`ropeCanBeWaterlogged`, default `false`):**
  - When `false`: Rope refuses placement into water so dry Rope never erases water source blocks.
  - When `true`: placing Rope into a still water source block sets `waterlogged = true` and preserves the water block around the Rope.
  - **Lava & flowing water:** Rope always refuses lava and flowing water regardless of config.
- **Plant replacement (`ropeCanReplacePlants`, default `true`):**
  - Allows extending Rope downward through blocks tagged in `#plantfiber:rope_replaceable_blocks` (default `minecraft:cave_air`) or `#plantfiber:vegetation` (when `ropeCanReplacePlants = true`). Replaced plants are overwritten without harvesting drops.
  - Blocks with block entities are never replaced unless explicitly added to `#plantfiber:rope_replaceable_blocks`.
  - Setting `ropeCanReplacePlants = false` strictly blocks replacing any tagged vegetation without falling through to generic replaceability.
- **Protection & Adventure mode:** Both direct item placement and knot-routed extension authorize against the **actual target block and supporting face**, respecting spawn protection, world border, build height, Spectator mode, protection mods (`EntityPlaceEvent`), and Adventure mode `CanPlaceOn` (`can_place_on`) item predicates. If placement or knot insertion is cancelled, no Rope is consumed and no placement sound plays.
