# Dimensional Doors Fixes

An addon for [Dimensional Doors](https://github.com/DimensionalDevelopment/DimDoors) 6.2.2 on Minecraft 1.21.1 (NeoForge).
It repairs dungeon doors, shader rendering, lost private pockets and several smaller bugs.

Dimensional Doors is required. Install this mod on the server and on every client. The gameplay fixes run on the server
and the visual fixes run on the client.

The fixes only switch on for Dimensional Doors **6.2.2**. With any other version the mod loads but changes nothing, so it
cannot clash with a release that contains its own fixes.

## What it fixes

### Dungeons

- Gold dimensional doors open dungeons instead of an empty room
  ([#459](https://github.com/DimensionalDevelopment/DimDoors/issues/459)). You choose which doors do this in the config.
- Gold doors placed before you installed the mod also work, as long as nobody has opened them. A door that has already
  been opened stays linked to its empty room. Break it and place it again.
- Torches and lamps light up a new dungeon. With mods that send chunks early, such as C2ME, players could arrive before
  the light was finished and never get the rest.

### Shaders (Iris)

For [#486](https://github.com/DimensionalDevelopment/DimDoors/issues/486):

- Portals no longer glow white. They use the shader pack's end portal effect.
- Doors around a portal are lit like ordinary doors.
- Pockets and Limbo no longer get an overworld sun, sky and clouds. This also works with the Euphoria Patcher mod.
- Outlines of distant overworld terrain no longer appear around a pocket that Distant Horizons is set to ignore.
- Dungeons are no longer almost black.
- Rift cracks have a valid surface direction, which shaders need for lighting.

![Before and after with Complementary Unbound and Euphoria Patches](docs/shader-comparison.png)

Nothing is tuned for one shader pack. The mod tells Iris what is being drawn, and the pack decides how it looks. See
[For shader pack authors](#for-shader-pack-authors).

### Rifts and pockets

- A private pocket that has lost its entrance is recovered, with everything in it, instead of locking the player out or
  being replaced by a new one.
- Players without a bed can leave Limbo when `tryPlayerBedSpawn` is on
  ([#526](https://github.com/DimensionalDevelopment/DimDoors/issues/526)).
- When a rift is removed, the rifts that led to it are told, so they do not keep pointing at an empty spot.
- Pending Limbo decay is forgotten when a world closes, so it cannot carry over into the next world you open.

### Crashes

- A falling block that lands inside fabric no longer crashes the game. It drops as an item. This happened after explosions
  in pockets with mods that throw blocks, such as Explosion Overhaul.

### Recipes and models

- The Garment of Reality helmet recipe makes a helmet.
- Vanilla glazed terracotta can be rotated again.

### Structure mods

- **Prefab** and **RPG Prefab Houses** cannot build over a dimensional door or pocket wall, or past the edge of a pocket.
- **RPG Prefab Houses** looks for the floor of a pocket instead of finding its roof.

## Settings

Server settings are in `config/dimdoorsfixes-server.toml`, or in the world's `serverconfig` folder if you override them
there.

| Setting | Default | Effect |
| --- | --- | --- |
| `dungeonDoors` | `["dimdoors:gold_door"]` | Doors that open dungeons. Use the id of the normal door item, such as `minecraft:iron_door`. Unlisted doors behave as Dimensional Doors intends. |
| `recoverPrivatePockets` | on | Recover private pockets with a missing entrance. |
| `limboWithoutBed` | on | Let players with no bed leave Limbo. |
| `sendLateLight` | on | Send light that is finished after a player arrives in a pocket. |
| `notifyLinkedRifts` | on | Tell linked rifts when a rift is removed. |
| `clearDecayQueue` | on | Forget pending decay when a world closes. |
| `protectPockets` | on | Refuse structures that would damage a pocket. |
| `ignorePocketRoof` | on | Find the floor of a pocket, not its roof. |
| `exactLinkWeights` | off | Experimental. Fixes a rounding bug, but doors then join existing rifts more often. |
| `fullRandomDirection` | off | Experimental. Fixes links that only ever go deeper, but many doors then lead to the overworld. |

The last two fix real bugs that Dimensional Doors is balanced around, so they change how dungeons connect.

Visual settings are in `config/dimdoorsfixes-client.toml`. Each player has their own.

| Setting | Default | Effect |
| --- | --- | --- |
| `portalMaterial` | on | Draw portals so shader packs recognise them. |
| `doorMaterial` | on | Tell the shader pack which door is being drawn. |
| `mapPocketDimensions` | on | Give pockets and Limbo suitable shader settings. |
| `pocketShaderDimensions` | `irons_spellbooks:pocket_dimension`, `minecraft:the_end` | Dimensions to copy shader settings from. The first one the pack knows is used. Reload the pack after changing it. |
| `pocketBrightness` | 0.35 | Extra light in pockets with shaders on, from 0 (none) to 1 (full night vision). Not used in Limbo. |
| `clearDistantDepth` | on | Hide leftover distant terrain in pockets that Distant Horizons is set to ignore. |
| `riftNormals` | on | Give rift cracks a valid surface direction. |
| `steadyRiftSpin` | on | Spin rifts at the same speed at any frame rate. |
| `pocketSkyShader` | on | Select the right shader for overworld-style pocket skies. |

## Known limits

- Dungeons are still darker with shaders on than without. Raise `pocketBrightness` if they are too dark for you.
- A shader pack with no setting for voids or caves uses its End look in pockets. Photon, for example, tints them purple.
- Distant Horizons draws distant terrain in every dimension by default. To turn it off for a pocket, add the dimension to
  `ignoredDimensionCsv` in its config, for example `dimdoors:personal_pockets`.
- Prefab's "Include Water In Overworld Dimension Only" setting also applies in pockets. That is how Prefab labels it, so
  it is unchanged.

## For shader pack authors

You can support Dimensional Doors directly. Your own entries always win over this mod's defaults.

- `block.properties`: add `dimdoors:dimensional_portal` to give portals their own look.
- `dimension.properties`: add `dimdoors:limbo`, `dimdoors:personal_pockets`, `dimdoors:public_pockets` and
  `dimdoors:dungeon_pockets`.

## For Dimensional Doors developers

You are welcome to use any of this. [UPSTREAM.md](UPSTREAM.md) lists each bug with its cause and a suggested change. Every
mixin carries the same notes.

## Building and testing

You need Java 21.

- `gradlew build` makes the jar in `build/libs` and runs the unit tests.
- `gradlew runServer -PserverTests` runs the in-game tests on a dedicated server. Delete `run/world` first, and accept the
  EULA in `run/eula.txt`.
- `gradlew runClient -PwithIris -Paudit` checks that every client fix applies, then closes.
- `gradlew runClient -PwithIris -Pshots=vanilla,before,after` takes comparison pictures. Put a shader pack in
  `run-client/shaderpacks` and select it in Iris first. Add `-Pterrain` for a normal world instead of a flat one, which
  Distant Horizons needs. Adding `-no-map` or `-old-depth` to `after` turns off the sky fix or the distant terrain fix.
- `gradlew runClient -PlightCheck=8 -PextraMods=<folder>` visits 8 new dungeons with a real client and compares its light
  with the server's. Add `-PlightFix=false` to turn the fix off.
- Add `-PwithPrefab` to load Prefab, or `-PextraMods=<folder>` to load other jars. With Prefab loaded, the test
  `playerwithoutbedcanleavelimbo` fails because Prefab cannot send its settings to a simulated player.

## License

[GPL-3.0](LICENSE). Not affiliated with the Dimensional Doors team.
