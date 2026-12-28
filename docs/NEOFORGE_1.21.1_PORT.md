# Plant Fibers — NeoForge 1.21.1 port notes and verification record

> [!NOTE]
> **Historical record:** This document is the `1.2.2` NeoForge 1.21.1 port verification record and is superseded by `1.2.3`. For current documentation, see [Compatibility](COMPATIBILITY.md) and [Configuration](CONFIGURATION.md).

This branch (`neoforge-1.21.1`) ports Plant Fibers 1.2.1 (Forge 1.20.1, commit `5724371`) to Minecraft 1.21.1 and
NeoForge, as release 1.2.2. The implementation followed `Plant_Fibers_NeoForge_1.21.1_Implementation_Handoff.md`;
section numbers below refer to that document. The Forge edition on `main` is untouched.

## Toolchain

| Item | Pin |
|---|---|
| Minecraft | 1.21.1 (`minecraft_version_range=[1.21.1]`) |
| NeoForge | 21.1.265 built against; `neo_version_range=[21.1.265,21.2)` (21.1.265 is the only version tested) |
| ModDevGradle | 2.0.148 |
| Gradle | 9.2.1; wrapper scripts, JAR and properties copied from the official MDK-1.21.1-ModDevGradle at `e93d7f0` |
| Java | 21 (Gradle toolchain; the foojay resolver provisions it) |
| Parchment | 1.21.1 / 2024.11.17 |
| FML loader | `loader_version_range=[1,)`; FML 4.0.45 resolved |

The MDK's `gradle-wrapper.jar` (SHA-256 `7d3a4ac4…f296172`) matches Gradle's published checksum for the 8.14.x
wrapper JARs; it is the official wrapper with a 9.2.1 distribution URL, used as shipped.

## Source layout

| Path | Contents |
|---|---|
| `src/main` | The mod, including the data generators in `com.otectus.plantfiber.datagen` |
| `src/main/templates` | `META-INF/neoforge.mods.toml`, expanded from `gradle.properties` by `generateModMetadata` |
| `src/generated/resources` | Everything under `data/`, written by `runData`; never edited by hand |
| `src/gameTest` | GameTests, the GameTest structure template and two development fixtures; on the client, server and GameTest run classpaths only |
| `src/test` | JUnit unit tests (ModDevGradle unit-test support) |
| `tools/gametest_template.py` | Regenerates `platform.nbt`, the GameTest template, reproducibly |

