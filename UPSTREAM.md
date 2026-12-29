# Notes for Dimensional Doors developers

These are the bugs this addon works around in Dimensional Doors 6.2.2 on 1.21.1, with a suggested change for each. Paths
are relative to `common/src/main/java/org/dimdev/dimdoors`. The linked mixin shows a working version of each fix.

"Tested" means an in-game test in [FixesGameTests](src/gametest/java/dev/tyty/dimdoorsfixes/gametest/FixesGameTests.java)
passes with the fix on. Tests marked "tested both ways" also fail with the fix off.

## Dungeons

### Gold doors open an empty room ([#459](https://github.com/DimensionalDevelopment/DimDoors/issues/459))

- **Cause:** the gold door's rift data asks for the pocket group `dimdoors:gold`, which holds only an empty void room.
- **Suggested change:** use `PocketGenerator.ALL_DUNGEONS` for the gold door, or add dungeons to the gold group.
- **Mixins:** `DungeonDoorItemMixin`, and `DungeonTargetMixin` for unopened doors that are already in the world.
- **Checked:** tested both ways.

### New dungeons are missing light

- **Where:** `pockets/generator/SchematicGenerator.prepareAndPlacePocket`
- **Cause:** a pocket is built in chunks that are already finished, and the player is sent there at once. Nothing makes the
  chunks wait for their light. C2ME sends chunks sooner than vanilla, so players get half-finished light. Vanilla only
  sends later light changes to players at the edge of their view, so it stays wrong until the chunks are sent again.
- **Suggested change:** resend the light of the pocket's chunks once the light engine is done.
  `ChunkMap.waitForLightBeforeSending` is simpler, but may miss light that is already being worked on in ScalableLux.
- **Mixin:** `ChunkHolderMixin`
- **Checked:** `lateLightReachesPlayer` in [LightTests](src/gametest/java/dev/tyty/dimdoorsfixes/gametest/LightTests.java),
  and a real client with C2ME, with and without ScalableLux. Both tested both ways.

## Shaders

