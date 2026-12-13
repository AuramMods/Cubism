# Auram planet development kit

This overlay targets a copy of Auram `caccffcf` on Forge 47.4.10, Minecraft 1.20.1 and Java 17. Use the base instance’s Embeddium, Oculus, GLA and Prism launch settings. The kit contains the matched changes and two optional world definitions.

1. Close the copied instance. Back up its mods, shaderpacks, configs, options, saves and Voxy data together. Keep players' pre-upgrade dimension definitions with their saves.
2. Compare the installed jars with the SHA-256 hashes in `sources.json`. Keep any jars that already match. Install the remaining bundled jars in the copy’s `minecraft/mods` directory and remove any superseded versions of the same mod. Replace the complete `shaderpacks/AuramBliss` directory with the bundled tree. Keep the instance's `AuramBliss.txt` shader options.
3. Keep Global Server Config from the Auram base. With the matched Neo-Voxy and AuramCore builds, Auram loads the server's LOD settings from `config/serverconfig/voxy-server.toml`. To keep custom settings from Neo-Voxy 0.4.70, copy those values from `config/voxy-server.toml` before launch. A standalone Forge server without the redirector uses `<world>/serverconfig/voxy-server.toml`.
4. If the instance or server uses Limited Chunks, open `config/limitedchunks.json`. In the `excludedtickets` object, include `"cubism_face_simulation"` and `"cubism_face_view"` in its `excludedtickets` array. Keep the existing entries. This lets a nearby player keep machines running across a fold when the five-minute cleanup runs.
5. For the seven-chunk flat planet `auram:planet`, copy `optional-save-datapacks/auram-cubism` into `saves/<world>/datapacks`. The optional `auram-noise-planet` directory adds a separate generated planet `auram:noise_folded`. Both packs are optional for mirrors. Keep the saved generator settings of existing planets.
6. Open the world using the existing Auram GLA launch configuration. With command permission level 2 use `/cubism enter auram:planet` or `/cubism enter auram:noise_folded`. Let the destination load. A player with a saved departure point can use `/cubism return`. Running return during pending entry cancels that entry.
7. For rollback, return players home and close the game and server. Archive the upgraded save, planet caches and matching artifacts separately. Restore all pre-upgrade directories from the same backup, then reopen the world. Keep the original shader option sidecar and any pre-existing planet provider.

## Compare a dimension with a planet

With cheats enabled as the singleplayer owner or as a level 4 operator, run any of the following commands. Press Tab after `/cubism mirror ` for the list of loaded dimensions. Each command creates a separate pack in the save. Choose a fresh destination ID for each planet.

```mcfunction
/cubism mirror minecraft:overworld auram:terra35 35 64
/cubism mirror minecraft:the_nether auram:inferno 17 16
/cubism mirror midnight:the_midnight auram:midnight 17 16
/cubism mirror twilightforest:twilight_forest auram:twilight 17 16
```

The last two numbers specify the width of each face in chunks and the rounding radius in blocks. The mirror generates fresh terrain from the seed. Builds and progression stay in the source dimension. For a flat source, omit the rounding argument. Its layers keep square edges. Custom generators such as Twilight Forest contribute their biomes on Overworld noise, with custom structures omitted.

Reopen the world or restart the server once after creating the packs, then use `/cubism enter auram:terra35` and `/cubism return`. Keep the mirror ZIPs in the save and use the same Cubism build on both sides. The client needs the source dimension and rounding settings from the server before choosing its shaders.

For Chunky, run `/cubism pregen auram:terra35 chunky`. Select the world and square shape, then run each face’s `corners` command and `/chunky start`. Wait for each face to finish. The six squares cover the nominal surface. Flying near the edge can still trigger new generation. Use `/cubism enter` for the first landing. Cubism also has a built-in queue. Use `/cubism pregen auram:terra35 surface` and `/cubism pregen auram:terra35 status` to start and check it.

## Regional weather

The regional weather and dedicated server build of AuramCore has the same version label as the original 1.0.413 jar. Check its hash in `sources.json` on the server and client. Overworld and Twilight Forest planets have their own local weather. To test a storm with command permission level 2, run these commands while standing on one of those planets.

```mcfunction
/weather resume
/weather speed 8 100
/weather affect precipitation 100 10 180
```

Allow time for the storm to develop. `/weather clear` hides the effect for your client. `/weather resume` shows it again. To remove your modifiers on this planet and return the simulation to normal speed, use `/weather affect reset` and `/weather speed 1 1`. The Nether and Midnight mirrors keep their dry profiles.

## Dedicated Forge server

Install the same Cubism, AuramCore, Neo-Voxy and Optics jars on the server. Install the lighting companion and shader tree on clients only. For the Auram server copy tested here, retain GuideME for AE2 and exclude SimpleCustomEarlyLoading, AuramLaunchEarly, HoldMyItems, Soft Imprints, Sound Physics Perfected and MC2 Interactive Foliage from the server mods. Wet Sand references Mojang’s Narrator logger at startup. Include the Prism Minecraft 1.20.1 library `com/mojang/text2speech/1.17.9/text2speech-1.17.9.jar` in the server's `-DlegacyClassPath` alongside Forge's libraries. The macOS rehearsal prepended the absolute jar path and a colon to that property in a copy of Forge’s `unix_args.txt`.

On the server, add `"touch_n_motion"` to the `both` array in `config/mods_optimizer/mods-database-override.json`. Keep the other entries. If Mods Optimizer has already disabled Touch’n Motion, restore its `.jar` filename. The client requires its `hands_v3` network channel.

Dimensional Doors 5.4.4 generated different block and item registries in the two launch environments. For a fresh multiplayer fixture, start the server and client separately, close both and save their console logs as `server.log` and `client.log`. Run the following in that directory to get the common door list as JSON.

```sh
python3 - <<'PYTHON'
from pathlib import Path
import json, re

def doors(log):
    return set(re.findall(r'DimensionalDoorBlockRegistrar.*Registering: (\S+)',
                          Path(log).read_text(errors='replace')))

print(json.dumps(sorted(doors('server.log') & doors('client.log')), indent=2))
PYTHON
```

On this build the result contained 296 IDs. In `config/dimdoors-config.json5` on both sides, set `doors.doorList.mode` to `"ENABLE"` and paste the array into `doors.doorList.doors`. Restart both sides. For existing worlds, preserve their registered door IDs when matching a server and client. Changing the list can remove blocks already in a save.

## Source and integrity checks

`sources.json` identifies the editable commits for Cubism, AuramCore, Neo-Voxy, Optics, and the Auram pack. `SHA256SUMS` covers every other kit file. The Cubism checkout contains docs/AURAM_DEVELOPMENT.md, docs/AURAM_RENDER_VERIFICATION.md and docs/AURAM_PLANET_PERFORMANCE.md.