The `jar` task packages `sourceSets.main` only. Development fixtures:
`dev/RopePlacementFixture` (placement and knot denial, placement-event, sound and item-spawn counters; also the
Forge edition's `-Dplantfiber.dev.cancelPlaceAt` / `-Dplantfiber.dev.cancelKnots` switches) and
`dev/ClientConfigProbe` (logs the client's effective config view whenever it changes).

## Migration decisions

**Config views** (`config/EffectivePlantFiberConfig`). Gameplay code reads immutable `GameplayConfigSnapshot`s, never the
spec. The *local* view is this installation's COMMON file (defaults until it loads) and is the only authority on a
logical server. The *remote* view is the joined server's snapshot, bound to the connection it arrived on and ignored
once that connection closes; `ClientPlayerNetworkEvent.LoggingOut` also clears it. The *recipe-load* view is the local
view frozen when `AddReloadListenerEvent` fires, so every `plantfiber:config` condition in one resource reload sees one
config generation. `forLevel(level)` returns the local view on the logical server and the remote-or-local view on the
client; `contextFree()` (for `getMaxDamage(ItemStack)` and tooltips) returns the local view on the running server's
thread and the client view elsewhere, so an integrated server never adopts the value its client received.

**Synchronization** (`network/`). One server-to-client payload, `plantfiber:gameplay_config`, protocol `"1"`,
registered with `commonToClient` and required. A configuration task sends it during login, before the client has its
inventory or world; a config-file reload re-sends it to every player on the server thread. The wire format is a 13-bit
flag word, six var-ints and two doubles; decoding rejects unknown flag bits, non-finite doubles and out-of-range values.
There is no client-to-server message. `ArmorConfigNetwork`, `ArmorConfigSnapshot`, `ArmorConfigEvents` and `ModSetup`
were removed; `ArmorConfigClientEvents` became `GameplayConfigClientEvents`.

**Recipe condition.** `ConfigCondition` is a record `ICondition` with a registered `MapCodec` (`plantfiber:config`,
field `flag`). The flag codec accepts exactly `enableRope`, `enableReinforcedFibers` and `enablePlantMeshPaperRecipe`
and returns a `DataResult` error naming the bad value and the accepted names, which NeoForge reports as a load error.

**Armor.** `plantfiber:grass` is registered in `minecraft:armor_material` with a single non-dyeable layer, so the
existing `grass_layer_1/2.png` textures are used; `BODY` is mapped to 0 explicitly and no animal armor exists. Each
item carries `max_damage` = leather's 55/80/75/65. `GrassArmorItem#getMaxDamage` scales the component once
(`max(1, floor(baseline × multiplier))`) without recursion. `getDamage`/`setDamage` read and write the raw stored
damage because NeoForge's defaults clamp it to the current maximum, which would let a repair after lowering the
multiplier erase the excess. The durability bar is clamped instead. The items join `minecraft:head_armor`,
`chest_armor`, `leg_armor` and `foot_armor`, which feed the 1.21 `enchantable/*` tags. In 1.21.1 those slot tags
also feed `minecraft:trimmable_armor`, so the four items are removed from it with NeoForge's tag `remove`, keeping
the Forge edition's untrimmable behaviour.

**Grass Bed.** Interaction moved to `useWithoutItem`; the respawn hook is
`getRespawnPosition(BlockState, EntityType, LevelReader, BlockPos, float)` returning `ServerPlayer.RespawnPosAngle`,
built with `RespawnPosAngle.of(position, head)`. `ConfigurableBedItem#placeBlock` places both halves inside the item
transaction: the head cell is revalidated first (replaceable, loaded, in bounds and border, spawn protection), and a
failed head placement undoes the foot and fails the use. Both halves are placed without neighbour shape updates, so
NeoForge's reverse-order snapshot restore after a cancelled event never makes one half remove the other;
`setPlacedBy` announces the finished pair to its neighbours. On use, occupancy follows real sleepers: a flag with
nobody asleep in either half is cleared, and a real sleeper keeps both halves occupied. Where beds don't work the
head is removed before the foot, as in vanilla.

**Rope.** `RopePlacement.Resolved` is unchanged in shape; resolution reads loaded blocks only. Replacement follows a
fixed order: existing rope, then fluid safety, then the explicit tag, then the plant toggle (no fallthrough), then
ordinary replaceability, never a block entity except through the explicit tag. Block-update support checks and knot
removal share `RopeBlock#isSupported`, which can exclude the removed knot's fence and treats an unloaded fence chunk
as support rather than loading it. The placement-sound marker carries dimension, position, state and game tick, holds
no level reference. It is dropped by a lowest-priority `EntityPlaceEvent` listener when the placement is cancelled,
when it is consumed or replaced, and at server stop, and a marker from an earlier game tick is discarded unused. Fence-hung rope rotates and mirrors its facing;
centred rope keeps `north`.

**Rope knot.** `RopeKnotEntity` now extends `BlockAttachedEntity`, like the 1.21.1 leash knot. The saved
`TileX/TileY/TileZ` and `ExitDir` are unchanged. Synched data uses `defineSynchedData(SynchedEntityData.Builder)`; the
spawn packet carries the fence position (`ClientboundAddEntityPacket(this, 0, getPos())`) and the exit direction
arrives as pairing data. `ExitDir` accepts any numeric tag and replaces missing, out-of-range or vertical values with
north, logging the replacement. The setter refuses vertical directions. Structure placement mirrors blocks before
rotating them but calls entities rotate-first, so the knot applies the mirror beneath the rotation it already
received and ends on the same direction as its rope.

**Client.** `RopeKnotModel#renderToBuffer` takes packed ARGB; the renderer passes `0xFFFFFFFF`. The cutout layer for
rope and bed comes from `"render_type": "minecraft:cutout"` in the block models; no render layer is set in code.
Client subscribers are `Dist.CLIENT` only.

**Creative tab.** It lists all twelve items regardless of config; items whose use is disabled get a translated
tooltip line (`tooltip.plantfiber.disabled`). The Forge edition hid disabled items using the client's own file.

**Equip paths.** Right-click equip is gated by `GrassArmorItem#use`; inventory slots, shift-click and dispensers by
`canEquip`, which NeoForge 1.21.1 calls from `ArmorSlot` and `ArmorItem#dispenseArmor`. Armor stands and mob item
pickup do not consult either hook, as in the Forge edition, and are left as they were.

## Verification record (2026-11-01)

Gradle tasks ran through `/home/otectus/Projects/.mcmod-tools/gradlew-quiet.sh <project> <task>`.

| Check | Result |
|---|---|
| `compileJava` | PASS, no warnings |
| `test` | PASS: 10 unit tests in 3 classes (snapshot validation and wire format, condition codec, durability arithmetic) |
| `runData` | PASS: 49 data files; a second run wrote 0 files and all 49 hashes were identical |
| `runGameTestServer` | PASS: all 50 required GameTests |
| `clean`, `build` | PASS: `build/libs/plantfiber-1.2.2-neoforge-1.21.1.jar`, 151,710 bytes, SHA-256 `b8e47998…6e18ad4` |
| Jar inspection | Expanded `neoforge.mods.toml`; no `mods.toml` or `pack.mcmeta`; no `gametest`/`dev` classes or test structures; 19 textures; singular data folders and the NeoForge GLM list; no `.cache` |
| Mutation check | Restoring the Forge bed-explosion order made `usingabedwherebedsfailexplodeswithoutdrops` fail (1 bed item spawned) |

**Production server and client.** A clean NeoForge 21.1.265 server was installed with the official installer
(SHA-256 checked against the Maven `.sha256`), with only the production JAR in `mods/`, offline mode and a flat
world. Its config set `grassArmorDurabilityMultiplier = 1.0` and `enableBandage = false`; the development client
(`runClient -PjoinServer=localhost:25565`) used the defaults. Observed:

- The server started with no errors from the mod, loaded 1305 recipes and 1414 advancements, and logged no
  client-class loading failures.
- On joining, the client's view switched from its own file (Grass Helmet maximum 27, bandage on) to the server's
  (maximum 55, bandage off).
- Editing the server file (multiplier 0.1, `enableRope = false`) reached the connected client within seconds
  (maximum 5, rope off) with no reconnect.
- `/reload` then dropped `plantfiber:rope` (1305 → 1304 recipes, `recipe give` reports it unknown) together with its
  unlock advancement, while `plantfiber:reinforced_fibers` stayed.
- Stopping the server returned the client to its own view (maximum 27, bandage on).
- After a server restart the knot (with `ExitDir` east), the fence-hung and centred rope columns, both beds and the
  armor stand were all present.
- The final JAR (above) was then started on the same server: 1305 recipes, the saved knot and bed present, clean
  shutdown. The client steps above ran with an earlier build of the same sources, before the bed-explosion change.
- One in-game frame from the joined client showed the armor set on an armor stand, beds facing north and east with
  cutout transparency, the fiber block, a hanging rope column, the knotted fence post, and the hotbar and held item
  models. The client log had no model or texture errors.

### GameTests (50)

- **Resources (6):** exactly the 15 recipe IDs with their outputs, counts, cooking times, XP and 15 unlocks; material
  tags on inputs (`#plantfiber:fibers`, `#plantfiber:reinforced_fibers`, `#c:strings`) and armor repair; 9↔1 storage
  and the mesh's single bucket; the vanilla Crafter making mesh and ejecting the bucket; loot tables and tag contents
  (43 vegetation, 6 bandage plants); enchantability (Protection at the table, slot enchantments, Unbreaking, Mending,
  curses; no weapon/tool enchantments; not trimmable or dyeable).
- **Config (2):** only the three flags decode, with a helpful error; conditions read the frozen recipe-load view.
- **Loot (3):** chance 0/1 and boundary rolls, untagged block, missing block state, disabled drops; other drops
  preserved; one fiber through the real block-break loot path.
- **Items (6):** maxima at multipliers 0.1/0.5/1.0, damage and components kept across changes, over-damaged bar,
  raw repair, breaking on the next hit, scaled `max_damage` override, Unbreakable; equip gates on and off, worn
  armor kept; bandage/plaster effects, cooldowns, off-hand, last item, stronger effect kept, creative, disabled use
  and completion.
- **Bed (12):** item placement in all four facings; cancelled placement of either half restores both cells and the
  last bed with no drops; obstructed head; disabled placement; one drop per survival break of either half and none in
  creative; mismatched neighbour; occupancy repair with a real sleeper; respawn from either half, skipping fire to a
  later safe cell, empty when obstructed or half a bed; explosion in the Nether with no drops, sleep or spawn point;
  respawn kept when the bed is disabled; pair positions under every mirror and rotation.
- **Rope (10):** anchor and column extension with one charge, event and sound each; `PASS` on a fence top; denial
  at the resolved target restoring world, count and components of the last rope, with no sound then or at a later
  command placement; creative, spectator and adventure (`can_place_on`) rules; the replacement matrix; water and
  lava left alone, plants replaced without a harvest; collapse with drops, a cut column keeping its supported part;
  `ropeBreaksWhenUnsupported` and `unsupportedRopeDropsItems` off; facing transforms.
- **Knots (11):** the two-step tie and knot extension, one rope each; cancelled knot insertion with no charge, sound
  or cleanup, and free creative knots; knot breaking releasing an unsupported column (one refund plus segment drops);
  independent support; fence loss; breaking disabled; support-loss drops disabled; unload is not destruction;
  `ExitDir` validation for valid, vertical, out-of-range, missing, string and int values; spawn-packet anchor and
  synched exit; knot and rope transforms for all 12 mirror/rotation pairs.

## Parity checklist

| Section | Status |
|---|---|
| §1 Branch, IDs, version | Done: branch `neoforge-1.21.1` from `5724371`, ID `plantfiber`, package `com.otectus.plantfiber`, version 1.2.2 |
| §2.1 Registry contract | Done: 12 items, 3 blocks, bed block entity, knot entity, tab, GLM, condition, armor material |
| §2.2 Recipes and economy | Done: 15 recipes asserted; mesh remainder; Crafter |
| §2.3 Default values | Done: unit and GameTests |
| §4 Workspace, metadata, pack metadata | Done: MDK pins, four runs, generated resources once, named artifact, no `pack.mcmeta` |
| §5 Java migration | Done; `@Override` kept on every hook |
| §6 Config and synchronization | Done; verified with one client against a production server. Two simultaneous clients: not verified (one dev client available) |
| §7 Data and resources | Done |
| §8 Grass Bed | Done (GameTests). Explosion tested in the Nether only (not the End or a custom dimension); real-player sleep through night, wake-up position, log-out while asleep: not exercised interactively |
| §9 Armor | Done (GameTests). Enchanting-table and anvil GUI flows not exercised; eligibility asserted through `ItemStack#supportsEnchantment`/`isPrimaryItemFor`. Armor stands and mob pickup unchanged from Forge |
| §10 Rope and knots | Done (GameTests, restart check). Knot and rope on opposite sides of a chunk boundary: not verified. Performance with long columns and many knots: not measured |
| §11 Healing | Done (GameTests) |
| §12 Rendering | One in-game frame checked. Every facing, first/third person, F3+T reload and armor glint: not inspected |
| §13 Compatibility and saves | Persistence across a dedicated-server restart verified. Third-party mods and recipe viewers: not tested. Forge 1.20.1 → NeoForge 1.21.1 world migration: not tested — back up worlds and try a copy first |
| §15.3 Build and artifact | Done |
| §17 Documentation | README, CURSEFORGE, CHANGELOG and this file |

### Release blockers

| Blocker | Status |
|---|---|
| Dedicated-server class loading | Clear (production server) |
| Missing recipes, tags, loot | Clear (GameTests, server log) |
| Old bed respawn signature | Clear (`@Override` on the 1.21.1 hook; respawn GameTests) |
| Duplicate or lost bed drops | Clear (GameTests) |
| Wrong armor damage or client maximum | Clear (GameTests; client maximum followed the server) |
| Stale remote config | Clear (disconnect returned the client to its own values) |
| Cancelled placement consuming items | Clear (bed, rope and knot GameTests) |
| Knot duplication | Clear (second click extends rope, one knot remains) |
| Destructive unload | Clear (GameTest and restart) |
| Missing assets | Clear (client log and frame) |
| Unsupported claims | The unverified items above are listed as such |