All of these are for [#486](https://github.com/DimensionalDevelopment/DimDoors/issues/486). They were compared in
screenshots with Complementary Unbound and Euphoria Patches.

### Portals glow white

- **Where:** `api/client/DimensionalPortalRenderer.renderModelWithPortalShader`
- **Cause:** a shader pack cannot interpret the portal's render type and vertex data, and it is told the block is a door.
- **Suggested change:** when `IrisApi.getInstance().isShaderPackInUse()`, draw an `entitySolid` surface with the end
  portal texture, as Iris does for end portals. See `ShaderPortal`.
- **Mixin:** `iris/DimensionalPortalRendererMixin`. `iris/create/SlidingEntranceRiftRendererMixin` does the same for
  Create's sliding doors, but has only been checked to load.

### Doors glow

- **Where:** `client/EntranceRiftBlockEntityRenderer.renderBlockState`
- **Cause:** the door is drawn inside a block entity, so the pack does not know which block it is.
- **Suggested change:** set Iris' current block entity id while drawing the door, or bake the door into the chunk mesh and
  draw only the portal from the block entity.
- **Mixin:** `iris/EntranceRiftRendererMixin`

### Pockets and Limbo have an overworld sky

- **Cause:** packs treat unknown dimensions as the overworld.
- **Suggested change:** ask shader packs to list the four `dimdoors` dimensions in `dimension.properties`. This does not
  need a change in Dimensional Doors.
- **Mixin:** `iris/IrisMixin`
- **For Euphoria Patcher developers:** its `WildcardDimensionMap` always reports an empty `keySet()`, so other mods cannot
  see which dimensions a pack lists. This addon works around it in `ShaderDimensions` by using only `get`.

### Outlines of overworld terrain around private pockets

- **Cause:** not in Dimensional Doors. When Distant Horizons 3.5.0 is told to ignore a dimension, it skips its solid pass,
  which is what clears its depth texture. Its transparent pass still runs, and Iris gives the old texture to the shader
  pack, which draws the last view of the previous dimension.
- **Suggested change:** Distant Horizons should skip both passes: `IgnoredDimensionCsvHandler` cancels
  `DhApiBeforeRenderEvent` but not `DhApiBeforeDeferredRenderEvent`. Iris should report empty depth when Distant Horizons
  is not drawing.
- **Mixin:** `iris/dh/DHCompatMixin`, with `DistantDrawListener`
- **Checked:** compared in screenshots and by reading the depth texture, with the fix on and off.

### Dungeons are almost black

- **Cause:** pockets are lit by constant noon skylight. Packs make skylight faint in dimensions that have no sun.
- **Suggested change:** none in Dimensional Doors. Packs that list the dimensions can light them as they like. This addon
  reports a little of the standard `nightVision` value in pockets.
- **Mixin:** `iris/CommonUniformsMixin`

### Rift cracks have no surface direction

- **Where:** `client/RiftCrackRenderer.renderPoint`
- **Cause:** the normal is (0, 0, 0). Shaders normalise it, which divides by zero.
- **Suggested change:** `setNormal(0, 1, 0)`.
- **Mixin:** `client/RiftCrackRendererMixin`

## Other rendering

### Rifts spin faster at a higher frame rate

- **Where:** `client/DetachedRiftBlockEntityRenderer.nextAngle`
- **Cause:** the angle advances once per rendered frame, and again when shaders draw shadows.
- **Suggested change:** work the angle out from the game time.
- **Mixin:** `client/DetachedRiftRendererMixin`

### The pocket sky uses whichever shader was active last

- **Where:** `client/effect/sky/OverworldEnvironmentRendering.renderSky`
- **Suggested change:** call `RenderSystem.setShader(GameRenderer::getPositionShader)` first.
- **Mixin:** `client/OverworldEnvironmentRenderingMixin`

## Rifts and pockets

### Private pockets are locked or replaced

- **Where:** `rift/targets/PrivatePocketTarget`, `processEntity` and `receiveEntity`
- **Cause:** the entrance is remembered by position. If the door disappears without the registry noticing, every visit
  fails with "no valid entrance is registered". If the entry itself is gone, the player gets a new pocket and loses the
  old one.
- **Suggested change:** check that the entrance still has a rift. If not, find or place another in the same pocket.
- **Mixin:** `PrivatePocketTargetMixin`, using `PrivatePocketRecovery`
- **Checked:** tested both ways.

### Players without a bed cannot leave Limbo ([#526](https://github.com/DimensionalDevelopment/DimDoors/issues/526))

- **Where:** `rift/targets/EscapeTarget.receiveEntity`
- **Cause:** `getRespawnDimension()` never returns null, so the "no bed" fallback is never used. `getRespawnPosition()`
  is null.
- **Suggested change:** use the bed only when `getRespawnPosition() != null`.
- **Mixin:** `EscapeTargetMixin`
- **Checked:** tested both ways.

### Linked rifts are not told when a rift is removed

- **Where:** `rift/registry/RiftRegistry.removeRift`
- **Cause:** `incomingEdgesOf` and `outgoingEdgesOf` return live views. `removeVertex` empties them before the loops run.
- **Suggested change:** copy both sets before `removeVertex`, as `moveRifts` does. This makes code run that never ran
  before, so these three changes belong with it:
  - `Rift.sourceGone`: use the `instanceof RiftBlockEntity` check that `targetGone` has.
  - `RestoringTarget.shouldInvalidate`: call `setTarget(NoneTarget.INSTANCE)` after `unregister()`, or the target keeps
    its dead link.
  - `RiftRegistry.removeLink`: see the check in `RiftRegistryMixin`.
- **Mixins:** `RiftRegistryMixin`, `RiftMixin`, `RestoringTargetMixin`
- **Checked:** the unlinking is tested both ways.

### Pending decay carries over into the next world

- **Where:** `world/decay/Decay.DECAY_QUEUE`
- **Cause:** the queue is static and never cleared. In single player it keeps the old world in memory, then runs against
  it.
- **Suggested change:** clear it when the server stops.
- **Fix:** `DimDoorsFixes.onServerStopped`

## Blocks

### Falling blocks crash the game when they land in fabric

- **Where:** `block/FabricBlock.canBeReplaced`
- **Cause:** it calls `context.getPlayer().isShiftKeyDown()`, but there is no player when a falling block lands. Explosion
  Overhaul makes this common, because it turns blasted fabric into falling blocks.
- **Suggested change:** start with `if (context.getPlayer() == null) return false;`.
- **Mixin:** `FabricBlockMixin`
- **Checked:** tested both ways.

## Data

- **Glazed terracotta cannot be rotated** ([#521](https://github.com/DimensionalDevelopment/DimDoors/issues/521),
  [#508](https://github.com/DimensionalDevelopment/DimDoors/issues/508)): the mod replaces the vanilla blockstates with
  single-variant ones. Delete `assets/minecraft/blockstates/*_glazed_terracotta.json`.
- **The Garment of Reality helmet recipe makes boots:** in `recipe/garment_of_reality_helmet.json`, change the result id to
  `dimdoors:garment_of_reality_helmet`. Tested.

## Bugs that affect balance

These are off by default here. The shipped numbers depend on them, so fixing them needs rebalancing.

### Link weights are rounded down

- **Where:** `api/util/math/MathUtil.weightedRandom`
- **Cause:** float weights are added up in an `int`. This is why most doors make a new dungeon instead of joining an
  existing rift.
- **Suggested change:** make `totalWeight` a float, then rebalance `newRiftWeight`.
- **Mixin:** `MathUtilMixin`

### Links only go deeper

- **Where:** `rift/targets/RandomTarget.receiveOther`
- **Cause:** `theta` runs from 0 to pi, so its sine is never negative and `negativeDepthFactor` is never used.
- **Suggested change:** run `theta` from -pi/2 to pi/2 and `phi` from 0 to 2 pi, then rebalance the factors.
- **Mixin:** `RandomTargetMixin`

## Noticed but not patched

- `world/pocket/VirtualLocation.fromLocation` passes `getY()` where z is expected. It is harmless today, because the
  method only uses the depth of that object.
- [#509](https://github.com/DimensionalDevelopment/DimDoors/issues/509) and
  [#494](https://github.com/DimensionalDevelopment/DimDoors/issues/494) have not been confirmed as fixed.
- [#497](https://github.com/DimensionalDevelopment/DimDoors/issues/497) and
  [#515](https://github.com/DimensionalDevelopment/DimDoors/issues/515) could not be reproduced.
