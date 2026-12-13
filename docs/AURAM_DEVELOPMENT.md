# Building the Auram planet fixture

## AuramCore 1.0.413 mirror preview

Use [the archive instructions](../distribution/INSTALL.md) for installation, weather commands, server setup and rollback. The [build manifest](../distribution/auram.json) lists the full Git revisions and SHA-256 digests. This preview uses Auram `caccffcf`. From the original test base `723c62b9`, the only changes were two AuramBliss includes and the Limited Chunks configuration. The jars and shader tree must travel together. Two different Core builds can both display 1.0.413.

| Component | Source | Build or input |
| --- | --- | --- |
| Cubism | `32e5e3d` | `./gradlew --offline build` on Java 17. See [the build instructions](../README.md) for Sable. |
| AuramCore | `85455ae1` | Run `./gradlew --offline jarJar test "-PauramAdaptJar=$PACK/minecraft/mods/AuramAdapt-3.0.11.jar"`. Copy `build/libs/auram-1.0.413-all.jar` as `AuramCore-1.0.413.jar`. |
| Neo-Voxy | `5515a5d3` | Use the 0.4.82-beta.1 jar from the base pack. To rebuild it, run `./gradlew --offline test slimJar` in `editions/forge-1.20.1-client`. |
| Lighting companion and Optics | `e2322971` and `b46f357f` | The base pack supplies `auramphoton-compat-0.1.0-dh333.jar` and `OpticsPortals-0.1.15.jar`. |
| AuramBliss and planet datapacks | `88d68158` and `32e5e3d` | The assembler reads the shader tree from Auram and the two optional datapacks from Cubism at the pinned commits. |

Set `PACK` to the Auram Git checkout containing `minecraft` and `MODS` to the folder with the five jars named under `mods` in the manifest. Run these commands from Cubism. If a rebuilt jar has a different hash, use `--profile` with a copy of the manifest that records the new sources and hashes. Test that combination on a copy before using it in a save.

```sh
python3 distribution/package.py --pack "$PACK" --mods "$MODS" --output build/distributions/planet.zip
shasum -a 256 build/distributions/planet.zip
```

Two assemblies of the pinned inputs produced SHA-256 `60465a2642009b9d33f904c07bba7027f97412cc7ee943a44c52660a757ec93b`. The archive contains 1,008 checksummed files. The optional-profile dry run for Auram build 2004 verified 996 shader files, 1,005 inherited files and nine staged files in a disposable checkout. The local preview installs the jars directly. The dry run staged Cubism and the updated Core jar as optional downloads. The installer, source manifest and checksums are the only archive entries that changed after the in-game runs.

### Full-pack save and rendering checks

The ordinary control started with seed `84756342`, three vanilla dimension definitions and a barrel holding 37 diamonds in the Overworld. The full pack expands the dimension registry on load. After two loads, all 37 ordinary definitions matched the control without Cubism, including the Witchery dream biome settings. The upgraded save also had `auram:planet` and `auram:noise_folded`. The rollback restored 13,880 file hashes, including 90 Voxy paths. The original barrel survived and the temporary planet barrel disappeared. The run covered 17 hidden snapshots and three Voxy databases.

The existing planet save included a seven-chunk flat planet and four generated mirrors. The upgrade added a barrel containing 37 diamonds, reopened the save and checked its contents. The rollback restored 52,244 files, including 1,507 Voxy paths. The restored client entered the flat planet and `auram:terra35` and returned home. The saved seed, original generators and four mirror ZIPs survived. The temporary barrel was absent. The client reported zero GL errors in 28 in-world snapshots and one snapshot taken between closing and reopening the save. All 132 Voxy SQLite databases across the backup, upgraded copy and restored copy passed `quick_check`.

### A player across the fold during chunk cleanup

On the dedicated server, seed `792056235`, a player at (59.10, 81, 0.5) on UP received smoke from the EAST furnace at (578, 71, 0). Limited Chunks 4.1 scheduled cleanup when the furnace chunk loaded before login. Five minutes later it removed the `cubism_face_view`, `cubism_face_simulation` and `forced` tickets for chunk (36, 0). The server reported the block position unloaded even though `/forceload query` still showed it marked. Toggling force loading by hand recovered the first run. A separate one-client control reproduced the loss with ticket logging enabled.

Auram `cf1b3fa3` excludes both player-owned face tickets from that sweep. The two-client replay used this configuration with ticket logging enabled. The traveler walked from UP to EAST and back in survival, disconnected and rejoined. While the traveler stood still on UP, the server removed the forced ticket. The furnace advanced from 12 ingots just before cleanup to 22 at the last stationary check, 387 seconds and 7,296 game ticks after server readiness. The traveler kept the same Vapor session and exactly one furnace source throughout those checks.

The observer visited the ordinary Twilight Forest, Nether and Overworld. Each visit showed only local sources and cleared the planet layout and surface. The traveler kept the EAST source. The server restarted with 25 ingots in each of the planet and Overworld furnaces. Both clients rejoined. The traveler returned to (55.5, 122, 0.5), entered the planet again and died there. The final save placed both players in the Overworld with 30 ingots in each furnace. Both planet cache databases passed SQLite checks. The audit verified 2,028 installed file copies and 18 hidden snapshots with zero GL errors. Both clients used AuramBliss, the Iris Voxy pipeline, compute Vapor and GLA 4.6 Metal at 800 × 450. The server used view and simulation distances of three. Each client used a view distance of three and a simulation setting of two.

### Water and world shutdown

On Core `85455ae1`, the packed depth and stencil copies matched pixel for pixel at 870 × 490 and 979 × 551. With the near mesh delayed, translucent water changed 2,141 and 2,719 depth samples during compositing. Draining the water reduced the difference to zero. The client released the mesh, reloaded AuramBliss, returned to the Overworld, closed the world, reopened it and closed it again. All 1,011 runtime files matched their expected hashes.

That route previously crashed on exit with a `ConcurrentModificationException` in `JeiSearchCatalog.prepare`. Opening the title screen could start an item registry scan while Forge was still restoring the registries. Core now prepares the JEI catalog and plugins at the end of a client tick with the level closed and the title visible. On both exits the server logged that it had saved all dimensions before JEI prepared 75,385 ingredient IDs.

The stock client and this replay each logged one `GL_INVALID_VALUE` from `glTexImage2D` and 19 from `glGetUniformLocation` before the first playable snapshot. The in-world depth probes reported GL error zero. Two separate launches failed earlier, one in KubeJS `GeneratedData.get` with a null buffer on the server and one while rendering a system toast during client resource loading. Both launches succeeded on retry. The successful runs used `-Dmax.bg.threads=3`. The cause of those intermittent startup failures is unresolved.

### Roof, smoke and colored lighting

The following checks used Core `2ce1df25`, the build immediately before the JEI change.

With the near roof mesh held back for 994 server ticks, empty cache depth was 1.0. The restored near roof was 33.20 blocks away and the cached roof was 33.06. After opening the roof, both views showed the yellow floor at 48.32 and 48.42 blocks respectively. The mixed sample contained 2,959 regular pixels and 4,595 Voxy pixels with zero overlap. All 17,472 roof pixels and 3,003 floor pixels in the visibility masks stayed visible. Both renderers picked up the new blue floor after the edit.

The three-face corner replay compared four images of a burning furnace with a green lamp on SOUTH. Switching Vapor on and off isolated the smoke from lamp bloom. A concrete shade screened the lamp. Across 24,976 plume pixels, the lamp increased green relative to red by 5.56 levels. Among 479 plume pixels where the background varied by less than three levels per channel, green increased by 2.91. The wider crop got darker as the plume moved. Two earlier unshaded views had too few stable pixels to measure the effect reliably.

After a resize and a switch from compute to raster FloodFill, the client moved beyond regular chunk range. Voxy supplied the furnace, lamp and wall. Removing and replacing the lamp changed the cached material from 196 to 0 to 196 on both CPU and GPU. Compute Vapor reported 433, 430 and 431 occupied cells. With regular depth clear and cached terrain present, 149 pixels around the plume changed by more than 16 levels when Vapor was toggled. The sky control had zero. Direct and packed depths came from different frames, with a maximum difference of 0.00936. All 1,011 installed file hashes matched after return to the Overworld.

### Local storms

The regional weather replay used the full client on the regional Core build `462e4877` and a reduced client for the zero-density daily cloud setting. Regional precipitation rose from 0 to 1 on the flat planet, stayed at 1 across a fold, and returned to 0 after `/weather affect reset` followed by `/weather affect precipitation -100 10 90`. Hiding rain affected the local view while the server field stayed at 1. At Y 188 and 304 the camera cleared the rain streaks. The Overworld and Twilight mirrors accepted the storm. Nether and Midnight returned the unsupported value of −1 and kept their dry skies. Use the regional reading to distinguish these cases even when vanilla reports rain globally.

## Dimension mirrors and larger faces

[Create a mirror and select the Chunky regions](../README.md#make-a-planet-from-an-existing-dimension). The network protocol is 6. A player saved inside a mirror needs its source shader profile before Oculus builds the first pipeline. On a direct login to `auram:inferno`, the client installed the layout before Oculus opened the Nether programs. Existing planets without the new fields use 16 blocks of rounding and their own shader lookup.

With seed `472001`, a dedicated Forge 47.4.10 server created and reopened four mirrors alongside their sources. The Overworld supplied Tectonic, Terralith and Biomes O’ Plenty terrain, the Nether produced soul sand valleys, and Midnight produced nightstone and fungi forest. Twilight Forest supplied its biomes on Overworld noise. Its custom generator and structure placement do not run on the mirror. A separate water-flat save retained the source layers after restart and generated a dry arrival deck on its mirror.

### Full Auram client

A disposable copy of an existing Auram save loaded 609 mods plus the capture probe. It visited the original dimensions and their four mirrors with AuramBliss, GLA 4.6 Metal, Neo-Voxy and compute Vapor. The initial landings took about 40 seconds for the Overworld, 12 for the Nether, two for Midnight and three for Twilight Forest. The same local coordinates and camera angles can show different terrain in the two views. World generation samples the folded layout.

The client used 1280 × 720, six logical processors, a 20 GB heap, view distance 3 and simulation distance 2. Each moving sample covered 90 frames. Times are milliseconds. Other processes were active on the M4 Max. These samples describe the mirror preview before the regional weather changes. The compute timer reported zero, so the table gives frame time and render-thread CPU time.

| Mirror | Frame median / p95 | Render CPU median / p95 | Mean server tick |
| --- | ---: | ---: | ---: |
| Overworld, 35 chunks | 17.56 / 29.96 | 17.44 / 27.01 | 29.40 |
| Midnight, 17 chunks | 12.02 / 26.05 | 11.75 / 20.78 | 9.57 |
| Twilight Forest, 17 chunks | 13.61 / 23.22 | 12.87 / 20.11 | 55.91 |

The Twilight Forest sample fell below 20 TPS. No fixed performance budget was set for the shared host. [Earlier cold and warm measurements and isolated effect costs](AURAM_PLANET_PERFORMANCE.md)

### Chunky and Neo-Voxy

`auram:terra35` has 560-block face edges and a 64-block rounding radius. The six square Chunky tasks used X centers 0, 1088, 2176, 3264, 4352 and 5440, Z center 0, and a 280-block radius. On four logical processors with a 3.5 GB heap, the tasks took 19 minutes 14 seconds in total while other clients were active. The saved regions contained 8,214 full chunks and 35 biome IDs including underground biomes. The separate seven-chunk run used extra padding and produced 1,350 full chunks. Both planet Voxy databases passed SQLite integrity checks.

Those six squares cover the nominal faces. A view near a fold also needs the adjacent strips and a border of terrain outside each square. A cold direct teleport to orbit stalled the seven-chunk server for 289 seconds while generating terrain. On the large planet, a partially loaded edge initially exposed caves through the sea. At 3 seconds the client had 1 of 121 nearby chunks, at 15 seconds 116, and at 45 seconds 117. The view filled in as chunks arrived. Use `/cubism enter` for the prepared landing and allow time for the first visit to new terrain.

### Warm moving frame times

The reduced M4 Max replay used 1280 × 720, three logical processors, a 5 GB heap, view and simulation distances of 5, GLA 4.6 Metal, AuramBliss, and Neo-Voxy at 64 sections with server distant generation disabled. Each 90-frame sample followed 32 seconds at the view and moved four blocks with a 12-degree turn. Values are median / p95 milliseconds. The two planets sampled different terrain. The large face was mostly ocean and the small face was forested.

| View | 7 chunks, 16-block rounding | 35 chunks, 64-block rounding |
| --- | ---: | ---: |
| Center | 11.76 / 17.97 | 14.91 / 26.42 |
| Edge | 13.28 / 17.66 | 13.73 / 21.79 |
| Corner | 12.27 / 19.37 | 16.36 / 29.34 |
| Orbit | 7.51 / 14.30 | 5.78 / 9.14 |

The ordinary Overworld measured 9.72 / 16.68 ms. Other views on the 35-chunk planet measured 20.31 / 31.87 ms at a river, 10.04 / 14.96 ms over highlands and 20.16 / 28.62 ms on the coast. All sampled frames reported zero GL errors. Host load, terrain, diagnostic readbacks and cache coverage vary between runs.

## Earlier development archive for Auram `04a262c7`

The preview pairs Cubism `9249cb3`, Neo-Voxy `2b9542ab`, AuramCore 1.0.410 (`91a138da`), Optics 0.1.15, AuramAdapt 3.0.11 and JEI 15.20.0.129. Core includes the Nature's Aura and JEI tooltip fixes. Cubism includes the Blueprint, AsyncParticles, Swinging Lanterns and Smooth Third Person Camera fixes and the revised mouse controls. Two assemblies from the pinned files matched SHA-256 `3244373cba14615ce194182bc68ef4dbb6d9a2cb6e1c9d9f00bcd56cc6a2668e`. [Source and jar pins](../distribution/auram.json) · [Development archive](../build/distributions/Auram-Planet-Forge-1.20.1-9249cb3-2b9542ab-91a138da-preview.zip)

### Atum save and camera compatibility

Smooth Third Person Camera can add a `Camera` receiver ahead of the three coordinates that Cubism adjusts. A disposable copy with the redirect applied first reproduced the first-frame crash. The fixed client crossed UP/EAST and returned with both call signatures. The two runs verified 2,031 file hashes.

In `atum-camera-save-installed` the unmodified camera mods produced the receiver-first signature. The survival player reopened a disposable save in Atum, entered `auram:planet`, reopened on the planet and used `/cubism return`. The stopped save placed the player back at (−98.26, 146, 345.16) in `atum:atum`. All 14 hidden AuramBliss snapshots reported GL error zero and 1,021 file hashes matched. This run used Auram’s installed Neo-Voxy `62fddfc2…`. The archive pins `543816a3…` for per-face native lighting and server LOD edits. Both jars carry the version 0.4.81-beta.1.

Earlier isolated runs verified the other launch fixes. With Cubism `51637c1`, Embeddium folded Swinging Lanterns’ assembled bounds in both culling loops. With Cubism `4b81254` and Blueprint present, the patched AuramCore grafted Golden Leaves and saved the world.

### Matched archive on reduced Forge instances

In `dedicated-jei-410-restart` one player walked across UP/EAST both ways with a single furnace in the same Vapor session. Reconnecting started a fresh session and recovered the source. A second player visited Twilight Forest, the Nether and the Overworld. Both players rejoined in the correct dimensions after a dedicated restart. The traveler returned to (55.5, 122, 0.5) in the Overworld, entered the planet again and respawned at home after dying. The stopped save contained 35 iron ingots in each furnace. Both planet cache databases passed SQLite `quick_check`. All 18 hidden Bliss snapshots reported GL error zero and 2,028 file copies matched.

Auram’s optional-profile dry run on disposable preview `53d1c4bb` checked 996 shader files, 1,005 inherited files and nine staged files. It staged Cubism and Neo-Voxy under `optional/planet/mods`, inherited AuramCore from the base and previewed build 1986. All 61 shader option values matched the live instance at rehearsal time.

In `reduced-jei-410-fields`, compute FloodFill raised green relative to red by 6.224 display values across 12,180 isolated corner plume pixels. After switching to raster FloodFill and unloading the furnace's regular client chunk, Voxy owned the center depth. Removing and replacing the lamp changed its cached material from 196 to 0 and back on the CPU and GPU. Compute Vapor kept 114 occupied cells at all three checkpoints. Toggling smoke moved 117 plume pixels and zero control pixels by more than 16 color levels. The hidden client returned home with GL error zero and verified 1,018 file hashes.

The `look-410-kit-ordinary` rehearsal enabled the planet in a copy of an ordinary save, reopened a new barrel with 37 diamonds and returned to the original Overworld. Rollback restored 1,062 files, including 46 Voxy paths. The restored client reopened the original barrel without the planet dimension. The upgraded and restored runs wrote identical ordinary level definitions, including Blueprint's wrapper around each original vanilla biome source. All four Voxy databases passed SQLite `quick_check`.

The `look-410-kit-planet` rehearsal upgraded an existing seven-chunk planet. All 15 original inventories and the new 37-diamond barrel survived reopening. Rollback restored 3,610 files, including 200 Voxy paths. The restored save kept the original generator and inventories and returned the new barrel's location to air. All nine Voxy databases passed SQLite `quick_check`. Across both save rehearsals, 30 hidden Bliss snapshots reported GL error zero.

## Earlier development archive for Auram `35c9c75e`

That manifest paired Cubism `45441f1` and Neo-Voxy `2b9542ab` with AuramCore 1.0.409 and Optics 0.1.15. The Cubism jar includes the Blueprint launch fix. A reduced client loaded it with Blueprint 7.1.3, the stock Auram Voxy jar and AuramAdapt 3.0.11, walked across UP/EAST both ways and returned to the Overworld. Dedicated Forge loaded the same Cubism jar with the preview Voxy, both with and without Blueprint. Rebuilding Cubism reproduced the jar copied into Auram for testing. Independent preview assemblies matched SHA-256 `e670940fc0303163af95a44c3640515af76623b5a6116641e0047d86b7db1ca6`. [Source and jar pins](https://github.com/AuramMods/Cubism/blob/a9502f6/distribution/auram.json) · [Blueprint hotfix archive](../build/distributions/Auram-Planet-Forge-1.20.1-45441f1-2b9542ab-core409-preview.zip)

The hotfix passed Auram’s optional-profile release dry run in disposable preview `a31e68ef`. It verified all 996 shader files and staged the two planet jars under `optional/planet/mods`.

The following Core 1.0.409 replays used the first archive with Cubism `8c5989a`. [Preceding source and jar pins](https://github.com/AuramMods/Cubism/blob/661e0a3/distribution/auram.json) · [Preceding Core 1.0.409 archive](../build/distributions/Auram-Planet-Forge-1.20.1-8c5989a-2b9542ab-core409-preview.zip)

In `reduced-core409-fields`, compute FloodFill raised green relative to red by 6.267 display values in the isolated corner plume. After switching to raster FloodFill and moving until the furnace's regular client chunk unloaded, Voxy supplied the center depth. Removing and replacing the lamp changed its cached material from 196 to 0 and back on the CPU and GPU. Compute Vapor held 94 occupied cells at all three checkpoints. Toggling smoke changed 119 sampled plume pixels by more than 16 color levels and zero comparison pixels. The hidden GLA 4.6 Metal client returned to the Overworld and verified all 1,010 installed file hashes after exit.

The `core409-candidate-kit-ordinary` replay started with the pack's stock jars and an ordinary Overworld. It added a seven-chunk planet, preserved the original Overworld barrel, and reopened the new planet barrel with its 37 diamonds. Rollback restored 1,056 file hashes, including 46 Voxy paths, and reopened the original Overworld without the planet definition. The five Voxy databases passed SQLite `quick_check`. Both clients exited without a foreground activation. The restored stock client shut down cleanly.

The `core409-candidate-kit-planet` replay upgraded an existing seven-chunk planet from the patched Core 1.0.404 preview. All fifteen original barrel inventories and the new test barrel survived reopening. Rollback restored 3,610 file hashes, including 200 Voxy paths. The restored client found the original inventories, an empty upgrade site and the same saved planet generator. All nine Voxy databases passed SQLite `quick_check`. The two save rehearsals produced 30 hidden snapshots with GL error zero.

The ordinary-world captures used the same camera and different distant-generation settings. The upgrade ran with distant generation disabled. The restored stock profile enabled it.

In `dedicated-core409-restart`, the traveler walked across UP/EAST in both directions with one EAST furnace source and the same Vapor session. Reconnecting recovered that source in a new session. The observer visited Twilight Forest, the Nether and the Overworld while the traveler stayed on the planet. Each ordinary level kept its own sources and received neither the planet layout nor the orbital surface data.

Both clients rejoined after the dedicated restart. The traveler recovered the planet and furnace, returned to the saved Overworld departure, then respawned in the Overworld after dying on a second trip. The saved seven-chunk planet, both player dimensions and both furnace inventories matched the replay. Both planet Voxy databases passed SQLite `quick_check`. The stopped clients recorded 19 snapshots with GL error zero on GLA 4.6 Metal, and all 2,025 deployed file copies matched the archive and base jar hashes.

In `reduced-core409-motion`, walking and flying crossed UP/EAST in both directions with compute FloodFill. Both walking crossings also passed with raster FloodFill. Each turn retained one furnace source and its Vapor session. All three sampled light cells kept their RGB values through each turn. Continuous flight carried the camera from UP to NORTH and out of the furnace's regular chunk range. Compute Vapor still held 374 occupied cells. Both Voxy depth attachments remained populated after resizing and reloading Bliss. Across 3,530 consecutive-frame comparisons, the shader's previous Voxy projection agreed with the preceding frame's reconstructed projection within 0.00000462.

The disposable optional-profile preview `036082d5` verified all 996 shader files and staged Cubism and the matching Neo-Voxy under `optional/planet/mods`. Auram's release script previewed build 1973.

## Earlier development archive for Auram `6a43a94e`

The preceding manifest pairs Cubism `8c5989a` and Neo-Voxy `2b9542ab` with the pack's AuramCore 1.0.404 and AuramAdapt 3.0.10 releases. The slim Neo-Voxy jar comes from the source revision merged in Voxy PR #15. The AuramBliss tree, lighting companion, and Optics 0.1.14 are shared with the preceding preview. Two assemblies matched SHA-256 `4f4f0557099283827ce2e0a742b90b55c40b05f8377d9e360a281a3a086c3f45`. [Source and jar pins](https://github.com/AuramMods/Cubism/blob/9fd1f25/distribution/auram.json) · [Core 1.0.404 archive](../build/distributions/Auram-Planet-Forge-1.20.1-8c5989a-2b9542ab-core404-preview.zip) · [Voxy PR #15](https://github.com/AuramMods/voxy/pull/15)

The field, save, roof, and dedicated replays below used the preceding preview with Neo-Voxy `8e1fedcb`. The folded cache refresh, generated ocean, and existing-planet rollback checks below used the later Core 1.0.404 archive with Neo-Voxy `2b9542ab`. [Preceding preview manifest](https://github.com/AuramMods/Cubism/blob/ab7c124/distribution/auram.json)

The reduced `reduced-core404-fields` replay used the instance's shader options and ran with Optics installed on GLA 4.6 Metal. Compute FloodFill raised green relative to red by 6.176 display values in the isolated plume near the three-face corner. After switching to raster FloodFill, Voxy supplied the center depth with the machine's client chunk unloaded. Direct depth and packed depth sampled on separate frames differed by at most 0.000254.

Removing and replacing the lamp changed the settled cached material from 196 to 0 and back on the CPU and GPU. Compute Vapor kept 94 occupied cells in each read. Switching smoke off changed 120 sampled plume pixels by more than 16 color levels and zero comparison pixels. The client returned to the Overworld with GL error zero. All 1,010 installed file hashes still matched after it exited.

The disposable optional-profile preview `d1ddf95c` verified all 996 shader files and staged the Cubism and Neo-Voxy jars under `optional/planet/mods`. Auram's release script previewed build 1963.

The `core404-kit-planet` replay upgraded a stopped seven-chunk planet from the Core 1.0.401 archive. After reopening, the planet retained its generator and thirteen original barrel inventories. The new barrel held 37 diamonds. Rollback restored 3,595 file hashes, including 185 Voxy paths. A fresh client reopened the restored planet and found the original barrels and an empty upgrade site. All nine checked Voxy databases passed SQLite `quick_check`.

The `core404-kit-ordinary` replay added the opt-in planet to an ordinary save with the stock Core 1.0.404 and Neo-Voxy 0.4.81 jars as its starting point. The new barrel survived reopening. Rollback restored 1,056 file hashes, including 46 Voxy paths, and recovered the original Overworld generator and barrel. All five checked Voxy databases passed SQLite `quick_check`. The restored stock client logged its known Forge config cast exception after all dimensions saved. All 30 Bliss snapshots across both save rehearsals reported GL error zero.

### Regular and cached terrain under Bliss

In `reduced-core404-roof-handoff`, the roof disappeared when Voxy ingestion was disabled and its regular mesh was withheld. Releasing the regular mesh restored it. After Voxy ingested the scene, both renderers placed the roof about 33 blocks away. Cutting the roof exposed a floor about 48.5 blocks away.

The mixed capture retained 8,079 of 8,080 sampled roof pixels and all 3,099 sampled floor pixels shared by the regular-only and cached-only captures. No sampled roof pixel showed the floor color. Voxy drew the repainted floor after the block edit, and regular terrain drew the same blue floor after a Bliss reload. The hidden client returned to the Overworld with GL error zero and 1,010 matching runtime file hashes. The separate water replay below used the Core 1.0.401 archive.

### Dedicated restart and ordinary dimensions

In `dedicated-core404-restart`, a player walked across UP/EAST in both directions and kept one EAST furnace source in the same Vapor session. Reconnecting in the same client recovered the source in a fresh session. The second player visited Twilight Forest and the Nether while the traveler stayed on the planet. The ordinary levels received only their own sources and neither planet layout nor orbital surface data.

Both players rejoined after a dedicated restart. The traveler recovered the planet and furnace, returned to the saved Overworld departure, and respawned in the Overworld after dying on a later trip. The stopped save preserved the seven-chunk planet and both furnace inventories. Both planet Voxy databases passed SQLite `quick_check`. All 18 snapshots reported GL error zero on GLA 4.6, and all 2,025 runtime file copies matched the archive and its base jars after shutdown.

### Folded cache refresh and generated ocean

In the warm and cold `auram:noise_folded` replays, Voxy refreshed the EAST lamp cache at the first checkpoint after removal and replacement while the client was on UP. The preceding Voxy build still held the old material at those checkpoints. The cold replay started without the planet Voxy cache. The original furnace remained active, Vapor kept 134 occupied cells, and the cached FloodFill material read 196, 0, then 196 on the CPU and GPU. The traveler reopened the furnace inventory and returned to the Overworld. The ordinary-world lamp edit also refreshed. The Forge test suite passed with one skipped.

The first ocean capture showed a rectangular water band because the disposable probe treated chunk X = −1 as both a real column and its default delay value. It excluded that column from Voxy's near coverage while Embeddium still drew its water. The GPU fragment trace placed both water surfaces in storage section (−1, 3, −2). With the probe corrected, the same camera, water reflections and 85% render scale produced zero overlapping pixels in the 14,080-pixel band sample. With the column deliberately delayed, all 14,080 pixels instead had a cached water front. Releasing the delay restored the original regular water depth at every sampled pixel. Both isolated controls passed. The hidden GLA 4.6 Metal client returned to the Overworld and verified all 1,010 runtime file hashes after shutdown.

### Existing-planet rollback on the patched Core 1.0.404 preview

The `core404-edit-priority-kit-planet` replay upgraded a disposable seven-chunk planet from Neo-Voxy `8e1fedcb` to `2b9542ab`. The fourteen original barrel inventories survived, and a new barrel holding 37 diamonds persisted after reopening the upgraded save. Restoring the backup recovered all 3,602 file hashes, including 192 Voxy paths. A fresh client loaded the restored planet, found the original barrels and an empty upgrade site, and returned to the Overworld. The stopped saves retained the same seed and planet generator. All nine checked Voxy databases passed SQLite `quick_check`, and all 17 hidden Bliss snapshots reported GL error zero.

The same archive passed Auram's release dry run against pack revision `6a43a94e` in the disposable optional-profile preview `18728a7c`. The preview verified all 996 shader files and staged the two planet jars under `optional/planet/mods`.

## Earlier development archive for Auram `20cd8311`

This archive pairs Cubism `8c5989a` and Neo-Voxy `8e1fedcb` with AuramCore 1.0.401 at `1d3a53dd`, AuramBliss, the lighting companion, and the support jars from the committed Auram pack. Two assemblies matched SHA-256 `7637227805c7ed0f2881e9872493432c0d59814adc3b0140e5fd1a2c383e1171`. [Original source and jar pins](https://github.com/AuramMods/Cubism/blob/fc8b917/distribution/auram.json) · [Core 1.0.401 archive](../build/distributions/Auram-Planet-Forge-1.20.1-8c5989a-8e1fedcb-core401-preview.zip)

The reduced `reduced-core401-native-daylight-fields` replay used the same saved shader options as the preceding fixture. With compute FloodFill, the lamp raised green relative to red by 6.204 display values in the isolated smoke at the three-face corner. After switching to raster FloodFill and moving past regular chunk range, Voxy supplied the sampled center depth. The direct and packed depth reads differed by at most 0.000236 across three frames.

Removing and replacing the lamp changed the cached material from 196 to 0 and back on the CPU and GPU. Compute Vapor retained 94 occupied cells in each sample. The final composite changed 113 plume pixels by over 16 color levels when smoke was toggled, with zero such changes in the comparison crop. The hidden client returned to the Overworld with GL error zero and retained all 1,009 installed file hashes. This field preview used the reduced stack without Optics.

The disposable optional-profile preview `fd2d9043` verified all 996 shader files and staged the Cubism and Neo-Voxy jars outside the active mod directory. Auram's release script previewed build 1955.

In `reduced-core401-directional-lpv`, an enclosed lamp sent light through a right-angle bend and across UP/EAST. The flat control and folded regular terrain matched exactly. At the receiver, air passed RGB `(167, 102, 24)`, a top slab passed `(129, 79, 18)`, and a bottom slab and solid stone blocked all three channels. After the gate's client chunk unloaded, the cached top and bottom slabs reproduced the regular results with both compute and raster FloodFill. The cache's CPU and GPU material reads agreed for the lamp and both slabs. All 16 light reads reported GL error zero.

### Regular and cached terrain under Bliss

The reduced `reduced-core401-native-daylight-roof-handoff` client used the pinned archive with `DH_OVERDRAW_PREVENTION=false`. With ingestion disabled and the regular EAST roof withheld, the regular, Voxy opaque and Voxy front depth values were clear at the roof sample. Releasing the mesh recovered the original roof. After ingestion, regular and cached views both placed the roof 33.0 blocks away. Cutting an opening exposed the floor about 48.5 blocks away.

With one regular column withheld, the mixed capture preserved all 8,056 sampled roof pixels and all 3,097 sampled floor pixels shared by the regular-only and cached-only captures. Voxy drew the repainted floor blue after the edit. Regular terrain showed the blue floor after reloading AuramBliss.

The `reduced-core401-native-daylight-water` client used the same archive and option. Both renderers put the water surface about 50 blocks from the camera and the basin floor about 60.5 blocks away. Cached opaque and front depth differed at 2,203 sampled pixels before resize and 2,674 after resize. Draining the basin brought both channels to the floor, and regular terrain recovered the drained floor after shader reload. Direct texture and framebuffer reads agreed in the tested depth attachments.

Both reduced clients returned to the Overworld with AuramBliss active and GL error zero. Each verified 1,009 installed file hashes after shutdown.

### Dedicated restart and ordinary dimensions

The `dedicated-core401-native-daylight-restart` server and two hidden clients used the same archive. The traveler walked across UP/EAST in both directions and retained one EAST furnace source in the same Vapor session. Reconnecting recovered that source in a fresh session. While the traveler stayed on the planet, the observer visited Twilight Forest and the Nether and returned to the Overworld. Each ordinary dimension kept its own field state and received only its local sources.

Both clients rejoined after a dedicated restart. The traveler recovered the planet and furnace, then used `/cubism return` and reached the saved Overworld departure. Death on a later trip also returned the traveler to the Overworld with the ordinary field state. The stopped save kept both players at their Overworld positions, the seven-chunk planet generator, and both furnace inventories. Both planet Voxy databases passed SQLite `quick_check`. All 18 snapshots reported GL error zero on GLA 4.6, and all 2,025 deployed file copies matched after shutdown.


### Save upgrade and rollback

The reduced clients upgraded a stock ordinary save and an existing seven-chunk planet from the Core 1.0.386 archive. Each client placed a barrel with 37 diamonds on the planet and found it again after returning home and reopening the save. The existing planet also retained its twelve original barrels. All 1,010 installed file hashes matched after each upgrade.

Rollback restored 1,056 ordinary files and 3,586 existing-planet files, including 46 and 176 Voxy paths respectively. Fresh clients reopened both restores. Direct NBT readback confirmed the original seeds, generators and inventories and found the upgrade barrel only in the upgraded saves. All 14 Voxy databases passed SQLite `quick_check`. All 30 Bliss snapshots reported GL error zero on GLA 4.6. The restored ordinary instance repeated the stock Forge config exception on shutdown after logging that all dimensions were saved.

## Earlier Core 1.0.386 archive with native face daylight

The earlier manifest pairs Cubism `8c5989a` and Neo-Voxy `8e1fedcb` with AuramCore 1.0.386 and the corrected AuramBliss `4646464a`. The Neo-Voxy filename is the same as the base pack's jar. Use its SHA-256 in the manifest to identify the one that works with Cubism's shader-off face lightmaps. Two assemblies produced SHA-256 `622231b609bb427349fb94f341c3f4b7ec00e32210855a131ba56c6a378bda5b`. [Source and jar pins](https://github.com/AuramMods/Cubism/blob/d25fe94/distribution/auram.json) · [Development archive](../build/distributions/Auram-Planet-Forge-1.20.1-8c5989a-8e1fedcb-native-daylight.zip) · [Shader-off replay](AURAM_RENDER_VERIFICATION.md#shader-off-daylight-across-visible-faces)

The hidden Forge clients installed this archive on an ordinary save and a previously generated seven-chunk planet. Both entered by command, stored 37 diamonds in a new planet barrel, returned to the Overworld and reopened the save. The new barrel and original inventories survived. Each upgrade retained all 1,010 installed file hashes.

Rollback restored 1,056 ordinary files and 3,574 existing-planet files, including 46 and 164 Voxy paths respectively. A fresh client reopened each restore. Direct NBT readback confirmed the ordinary seed and generator, the existing planet's saved generator and eleven inventories, and both players' return to the Overworld. The restored saves lacked the upgrade barrel. All 14 checked Voxy databases passed SQLite `quick_check`. All 30 Bliss snapshots reported GL error zero on GLA 4.6 and all four clients stayed unfocused. The restored ordinary stock stack reproduced its Forge config cast on shutdown after reporting that all dimensions were saved.

The optional-profile dry run `9c763e87` verified the complete 996-file AuramBliss tree and staged the two replacement jars under `optional/planet/mods`. The disposable checkout inherited its active jars and shader options from Auram `9eaa49fe`. Auram's release script previewed build 1911.

## Earlier development archive for Auram `9eaa49fe`

This archive pairs Cubism `a981fa5` with Neo-Voxy 0.4.81-beta.1 at `09135e08`, AuramCore 1.0.386 at `316eca20`, and AuramBliss at `08c6a1b2`. The pack's Core, Voxy, and Optics Portals 0.1.11 jars match the published release hashes. The lighting companion also matches the pack. Two archive assemblies from the same jars produced SHA-256 `ebc1a940ae264052da5d060e70e7924fb628fef327b361abbb51e7f4262df411`. The CI build from merged Cubism `683f363` matched every jar entry except the generated `cubism.refmap.json`, which contained the same mappings in a different order. Use the archived jar for exact hash reproduction. [Original source and jar pins](https://github.com/AuramMods/Cubism/blob/e56835a/distribution/auram.json) · [Original development archive](../build/distributions/Auram-Planet-Forge-1.20.1-a981fa5-09135e0-core386.zip)

The hidden `reduced-9eaa49fe-core386-voxy081-fields` client ran AuramBliss on GLA OpenGL 4.6 Metal with a copy of the instance's shader options. The selected mods included Malum 1.6.7, which previously failed to boot alongside Cubism. With compute FloodFill and Vapor, turning on the lamp raised green relative to red by 6.231 display values in the isolated plume at the three-face corner. The route then switched to raster FloodFill while keeping compute Vapor, and moved beyond regular chunk residency for the furnace column. [Earlier Malum regression](AURAM_RENDER_VERIFICATION.md#picking-up-items-and-xp-across-a-fold)

Voxy supplied the sampled center depth after the move. Direct and packed readbacks from separate frames differed by at most 0.000236. Removing and replacing the lamp changed the settled material from 196 to 0 and back on both CPU and GPU. All three furnace reads contained 94 occupied Vapor cells. In paired final-color captures, enabling smoke changed 123 sampled plume pixels by more than 16 color levels and zero pixels in the comparison crop. The client returned to the ordinary Overworld with GL error zero and shut down without taking focus. All 1,010 runtime file hashes matched after play.

The `kit-core386-voxy081-planet` rehearsal upgraded a stopped Neo-Voxy 0.4.77 planet. All eleven original barrel inventories and a new barrel with 37 diamonds survived reopening. Rollback restored 3,574 file hashes, including 164 Voxy paths. A fresh client reopened the restored planet with the original generator and all eleven inventories. The upgrade barrel was absent. Both runs left the player in the Overworld, and all nine Voxy databases from the backup, upgrade, and rollback passed SQLite `quick_check`.

The `kit-stock-core386-voxy081-ordinary` rehearsal added Cubism to the current stock jars in a reduced ordinary-world copy. It reopened the upgrade barrel and preserved the Overworld generator and inventory. Rollback restored 1,056 file hashes, including 46 Voxy paths, then reopened the original Overworld. The stopped save matched the original generator and barrel. The upgrade and restored clients exited without taking focus, and both sampled GL error zero. All four copied Voxy databases passed SQLite `quick_check`.

The restored stock client logged a Forge `ModConfig.save` cast exception after logging that all dimensions had saved. The earlier ordinary-save rollback on Voxy 0.4.69 and Core 1.0.336 showed the same shutdown exception. Both restored runs had removed Cubism and recovered their saved data. The upgraded clients completed the save route and shut down cleanly.

The optional-profile dry run `af7516ff` verified 1,005 shared files and eight optional files and previewed Auram build 1911. The pack's existing support jars and shader tree matched the archive. The preview staged Cubism under `optional/planet/mods` in the disposable checkout.

### Dedicated restart and dimension isolation

In `dedicated-core386-voxy081-restart`, the traveler walked across UP/EAST in both directions while the observer stayed in the ordinary Overworld. The traveler's layout, orbital surface, and furnace source survived both turns in one Vapor session. The player recovered the same furnace in a new field session after reconnecting. The observer visited Twilight Forest and the Nether before returning home. All three ordinary dimensions stayed free of planet layout and surface data, and the observer received only sources from the current dimension. The traveler kept the planet source throughout.

Both clients joined again after a dedicated server restart. The traveler recovered the saved planet and its furnace, then returned to the original departure using `/cubism return`. A second trip ended with death and respawn in the ordinary Overworld. Both servers honored the redirected Forge config with Voxy distant generation disabled. All 18 snapshots reported GL error zero, neither client took focus, and all 2,025 deployed file copies matched after shutdown. The stopped save retained its seed and both generators, both players' Overworld positions, and 24 iron ingots in each furnace. Both planet Voxy databases passed SQLite `quick_check`.

### Voxy foreground depth with the Distant Horizons transition disabled

In `reduced-core386-voxy081-roof`, the regular and Voxy center depths both found the intended floor through the opening. The mixed image still showed that floor on top of the cached roof wings. Of 8,085 roof pixels visible in both the regular-only and cached-only captures, the floor covered 5,419 in the mixed capture. AuramBliss used `DH_OVERDRAW_PREVENTION` to enable Voxy's terrain depth test and retain opaque depth for its composites. The saved shader profile had that option set to `false`.

The updated AuramBliss `4646464a`, merged into Auram at `37e1f971`, uses Voxy's terrain depth test and retained opaque depth whenever AuramBliss uses Voxy terrain. The Distant Horizons transition keeps its own option. The archive retains the original Cubism, Core, Voxy, and lighting companion jars. Two assemblies matched SHA-256 `21df3fbb5402e254220ed4d3db6074203f90d2ddb5eb5f6d9c684719d90c1822`. [Updated source and jar pins](https://github.com/AuramMods/Cubism/blob/e8d304e/distribution/auram.json) · [Updated development archive](../build/distributions/Auram-Planet-Forge-1.20.1-a981fa5-09135e0-core386-bliss-4646464.zip)

The `reduced-voxy081-opaque-handoff-fix` replay kept the option off. The mixed image preserved all 8,078 sampled roof pixels and all 3,096 sampled floor pixels inside the opening. Both renderers placed the roof 33.0 blocks from the camera and the floor about 48.5 blocks away. The cold sample cleared when the regular mesh was withheld and returned when the mesh came back. The cached floor changed from yellow to blue after the edit, and the regular floor kept that edit after reloading Bliss. The hidden client returned to the Overworld with GL error zero, and all 1,009 installed file hashes matched after shutdown.

In `reduced-voxy081-opaque-handoff-water`, both renderers put the water front about 50 blocks from the camera and the opaque floor about 60.5 blocks away. The resized cached view retained separate distances for both surfaces. After draining the basin, both cached distances matched the floor. Regular chunks recovered the drained floor after reloading Bliss. The direct texture and framebuffer reads agreed for both depth attachments.

In `reduced-voxy081-opaque-handoff-fields`, the colored lamp raised green relative to red in the isolated three-face plume by 6.188 display values under compute FloodFill. With raster FloodFill and the furnace column outside regular chunk residency, the cached lamp material changed from 196 to 0 and back on both CPU and GPU. Voxy supplied the center depth for all three samples. The rendered smoke changed 113 sampled plume pixels by more than 16 color levels and zero pixels in the comparison crop. The hidden client returned to the Overworld with GL error zero, and all 1,010 installed file hashes matched after shutdown.

The optional-profile dry run `fb281841` staged the corrected shader tree and Cubism in a disposable checkout of Auram `9eaa49fe`. All 996 shader files in the resulting tree matched the corrected archive. The checkout kept its original active jars and `AuramBliss.txt`, and staged Cubism under `optional/planet/mods`. Auram's release script previewed build 1911 in dry-run mode.

### Movement and Voxy history on the corrected archive

The `reduced-core386-voxy081-motion-retry` client used the corrected archive and the captured AuramBliss settings on GLA OpenGL 4.6 Metal. Survival walking and creative flight crossed UP/EAST in both directions. A separate continuous flight moved the EAST furnace out of the regular chunk cache. The field still contained 129 occupied smoke cells at the far camera, where both Voxy depth attachments contained 87,317 depth pixels. Voxy terrain depth stayed populated after resizing the viewport and reloading AuramBliss.

Compute FloodFill covered all four initial turns, and raster FloodFill covered a second pair of walking turns. Each turn kept one furnace source and the same Vapor session, with both density channels populated. The three fixed-cell light samples retained identical RGB bytes before, during, and after each turn on its selected backend.

The linked Bliss history pass retained the preceding face when the flight crossed from UP to NORTH, with a physical camera displacement of 0.089 blocks. The previous Voxy projection differed from the preceding frame's reconstructed projection by at most 0.00000494 across 3,476 consecutive-frame comparisons during flight, resize, and shader reload.

The first test used a 3 GB heap cap and exhausted it during a Vapor terrain upload after the four initial crossings. The retry restored the movement fixture's 6 GB cap and updated its diagnostic depth readback for the pinned Voxy build. It returned to the Overworld with GL error zero, saved and exited without taking focus, and verified all 1,010 installed file hashes after play.

## Dedicated orbital tint update

The `a981fa5` development archive pairs the new Cubism jar with Neo-Voxy 0.4.77-beta.1, AuramCore 1.0.382, and AuramBliss from the `a2d73ac8` profile. The server sends each orbital sample's height, biome, and storage coordinates. The client resolves the tint when it builds the orbital mesh. The earlier dedicated build sampled grass color on the server, where Minecraft's grass colormap had no texture data. Use the same Cubism build on the server and its clients because this changes the orbital packet format. The archive includes exact source revisions and jar hashes in `sources.json`. [Development archive](../build/distributions/Auram-Planet-Forge-1.20.1-a981fa5-00143a42-core382.zip)

In `dual-rgb-077`, two clients on dedicated Forge separately visited the seven-chunk plains planet and the twelve-chunk desert fixture. They swapped destinations and recovered the correct spacing, orbital tint, and furnace source on each planet. The center biome sample was `#91bd59` on the plains planet and `#bfb755` on the desert fixture. Both clients drew their orbital mesh and returned to their original Overworld departure. All 27 snapshots reported GL error zero, all 2,025 deployed file copies matched after shutdown, and both hidden clients exited without taking focus. The stopped save kept each generator and its own Voxy caches. This replay checked one server session on the reduced instance.

Two archive assemblies produced SHA-256 `1301073c4443f0d7eb60d1a8b1ec2da716c7a0ae36b208a88de0087664e31f15`. The optional-profile dry run `5bd9b621` verified 1,002 shared files and 11 optional files in the disposable Auram clone. [Archive installation and rollback](../distribution/INSTALL.md)

## Development archive for Auram `a2d73ac8`

The reduced fixture uses Cubism `493387c`, Neo-Voxy 0.4.77-beta.1 at `00143a42`, and AuramCore 1.0.382 at `ca9393d9`. The Neo-Voxy and Core jars from the pack match their GitHub release checksums. The archive also carries AuramBliss `5b14cbe2`, the lighting companion at `e093942`, and the optional Optics patch at `97c93dc`. [Source and jar pins](https://github.com/AuramMods/Cubism/blob/04b7ab6/distribution/auram.json)

The `reduced-a2d73ac8-planet-fields` replay used the copied AuramBliss options on GLA OpenGL 4.6 Metal. With compute FloodFill and OpenGL compute Vapor, the green lamp raised green relative to red by 6.249 display values in the isolated three-face plume. After switching to raster FloodFill, the furnace column was outside the full client chunk cache and Neo-Voxy supplied the center depth. Direct and packed depth samples from separate frames differed by at most 0.000206. The cached lamp material changed from 196 to 0 and back on both CPU and GPU. Each read contained 94 occupied Vapor cells. Hiding Vapor reduced visible color around the furnace in the paired cached captures. The client returned to the Overworld with GL error zero, and all 1,010 runtime file hashes matched after shutdown.

The ordinary save copy entered the planet, saved a new barrel with 37 diamonds, and recovered it after returning to the title screen. The upgrade retained all 1,010 runtime hashes. Rollback restored 1,049 files, including 45 Voxy paths. A fresh client reopened the restored Overworld. The stopped save kept its original generator and barrel. The rollback restored the previous Core and Neo-Voxy jars, and the planet was absent from the restored save.

The existing planet reopened with ten original barrel inventories and its new 37-diamond barrel. All 1,010 installed files matched after the upgrade. Rollback restored 3,566 files, including 156 Voxy paths, and the restored planet reopened with all ten original inventories. Its generator matched the backup and the new barrel was absent. Both copies saved the player in the Overworld. All 12 copied Voxy databases checked across both rehearsals passed SQLite `quick_check`. See `kit-core382-voxy077-ordinary` and `kit-core382-voxy077-planet`.

In the first dedicated attempt, the traveler joined with the planet layout, orbital surface, and EAST furnace source. Adapt disconnected the observer while its client was starting. The server and both clients used the same Adapt 3.0.7 jar hash. The run stopped before the crossing and restart assertions.

In `dedicated-core382-voxy077-planet-retry`, the traveler crossed UP/EAST in both directions with the same planet Vapor session and furnace source. Reconnecting the same client restored the layout, surface, and furnace in a new field session. The observer kept only the local furnace in the Overworld and Twilight Forest, and no sources in the Nether. The observer received no planet layout or surface in those dimensions. The traveler kept the planet source during those visits.

After the server restarted, both clients rejoined and recovered their respective furnace sources. Return and death both sent the traveler back to the Overworld. All 19 snapshots reported GL error zero and all 2,025 deployed file copies matched after shutdown. Both players saved at their Overworld departure, the seven-chunk layout and seed remained intact, and both planet Voxy databases passed SQLite `quick_check`.

Two assemblies of `Auram-Planet-Forge-1.20.1-493387c-00143a42-core382.zip` produced SHA-256 `00c3ebc74c5efca5008edd9ca7c7790955c2bec0ce438c1483da72ddfc2d7f9a`. The packaged installer uses the current server config path. Its runtime files and source manifest match the archive used in the replays.

The optional-profile dry run `16e9ae46` checked 1,002 shared files and 11 optional files against Auram `a2d73ac8` and previewed build 1873. The preview staged the jars under `optional/planet/mods`. The active mod and shader paths matched the pack snapshot. [Archive installation and rollback](../distribution/INSTALL.md)

## Previous development archive with Core 1.0.363

This archive pins Cubism `493387c` and Optics `97c93dc`. Clean builds from both merged revisions reproduced the exact jars used in the dedicated crossing replays. Neo-Voxy 0.4.71, AuramCore 1.0.363, AuramBliss, and the lighting companion retain their verified pins. Two assemblies reproduced SHA-256 `d7f6da16e6c29e6e881915f22428120474079bd2f7f9e6c5ad9c27433eedac23`. [Source and jar pins](https://github.com/AuramMods/Cubism/blob/504c085/distribution/auram.json) · [Development archive](../build/distributions/Auram-Planet-Forge-1.20.1-493387c-97c93dc-core363.zip)

### Planet travel and save recovery

In the reduced `dedicated-493387c-planet-restart` run, the traveler walked UP/EAST in both directions with one planet furnace source. The observer visited the Overworld, Twilight Forest, and the Nether with no planet layout or surface. The traveler recovered the layout, surface, and furnace in a new field session after reconnecting to the same server and again after a server restart. Return and death sent the traveler to the Overworld at the original departure.

All 18 snapshots reported GL error zero, and all 2,025 runtime file copies matched after shutdown. The stopped save kept its seed and planet generator. Both players were home, both furnace inventories contained 26 iron ingots, and both planet cache databases passed SQLite `quick_check`.

Two reduced save rehearsals entered `auram:planet`, stored 37 diamonds in a new barrel, and recovered them after reopening. Each upgrade kept all 1,010 installed file hashes. Rollback restored 1,049 ordinary-save files and 3,558 existing-planet files, including 45 and 148 Voxy paths. The old planet kept its generator and all nine original inventories. The upgrade barrel was absent from both restores, and both players saved in the Overworld.

The stock and patched Optics jars share a filename. The upgrade installed the patched SHA-256, and rollback restored the stock SHA-256. Four hidden launches reported GL error zero on their final reads. All 14 copied Voxy databases checked across backup, upgrade, and rollback returned `ok` from SQLite `quick_check`. See `kit-493387c-folded-optics-ordinary` and `kit-493387c-folded-optics-planet`.

### FloodFill and Vapor with Core 1.0.379

The reduced `reduced-84e71180-planet-fields` run used AuramCore 1.0.379 at `9175eb2d` from Auram `84e71180`. Its jar SHA-256 is `19f9db05f16a49bb885481f2397dd87638a52d0d759f839ff43b35f6c8eb064e`. The test archive replaced the Core jar and updated the two manifests. The travel and rollback results above apply to the pinned Core 1.0.363 archive.

The hidden client used GLA OpenGL 4.6 Metal with AuramBliss and Neo-Voxy. With compute FloodFill and OpenGL compute Vapor, the green lamp raised green relative to red by 6.194 display values in the isolated three-face plume.

After switching to raster FloodFill, the furnace column was outside the client chunk cache. Neo-Voxy supplied the center pixel in all three lamp states. The packed depth agreed with the Neo-Voxy framebuffer within 0.0002. Removing and replacing the lamp changed the material ID from 196 to 0 and back on both CPU and GPU. Each read retained 94 occupied Vapor cells. The client returned to the Overworld with GL error zero and exited without taking focus. All 1,010 runtime file hashes matched after shutdown.

### Optional Optics compatibility

The `optics071-coupled-fold-archive` replay installed the archive jars on dedicated Forge and its hidden client. It kept all six actors through the WEST/SOUTH crossing and submitted their transformed geometry and motion shadows while the observer stayed in the Overworld. The SOUTH portal also retained all six actors. Leaving the portal cleared the stream, the last read reported GL error zero, and 1,019 runtime file copies matched after shutdown. [Crossing controls and draw evidence](AURAM_RENDER_VERIFICATION.md#watching-a-train-cross-the-fold-through-optics)

The disposable release preview `dc23ce29` staged the matched Optics jar in the optional planet profile on Auram `f09b7869`. It verified 1,002 shared files and 11 optional files and previewed build 1819. [Installation and rollback](../distribution/INSTALL.md)

## Previous development archive for Forge-managed Voxy settings

This archive uses Cubism `ecdaab7`, Neo-Voxy 0.4.71-beta.1 at `735735cd`, and AuramCore 1.0.363 at `ed20b9ac`. The Voxy and Core release hashes match Auram `f09b7869`. AuramBliss stays at `5b14cbe2` with lighting companion `e093942` and Optics Portals 0.1.8. Two assemblies matched SHA-256 `7813ff3b128f6540eb82d72ee0dd9e12618946fe988e368573b6e6e1ae70ca72`. [Source and jar pins](https://github.com/AuramMods/Cubism/blob/ea753ef/distribution/auram.json) · [Development archive](../build/distributions/Auram-Planet-Forge-1.20.1-ecdaab7-735735c-core363.zip)

Forge manages Neo-Voxy's server settings again in 0.4.71. With Global Server Config and Core on the Auram base, the file is `config/serverconfig/voxy-server.toml`. The selective field replay confirmed this path by disabling generation there while enabling it in both older locations. [Installer](../distribution/INSTALL.md) · [Compute and raster field replay](AURAM_RENDER_VERIFICATION.md#neo-voxy-0471-smoke-and-cached-lighting)

In `dedicated-voxy071-core363-restart`, the traveler walked UP/EAST in both directions and kept the EAST furnace through both turns. The observer kept a separate field session while visiting the Overworld, Twilight Forest, and the Nether. The same-client reconnect and the dedicated restart restored the layout, orbital surface, and furnace in new field sessions. Return and death both sent the traveler home.

Both servers honored the redirected config with generation disabled. All 18 snapshots from the two hidden clients reported GL error zero. After shutdown, 2,025 installed copies matched their hashes. The save kept its seed and seven-chunk planet, and both players saved at their Overworld departure. Each furnace saved 20 iron ingots. Both planet cache databases passed SQLite `quick_check`.

The ordinary save and the existing Neo-Voxy 0.4.70 planet each kept 1,010 installed file hashes after entering the planet and recovering a new 37-diamond barrel on reopen. Rollback restored 1,049 and 3,546 files, including 45 and 140 Voxy paths, respectively. The restored ordinary save had its original barrel and no planet. The restored planet kept its generator and all eight original barrels. Neither restored save contained the upgrade barrel. Both players were back in the Overworld.

The first planet rollback fixture reused a Voxy cache written with Malum, Lodestone, and Curios but omitted those jars from the backup. Neo-Voxy 0.4.70 rejected the missing block states on load. The successful rerun used the complete stopped snapshot, including its original mods, configs, regions, and cache. All four successful hidden clients reported GL error zero and exited without foreground activation. See `kit-ecdaab7-core363-selective-ordinary` and `kit-ecdaab7-core363-matched-planet`.

The disposable release preview `b6607587` staged the optional profile on Auram `f09b7869`. It verified 1,003 shared files and 10 optional files and previewed build 1819. The current full mod set, performance, and publication remain pending.

## Previous development archive for coupled Create trains

This archive pins Cubism `ecdaab7` with the coupled Create train fix. It uses Neo-Voxy 0.4.70-beta.1 at `845b25a4`, AuramCore 1.0.344 at `24e63a65`, AuramBliss `5b14cbe2`, lighting companion `e093942`, and Optics Portals 0.1.8. The merged Cubism source rebuilt the jar used in the replays. Two assemblies reproduced archive SHA-256 `381c099ac13ceaacf17adc50bc6e0a4c6a983534ccf86a55d55c2dd39e2d3de1`. [Source and jar pins](https://github.com/AuramMods/Cubism/blob/68d0b31/distribution/auram.json) · [Development archive](../build/distributions/Auram-Planet-Forge-1.20.1-ecdaab7-845b25a-core344.zip)

The integrated replay drove both carriages around the SOUTH/WEST fold beyond entity tracking range. An Overworld observer on dedicated Forge then viewed and tracked both moving carriages through Optics. [Train render replays](AURAM_RENDER_VERIFICATION.md#two-carriages-in-neo-voxy-and-optics)

The copied ordinary and existing-planet saves each opened the planet, saved a new barrel, and recovered its 37 diamonds after reopening. Both upgrades kept all 1,009 installed file hashes. Rollback restored all 1,049 ordinary-save files and all 1,306 existing-planet files, including 45 and 132 Voxy paths. The restored ordinary save kept its original barrel and no planet. The restored planet kept its generator and all seven original barrels. The new barrel was absent from both restored saves, and both players were back in the Overworld. All four hidden launches reported GL error zero on their final reads. See `kit-ecdaab7-core344-selective-ordinary` and `kit-ecdaab7-core344-selective-planet`.

The disposable release preview `3547c47c` staged the optional profile on Auram `f77baa0d`. It verified 1,002 shared files and 10 optional files and previewed build 1780. Full-pack testing, performance measurement, and publication are pending.

## Previous development archive for Neo-Voxy 0.4.70

This archive uses the Neo-Voxy 0.4.70-beta.1 release at `845b25a4` and AuramCore 1.0.344 at `24e63a65`. Their jar hashes match the artifacts in Auram `f77baa0d`. Cubism `3a022b6`, AuramBliss `5b14cbe2`, lighting companion `e093942`, Optics Portals 0.1.8 and the saved planet definitions retain their previous pins. Two archive assemblies matched SHA-256 `fb415dae768efa90c2c618fbd3cdecfc515a620ed96c408b5e182a82b55f5699`. [Source and jar pins](https://github.com/AuramMods/Cubism/blob/df686f3/distribution/auram.json) · [Development archive](../build/distributions/Auram-Planet-Forge-1.20.1-3a022b6-845b25a-core344.zip)

An offline Temurin 17.0.17 build of Neo-Voxy reproduced the shipped jar byte for byte. The Forge test suite passed 134 tests and skipped one on that JDK. An offline Java 17 build from the pinned Core source reproduced all jar content except two manifest values. The local build used its directory name and time for `Implementation-Title` and `Implementation-Timestamp`. ZIP entry timestamps differed as well. The archive uses the shipped jar. [The Neo-Voxy release](https://github.com/AuramMods/voxy/releases/tag/v0.4.70-beta.1)

The `dedicated-voxy070-core344-restart` replay used this exact archive. The traveler walked UP/EAST in both directions and kept the EAST furnace through both turns. A same-client reconnect and a dedicated restart each restored the layout, orbital map and furnace in a new field session. The observer visited the Overworld, Twilight Forest and the Nether while the traveler kept the planet source. Return and death each put the traveler back in the Overworld at the saved departure.

Both server sessions used the instance Voxy config. The legacy save config enabled generation, but both running servers reported generation disabled. The server and two hidden clients exited after all 18 snapshots reported GL error zero and all 2,022 runtime file copies matched. The saved world kept its original seed and seven-chunk layout, both players were home, and each furnace saved 20 iron ingots. Both planet cache databases passed SQLite `quick_check`. [Compute and raster field replay](AURAM_RENDER_VERIFICATION.md#neo-voxy-0470-smoke-and-cached-lighting)

The reduced `kit-voxy070-core344-selective-ordinary` and `kit-voxy070-core344-selective-planet` replays installed this archive and saved a new barrel with 37 diamonds on the planet. Both recovered the barrel after reopening from the title screen. The existing planet also kept all seven original barrels. All 1,009 installed runtime files matched after play in each copy.

Rollback restored 1,049 files for the ordinary save and 1,306 for the existing planet. Those backups included 45 and 132 Voxy paths, respectively. Fresh clients reopened both restores. Direct reads of the stopped saves confirmed the original seeds and Overworld generator definitions. The ordinary restore had its original barrel and no planet. The planet restore kept its seven-chunk layout and all seven original barrels. The new barrel was absent. Both players saved in the Overworld. All four launches reported GL error zero on their final reads and exited without foreground activation.

The disposable release preview `354d4697` staged the optional profile on Auram `f77baa0d`. It matched 1,002 shared files and 10 optional files and previewed build 1780. Full-pack validation and publication are pending. [Installer](../distribution/INSTALL.md)

## Previous development archive with folded train bogeys

The previous profile pins Neo-Voxy `3840c88a`, which places distant Create bogeys correctly on folded track. Cubism `3a022b6`, Core 1.0.336 at `52919797`, AuramBliss `5b14cbe2`, lighting companion `e093942`, Optics Portals 0.1.8 and both save datapacks keep their previous pins. The Neo-Voxy build from the merged source matched the tested jar. Two archive assemblies reproduced SHA-256 `bb2b772c31d7803bcce48631841b9a31faf3adf1cb7cbda2b93a81b7a8737d11`. [Source and jar pins](https://github.com/AuramMods/Cubism/blob/ea114c1e33898605c84655bcd6b432d0ecee4ec3/distribution/auram.json) · [Development archive](../build/distributions/Auram-Planet-Forge-1.20.1-3a022b6-3840c88-5b14cbe.zip)

The reduced train replay kept all 1,004 archive runtime files, five base mods and Create 6.0.8 at their verified hashes. The disposable Auram preview `a533dbdf` used build 1761 as its base, matched 1,002 shared files and ten optional files, and previewed build 1763. [Folded train and ordinary track replays](AURAM_RENDER_VERIFICATION.md#distant-bogey-anchors-on-the-matched-archive)

## Previous development archive with cached grass lighting

This profile pins Cubism `3a022b6`, Core 1.0.336 at `52919797`, Neo-Voxy `208c8c30`, AuramBliss `5b14cbe2`, lighting companion `e093942` and Optics Portals 0.1.8. The updated archive changes the Neo-Voxy jar, two Bliss shader files and the two manifests. The Neo-Voxy source rebuilt the tested jar byte for byte. Two archive assemblies matched SHA-256 `4018b2e08c1af071aaa3fea4a1ba9df2075605ebcbbca58af205cbc21b5f5c97`. [Source and jar pins](https://github.com/AuramMods/Cubism/blob/dc4f3cb/distribution/auram.json) · [Development archive](../build/distributions/Auram-Planet-Forge-1.20.1-3a022b6-208c8c3-5b14cbe.zip)

The hidden `grass-context-archive-fields` replay installed the exact archive. At the three-face corner, compute FloodFill raised green relative to red in the isolated Vapor plume by 6.154 display values. After switching to raster FloodFill, the distant furnace column was outside the full client chunk cache, and the center pixel used Voxy. The cached lamp material read 196, 0 and 196 on both CPU and GPU through removal and replacement. Each capture contained 566 occupied Vapor cells. The client returned to the Overworld with GL error zero and all 1,009 runtime files retained their hashes.

The disposable Auram preview tree `5e87096a` used pack base `5b14cbe2`, matched 1,002 shared files and ten optional files, and previewed build 1762. Only the optional profile changed in that preview. All replays used disposable instances. [Cached grass and compatibility replays](AURAM_RENDER_VERIFICATION.md#cached-grass-diffuse-lighting)

## Previous development archive with the arrival-face selector

This profile pins Cubism `3a022b6` with the arrival-face selector, Core 1.0.336 at `52919797`, Neo-Voxy `a4bed81`, AuramBliss `c86e0c86`, lighting companion `e093942` and Optics Portals 0.1.8. The new archive changes the Cubism jar and the two archive manifests. Two assemblies matched SHA-256 `72bf840b87ade4913d1896b56dc4ec3b3dd7cd27602b9ab00f7cc4b6bac8dabf`. [Source and jar pins](https://github.com/AuramMods/Cubism/blob/761dad9/distribution/auram.json) · [Development archive](../build/distributions/Auram-Planet-Forge-1.20.1-3a022b6-core336-optics-0.1.8.zip)

The disposable Auram preview `04b4e82a` started from `cb0f12b3`, verified 1,002 shared files and ten optional files, and previewed build 1761. For the creation and reopen checks on this jar, see [Choosing the arrival face](#choosing-the-arrival-face). Of the 312 entries in each Cubism jar, the arrival-face jar changes the two creation editor classes and the English translation file.

The ordinary and planet copies in `kit-3a022b6-core336-optics018-selective-ordinary` and `kit-3a022b6-core336-optics018-selective-planet` each entered the planet, saved a new barrel with 37 diamonds, and recovered it after reopening. The existing planet kept all six original barrels. Both upgrade clients used AuramBliss and Neo-Voxy on GLA 4.6 Metal and retained all 1,009 deployed file hashes after shutdown. Rollback restored 1,049 ordinary files and 1,286 planet files, including 45 and 123 Voxy paths respectively.

Fresh clients opened both restored copies. The ordinary save kept its Overworld generator, seed and original barrel. The restored planet still had its seven-chunk layout and six original barrels, and the new barrel was absent. Direct reads from both stopped saves confirmed that the players were in the Overworld. All four launches exited without foreground activation. The QA cache scripts `rehearse-3a022b6-core336-optics018-kit.py` and `verify-3a022b6-core336-optics018-save-nbt.py` reproduce the install, backup and saved-state checks.

In `dedicated-3a022b6-core336-optics018-restart`, the traveler walked across UP/EAST and back in survival. The observer kept its Overworld furnace while the traveler reconnected, then visited Twilight Forest and the Nether without receiving a planet layout or map. During those visits, the traveler kept the same planet Vapor source. After the dedicated server restarted, the traveler recovered the layout, orbital map and EAST furnace in a new Vapor session. Return reached (55.5, 122, 0.5), and a later death on the planet respawned the traveler in the ordinary Overworld.

Both hidden clients used AuramBliss and Neo-Voxy on GLA 4.6 Metal. All 18 snapshots reported GL error zero, and all 2,022 deployed file copies matched after shutdown. The stopped save kept seed 792056235 and the original Overworld and seven-chunk planet generator definitions. Both players saved at (55.5, 122, 0.5) in the Overworld. Each furnace saved 18 iron ingots. Both planet Voxy databases passed `PRAGMA quick_check`. The replay used the reduced mod set. Full-pack testing and publication are pending. [Coarse Voxy draw verification](AURAM_RENDER_VERIFICATION.md#updating-baked-light-in-the-orbital-voxy-cache)

## Previous development archive with folded mob spawning

The earlier profile pins Cubism `bd59ae7` with the natural spawn placement, scheduling, and despawn fixes. It uses Core 1.0.336 at `52919797`, Neo-Voxy `a4bed81`, AuramBliss `c86e0c86`, lighting companion `e093942`, and Optics Portals 0.1.8. A build from a clean source export reproduced the tested Cubism jar. Two kit assemblies matched SHA-256 `0c57069ce32580bc94cc2ee75346d6f42c26d5ba506223f1ff2af8a0b4193c33`. [Source and jar pins](https://github.com/AuramMods/Cubism/blob/73fe1a23a6d2d5829f079bb72a565feff60c1a5c/distribution/auram.json) · [Development archive](../build/distributions/Auram-Planet-Forge-1.20.1-bd59ae7-core336-optics-0.1.8.zip)

In `selective-bd59ae7-core336-optics018-fields`, compute FloodFill increased green relative to red by 6.267 values in the isolated three-face Vapor plume. After the switch to raster FloodFill, the furnace column was outside the full client chunk cache. The center pixel used Voxy in all three lamp states, and the packed depth matched the Voxy framebuffer within 0.0002. The lamp's CPU and GPU material changed from 196 to 0 and back. Each read contained 201 occupied Vapor cells. The hidden client returned to the Overworld with GL error zero and all 1,009 runtime file hashes matched.

The copied planet started from the previous Core 1.0.336 kit with five saved barrels. The updated client reopened the save and found those five barrels and a new 37-diamond barrel. Rollback restored 1,273 file hashes, including 115 Voxy paths. A fresh client found the five original barrels and the empty upgrade site. The stopped save retained its seven-chunk layout and Overworld player position.

The copied ordinary save also recovered the new planet barrel after reopening. Its rollback restored 1,049 file hashes, including 45 Voxy paths. The restored save reopened in the Overworld with its original barrel and generator. The planet was absent from the restored save. Both upgrades retained all 1,009 runtime file hashes. All four clients exited without foreground activation. See `kit-bd59ae7-core336-optics018-selective-planet` and `kit-bd59ae7-core336-optics018-selective-ordinary`.

In `dedicated-bd59ae7-core336-optics018-restart`, the traveler walked UP/EAST in both directions and recovered the planet layout, orbital map, and furnace source after reconnecting and after the server restarted. The observer visited Twilight Forest and the Nether and returned to the Overworld. The traveler kept the same furnace source through those observer trips. Return and death each took the traveler back to the Overworld.

Both hidden clients used AuramBliss and Neo-Voxy on GLA 4.6 Metal. Their 18 snapshots reported GL error zero. After shutdown, all 2,022 deployed files matched their archive or base-mod hashes. Both player saves recorded the Overworld, and the save retained the original seed and seven-chunk planet. The planet furnace and Overworld furnace each saved 17 iron ingots. Both planet Neo-Voxy SQLite files passed `PRAGMA quick_check`. The replay used the reduced mod set.

In the QA cache, `replay-4dec30c-optics018-dedicated.py` takes the run name and archive path. Run `verify-optics018-dedicated-profile.py` with the archive path and run directory to check the installed files, client logs, and both server starts. To read the stopped save, run `nbt-tools/bin/python verify-bd59ae7-dedicated-saved-state.py <run-directory>`.

The disposable Auram preview `0268691f` started from `cb0f12b3`. It matched 1,002 shared shader and mod files and verified all ten optional files in the staged Git tree. Auram's release script previewed build 1761. The preview changed only the optional profile. Full-pack play and publication are pending. [Natural spawn replay](AURAM_RENDER_VERIFICATION.md#natural-spawn-scheduling-and-despawn-across-a-fold)

## Previous AuramCore 1.0.336 development archive

The archive pins Core `52919797` at 1.0.336 alongside Cubism `82dcb73`, Neo-Voxy `a4bed81`, AuramBliss `c86e0c86`, and lighting companion `e093942`. It uses Optics Portals 0.1.8. Two assemblies matched SHA-256 `ae53696dbd0510ff4b4c05f4ff3f75b18215d240fc829e212ac68a652f0d1d83`. [Source and jar pins](https://github.com/AuramMods/Cubism/blob/78226a56cd3208ce200312d8c13f6954b30f9188/distribution/auram.json) · [Development archive](../build/distributions/Auram-Planet-Forge-1.20.1-82dcb73-core336-optics-0.1.8.zip)

The installed Auram instance matched all 996 bundled shader files and the lighting companion jar. Its same-name Core and Neo-Voxy jars had different hashes and lacked the planet Vapor and LOD code. In a disposable copy, use the matched Core and Neo-Voxy jars from the archive with Cubism and the chosen save datapack. [Installation and rollback](../distribution/INSTALL.md)

In `kit-82dcb73-core336-optics018-selective-ordinary`, the reduced copy started with the Core 1.0.336 and Neo-Voxy 0.4.69-beta.1 jars from the installed Auram instance. The archive replaced both same-name jars. The upgraded save recovered its new 37-diamond planet barrel after reopening. Rollback restored all 1,049 file hashes, including 45 Voxy paths and the original jar bytes. A fresh client reopened the restored save. A stopped-save read confirmed the original Overworld generator, seed, inventory, and player dimension.

In `kit-82dcb73-core336-optics018-selective-planet`, the previous Core 1.0.335 archive supplied the starting planet. Both upgrades matched all 1,009 installed file hashes after play. The upgraded planet recovered all four original barrels and the new barrel. Rollback restored 1,259 file hashes, including 106 Voxy paths. A fresh client reopened the old planet and found the four original barrels and air at the new barrel's location. The stopped save retained its seven-chunk layout and the player was back in the Overworld. All four clients exited without taking focus.

In `dedicated-82dcb73-core336-optics018-restart`, the traveler walked the UP/EAST fold in both directions and recovered the planet layout, map, and furnace source on reconnect and after the server restart. The observer visited Twilight Forest and the Nether while the traveler kept the planet source. Both clients returned to the Overworld and all 2,022 deployed file copies matched after shutdown. Both clients used GLA 4.6 Metal with AuramBliss and Neo-Voxy and reported GL error zero.

The `selective-82dcb73-core336-optics018-fields` compute replay measured a 6.233 increase in green relative to red in the isolated three-face plume. In the raster replay, the full furnace column was out of the client chunk cache and Voxy supplied the center depth. The CPU and GPU lamp material changed from 196 to 0 and back. The Vapor samples contained 164, 126, and 126 occupied cells, respectively. The later reads retained smoke at the same camera pose. The client returned to the Overworld with GL error zero and all 1,009 runtime file hashes matched.

The `selective-82dcb73-core336-lamp-control` replay kept the same redstone lamp block in place. With the lamp held on, Vapor changed from 234 occupied cells to 200 and then settled. Toggling the lever off and back on changed the CPU and GPU material from 217 to 1 and back. Every settled reading contained 200 occupied cells and 3,081 density bytes. The renderer retained the same field origin and session with one furnace source. The furnace column stayed outside the full chunk cache throughout the measurements.

## Optics Portals 0.1.8 development archive with Core 1.0.335

The Core 1.0.335 development profile pins Cubism `82dcb73`, including the particle motion fix. It uses Neo-Voxy `a4bed81`, Core `ed27cac` at 1.0.335, AuramBliss `c86e0c86`, and lighting companion `e093942`. A fresh source export built the same Java 17 jar used in the particle and camera replays. Two archive assemblies matched SHA-256 `ff6a35cd829e4d33a9da720e81e40bd9860253ad9d14fce414f030570043a2dc`. [Source and jar pins](https://github.com/AuramMods/Cubism/blob/72af7f75b31a3597e5255471b3aabb5c5e9f0b41/distribution/auram.json) · [Development archive](../build/distributions/Auram-Planet-Forge-1.20.1-82dcb73-optics-0.1.8.zip)

Both copied saves recovered the new 37-diamond planet barrel after a title-screen reopen and matched all 1,009 installed file hashes. Rollback restored 1,049 ordinary files and 1,239 planet files, including 45 and 96 Voxy paths. A fresh client reopened each restore. Reads from the stopped saves confirmed the original Overworld generator and seed, the seven-chunk planet layout and its three original barrels, and the players' return to the Overworld. The new barrel was absent from both restores. All four clients exited without taking focus. Replays are `kit-82dcb73-optics018-selective-ordinary` and `kit-82dcb73-optics018-selective-planet`.

The `selective-82dcb73-optics018-fields` replay used GLA OpenGL 4.6 Metal and the saved shader options from the previous Optics replay. With compute lighting, the green lamp increased green relative to red by 6.207 values in the isolated three-face plume. After resizing and switching to raster lighting, the full furnace column left the client chunk cache and Voxy supplied the center depth. The packed Voxy depth matched its framebuffer within 0.0002. Removing and replacing the lamp changed the sampled material from 196 to 0 and back on both CPU and GPU. The three samples each had 140 occupied Vapor cells. The client returned to the Overworld with GL error zero. All 1,009 runtime file hashes matched and the client exited without taking focus.

In `dedicated-82dcb73-optics018-restart`, the traveler walked the UP/EAST fold in both directions and recovered the layout, map, and furnace after reconnecting and after the server restarted. The observer visited the Overworld, Nether, and Twilight Forest while the traveler kept the planet furnace source. Return and death took the traveler back to the Overworld. Both clients ran with AuramBliss and Neo-Voxy on GLA 4.6 Metal and recorded GL error zero. The stopped server and clients matched all 2,022 deployed file copies. This archive is ready for the reduced development instance. The published optional Auram profile uses the earlier Cubism pin.

## Previous Optics Portals 0.1.8 archive

The candidate uses the `4dec30c` Cubism archive's jars and datapacks with AuramBliss `c86e0c86` on the local `release/planet-forge-1.20.1` branch. Its Auram base `d25e9e5b` supplies Optics Portals 0.1.8. The installed Optics jar and all seven related shader files in the live instance matched that base commit. The merge keeps the planet's face up for regular terrain and uses the destination's up for projected terrain. [Candidate archive](../build/distributions/Auram-Planet-Forge-1.20.1-4dec30c-optics-0.1.8.zip) · [Render replay](AURAM_RENDER_VERIFICATION.md#optics-portals-018-and-planet-fields)

Two assemblies reproduced SHA-256 `18f32f3f8aaaac62820746ad4b6a73a498ba025c1fbd433204f41df11bbaa97e`. The disposable Auram preview commit `c921eb0a` matched 1,007 staged archive files and all five base mod JARs. Auram's `scripts/release.py --dry-run` previewed build 1695 from that tree. The full mod set still needs its own rehearsal.

The ordinary and existing-planet save copies both reopened with the new barrel and their original inventories. Rollback restored 1,049 ordinary files, including 45 Voxy paths, and 1,239 planet files, including 96 Voxy paths. Fresh clients reopened both restores. The ordinary save again had no planet, and the restored planet retained its seven-chunk generator and all three original barrels. Both saved players were back in the Overworld. All four reduced clients exited without taking focus. [Profile used in this rehearsal](https://github.com/AuramMods/Cubism/blob/6be3664f7bca7c41f9b18c084fb998b8b5accf04/distribution/auram.json)

The reduced dedicated replay verified walking across UP/EAST in both directions, same-process reconnect, server restart, safe return, and death and respawn on this exact archive. Auram's remote `main` carries the matching jars under `optional/planet/mods`. The shared shader pack, lighting companion and optional datapacks matched the archive. Remove the active AuramCore and Neo-Voxy jars in a disposable copy before enabling the optional profile. The active Core now has a different filename. [Dedicated replay](AURAM_RENDER_VERIFICATION.md#dedicated-restart-with-optics-portals-018) · [Auram install guide](https://github.com/AuramMods/Auram/blob/main/minecraft/optional-save-datapacks/INSTALL.md)

## AuramCore 1.0.336 source integration

AuramCore's default branch contains the pinned 1.0.335 planet source and the same field code on 1.0.336. The 1.0.336 build passed 314 Core tests and one bootstrap test. All 137 compiled field, ship, Vapor, wind and field shader entries matched the pinned 1.0.335 jar. The first 1.0.336 replay replaced Core in the `4dec30c` archive. [Core integration](https://github.com/AuramMods/AuramCore/pull/4) · [Core 1.0.336 replay](AURAM_RENDER_VERIFICATION.md#core-10336-smoke-and-cached-lighting)

## Entity interaction archive with smoke and colored light

The `4dec30c` archive combines Cubism's folded entity selection and interaction with Neo-Voxy `a4bed81`, Core `ed27cac`, AuramBliss `b718bbd`, and the lighting companion `e093942`. Two assemblies matched SHA-256 `c76e2f67e97f345a4a47b80a9fa97293c661b0192561361ffe38b70a42221984`. [Candidate archive](../build/distributions/Auram-Planet-Forge-1.20.1-4dec30c-a4bed81-ed27cac-b718bbd.zip) · [Combined corner replay](AURAM_RENDER_VERIFICATION.md#combined-smoke-and-colored-light-on-the-entity-interaction-archive)

Use `sources.json` from that archive as the `--profile` argument to reproduce the candidate with the kit assembler. The documented command rebuilt the same bytes. The disposable Auram preview commit `be9b6364` matched all 1,006 files placed at pack destinations and all five base mod JARs pinned by the candidate. Auram's `scripts/release.py --dry-run` previewed build 1691 from that tree, with the planet definitions under `minecraft/optional-save-datapacks`. The full-mod-set rehearsal and publication are pending.

## Copied-save rehearsal after the ravager fix

The isolated archive pins Cubism `b9eeff6`, Neo-Voxy `a4bed81`, Core `ed27cac`, AuramBliss `b718bbd`, and the lighting companion at `e093942`. The Cubism jar reproduced byte for byte, and two archive assemblies matched SHA-256 `05aa7565b60c07b606a4b7e32a125dd87a081dd95dbb478337c3083a7c6be880`. [Candidate archive](../build/distributions/Auram-Planet-Forge-1.20.1-b9eeff6-a4bed81-ed27cac-b718bbd.zip) · [Ravager replay](AURAM_RENDER_VERIFICATION.md#ravager-roar-and-shield-recoil-across-up-and-east)

Both `kit-0469-ravager-selective-ordinary` and `kit-0469-ravager-selective-planet` entered the planet, added a barrel with 37 diamonds, and found it after reopening from the title screen. Both upgrades retained all 1,009 installed file hashes. Rollback restored 1,049 ordinary files and 1,239 planet files, including 45 and 96 Voxy paths respectively. Fresh clients reopened each restored copy. All four clients used GLA 4.6 Metal, AuramBliss and Neo-Voxy's Iris pipeline. Every snapshot reported GL error zero and no client took foreground focus.

The stopped saves retained the original Overworld generator and seed. The existing planet retained its saved seven-chunk generator and all three original barrels. The upgrade barrel was absent after rollback, and the restored ordinary copy again had no planet dimension. Both restored player records pointed to the Overworld. This rehearsal used reduced mod sets. Full-pack validation is pending.

## Malum startup and hoglin throws

The isolated archive uses Cubism `24a2545` with Neo-Voxy `a4bed81`, Core `ed27cac`, AuramBliss `b718bbd`, and the lighting companion at `e093942`. Two assemblies matched SHA-256 `b1809f90d9ba30617490bd3c7fcab0b8164c6bcfc6a84c72b9633c912bbfaff0`. The Cubism jar rebuilt byte for byte. [Candidate archive](../build/distributions/Auram-Planet-Forge-1.20.1-24a2545-a4bed81-ed27cac-b718bbd.zip)

The archive's jar passed the Malum 1.6.7 pickup replay and the hoglin and zoglin throw checks in both directions across UP/EAST. In `selective-24a2545-malum-gl46`, the hidden client started with Malum and bound Neo-Voxy's Iris pipeline on GLA 4.6 Metal. It entered and left the planet with AuramBliss active. The loaded top slab reproduced all seven compute FloodFill samples from the prior archive. All 1,009 runtime file hashes matched after play. The client exited with zero foreground activations. Full-pack validation is pending. [Throw replay](AURAM_RENDER_VERIFICATION.md#hoglin-and-zoglin-throws-across-up-and-east) · [Directional FloodFill](AURAM_RENDER_VERIFICATION.md#directional-floodfill-through-slabs-on-east)

## Mob knockback and stained-glass candidate

This candidate uses Cubism `65e99fa` with the folded contact archive's companion jars, shader tree, and datapacks. Two assemblies matched SHA-256 `410bdc8ca69abea33541265b2f3059c5f5b8e08f89fa6669c530b80bef3d0fa4`. It passed the dedicated mob knockback replay and the isolated FloodFill transmission replay with regular and cached materials. [Candidate archive](../build/distributions/Auram-Planet-Forge-1.20.1-65e99fa-a4bed81-ed27cac-b718bbd.zip) · [Mob knockback](AURAM_RENDER_VERIFICATION.md#mob-weapon-knockback-across-up-and-east) · [Stained-glass replay](AURAM_RENDER_VERIFICATION.md#floodfill-through-stained-glass-across-up-and-east)

## Sword sweep candidate on Neo-Voxy 0.4.69

The candidate archive uses Cubism `cbfabab` with the same companion jars, shader tree, and datapacks as the folded contact archive. Two assemblies matched SHA-256 `657aba8dc8c702f8a8f055f1bb3d06b23e4e0265a19ab8ee6e9217c3a867dd4e`. The candidate passed dedicated sword sweeps and the isolated cold and mixed terrain replay. The regular and cached floor depths matched within 0.1 blocks at the observed opening. [Candidate archive](../build/distributions/Auram-Planet-Forge-1.20.1-cbfabab-a4bed81-ed27cac-b718bbd.zip) · [Sword replay](AURAM_RENDER_VERIFICATION.md#sword-sweeps-across-up-and-east) · [Terrain replay](AURAM_RENDER_VERIFICATION.md#cold-and-mixed-terrain-on-neo-voxy-0469)

## Neo-Voxy 0.4.69 archive with folded block contacts

The archive for Auram `788dcfae` pins Cubism `3bf4283`, Neo-Voxy `a4bed81`, Core `ed27cac`, AuramBliss `b718bbd` and the companion at `e093942`. Its profile is `00698d5:distribution/auram.json`. It uses Optics Portals 0.1.5 from the base. Two assemblies matched SHA-256 `d3cbab519c6b817de18788d499067c1fcb47e3a406ea6b34e79ee35c34a1e25a`. The hidden rendering replay checked all 1,009 runtime file hashes after play. The exact archive passed all 34 dedicated crossing markers in `matrix-contact-3bf4283-archive`. [Development archive](../build/distributions/Auram-Planet-Forge-1.20.1-3bf4283-a4bed81-ed27cac-b718bbd.zip) · [Combined render replay](AURAM_RENDER_VERIFICATION.md#sprint-particles-and-cached-fields-on-neo-voxy-0469)

Both `kit-0469-contact-selective-ordinary` and `kit-0469-contact-selective-planet` reopened from the title screen and recovered the original inventories and the new barrel with 37 diamonds. The upgraded worlds kept all 1,009 installed file hashes. Rollback restored 1,049 ordinary files and 1,239 planet files, including 45 and 96 Voxy paths respectively. All four launches used GLA 4.6 Metal, AuramBliss and Neo-Voxy's Iris pipeline with zero foreground activations.

The saved data confirmed that both replays preserved the Overworld generator and seed. The existing planet kept its seven-chunk `cubism:flat_planet_v1` generator through upgrade and rollback. The restored planet held its three original barrels, and the upgrade barrel position was air. The restored ordinary world held its original inventory and registered the three vanilla dimensions and Auram Zero, matching the earlier ordinary restore. The players' saved locations after upgrade and after rollback were in the Overworld.

The two-client dedicated replay on this archive passed survival walking in both directions at UP/EAST, dimension isolation, same-client reconnect, server restart, return and respawn. The replay checked 2,022 installed file copies across the server and clients after shutdown. [Dedicated replay](AURAM_RENDER_VERIFICATION.md#dedicated-restart-on-the-folded-contact-archive)

The same archive passed compute and raster FloodFill replays on the loaded three-face furnace, with an ordinary Overworld control for each backend. A separate raster replay verified lamp edits and live Vapor beyond the regular client cache. [Light and smoke readbacks](AURAM_RENDER_VERIFICATION.md#compute-and-raster-floodfill-on-the-folded-contact-archive)

The water replay verified the near-to-Voxy handoff, drain and refill, resize, and Bliss reload in the EAST basin. Projection readbacks put the floor about 60 blocks from the camera and the water front about 50 blocks away in both renderers. The Voxy depth textures agreed after the basin's stained glass was removed. [Water and stained-glass readbacks](AURAM_RENDER_VERIFICATION.md#water-handoff-on-the-folded-contact-archive)

The disposable Auram preview tree `2649a945` matched all 1,007 archive files placed at pack destinations. The release script previewed build 1691. Full-pack verification and publication remain pending.

## Initial Neo-Voxy 0.4.69 development archive

The initial archive for Auram `788dcfae` used Cubism `2ae2810`. Voxy checks Embeddium readiness in the storage frame of each terrain face when setting its near plane. The shadow depth correction preserves the section and face used for folded terrain coverage. Two assemblies matched SHA-256 `cd2dac8ac1dcf168d6cb5dc83e3ede3d9fbe086469241bdb03ef11c078e4c634`. All packaged jars and shaders matched the selected GLA replay. [Initial archive](../build/distributions/Auram-Planet-Forge-1.20.1-2ae2810-a4bed81-ed27cac-b718bbd.zip) · [Depth and field replay](AURAM_RENDER_VERIFICATION.md#near-clipping-on-neo-voxy-0469)

Both `kit-0469-optics015-selective-ordinary` and `kit-0469-optics015-selective-planet` reopened the upgraded save and kept the original inventories and the new 37-diamond barrel. All 1,009 installed files retained their hashes. Rollback restored 1,049 ordinary files and 1,239 planet files, including 45 and 96 Voxy paths respectively. Fresh clients opened both restored copies. The restored planet kept all three original barrels and the new barrel position returned to air. All four clients used AuramBliss with Neo-Voxy's Iris pipeline on GLA 4.6 Metal and recorded zero foreground activations.

The two-client `dedicated-0469-pinned-restart` replay passed dimension isolation with Twilight Forest, the Nether and the Overworld while the traveler stayed on the planet. It also recovered the saved dimension and furnace after disconnect and dedicated restart, then passed return and death. A separate supported walk replay passed UP-to-EAST after the two-client fixture started walking before the floor was confirmed. The current full-pack rehearsal remains pending. [Dedicated restart and walking evidence](AURAM_RENDER_VERIFICATION.md#dedicated-restart-on-neo-voxy-0469)

In a disposable Auram clone, release-preview tree `a8458b9f` contained all 1,007 archive files at their pack destinations, with the planet definitions under `minecraft/optional-save-datapacks`. Auram's `scripts/release.py --dry-run` previewed build 1691 from that tree. It produced a changelist preview only. The pack publication and signing workflow remains pending.

### Block contact across UP/EAST

The dedicated `edge-contact-ocelot-control` replay landed on an EAST bed from UP. The collision stopped the animal, but the contact state was air and walking made no step sound. With the contact hooks, the same walk played `minecraft:block.wood.step`. In `edge-contact-selected-create`, the side of the bed gave a pig ordinary fall damage and zero rebound. The Overworld bed bounced it at 2.64 blocks per tick. Slime bounced at 4.0 in both scenes, and the blue ice slide matched the ordinary control.

The selected server used Malum 1.6.7, Sable 2.0.5-port.1, Create 6.0.8 and Create Aeronautics 1.3.5. With a partial-height fixture block, Forge's step sound, running effects and landing effects all received the actual EAST position and state. The fall sound hook reads the material after Sable's support lookup so both mixins can apply. The dedicated test recorded sound events and effect calls.

Blueprint 7.1.3 redirects the block-step call to publish its step event. Cubism supplies the folded block, position and state as inputs to that call. The arguments remain correct when Blueprint adds the block receiver to the redirected signature. The reduced Forge client and dedicated server loaded both mods together. The hidden client used Auram’s stock Neo-Voxy 0.4.81-beta.1 and AuramAdapt 3.0.11, walked across UP/EAST in both directions with one furnace source, and returned to the Overworld with GL error zero.

The hidden GLA client created 12 sprint particles from the EAST bed using the normal terrain particle provider. The first particle drew beside the player at (64.615, 72.1, 0.700) and looked up its model data at the EAST bed (577, 72, 0). The control looked up the model data at projected air (64, 71, 0). The ordinary bed used its original source (55, 181, 0) in both builds. Remote landing particles and contacts inside blocks remain open.

Cubism `82e2de3` passed the minimal contact replay and all 34 dedicated edge, corner, orbit and re-entry markers in `matrix-edge-contact`.

## Optics Portals 0.1.5 candidate

The candidate for Auram `f53f2a3e` combines Cubism `2ae2810`, Core 1.0.335 at `ed27cac`, Neo-Voxy 0.4.68-beta.1 at `60ee5ae`, and the planet shader branch at `b718bbd`. It keeps the lighting companion at `e093942` and uses Optics Portals 0.1.5 from the base. Two assemblies produced SHA-256 `485548a17fae29c44c8645b0ad4ab491b37de725936ea4ea1202ede42526a36a`. The archive's shader bytes match the selected Optics replay. [Candidate archive](../build/distributions/Auram-Planet-Forge-1.20.1-2ae2810-60ee5ae-ed27cac-b718bbd.zip) · [Optics and field replay](AURAM_RENDER_VERIFICATION.md#cached-fields-on-neo-voxy-0468-and-optics-portals-015) · [Item interactions](AURAM_RENDER_VERIFICATION.md#boat-and-lily-pad-placement-across-upeast)

## Neo-Voxy 0.4.68 development candidate

The archive for Auram `2a8d049d` uses Cubism `0fd0ebe`, AuramCore `561268a`, Neo-Voxy `60ee5ae`, and AuramBliss `e0b793e`. The lighting companion comes from `e093942`. Cubism preserves Malum's pickup aura across planet faces. The archive rebuilt byte for byte with SHA-256 `c4e238dbef0ef43ff941d104565806c9ff993875168f950a9c1c37f7e54e3d02`. [Development candidate](../build/distributions/Auram-Planet-Forge-1.20.1-0fd0ebe-60ee5ae-561268a-e0b793e.zip) · [Renderer replay](AURAM_RENDER_VERIFICATION.md#near-terrain-handoff-on-neo-voxy-0468)

The Core 1.0.333 candidate passed selected-mod replays for the Malum launch, GLA depth handoff, both FloodFill backends, and compute Vapor. Core 1.0.334 introduces a portable Living Horizon image library and an Item Particles cache. The planet branch build at `e5c70ad` passed the 309 Core tests. All 142 jar entries for Vapor, wind, field coordinates, and ship fields matched the 1.0.333 build. In the ordinary-save rehearsal the first Overworld snapshot arrived while the player was still in Auram Zero, and the runner stopped before the barrel checks. The client switched to the Overworld about two seconds after that snapshot and rebound the Voxy Iris pipeline. Later rehearsals wait for the Overworld after completing origin selection. [Core 1.0.334 archive](../build/distributions/Auram-Planet-Forge-1.20.1-0fd0ebe-60ee5ae-e5c70ad-e0b793e.zip)

The Core 1.0.335 archive targets Auram `7ec5fbf0` with the planet branch at `ed27cac`. Core 1.0.335 changes cold region compression, Living Horizon cache cleanup, and Item Particles checkpoints. All 314 Core tests passed with the pack's AuramAdapt 3.0.7 jar supplied through `-PauramAdaptJar`. The default test fixture, Adapt 3.0.2, reported four UI hook mismatches. The compiled Vapor, wind, coordinate, and ship field files matched the 1.0.334 candidate. Two assemblies produced SHA-256 `78988707a2a6c5ea1d6e99451eea71997f25e203bcff139ab9af1f56a1ba794a`. [Core 1.0.335 archive](../build/distributions/Auram-Planet-Forge-1.20.1-0fd0ebe-60ee5ae-ed27cac-e0b793e.zip)

The `kit-0468-core335-selective-ordinary` and `kit-0468-core335-selective-planet` rehearsals used 18 and 16 selected jars, respectively. Both copies entered the planet from the Overworld and recovered the new 37-diamond barrel after the title-screen reopen. All 1,009 installed files retained their hashes in both rehearsals. Rollback restored 1,049 files on the ordinary copy and 1,228 on the existing planet, including 45 and 86 Voxy paths. The restored planet retained both previous barrels and had air at the upgrade barrel's location. All four clients ran on GLA 4.6 Metal with AuramBliss and showed zero foreground activations.

The early-layout archive uses Cubism `1eda52e` so clients receive the planet layout before their first terrain packets. Its other jars, shaders and datapacks match the rehearsed Core 1.0.335 archive. The two-client dedicated replay passed both walking directions across UP/EAST, dimension isolation, same-client reconnect, server restart, return and death. Two assemblies produced SHA-256 `e2874c4073c2bf995133fc8fad1561d2c753d7b84cd0abb07575a78dfc006d15`. [Early-layout archive](../build/distributions/Auram-Planet-Forge-1.20.1-1eda52e-60ee5ae-ed27cac-e0b793e.zip) · [Dedicated replay](AURAM_RENDER_VERIFICATION.md#joining-a-saved-planet-on-core-10335) · [Corner lighting replay](AURAM_RENDER_VERIFICATION.md#three-face-furnace-on-the-pinned-archive)

The pinned `1eda52e` archive repeated both save rehearsals in `kit-0468-early-layout-selective-ordinary` and `kit-0468-early-layout-selective-planet`. Each replay verified the new 37-diamond barrel and the existing inventory after reopening the world from the title screen. Both matched all 1,009 installed file hashes. Fresh clients opened the restored 1,049-file ordinary copy and 1,228-file planet copy. The restored planet kept both original barrels and the new barrel position was air. All four hidden GLA clients exited with zero foreground activations.

## Rehearsed Neo-Voxy 0.4.67 archive

The development archive for Auram `f5aebed4` uses Cubism `277bf8f`, AuramCore 1.0.333 from `561268a`, and Neo-Voxy 0.4.67-beta.1 from `fc6c8a2`. The lighting companion and AuramBliss come from `e093942`. The base supplies AuramAdapt 3.0.7 and Optics Portals 0.1.4. The archive SHA-256 is `ddf8da6cfd47df3f89ab458c8e36e6a51b1f92de603d75640c29466f2a25e241`. [Development archive](../build/distributions/Auram-Planet-Forge-1.20.1-277bf8f-fc6c8a2-561268a-e093942.zip)

The archives with the provisional and committed source manifests contain the same four jars, 996 shader files, and two optional datapacks. Core passed 309 tests. Neo-Voxy passed 134 tests and skipped one. The selected GLA replays exercised regular and cached terrain, compute and raster FloodFill, compute Vapor, and an edited marker seen through Optics. [Renderer replay](AURAM_RENDER_VERIFICATION.md#cached-fields-on-neo-voxy-0467-and-core-10333)

The `kit-0467-core333-selective-ordinary` and `kit-0467-core333-selective-planet` rehearsals each used 15 selected jars, including the lifecycle probe. Both saves kept their original barrel and recovered the new planet barrel with 37 diamonds after reopening from the title screen. All 1,006 installed files matched their expected hashes. Rollback restored 1,046 files on the ordinary copy and 1,043 on the existing planet copy, including 45 Voxy paths each. The restored planet reopened with the original barrel and air at the upgrade barrel's position. All four test clients exited with zero foreground activations.

The standalone Cubism jar also passed planet entry and return with Auram's shipped Core, Voxy, lighting companion, and Bliss in a 16-jar fixture. Use the matched archive to exercise folded LOD, FloodFill, and Vapor. The current development archive has been rehearsed with selected mods. The full-pack rehearsal is pending.

### Earlier Neo-Voxy 0.4.65 archive

The development archive for Auram `45bf7e7c` pins Cubism `10f7607`, AuramCore 1.0.328, Neo-Voxy 0.4.65-beta.1 from `3387dc5` and AuramBliss `0f615ef`. Its profile is `64d390f:distribution/auram.json`. Its base supplies Optics Portals 0.1.3. The archive rebuilt byte for byte with SHA-256 `60ccbc8d0c4fdf4ccdd7d9ead82d9f4e13bcc4048769d65ca598c6494cc2c39d`. Neo-Voxy passed 131 tests and skipped the opt-in compression benchmark. The Cubism jar is the same one that passed 34 dedicated crossing checks. [Development archive](../build/distributions/Auram-Planet-Forge-1.20.1-10f7607-3387dc5-ac277f4-0f615ef.zip) · [Renderer replay](AURAM_RENDER_VERIFICATION.md#cached-fields-on-neo-voxy-0465)

The local Auram overlay at `ceff2466` matched all 986 shared files and passed the release script's dry run for build 1672.

The Neo-Voxy 0.4.64 archive targeted Auram `ef3b9bf7` and used AuramBliss `476159d8`. Its SHA-256 was `edf3cda70bff5ada97e1982c72e27f11218d6079844430dd7203604ecdedbbf8`. The local Auram overlay at `873d3ad0` matched all 985 shared files and passed the Auram release dry run. The pack's Flerovium and Dynamic Surroundings range checks use the listener's face. [Earlier archive](../build/distributions/Auram-Planet-Forge-1.20.1-10f7607-c5bce10-ac277f4-476159d.zip) · [Renderer replay](AURAM_RENDER_VERIFICATION.md#cached-fields-on-neo-voxy-0464) · [Full-pack audio replay](AURAM_RENDER_VERIFICATION.md#sound-across-upeast)

The earlier `678c8288` archive used Cubism `9682886`, Core 1.0.328, Neo-Voxy 0.4.63-beta.1 and AuramBliss `d3e3fa0`. The archive rebuilt byte for byte with SHA-256 `d22b38303f4b98cd5d95b6a76724d36142d4c7ae857ff383211633c7c72cd4c1`. The local Auram overlay at `b21a9fa2` matched all 983 shared files and passed the Auram release dry run. [Earlier archive](../build/distributions/Auram-Planet-Forge-1.20.1-9682886-f57df43-ac277f4-d3e3fa0.zip) · [Renderer replay](AURAM_RENDER_VERIFICATION.md#optics-surface-shading-and-planet-fields)

The preceding `6da383a0` archive used the same jars with AuramBliss `752a9472`. Its exact Cubism jar passed all 34 dedicated crossing markers and the six barrel placement cases with Sable installed. The full Auram ship replay tested placement and smoke transfer after crossing. [Earlier archive](../build/distributions/Auram-Planet-Forge-1.20.1-9682886-f57df43-ac277f4-752a947.zip) · [Placement and ship evidence](AURAM_RENDER_VERIFICATION.md#barrel-placement-across-upeast)

The `4209064b` archive passed the full Auram upgrade and rollback rehearsals on copies of an ordinary save and an existing planet. Both reopened from the title screen and kept all 978 installed files byte for byte. The existing planet kept both 37-diamond barrels and passed survival bucket placement and pickup across UP/EAST. The ordinary save's new planet kept its barrel and exercised the ship across the same fold. [Earlier archive](../build/distributions/Auram-Planet-Forge-1.20.1-9682886-f57df43-ac277f4-4d25d93.zip) · [Save rehearsal details](#rollback-from-the-packaged-development-kits)

The Forge mod is opt-in per save. Enable the flat or noise planet datapack and keep the selected AuramBliss options and Prism GLA launch settings. The matching builds cover folded terrain in Embeddium and Neo-Voxy, FloodFill and Vapor, and predicted walking, creative flight and elytra turns. Use this Cubism build on both the client and server because the flight change updates the movement channel.

Copy the chosen datapack into the save’s `datapacks` directory. An operator can run `/cubism enter auram:planet` for the flat planet or `/cubism enter auram:noise_folded` for the generated planet. Use `/cubism return` to go back to the saved departure point. Auram can choose a progression trigger separately from the generator settings. The Nether and End keep the pack's ordinary generators. The End portal remembers the point of entry on the planet.

### Earlier Auram 7ec3803c archive

| Component | Source revision | Tested jar SHA-256 or Git tree |
|---|---|---|
| Cubism, Forge 1.20.1 | `1102c08` | `01b6a039d4240c7b2e3f9b4dcf05c4957fbf8910101e760dfae0b17816a74f76` |
| AuramCore 1.0.326 | `666fe86e` | `b2dbda3b051ce9433ba3adce7f94b5b168e7cd7e02b308b61777365a9453ed6b` |
| Neo-Voxy 0.4.62-beta.1, Forge client edition | `ae3a0023` | `d0786aa6b0612acd82b82667f3ed545d2653c537b287fa3a15938247a906a763` |
| Lighting companion | Auram `3a8ebf8d` | `bb9abaa5e6c97d7615d0b838cf33079adefb5383b2fd2745a3e83b3a2d6a1ed7` |
| AuramBliss | Auram `bac663d6` | Shader subtree `07ff010ab220a9ed80df31111d77a5a4bd84423d` |
| Optics Portals 0.1.1 from the base pack | Auram `f9826c43` | `8e9140d30b0a1ef6aa9b3696269668b6dcd54274c0d36e0967ea21fb20fd5ce8` |
| Create Aeronautics 1.3.5 from the base pack | Auram `0072d804` | `73382eff9f6f94ee2c4946541927e9567cb57662f38601f2c5ba0904ae1b90ac` |
| Planet datapacks | Cubism `1102c08` | Flat `832ac0a4f92e9326a24683a84c83d8eadb9532ed` and noise `b2b26d85a6e314f3abbaf1207b0a4c7e06fa8828` |

Use a copy of Auram `7ec3803c` with Optics Portals 0.1.1, Adapt 3.0.4, Create Aeronautics 1.3.5 and Sable `2.0.5-port.1`. Install the archive's four named jars and complete shader tree. Keep the copied instance's `AuramBliss.txt` shader options. [Installation and rollback](../distribution/INSTALL.md)

The archive SHA-256 is `68688d5c425cf7a2a763b9bb231201d19284a9ab6257d34b90428e05cd8b3836`. A second assembly reproduced it byte for byte. The Auram overlay at `7244bc3c` matches all 974 shared runtime, source manifest and license files in the archive. Auram's release dry run passed. [Download the archive](../build/distributions/Auram-Planet-Forge-1.20.1-1102c08-ae3a002-666fe86-bac663d.zip)

Core passed 309 tests against Adapt 3.0.4. Neo-Voxy passed 131 tests and skipped the opt-in compression benchmark. The focused GLA replay passed fractional-scale depth handoff, Voxy water and glass, a cached lamp edit, and Vapor readback outside regular chunk distance. [Fractional viewport and field replay](AURAM_RENDER_VERIFICATION.md#fractional-voxy-viewport-on-core-10326)

In `kit-0462-ordinary`, the full pack added a planet to a copied ordinary save and recovered 37 diamonds after reopening from the title screen. All 972 installed runtime files matched the archive. Rollback restored 7,008 files byte for byte, including 90 Voxy paths. A fresh client reopened the original Overworld with its original shader.

In `kit-0462-planet`, the existing planet reopened with 37 diamonds in each of two barrels. Survival bucket placement and pickup passed across UP/EAST. All 972 installed runtime files matched the archive. Rollback restored 7,641 files, including 131 Voxy paths. A fresh client confirmed the original barrel, checked the location of the added barrel was empty, and returned to the Overworld. All four clients used AuramBliss on GLA 4.6 and exited with zero foreground activations.

The two-client dedicated replay loaded the exact archive jars. It passed both directions of survival seam walking, separate planet and Overworld field sessions, reconnect without intervention, dedicated restart, return and death. [Dedicated lifecycle replay](AURAM_RENDER_VERIFICATION.md#dedicated-lifecycle-on-neo-voxy-0462)

### Save rehearsal with the potion and snowball ports

The `e4401db` archive adds the cross-face witch, snow golem, splash potion and lingering cloud ports to the same Auram `7ec3803c` base. Its SHA-256 is `3b094c3c47fb4a8d72493bad51c6543ce89148b9465d81e32a15cb6c350a63e4`. It rebuilt byte for byte and passed all 34 dedicated crossing markers. [Development archive](../build/distributions/Auram-Planet-Forge-1.20.1-e4401db-ae3a002-666fe86-bac663d.zip)

The `kit-throwables-ordinary` and `kit-throwables-planet` rehearsals each matched all 972 installed runtime files after play. Both clients reopened their saves. The planet replay verified the original and added barrels and both cross-face water bucket operations. The ordinary restore matched 7,008 files, including 90 Voxy paths. The planet restore matched 7,641 files, including 131 Voxy paths. All four clients exited with zero foreground activations.

### Core 1.0.328 and Neo-Voxy 0.4.63 development candidate

The next candidate targets Auram `6da383a0` with Optics Portals 0.1.2. Its manifest pins Cubism `69dabee`, Core `ac277f4a`, Neo-Voxy `f57df43e`, the lighting companion `3a8ebf8d` and AuramBliss `752a9472`. The archive rebuilt byte for byte with SHA-256 `733c9434575e058b5e208a5c1525ae41eb1d76561b61e2b44da7705514ddf046`. Its dedicated crossing route passed all 34 markers. Core passed 309 tests. Neo-Voxy passed 131 tests and skipped the opt-in compression benchmark. [Development archive](../build/distributions/Auram-Planet-Forge-1.20.1-69dabee-f57df43-ac277f4-752a947.zip)

The `fractional-0463-lit-cache` replay used GLA 4.6 and Neo-Voxy's Iris pipeline. At 1276×717 and 85% scale, the Voxy depth attachments were 1085×609. Cached water had distinct front and opaque depths, which converged after draining. The first glass check sampled only the center pixel. I stopped the replay after 31 reads showed only the floor at that point. The follow-up measured 1,210 pixels with distinct front depths in the glass region and zero after removing the layer. It also recovered near depth after shader reload and verified the cached lamp edits with a continuing Vapor field. [Renderer replay](AURAM_RENDER_VERIFICATION.md#cached-glass-on-core-10328-and-neo-voxy-0463)

In `kit-328-0463-ship`, the full pack reopened a copied ordinary save after adding the planet and verified the 37-diamond barrel. The same client assembled a campfire and froglight on a Sable ship. The GPU probe reported light weight 1.0, one occupied ship Vapor cell and GL error zero in the Overworld, on UP and after the ship crossed to EAST. Its GPU pose matched the projected ship position at all three samples. The largest quaternion error, measured as one minus the absolute dot product, was approximately `2e-8`. The client returned to the Overworld and exited with zero foreground activations. All 977 installed files still matched the archive.

The rollback restored all 7,020 files from the ordinary backup, including 90 Voxy paths. A fresh full-pack client reopened the restored Overworld with AuramBliss, received the server's home check and exited with zero foreground activations. This rehearsal used the `69dabee` archive.

The `06a7ac2` archive adds the ghast and explosion ports to the same stack. It rebuilt byte for byte with SHA-256 `614eb15ea7f5861647b92f2f1ad2b7facd3bded2f757a336834298d7b98972bc`. The exact jar and flat datapack passed all 34 dedicated crossing markers. [Development archive](../build/distributions/Auram-Planet-Forge-1.20.1-06a7ac2-f57df43-ac277f4-752a947.zip) · [Explosion replay](AURAM_RENDER_VERIFICATION.md#explosions-across-upwest)

The full-pack `kit-328-0463-existing-planet` rehearsal reopened a copied planet with both 37-diamond barrels intact. Survival water placement and pickup crossed UP/EAST, and all 977 installed files still matched the `06a7ac2` archive. Rollback restored all 7,641 files, including 131 Voxy paths. A fresh client found the original barrel and air at the added barrel's position, then returned to the Overworld with AuramBliss and GL error zero. Both clients exited with zero foreground activations. The local Auram overlay commit `e91e8d3a` matches the archive's 979 shared files and passed the Auram release dry run.

The `330834c` archive adds the boat port. Both builds of this archive matched SHA-256 `89060663fc4a65d73639e7dc0de455298de86d94a00ab7b3bea16f8e5ffea440`. Its exact Cubism jar and flat datapack passed all 34 dedicated crossing markers. [Boat development archive](../build/distributions/Auram-Planet-Forge-1.20.1-330834c-f57df43-ac277f4-752a947.zip) · [Dedicated boat replay](AURAM_RENDER_VERIFICATION.md#boats-across-upeast)

The `1e91c6d` archive also includes the fire starter port. Its rebuild matched SHA-256 `5f8a8cede3b18227b747ffa425f3d77e151550356e523b9dea42b2005312782e`. The dedicated run from that archive passed all 34 crossing markers. [Fire starter development archive](../build/distributions/Auram-Planet-Forge-1.20.1-1e91c6d-f57df43-ac277f4-752a947.zip) · [Dedicated fire starter replay](AURAM_RENDER_VERIFICATION.md#fire-starters-across-upeast)

### Earlier Neo-Voxy 0.4.61 archive

| Component | Source revision | Tested jar SHA-256 or Git tree |
|---|---|---|
| Cubism, Forge 1.20.1 | `806f673` | `bdb5266d4123cb517261aad1820817c78737ff3c003873c85d9659a89d0fcc7d` |
| AuramCore 1.0.325 | `f1d56c14` | `63ce668a187e465b874f1ba6365aa0e9916c8ccac635942544d1f4dd11c2cb2b` |
| Neo-Voxy 0.4.61-beta.1, Forge client edition | `4c53d4cc` | `64939e776eba390fee447f3a1934a604eabc6bf760677e809b842849add5a42d` |
| Lighting companion | Auram `3a8ebf8d` | `bb9abaa5e6c97d7615d0b838cf33079adefb5383b2fd2745a3e83b3a2d6a1ed7` |
| AuramBliss | Auram `3ded4fe` | Shader subtree `3fd5789e2c77eb082bdafed612f94ea90ab1b3d2` |
| Optics Portals 0.1.1 from the base pack | Auram `f9826c43` | `8e9140d30b0a1ef6aa9b3696269668b6dcd54274c0d36e0967ea21fb20fd5ce8` |
| Create Aeronautics 1.3.5 from the base pack | Auram `0072d804` | `73382eff9f6f94ee2c4946541927e9567cb57662f38601f2c5ba0904ae1b90ac` |
| Planet datapacks | Cubism `806f673` | Flat `832ac0a4f92e9326a24683a84c83d8eadb9532ed` and noise `b2b26d85a6e314f3abbaf1207b0a4c7e06fa8828` |

Use Auram `053dbb4b` with Optics Portals 0.1.1, Adapt 3.0.4, Create Aeronautics 1.3.5, and Sable `2.0.5-port.1`. Replace the Core and Neo-Voxy jars using the packaged filenames `AuramCore-1.0.325.jar` and `neo-voxy-0.4.61-beta.1.jar`. Mods Optimizer selected the shipped Core jar in earlier runs that used a different filename. From the Auram repo, extract the entire matched shader into an empty development directory.

```sh
git archive 3ded4fe minecraft/shaderpacks/AuramBliss | tar -x -C "$development_directory"
```

The archive SHA-256 is `dbbe274cbb4cfbc1b3c56cb2d760808f71f0cfa7e4530058e6ec5765d8b07790`. A second assembly reproduced the archive byte for byte. Core passed 309 tests. Neo-Voxy passed 131, with one skip. The Auram release overlay at `4165e6a8` matches all 974 shared files in the archive. Auram's release dry run passed. [Download the archive](../build/distributions/Auram-Planet-Forge-1.20.1-806f673-4c53d4c-f1d56c1-3ded4fe.zip)

In `kit-0461-current-ordinary`, the full pack added a planet to a copied ordinary save. After reopening from the title screen, the server recovered 37 diamonds from the new planet and the player returned home. All 972 installed runtime files matched the archive. Rollback restored 7,202 files byte for byte, including 90 Voxy paths. A fresh client reopened the original Overworld with its original AuramBliss shader.

In `kit-0461-current-planet`, the upgraded existing planet reopened with 37 diamonds in each of two barrels. Survival bucket placement and pickup passed across UP/EAST. All 972 installed runtime files still matched. Rollback restored 7,641 files, including 131 Voxy paths. A fresh client entered the restored planet, verified the original barrel and the absence of the second, then returned home. All four clients ran AuramBliss on GLA 4.6 with no macOS foreground activations. [0.4.61 rendering replay](AURAM_RENDER_VERIFICATION.md#portal-world-texture-baking-on-neo-voxy-0461)

The `dedicated-0461-current` replay exercised concurrent dimensions, both directions of seam walking, reconnect, restart, return and death. The first reconnect completed after a diagnostic read request resumed the stalled Forge login. [Dedicated replay](AURAM_RENDER_VERIFICATION.md#dedicated-lifecycle-on-neo-voxy-0461)

The subsequent `dedicated-0461-nio-login` replay used the same integration stack with a Cubism client fix for the stalled NIO login. Reconnect completed unaided while a second player stayed online. Dedicated restart, return and death passed in the same run. The full-pack save rehearsals above apply to that earlier archive. [Clean reconnect replay](AURAM_RENDER_VERIFICATION.md#dedicated-reconnect-with-the-nio-login-fix)

### Mob gameplay development candidates

Cubism `967887c` includes the navigation, brain and ranged-combat changes in this section. Skeletons, pillagers and piglins hit targets across UP/WEST in both directions after a wall was removed. The archive uses the pinned Core 1.0.326, Neo-Voxy 0.4.62, lighting companion and AuramBliss. The Cubism jar and archive both rebuilt byte for byte. The archive SHA-256 is `03f965ef072540ecb4c4283532f4948669feab65ee0f187ff0f68169664bc251`. The exact Cubism jar and flat datapack passed all 34 dedicated crossing markers. [Mob gameplay archive](../build/distributions/Auram-Planet-Forge-1.20.1-967887c-ae3a002-666fe86-bac663d.zip) · [Crossbow replay](AURAM_RENDER_VERIFICATION.md#crossbows-across-upwest)

The archive jar repeated the zombie gate, spider fallback, villager sensing and moving walk target replays successfully. The first repeat of the ordinary bee control missed its sting deadline at ten blocks. The five-block control recorded a sting, and the replay passed the four cross-face flight routes. All replays in this cycle used disposable dedicated servers. The full-pack renderer, save upgrade and rollback evidence in this document applies to `1102c08`.

Cubism `e03fb05` includes the folded brain sensor and walk-target changes. Villagers sensed the nearer entity across UP/WEST and replanned fixed and moving walk targets across UP/EAST. The development archive has SHA-256 `a159a4f0365d8228bd558700c2646218cd828ee3c7f229e73b02e082454b6f2a`. It rebuilt byte for byte and passed all 34 crossing markers using its exact Cubism jar and flat datapack. [Villager movement archive](../build/distributions/Auram-Planet-Forge-1.20.1-e03fb05-ae3a002-666fe86-bac663d.zip) · [Dedicated movement replay](AURAM_RENDER_VERIFICATION.md#villager-walk-targets-across-upeast)

Cubism `e376c23` projects the spider's direct fallback target and clears it on a successful turn. The development archive has SHA-256 `b0030e250e3a8408c2ecf732a48bd05bb9e4ff89e99046a6f55861aa4d6c376f`. It rebuilt byte for byte and its exact Cubism jar and flat datapack passed all 34 dedicated crossing markers. [Spider fallback archive](../build/distributions/Auram-Planet-Forge-1.20.1-e376c23-ae3a002-666fe86-bac663d.zip) · [Dedicated spider replay](AURAM_RENDER_VERIFICATION.md#spider-fallback-across-upwest)

Cubism `9902f83` projects flying navigation targets into the mob's frame. Bees crossed UP/EAST and UP/WEST in both directions, and the zombie gate replay still passed. The development archive retains the pinned integration stack and has SHA-256 `cd02ad52488e02c48d645d069704af401565b3c6285064e2ec83df45c18bbf0a`. It rebuilt byte for byte and passed all 34 dedicated crossing markers. [Flight pursuit archive](../build/distributions/Auram-Planet-Forge-1.20.1-9902f83-ae3a002-666fe86-bac663d.zip) · [Dedicated bee replay](AURAM_RENDER_VERIFICATION.md#bee-pursuit-across-upeast-and-upwest)

Cubism `d14ddcb` lets ground mobs pursue a target across a fold and clears the old path when they turn. The candidate combines that jar with the pinned Core 1.0.326, Neo-Voxy 0.4.62, lighting companion and AuramBliss. Its SHA-256 is `3ea75ba2d0284ad3ec74f0e785ee44731d193c950cc4227752931d852cb1a13e` and a second assembly reproduced the archive byte for byte. A dedicated Forge replay ran its exact Cubism jar and flat datapack and passed all 34 edge, corner, space and re-entry markers. The full-pack save and renderer evidence above applies to the pinned `1102c08` archive. [Ground pursuit archive](../build/distributions/Auram-Planet-Forge-1.20.1-d14ddcb-ae3a002-666fe86-bac663d.zip) · [Dedicated pursuit replay](AURAM_RENDER_VERIFICATION.md#ground-pursuit-across-upeast)

Cubism `4a5fd09` uses the victim's face to calculate base knockback. The dedicated damage replay verified both directions across UP/EAST and matched the ordinary Overworld control. The archive uses the Core 1.0.326 and Neo-Voxy 0.4.62 stack. It rebuilt byte for byte with SHA-256 `bcd1110e2a180b8f83e564e5e0ed5fc9094a2f41e4dd869c83ceb45695931265`. The dedicated server loaded the Cubism jar and flat datapack from that archive and reached all 34 markers at edges, corners, orbit and re-entry. [Candidate archive](../build/distributions/Auram-Planet-Forge-1.20.1-4a5fd09-ae3a0023-666fe86.zip) · [Gameplay coverage](AURAM_PORT_COVERAGE.md#cubismmixinsjson)

### Folded mob targeting candidate

Cubism `ff58c22` adds folded entity search, sight and melee reach. The dedicated Forge replay verified a zombie attacking a villager in both directions across UP/EAST and a stone block preventing damage. The candidate archive uses the earlier Neo-Voxy 0.4.61 stack. Its SHA-256 is `31378b065cf0ae0cc61a0d303676f9020c9fda3438130bfb454aa535b888ee2a`. [Candidate archive](../build/distributions/Auram-Planet-Forge-1.20.1-ff58c22-4c53d4c-f1d56c1-3ded4fe.zip) · [Dedicated mob replay](AURAM_RENDER_VERIFICATION.md#zombie-targeting-across-upeast)

### Neo-Voxy 0.4.60 portal shadow archive

The archive SHA-256 is `ed542606219d768139d5d4e486e7ac3458753464f0cabfa1fc4eb83739d8dfef`. A second assembly reproduced all 976 files and the archive digest. Its jars are byte-identical to the previous cloud kit. Core passed 309 tests. Neo-Voxy passed 130, with one skip. [Download the archive](../build/distributions/Auram-Planet-Forge-1.20.1-806f673-1836f55-f1d56c1-3ded4fe.zip)

The local Auram release branch at `85ba458c` pins the portal shadow fix. `python3 scripts/release.py --dry-run` completed on that branch. The shader retains the planet cloud decks between storage Y=112 and Y=272, with the same heights for cloud shadows and water reflections. [Portal replay](AURAM_RENDER_VERIFICATION.md#portal-occlusion-on-the-planet-shader-branch) · [Cloud replay](AURAM_RENDER_VERIFICATION.md#planet-clouds-from-low-orbit) · [Previous cloud archive](../build/distributions/Auram-Planet-Forge-1.20.1-806f673-1836f55-f1d56c1-8f126a0a.zip)

In `kit-portal-shadow-ordinary`, the full pack entered a newly enabled planet, stored a barrel with 37 diamonds and returned home. The server confirmed the same inventory after reopening from the title screen. All 972 installed runtime files matched the archive after gameplay. Rollback restored 7,202 files byte for byte, including 90 Voxy paths. A fresh client reopened the original Overworld with AuramBliss. Both clients stayed hidden and unfocused with GL error zero and zero macOS foreground activations.

In `kit-portal-shadow-planet`, the upgraded save reopened with 37 diamonds in each of two barrels. The server confirmed survival bucket placement and pickup across UP/EAST. All 972 installed runtime files matched the archive. Rollback restored 7,641 files byte for byte, including 131 Voxy paths. A fresh client entered the restored planet, found the original barrel and air at the second barrel's position, then returned to the Overworld. Both clients reported GL error zero and exited without taking foreground focus.

### Sable update and full-pack rehearsals

Cubism `67ad015` fixes Sable’s render-frame interpolation and the single-block lighting lookup. Its archive passed the lectern and book replay. The datapacks, Core, Neo-Voxy, lighting companion and shader files match the preceding `2f378ae` archive. Auram's release script completed its dry run on the local release branch at `361170b2`. [Sable replay](AURAM_RENDER_VERIFICATION.md#sable-single-block-lighting-and-render-interpolation) · [Sable archive](../build/distributions/Auram-Planet-Forge-1.20.1-67ad015-25229a8-d7b4024.zip)

In `kit-sable-lectern-ordinary`, a copied ordinary save opted into the `67ad015` planet, stored 37 diamonds in a barrel and returned home. The player reopened the world from the title screen and found the diamonds on the planet again. All 971 installed files matched the archive. Rollback restored 7,199 files byte for byte, including 90 Voxy paths. A fresh client reopened the ordinary Overworld with the original AuramBliss shader. Both clients exited with zero macOS activations.

In `kit-sable-lectern-planet`, the full pack opened an existing planet on `67ad015` and stored a second barrel with 37 diamonds. The player returned home and reopened the save from the title screen. Both barrels retained 37 diamonds and all 971 installed files matched the archive. Rollback restored 7,641 files byte for byte, including 131 Voxy paths. A fresh client found the original barrel and air at the second barrel's position, then returned home. Both clients exited with zero macOS activations.

The `dedicated-sable-lectern` replay verified two concurrent clients on `67ad015`. The traveler kept the planet layout, orbital map and EAST furnace while the observer visited Auram Zero, the Overworld and the Nether. Reconnect, dedicated restart, return and death all produced the expected dimension and Vapor state. [Dedicated replay](AURAM_RENDER_VERIFICATION.md#concurrent-dimensions-and-restart-on-the-sable-archive)

The `headless-matrix-sable-lectern` server loaded `67ad015` and the flat datapack directly from the archive. It verified 24 directed edge crossings, eight corner crossings, one exit to space and one re-entry. All 34 markers reached their expected storage position.

### Redstone development archive

Cubism `4ec76a2` carries redstone dust strength and shape updates across the fold. The dedicated replay checked UP/EAST, UP/SOUTH and an ordinary Overworld control. The full Auram pack passed the branch connection, removal and replacement with AuramBliss and Neo-Voxy active. All 971 installed files matched the archive after the client shut down. The jar and archive rebuilt byte for byte. The archive keeps the same Core, Neo-Voxy, companion, shader and datapack bytes as the Sable build. Its SHA-256 is `8937bf08204a507ed3592fde811c748901ac7a6553b56aed339b0d545f7f0226`. The save and multiplayer rehearsals in the previous section apply to the Sable archive. [Redstone replay](AURAM_RENDER_VERIFICATION.md#redstone-dust-across-upeast) · [Redstone archive](../build/distributions/Auram-Planet-Forge-1.20.1-4ec76a2-25229a8-d7b4024.zip)

### Block feedback development archive

Cubism `bf95988` keeps the mining decal and selection outline aligned across the fold. The full-pack replay covered local and server-sent cracks with AuramBliss and with shaders disabled, including a Flerovium control in the ordinary Overworld. The archive retains the redstone archive's Core, Neo-Voxy, companion, shader and datapack bytes. A second assembly reproduced its SHA-256 `ba6a46a56fedd643e39f41c1f3cef08ab7c2b757f36c9a0d31fddb21eb1d1607`. [Block feedback replay](AURAM_RENDER_VERIFICATION.md#selection-and-mining-cracks-across-upeast) · [Block feedback archive](../build/distributions/Auram-Planet-Forge-1.20.1-bf95988-25229a8-d7b4024.zip)

### Bucket development archive

Cubism `806f673` passes the owning block and side to Forge for water bucket interactions across a fold. The full Auram copy used Aeronautics 1.3.4 with the Core 1.0.324 build from the previous archive. On the server, all six placement and pickup checks passed. The two UP operations next to the EAST block still missed client prediction. The jar and archive built byte for byte twice. The archive SHA-256 is `1f6eb560bb76c9c67ff1796b26b84f0cb3f30a40710850d7f1eb19a2c742c895`. [Bucket replay](AURAM_RENDER_VERIFICATION.md#water-buckets-across-upeast) · [Bucket archive](../build/distributions/Auram-Planet-Forge-1.20.1-806f673-25229a8-d7b4024.zip)

### Core 1.0.325 development archive

Auram `843e990c` ships Core 1.0.325 and Create Aeronautics 1.3.4. Core `f1d56c14` carries the folded Vapor integration onto 1.0.325. All 309 Core tests passed against the instance's Adapt 3.0.4 jar. The dedicated replay `core-325-planet-chunky-cold` used Cubism `806f673` and Neo-Voxy `25229a82`. It started a 512-block Chunky job in `auram:planet`, replaced it with a 384-block job and stopped both in the expected order. The global progress command still reported an Overworld job. The Core jar SHA-256 is `63ce668a187e465b874f1ba6365aa0e9916c8ccac635942544d1f4dd11c2cb2b`.

The focused GLA client passed cached water, near mesh restoration, a cached lamp edit and Vapor readback with this archive. The `headless-matrix-core-325-release` server loaded the exact Cubism jar and flat datapack from this archive. It verified 24 directed edge crossings, eight corner crossings, one exit to space and one re-entry. All 34 markers reached their expected storage positions. [Core 1.0.325 replay](AURAM_RENDER_VERIFICATION.md#cached-water-and-furnace-smoke-on-core-10325)

In `kit-core-325-current-ordinary`, the full pack at Auram `843e990c` used Create Aeronautics 1.3.4 and Optics Portals 0.1.0. The copied ordinary save opted into `auram:planet`, stored 37 diamonds in a barrel and returned home. After reopening from the title screen, the player found the same inventory on the planet and returned again. All 971 installed files still matched the archive. Rollback restored 7,202 files byte for byte, including 90 Voxy paths. A fresh client then reopened the original Overworld and AuramBliss shader. Both clients exited with zero AppKit activations.

In `kit-core-325-current-planet`, the same archive upgraded a copy of an existing planet. The player added a second barrel, returned to the Overworld, and reopened the save from the title screen. Both barrels still held 37 diamonds, and all 971 installed files matched the archive. Rollback matched 7,641 files, including 131 Voxy paths. A fresh client opened the restored planet, found the original barrel and air at the second barrel's position, then returned home. Both clients exited with zero AppKit activations. The upgrade also exercised water bucket prediction with the seam chunks loaded. [Bucket replay](AURAM_RENDER_VERIFICATION.md#water-buckets-across-upeast)

The `dedicated-core-325-frozen` replay passed simultaneous level isolation, reconnect, dedicated restart, return and death using the exact archive jars. [Dedicated replay](AURAM_RENDER_VERIFICATION.md#concurrent-levels-and-dedicated-restart-on-core-10325)

The local Auram `release/planet-forge-1.20.1` branch at `536cc8ad` installs this archive's jars, shader tree and datapacks on the same pack revision. All 973 mirrored files matched the archive, and the release script completed its dry run from that commit. This archive's SHA-256 is `2db273376a1323e5b25a0fa5cc78333c2a6f1eb0a88ca293918c8dc159c357e3`. Its profile is `9408b35:distribution/auram.json`. [Neo-Voxy 0.4.59 archive](../build/distributions/Auram-Planet-Forge-1.20.1-806f673-25229a8-f1d56c1.zip)

### Neo-Voxy 0.4.60 and Optics Portals 0.1.1

Auram's `release/planet-forge-1.20.1` branch at `4fa1589c` mirrors 973 files from the new archive and carries the base pack's Optics Portals 0.1.1 jar. The pack release dry run passed. Two builds reproduced the Neo-Voxy slim jar after sorting its generated Forge access rules. The new combination passed the focused graphics replays. [Graphics replay](AURAM_RENDER_VERIFICATION.md#cached-clear-glass-and-optics-on-neo-voxy-0460)

The local release branch at `f7325561` picks up Create Aeronautics 1.3.5 from Auram `0072d804`. The release dry run passed and all 973 mirrored files still match the archive. The Aeronautics jar SHA-256 is `73382eff9f6f94ee2c4946541927e9567cb57662f38601f2c5ba0904ae1b90ac`. The dedicated test exercised docking, a seam crossing, and a restart with both craft parked on EAST. [Dedicated replay](AURAM_RENDER_VERIFICATION.md#docked-craft-on-create-aeronautics-135)

Two clients on the current archive joined the same dedicated server. One walked across UP/EAST and back while the other stayed in the Overworld. The replay also passed travel to the Nether and Auram Zero, reconnect, dedicated-server restart, return, and death. The dedicated replay used a reduced mod set. [Two-client replay](AURAM_RENDER_VERIFICATION.md#concurrent-levels-and-seam-walking-on-neo-voxy-0460)

In the full-pack `kit-0460-aero135-ordinary` rehearsal, a copied ordinary save opted into the planet, stored 37 diamonds in a barrel, and returned to the Overworld. After reopening the save from the title screen, the server found all 37 diamonds and the player returned home again. All 971 installed files matched the archive after play. Rollback restored 7,202 files byte for byte, including 90 Voxy paths. A fresh client reopened the original Overworld with its stock AuramBliss tree. Both clients exited with zero AppKit activations.

The full-pack `kit-0460-aero135-planet` rehearsal added a second barrel to a copied existing planet. The server found both inventories after the player returned from the title screen. Water bucket placement and pickup passed on both client and server with the seam chunks loaded. All 971 installed files still matched the archive. Rollback restored 7,641 files byte for byte, including 131 Voxy paths. A fresh client reopened the restored planet, found the original barrel and air at the second barrel's position, and returned home. Both clients exited with zero AppKit activations.

### Aeronautics development archive

The Aeronautics archive uses Cubism `2f378ae` with Core 1.0.323, Neo-Voxy 0.4.58 and Bliss `3d1061a8`. Its SHA-256 is `99f7d625c4cee3d094acc9d97838937c63c8ad4302d9f645072474c62905c1e6`. The full-pack `kit-2f378ae-ordinary-hidden` rehearsal reopened the upgraded save, recovered a barrel with 37 diamonds on the planet and confirmed all 962 installed files. Rollback restored 7,199 files byte for byte, including 90 Voxy-related paths. A fresh client reopened the original Overworld and shader. The macOS audit recorded zero foreground activations for both clients. [Aeronautics archive](../build/distributions/Auram-Planet-Forge-1.20.1-2f378ae-1a64a939-1bfbc11.zip) · [Aeronautics replay](AURAM_RENDER_VERIFICATION.md#aeronautics-rigid-body-crossing-control)

The first existing-planet rehearsal cloned a previously upgraded fixture that already held the second barrel. Minecraft rejected the same-state placement, and the fixture's subsequent inventory check failed. The current rehearsal starts from the pre-upgrade backup containing just the original barrel.

### Earlier archives

The `871eac8` profile remains available at `53ba9ea:distribution/auram.json`.

That overlay contains four jars, the complete shader directory, two optional datapacks, installation instructions and a source manifest. Its SHA-256 is `8f6d4005bd593f6af28ccf011b9ae87537c6b725cfd86afbc95b99f830dd4970`. Reassembling from the pinned profile reproduced all 965 files and the archive digest. This build includes Embeddium's rounded directional shade and Neo-Voxy's fluid padding. [Verified overlay](../build/distributions/Auram-Planet-Forge-1.20.1-871eac8-1a64a939-1bfbc11.zip) · [Fluid padding evidence](AURAM_RENDER_VERIFICATION.md#fluid-padding-in-neo-voxy)

Core 1.0.323 comes from official release `668bb056`, merged into the planet integration at `1bfbc11`. That build passed 308 Core tests and one bootstrap test with Adapt 3.0.4. Both direct player return and console-directed return passed in game.

In the full-pack ordinary-save rehearsal `kit-871eac8-ordinary`, the player entered `auram:planet`, stored 37 diamonds in a barrel, returned to the Overworld and reopened the save from the title screen. The player entered the planet again and the server found all 37 diamonds. All 962 installed files matched the archive after gameplay. The stopped upgrade save held the new planet and barrel. Rollback restored 7,185 files byte for byte, including 90 Voxy-related paths. A fresh client reopened the restored Overworld.

In `kit-871eac8-planet`, the integrated server found both barrels after reopening from the title screen. Direct reads of the stopped saves confirmed 37 diamonds in each upgraded barrel and 37 in the original backup barrel. Rollback restored 7,641 files byte for byte, including 131 Voxy-related paths. A fresh client entered the restored planet and the server verified the original barrel and air at the test position. The player returned to the ordinary Overworld. Both save rehearsals used AuramBliss on GLA 4.6 and Neo-Voxy's Iris pipeline. All four clients stayed hidden and unfocused with GL error zero and zero macOS foreground activations.

In `dedicated-871eac8-match`, a dedicated Forge server saved and stopped while the player was on `auram:planet`. A fresh client rejoined the restarted server on the planet. Before and after the restart, the client received the planet layout, orbital map and one Vapor source from the furnace at EAST (578, 71, 0). Reconnect opened a new Vapor session. `/cubism return` reached the saved Overworld departure at (55.5, 122, 0.5). The ordinary snapshot had empty planet and Vapor state. Both clients ran AuramBliss on GLA 4.6 with zero GL errors and zero macOS foreground activations. The earlier two-client route covered concurrent dimension isolation. [Two-client evidence](AURAM_RENDER_VERIFICATION.md#dedicated-lifecycle-on-core-10323)

The preceding `428986b` overlay passed the same upgrade, rollback and restart routes. Its SHA-256 is `0f228167f886695f83640350ea76576eaa7b0e3cc94deb76f5a1089828781d4b`. The `kit-428986b-ordinary`, `kit-428986b-planet`, and `guarded-reconnect-428986b` logs record those runs. [Previous verified overlay](../build/distributions/Auram-Planet-Forge-1.20.1-428986b-5d2942e4-1bfbc11.zip)

The preceding verified overlay, [Auram-Planet-Forge-1.20.1-63978b9-5d2942e4-1bfbc11.zip](../build/distributions/Auram-Planet-Forge-1.20.1-63978b9-5d2942e4-1bfbc11.zip), has SHA-256 `2c8b6909f95c41ecb25145624249fdf0ca6b566dec486241e3f39b267315159d`. Its profile is `40cf63b:distribution/auram.json`.

The earlier Core 1.0.323 archive, `Auram-Planet-Forge-1.20.1-877d040-f5a3f5cf-1bfbc11.zip`, has SHA-256 `f188ec113540ae6d9fa47a15357c3557481cdf558b83d36544c1e7db80a38e31`. Its release profile is `f0934fa:distribution/auram.json`. It includes orbital streaming of saved Voxy tiles. The current archive also schedules new terrain on the planet faces. [Cold generation replays](AURAM_RENDER_VERIFICATION.md#cold-voxy-generation-across-planet-faces)

The Core 1.0.322 archive is `Auram-Planet-Forge-1.20.1-068be40-bedd99a7-115a45a.zip`, SHA-256 `9a201840e373bbb0d4714bfe80b1e48ca4a2be31dec0f61463e941628bdada55`. Its matched revisions and jar digests are in the earlier release profile at `4361c1b:distribution/auram.json`.

The previous Core 1.0.321 overlay remains available as `Auram-Planet-Forge-1.20.1-a1c3176-bedd99a7-3a8ebf8d.zip`, SHA-256 `8a4ef515c159da74a2cba4a9d7e2d99aa51ac365e930791d7c8261ec736a02a7`. Its profile is in Cubism commit `09f800a`.

The later structure-lookup candidate, `Auram-Planet-Forge-1.20.1-357f556-bedd99a7-115a45a.zip`, rebuilt byte for byte with SHA-256 `e82e855abbb3ed5028eebe405df568826a402c99590f1f324b04ffd392d905a9`. It uses the same Core, Neo-Voxy, shader and companion builds as the `068be40` kit. Both copied worlds entered the planet, verified a new barrel and reopened from the Minecraft title screen. All 962 installed files matched the archive after play. Rollback reproduced 7,185 ordinary-save files and 7,619 existing-planet files. The restored existing planet retained its original barrel and read air at the new barrel position. Fresh hidden clients reopened both restores on GLA with AuramBliss. The stronghold generation option was added after this archive.

The next Core 1.0.322 candidate, `Auram-Planet-Forge-1.20.1-704e7ae-f5a3f5cf-115a45a.zip`, included the stronghold option and orbital Voxy streaming fix. Both full-pack rehearsals completed title-screen reopen and rollback. The verified archive SHA-256 is `5d58f6c66cfb04f9d4b2e2d48351bdb5b9aacf773e4d603ab006301b7110a0fa`.

The earlier `d97e149-24bcc048-e4e5d4e8` walking kit has SHA-256 `0d1099489d7e594cbbaa0e277a0ce61200a32023426036f9d1da201aae535826`.

An earlier rehearsed archive, `Auram-Planet-Forge-1.20.1-61b74c2-a253b334-569aced7.zip`, has SHA-256 `715dfede2b6f16e1ba2c695c06f97939a82e3a21971a7d7693c1d755d6e10d62`. In `kit-61b74c2-ordinary` the full-pack client upgraded a copied ordinary save, entered the planet and stored 37 diamonds in a barrel. The server confirmed the contents. All 961 installed files matched after play. Restoring the pre-upgrade backup reproduced 7,419 files, including 90 Voxy paths. A fresh hidden client confirmed the player was home with AuramBliss on GLA 4.6 and GL error zero.

The existing-planet rehearsal `kit-61b74c2-planet` used the same archive. After confirming the upgraded barrel on the planet, the runner rehashed all 961 installed files. Rollback restored 7,577 files, including 107 Voxy paths. A fresh client reopened the restored planet, found air at the barrel position, and returned home. Both planet and Overworld captures reported AuramBliss and GL error zero.

In the dedicated container replay the same-face hopper and the UP hopper both deposited one diamond in their target chest minecarts. At the fold the hopper was at (64, 72, 0), while the EAST cart was at (577.5, 72, 0.5). The previous jar transferred only the same-face diamond. With the new jar the composter accepted input from the top and rejected the rotated side. A furnace accepted fuel through its side and rejected ore through its output face. The replays renewed the force-load tickets on the copied world before ticking the hoppers.

### Assemble the matched kit

The release profile in [distribution/auram.json](../distribution/auram.json) pins the source commits and the SHA-256 of each installed jar. Put the tested jars under the filenames in its `mods` section in one directory. From the Cubism checkout run:

```sh
python3 distribution/package.py --pack "$PACK" --mods "$JAR_DIRECTORY" --output build/distributions/auram-planet.zip
```

The packer reads the committed shader and datapacks from Git, packages the pinned jars, then reads back every member before publishing the output. Two assemblies of the build above produced the same archive digest. To package a different tested combination, copy the profile, update the changed commits and jar digests, and supply the copy with `--profile`. The Cubism and Auram checkouts must contain the two revisions supplying the datapacks and shader.

## Adjust camera tilt at an edge

Open **Options → Accessibility Settings → Edge Camera Tilt**. On uses the normal twelve-block gravity turn. Off narrows the camera turn to the final two blocks on foot. Creative, spectator and elytra flight keep the full turn. Creative and spectator flight widen the transition by half a block per block above the nominal surface. Mouse input follows the local horizon as the player crosses a fold or turns in a shaft. Forge stores the choice in `config/cubism-client.toml`. This setting affects the local camera.

The `planet-look-v2` and `planet-look-v2-edges` replays recorded 5,897 angle samples and 74 hidden snapshots with GL error zero. The largest unsteered roll step on the high corner route fell from 180° to 0.60°. The 24 edge flights peaked at 1.38° per step. In the WEST shaft, holding Space lifted the player from Y=10.8 to Y=70.58.

The hidden Forge client `edge-access-button` clicked the option in the actual accessibility screen and reopened it. At the same eye position (69.5,82.62,0.5), the camera roll contribution changed from −21.59° to 0° on foot. Spectator flight at that position restored −21.59° with the option still off. On returning to the Overworld the contribution was 0°, AuramBliss was active and the snapshot reported GL error zero. The copied instance’s config contained `edgeCameraTilt = false`.

## Original flat fixture

The reference fixture is an opt-in seven-chunk flat planet. The table identifies the source set for its original dedicated-server and GLA replays. The noise generator and Malum builds are listed below. Each companion repo uses a local development branch.

| Component | Branch and code revision | Where to edit |
|---|---|---|
| Cubism | `forge-1.20.1`, `f0d2d34` | `src/forge/java/dev/cubism` for geometry, physics, networking and near terrain. The save datapack is under `datapacks/auram-cubism`. |
| Neo-Voxy | `work/auram-offscreen-lod`, `c40d2202` | `editions/forge-1.20.1-client` for cache ingest and repair, per-face draws, near readiness and LOD-0 LPV input. |
| AuramCore | `auram/planet-fields`, `cc0fb4bb` | `field/FieldCoordinates` for server range, `vapor/client/VaporPlanet` for the physical window, `VaporVolume` and `shaders/fields/vapor.comp` for transport. |
| Auram pack | `auram/planet-lighting`, `b61f8b93` | `tools/auramphoton-compat` supplies the Oculus camera and replay uniforms. `minecraft/shaderpacks/AuramBliss/shaders/lib` contains the cube transforms, LPV sampling and Vapor march. |

Cubism sends immutable storage-to-cube transforms for the active client level through Forge IMC. A machine keeps its storage position in AuramCore's registry. Vapor converts the final selected source to cube cells, and both Vapor and Voxy read obstacles from the owning strip. The shader transforms each view ray once; it keeps the view-relative sample for the LPV lookup. A new draw pass or emitter must respect those frame boundaries.

The [M4 Max performance report](AURAM_PLANET_PERFORMANCE.md) records frame times, server ticks, chunk traffic and field allocations along the surveyed ocean route.

## Builds used on the generated ocean route

The hidden full-pack replay `combined-ocean-route` used seed `84756342`. These are the SHA-256 digests of the four installed development jars. Use the build commands below from the corresponding code revisions.

| Component | Code revision | Jar SHA-256 |
|---|---|---|
| Cubism | `8e7dae9` | `589b9feefc7018c8c294ae05648e56576444afb20a3c82d2edc2b8fccde709bc` |
| Neo-Voxy | `8264d07d` | `b321a07648eecb85ec03c7d2d9879296af6828e86cb759df01382c0f6a30047f` |
| AuramCore | `e44d9d71` | `4d1f817ef203a88547f27411836f8490a555cee57b59230285778c6c84563bd4` |
| Lighting companion | Auram `b61f8b93` | `573e69b85ee75c88b82bb20ef7a03c6b9319aff720f86695ec0b1d869906e21a` |

Use the AuramBliss tree `a270da46b0a306bdc1bbcd8666e0e4ecd3d9ed46` from the pack revision above with the local deferred vertex shader specified in step 3. The noise datapack tree is `b2b26d85a6e314f3abbaf1207b0a4c7e06fa8828` in the Cubism revision above.

The player cancelled a pending entry, entered again in survival, and landed between the server-verified corners of the generated dock. After the center, corner and east-face captures, the client returned to the ordinary Overworld with AuramBliss active at 1280×720 and GL error 0. The cold spectator teleport took 93.65 seconds and triggered the integrated-server watchdog twice. Its destination crossed back to the east face. Voxy reported 15 pending LOD edits at shutdown. This replay does not establish orbit rendering, cold-travel performance or persistence of those pending edits.

## Build

The Forge fork uses ForgeGradle, Mojang's 1.20.1 mappings, and the Mixin annotation processor. Check out the exact revisions in the release profile for a rebuild. To modify a component, start a branch at its pinned revision in the owning repository. [Release profile](../distribution/auram.json)

| Repository | Remote branches containing the pinned sources |
|---|---|
| Cubism, this checkout | `main` |
| AuramCore, under `~/development/workspace/AuramMods` | `main` |
| voxy, under `~/development/workspace/AuramMods` | `dev` |
| Auram, the parent of the pack's `minecraft` directory | `main` for the lighting companion and AuramBliss |

| Change | Starting points at the pinned revision |
|---|---|
| Planet shape, generation and access | Cubism's `src/forge/java/dev/cubism/cube/PlanetLayout.java`, `worldgen/NoisePlanetGenerator.java` and `travel/PlanetTravel.java`. For one save, start with `datapacks/auram-cubism` or `datapacks/auram-noise-planet`. |
| Embeddium terrain and near coverage | Cubism's `client/embeddium/FoldedSections.java` and `mixin/FoldedSectionManagerMixin.java`. Neo-Voxy reads the submitted sections through `NearTerrainCoverage`. |
| Voxy ingest, draw demand and cached lighting | In `editions/forge-1.20.1-client`, edit `VoxelIngestService`, `LodDemandView` or `VoxyLpvVolume` at the corresponding boundary. |
| Vapor emission, range and simulation | In AuramCore, start at `VaporSources`, `FieldCoordinates` or `VaporPlanet`. Machine sources keep their storage positions. The field uses cube coordinates. |
| FloodFill replay and shader sampling | In Auram, use `tools/auramphoton-compat` for voxel replay. `minecraft/shaderpacks/AuramBliss/shaders/lib` contains the shared field, history and Vapor sampling. |

Use the Prism instance root as `PACK` and its library directory as `LIBS`. Run Minecraft and the builds below with Java 17. Use Temurin 17.0.17 to reproduce the pinned Neo-Voxy 0.4.70-beta.1 jar. The compiler version can change the resulting jar hash even when the target bytecode version is the same.

```sh
PACK="$HOME/Library/Application Support/PrismLauncher/instances/Auram"
LIBS="$PACK/../../libraries"
```

| Working directory | Command | Artifact under `build/libs` |
|---|---|---|
| Cubism | `./gradlew --offline build` | `cubism-0.4.0-auram.1.jar` |
| `voxy/editions/forge-1.20.1-client` | `./gradlew --offline test slimJar` | `neo-voxy-0.4.70-beta.1-mc1.20.1-forge-client.jar` |
| AuramCore | `./gradlew --offline clean test reobfJarJar "-PauramAdaptJar=$PACK/minecraft/mods/AuramAdapt-3.0.7.jar"` | `auram-1.0.344-all.jar` |
| Auram's `tools/auramphoton-compat` | `gradle --offline jar "-PprismLibraries=$LIBS" "-PauramMods=$PACK/minecraft/mods" "-PdistantHorizons333Jar=$DH333"` | `auramphoton-compat-0.1.0-dh333.jar` |

For Core validation, run `test` and `reobfJarJar` explicitly. Core's `build` task also runs `deployToModpack`, which copies `Auram.jar` into the mods directory named by `modpack_deploy`.

Cubism compiles its Aeronautics compatibility against Sable `2.0.5-port.1` in the Auram instance. Use `-PsableJar=/path/to/sable-forge-1.20.1-2.0.5-port.1.jar` if the instance lives elsewhere. The Cubism build reproduced the packaged `67ad015` jar byte for byte.

On current development builds, `./gradlew --offline build --rerun-tasks` recompiles and reobfuscates Cubism with fixed ZIP timestamps and entry order. Two builds produced SHA-256 `b3484320ab464487366db1143ab13a4f83218d8087c4c36a2e48186fc86bf155` for the rounded-sea jar. The `rounded-sea-reproducible-jar` dedicated replay generated both noise versions, saved, restarted and verified the seam blocks and barrel with that jar.

The companion build used Gradle 8.8 and the historically shipped Distant Horizons 3.3.3 compile input. To recover it locally, use a new temporary directory.

```sh
DH333="$(mktemp -d)/dh333.jar"
git -C "$PACK" show be0d314f:minecraft/mods/DistantHorizons-3.3.3-1.20.1-fabric-forge.jar > "$DH333"
```

Rename the Core and Neo-Voxy build outputs to the install names in the profile before assembling the kit. The Core manifest includes a build timestamp, so a fresh jar can have a different digest even at the same commit. Use a copy of the profile with the new jar hashes and any changed revisions. Reopen a disposable save and test the changed path with that matched set before updating the profile used by other players.

## Run and restore a development copy

1. Clone the Prism instance into a disposable location. Keep a separate pre-upgrade copy of the save, including player data and dimension caches.
2. Install one jar per mod ID. Replace the Core, Voxy and lighting-companion jars in the disposable client's `minecraft/mods`, then add Cubism. The dedicated replay server used the same Cubism, Core and Voxy jars.
3. Replace the disposable instance’s AuramBliss directory with the complete shader directory in the matched archive. Keep its existing AuramBliss.txt option sidecar. Keep the GLA/Connector launch arrangement and the instance's shader options.
4. Copy `datapacks/auram-cubism` into the destination save's `datapacks` directory before opening it. Select a pack origin and enter the ordinary Overworld. With operator permission, run `/cubism enter auram:planet`. Use `/cubism return` to reach the saved departure point.
5. For a paired flat control, start from the pre-planet save and its original installed stack. A save containing the registered planet generator fails to load on the shipped stack because the registry cannot resolve `cubism:flat_planet_v1`.
6. To restore the development copy, stop the server and clients and restore the corresponding pre-upgrade save and matched artifacts together. The packaged save rehearsals below cover this procedure.

For a dedicated server, install the archive's Cubism, AuramCore and Neo-Voxy jars in the server's `mods` directory. Put the chosen datapack in the server level's `datapacks` directory before startup. Keep the lighting companion, AuramBliss, and Prism GLA settings on the client. Join the server with the same Cubism build and use the same entry and return commands. Back up the server's save and Voxy data with the corresponding jars before changing the stack.

The code, shader and gameplay evidence are tracked separately in the [upstream hook inventory](AURAM_PORT_COVERAGE.md) and [in-game verification](AURAM_RENDER_VERIFICATION.md).

In `nonop-return-player`, an operator sent a player without command permissions to the planet. The player used `/cubism return` and reached the ordinary Overworld. A second invocation reported that the saved point had been consumed. Entry and pregeneration both remained operator commands. The earlier `nonop-return-control-checked` replay required the operator to send the player home.

The `planet-return-both` replay verified direct player return and the server's `execute as <player> at @s run cubism return` on the same connection. Each path returned the player home and consumed their own saved point. Brigadier parses the command before applying `execute as`, so the return command checks for a player when it runs. Entry and pregeneration still check operator permission.

## Noise terrain in a separate dimension

To use the full-pack survival fixture, copy `datapacks/auram-noise-planet` into a disposable save's `datapacks` directory before starting the game. From the ordinary Overworld, run `/cubism enter auram:noise_folded` and use `/cubism return` to go home. Its definition matches the full Auram `full-noise-dock` survival run. The seven-chunk diameter and igloo structure set are development choices. The ordinary dimensions keep their own generators.

The optional `water_landing_block` is a Minecraft block state. In a newly generated arrival chunk, it supplies a three-by-three deck at sea level if the center has nine open source-water columns and space above. It leaves occupied columns alone. A pack author can choose a solid block that suits the planet or omit the setting. Changing the setting does not regenerate an existing ocean landing. In an existing test save, building a dock in the arrival chunk also works.

To exercise generation, add the following file to the fixture datapack at `data/auram/dimension/noise_lab.json` before starting a disposable world. The existing `auram:planet` remains available for exact comparisons against the seven-chunk flat fixture. Both generators publish their own layout to the same movement, chunk, Voxy and field integrations.

```json
{
  "type": "minecraft:overworld",
  "generator": {
    "type": "cubism:noise_planet_v2",
    "diameter_chunks": 7,
    "settings": "minecraft:overworld",
    "biome_source": {"type": "minecraft:multi_noise", "preset": "minecraft:overworld"}
  }
}
```

Use `/cubism enter auram:noise_lab` from an ordinary dimension with operator permission. Cold entry and return queue a ticket for the destination and let its collision neighborhood load. You can move while it loads or use `/cubism return` to cancel pending travel. Once the destination is ready, entry searches its 16×16 upper-face chunk for a dry, supported landing, starting at the face center. If the whole chunk is unsafe, the player stays home. Version 2 samples the seeded noise router in cube space. The original version 1 codec retains storage-coordinate noise for saves created with it. The generator clips terrain, carvers and surface materials to the owning wedge. Feature writes through the generation region observe the same boundary. Structure starts must fit their whole bounding box on one face.

To try rounded oceans with the development jar, copy the `noise_folded.json` example to a new dimension key such as `noise_rounded.json` and set `generator.type` to `cubism:noise_planet_v3`. Use `/cubism enter auram:noise_rounded` for that example. Keep the generator type recorded for each existing dimension. Version 3 follows the rounded contour near sea level and uses vanilla aquifer cells for deeper caves. Surface rules, core materials, and feature placement still need work at seams. [Dedicated sea generation replay](AURAM_RENDER_VERIFICATION.md#rounded-sea-generation)

The `5bd72be` overlay uses the jar that passed full-pack entry and return with Better Caves. Its archive SHA-256 is `1d9c829a0d93e39e0767346954de4a625836e9bf94d73f5e3305ee21298077f6`. [Rounded ocean overlay](../build/distributions/Auram-Planet-Forge-1.20.1-5bd72be-1a64a939-1bfbc11.zip)

The `85e148e` development overlay also anchors eroded-badlands pillars near folds. Its archive SHA-256 is `5d6d233759a417a74e886d619f2ca6027479dc77a66b6c04e3557ab9804d29ed`. The dedicated region comparison and the ordinary badlands control used the same jar as this archive. [Badlands development overlay](../build/distributions/Auram-Planet-Forge-1.20.1-85e148e-1a64a939-1bfbc11.zip) · [Saved-column comparison](AURAM_RENDER_VERIFICATION.md#badlands-pillars-at-the-fold)

The subsequent fluid change reads from the owning chunk when it is available. The rounded-ocean replay verified entry, return and the saved player position. Terrain coverage in the captures was incomplete, and the final terrain flush exceeded the fixture's deadline. [Fluid and ocean replay](AURAM_RENDER_VERIFICATION.md#reading-fluid-across-a-fold-while-chunks-load)

The later ocean replays recorded mesh readiness and packed depth at the face center and fold. Both completed the return and terrain save with the matched AuramBliss and Neo-Voxy builds. [Chunk residency and neighbor delivery](AURAM_RENDER_VERIFICATION.md#rounded-ocean-chunk-residency-and-neighbor-delivery)

The next development jar restores directional redstone across folds. It also completed the rounded-ocean route from an empty Voxy cache, including a Voxy-only orbital view and the Overworld return. [Redstone fixture](AURAM_RENDER_VERIFICATION.md#directional-redstone-fixture) · [Cold-cache ocean route](AURAM_RENDER_VERIFICATION.md#rounded-ocean-from-a-cold-voxy-cache)

The fresh-terrain replay measured chunk receipt directly from the client cache. Voxy supplied depth while regular meshes arrived, and the candidate completed the orbital view, return and save. The accompanying dedicated tests verified torch support and comparator updates across the fold. [Fresh terrain and attachment replays](AURAM_RENDER_VERIFICATION.md#folded-shape-updates-during-fresh-terrain-generation)

### Ice features at a fold

Biome decoration stages a vanilla iceberg or ice spike's block writes in its generation region. The feature can read its staged blocks while it builds and carves its shape. If the owning wedge rejects a block, the region discards the entire placement. This applies to new decoration in flat and noise planets.

The dedicated `wedge-ice-before` and `wedge-ice-after` replays used seed 714938 and the same placed features. A region scan after restart found no packed ice in the sampled edge band where the previous jar left 672 iceberg blocks and 59 ice-spike blocks. The interior checks at (22, 63, 6) and (23, 65, 7) both retained packed ice. All 17,676 packed-ice positions in the ordinary noise dimension matched. The verified Forge jar had SHA-256 `e5f5f6f0aae579bf2758cbe7fb849facaf8efc187a3946f5baae40ccce0c00fc`.

The `wedge-ice-selective-client` replay opened a copy of that save with Neo-Voxy 0.4.65 and AuramBliss on GLA 4.6 Metal. The server confirmed the cleared edge and preserved interior in both planets. Neo-Voxy returned 11,210 occupied depth pixels in the ocean view. Both planet snapshots and the Overworld return reported GL error zero. The client exited without a foreground activation.

### Trees and bee nests at a fold

Biome decoration stages each vanilla tree's trunk, canopy, and decorations while the tree checks and writes its footprint. The region discards the placement if the owning wedge rejects a block. When the placement fits, the region installs the staged block states and block-entity data before running vanilla's neighbor shape updates.

The `wedge-trees-before` replay generated five oak logs, 378 leaves, and an occupied bee nest at the edge site (56, 65, 8) on seed 714938. The ordinary control generated 403 leaves at the same site. The `wedge-trees-after` replay discarded the clipped edge tree and its nest. At (24, 65, 8), all five logs and 404 leaves kept their positions and block states. Its nest at (25, 67, 8) kept both bees after the dedicated server restarted. The ordinary control matched all 105 log and 8,431 leaf positions and block states. The tree jar had SHA-256 `f4e8e0a8843a0b752801ad795694bf5ad9d4523036791c0fa821113844141413`.

The selective renderer replay loaded that save with Neo-Voxy 0.4.65 and AuramBliss on GLA 4.6 Metal. The server confirmed the cleared planet edge, the intact interior tree and its occupied nest, and the tree at the ordinary edge-site coordinates. Voxy returned 7,739 occupied depth pixels in the planet view. The Overworld return reported GL error zero. The client exited without taking focus. Fresh ice-generation checks also matched the packed-ice positions from the previous jar in both planets and the ordinary control.

### Lakes and dungeon rooms at a fold

Vanilla lake and monster-room features stage their excavation and decorations until the region accepts the whole placement. Lake carving ticks and postprocessing marks are queued with the placement. A rejected room discards its spawner and loot data along with its blocks.

The `wedge-excavation` dedicated fixtures supplied the same solid shell to an interior site and a fold site, so the vanilla features reached their write phase. The old jar's clipped lake left 51 lava cells and 128 cave-air cells, queued 159 ticks, and marked 140 cells for postprocessing. Its clipped dungeon left 168 cave-air cells, 89 masonry blocks, a spider spawner, and two loot chests. The new jar rejected both placements without changes to the prepared shell or saved updates. The six accepted planet and ordinary fixtures matched the previous jar. The natural lake replay matched all sampled cave-air and barrier positions across four planet dimensions and four ordinary dimensions.

The generated `wedge-dungeon-save` fixture retained the zombie spawner at (24, 58, 8) and the dungeon loot table and seed at (23, 58, 11) in both its planet and ordinary control after a dedicated restart. The verified Forge jar had SHA-256 `464ea976adc483d630213a94edff7fbb27b8aac207361fb2f7fbf426f734602e`.

The selective client opened that save with Neo-Voxy 0.4.65 and AuramBliss on GLA 4.6 Metal. The first camera view returned an empty Voxy depth buffer while the regular sections were available. The retry withheld regular column 2 and read 20,883 occupied Voxy depth pixels with GL error zero. After restoring the column, the server confirmed the saved spawner and loot chest in both dimensions. The client returned to the Overworld with GL error zero. Both launches exited without taking focus.

### Decoration reads across a fold

Within the build height, biome decoration sees stone when a position lies outside its owning wedge and inside the generator's nominal contour. The region reports air beyond the contour, and no fluid or block entity in either case. Flat and version 1 noise planets use the square contour. Folded noise versions 2 and 3 use the rounded contour. The read scope covers `PlacedFeature` predicates and feature placement. Structures and reads at other generation stages use the backing region.

In `decoration-reads-before`, a datapack predicate saw air at (50, 57, 0) on every planet. The same probe in `decoration-reads-after` found stone there. At (54, 56, 0), the flat and version 1 predicates found stone and the version 3 predicate found air. At (58, 56, 0), all three planets reported air. The ordinary noise dimension kept its own water and placed the same markers in both builds.

The `decoration-region-verified` probe put lava in the backing cells on both sides of the contour. The scoped read returned virtual stone or air and an empty fluid state. A whole placement staged water next to a virtual stone read without attempting an off-wedge write. The transaction discarded its water and queued update. A second placement three blocks from the read kept both. The backing lava became visible again when the scope exited, including after an exception. The reobfuscated jar has SHA-256 `c7ef227e18d564a1e7523a20820a232a90d2d64e945d4cfd815dbf9477f80f2c`.

All 24 predicate results matched after reopening the save. The saved ice spike, ordinary iceberg, tree, lake and dungeon replays matched their preceding results. The planet iceberg fixture still had no packed ice at the targeted edge and retained the 2,907 packed-ice cells in the interior sample. The wider scan found 949 additional packed-ice cells outside those samples and zero cells outside the owning wedge.

The `decoration-reads-selective-client` replay reopened the same save with Neo-Voxy 0.4.65, AuramBliss and GLA 4.6 Metal. The server confirmed the flat, rounded and ordinary markers. With regular column 2 withheld, Voxy returned 34,332 occupied depth pixels with GL error zero. The client restored the column, returned to the Overworld and exited without a foreground activation. This replay used 15 selected jars.

### Jigsaw structures at a surface fold

Set `"fold_jigsaws": true` inside the flat or noise planet's `generator` object before creating the world. The default is false, including for planet saves created before the option existed. Set `structure_overrides` to choose which structure sets the planet can generate. A start can cross one surface edge when each surviving piece fits its owning wedge. Starts that span two edges, split a tall template, or exceed the vanilla chunk reference range use the existing whole-placement rule.

The destination chunk recreates the source start from the dimension's seed, biome source, and structure sets. It rotates incoming jigsaw pieces and their junctions into local storage. Each piece keeps its template origin and saves its own placement clip. Vanilla's structure references can then find both halves through their local chunk stores. This lets either face generate first without loading chunks from the other strip during world generation.

The `folded-jigsaw-before` control stored no edge start on the flat planet. The ordinary flat dimension generated all 625 floor blocks and the matching loot chest. `folded-jigsaw-final` placed 525 source blocks and 100 destination blocks at each of three edges on both generators. The rotated EAST-to-SOUTH chest faced west at (2614, 65, −16) and kept its village loot table. The ordinary floor still had 625 blocks. The folding-disabled planet kept its whole-placement rule, and both enabled planets discarded the test start that crossed two edges.

The destination-first replay reproduced the saved clips, references, chest facings, and loot seeds. The original save retained those results after restart. `folded-jigsaw-reload-runtime` queried the reloaded starts through `StructureManager.getStructureWithPieceAt` and recovered the expected clipped pieces and the whole ordinary piece. The separate Structure Layout Optimizer 1.0.11 replay matched the saved footprint and loot results. The replays used Cubism jar SHA-256 `a6cf6de733423041b552dfc4ab0e33c9994da678f96db80817021fbedc320709`.

The `folded-jigsaw-selective-client` replay reopened the fixtures with Neo-Voxy 0.4.65 and AuramBliss on GLA 4.6 Metal. With regular column 3 withheld, Voxy returned 23,194 occupied depth pixels with GL error zero. The server confirmed the saved chests on the flat planet, the rounded planet, and the ordinary control. The client returned to the Overworld and exited without taking focus.

The marker templates use an absolute start and follow the nominal hinge at Y=64. On the rounded fixture, the ground falls below parts of those templates.

### Terrain-projected villages

The village planner samples the ground on the face that would own each column. On rounded planets it searches inward from the nominal edge until both faces have ground at their first owned row. The source and destination use the same hinge for planning and piece placement. The starting template moves inward to fit on its face. When a proposed child would cut a house or reach a second edge, the planner can try another child at the same connector.

In `village-fold-before`, Forge rejected the plains village at source chunk (12, 0) on both planet types. The rounded planet sampled an empty column and set the fountain's base to Y=−65. In `village-fold-final`, the flat planet seated the fountain at Y=64 and the rounded planet at Y=62. The vanilla planner placed 23 houses across the two flat faces and 17 across the two rounded faces. The ordinary control retained its 156 pieces.

With Lithostitched 1.4.11 and Structure Layout Optimizer 1.0.11 active, the destination-first replay saved 23 flat-planet houses and 18 rounded-planet houses. Their horizontal placement clips covered each entire house. Saved street and junction counts matched after restart, and the destination columns referenced their own start chunk. The flat fixture had six adjoining dirt path block pairs at the fold. The rounded fixture still had a grade break between the sampled road ends. Underground folds remain open. The Forge jar SHA-256 is `70aa98f56f517a622f7a16f3197890340a7952cce0a6b98d46d74d40d06e4891`.

The hidden `folded-village-selective-client` opened the same save with both structure mods, Neo-Voxy 0.4.65, AuramBliss, and GLA 4.6 Metal. The integrated server confirmed the flat road, the rounded fountain and house furnishings, and the ordinary fountain. With regular column 12 withheld, the flat village view reported 46,285 Voxy depth pixels and GL error zero. The client returned to the Overworld and exited without a foreground activation.

The fixed-height regression reproduced the previous 625-block footprints, chest facings, and loot seeds on all three tested folds. It also reproduced the folding-disabled planet and the ordinary control.

#### Village road grades at the hinge

The planner saves `CubismRoadGrade` on split, terrain-matching vanilla streets. Each half records its hinge row, height, and outward direction. After the terrain processors run, the street grades the four rows nearest the hinge to meet the road on the other face. Placement can cut or fill up to four blocks in a dry column. The first row outside the hinge can still have raised terrain, so placement also clears up to two natural blocks above that row where it meets the road. Water and block entities prevent the cut. Rigid pieces still use their original placement.

In `village-grade-clearance-vanilla`, the rounded UP/EAST fixture gained 10 pairs of adjoining dirt path blocks at Y=59. With Lithostitched 1.4.11 and Structure Layout Optimizer 1.0.11, `village-grade-clearance-litho-optimizer-reverse-pending` gained 14 pairs. Both rounded controls had zero adjoining pairs in the same scan. The flat fixtures each retained 15 pairs. The ordinary controls retained their original piece counts, and the rounded fixtures kept 17 and 18 whole houses respectively.

The modded run stopped with both road starts at `structure_starts`. The saved UP and EAST pieces recorded outward directions of east and west respectively. After restart, the road generated from those saved starts. At Z=18, placement cleared the stone at EAST storage (733, 60, 18) while the neighboring stone at Z=17 remained.

The 18-jar `village-grade-clearance-client` reopened that save with Neo-Voxy 0.4.65 and AuramBliss on GLA 4.6 Metal. A survival player held forward from UP and landed on the first EAST dirt path block at (734.70, 59.9375, 18.5). The next one-block rise stopped forward-only input. The integrated server confirmed the saved roads and house furnishings. With regular column 12 withheld, Voxy returned 34,914 occupied depth pixels with GL error zero. The client returned to the Overworld and exited with zero foreground activations. The Forge jar SHA-256 is `a6cfbb9ee11e8883a025f68abe22622bf155c197c6f30ba0b24e990853f1276b`.

The `folded-jigsaw-grade-clearance-regression` replay matched the fixed-height control on all three tested edges. Footprints, chest rotations, and loot seeds matched on both planet generators. The folding-disabled and ordinary dimensions matched their controls.

### Ancient cities above the core

On a noise planet with a configured bedrock core, an ancient city keeps its original biome check. If the city would intersect the core or its clearance, Forge raises the connected pieces and their junctions. The city's lowest block leaves four blocks of clearance above the core. A city that needs to rise and would then exceed the underground ceiling has no valid start. This applies when new chunks generate their structure starts.

In `ancient-city-core-before`, a 33-chunk planet with `core_depth` of 72 saved a 94-piece city at Y=−52 through Y=−22. The core prevented those blocks from generating. In `ancient-city-core-after`, the same city moved up 49 blocks. All piece rotations and junctions matched after allowing for the move, the core still had bedrock at Y=−8, and the city center placed all 56 reinforced deepslate blocks. The ordinary dimension and the planet with `core_depth` of 126 kept the original city bounds. The 32-block crust and the plains biome control produced no valid city start.

The dedicated restart preserved the piece and gateway results in all five dimensions. The separate runs with Lithostitched 1.4.11 and Structure Layout Optimizer 1.0.11 matched their 107-piece baseline after allowing for the same 49-block lift. Both structure planners placed all 56 reinforced deepslate blocks in the raised center. The fixtures use fixed biomes and controlled terrain. The Forge jar SHA-256 is `08fbe588a7045181854f65d9f7577c0bff046cd1cbe3801e7a3bc58fa5b06ec0`.

The 18-jar `ancient-city-core-cavern-client` reopened a separate cavern fixture with both structure mods, Neo-Voxy 0.4.65, and AuramBliss on GLA 4.6 Metal. The server confirmed reinforced deepslate in the raised frame and bedrock in the core. The camera captured the gateway with Night Vision active, then returned to the ordinary Overworld. Both dimensions reported GL error zero, and the client exited with zero foreground activations.

### Mineshaft corridors across an underground fold

Set `"fold_mineshafts": true` in a noise planet's `generator` object before generating its structure starts. Include `minecraft:mineshafts` if you set `structure_overrides`. The setting applies to the vanilla normal mineshaft. The planner keeps the main room and its entrances on their original face. It takes the hinge height from the floor of a straight corridor and keeps the connected passages on the two faces. Each side stores its own pieces and references. The receiver reconstructs the same start from the world seed, allowing either face to generate first.

In `mineshaft-fold-wedge-before`, the normal generator made 118 pieces in the ordinary dimension and discarded the corresponding start on the 28-chunk planet. With folding enabled, `mineshaft-fold-final` saved 110 pieces on UP and 10 on EAST, including corridor fragments on both sides. The main room kept all three entrances. Region reads found a connected sequence of tunnel cells through the diagonal. The destination-first run and its dedicated restart matched the saved starts, references, and tunnel cells. The ordinary and folding-disabled controls matched their respective baselines. The fixed-height surface jigsaw regression also matched its previous footprints, chest rotations, and loot seeds.

The `mineshaft-fold-final-client` reopened the destination-first save with Neo-Voxy 0.4.65 and AuramBliss on GLA 4.6 Metal. The survival player held forward from UP at Z=−19.5 and reached EAST storage (829.70, 12, −19.5). The client returned to the ordinary Overworld with GL error zero and exited with zero foreground activations. The Forge jar SHA-256 is `22fec41c34178dc20a911a9771c378738f2e5b87787585341b5eb0127e814fe8`.

### Choosing structures for a noise planet

Set `structure_overrides` inside the dimension's `generator` object to choose which registered structure sets can start on that planet. For example, `"structure_overrides": ["minecraft:igloos"]` selects the igloo set. Use a structure-set tag such as `"#auram:camp"` to maintain the selection in pack data. An empty list disables structure starts. Omitting the field preserves the generator's normal selection. Biome rules, the world seed and the requirement that a start fit within its wedge still apply.

The dedicated `structure-selection-final/first.log` and `reopened.log` record the registry state on both sides of a save and restart for three planet dimensions in the same world. The tagged planet exposed exactly `minecraft:igloos`, the empty planet exposed zero sets and the default planet exposed the same sets as its ordinary Overworld. This measures structure eligibility. Actual placement also depends on the seed and terrain.

To distribute strongholds over a noise planet, set `"surface_strongholds": true` in the generator JSON. Include `"minecraft:strongholds"` if you supply `structure_overrides`. The world seed and the saved diameter determine the start chunks. Vanilla biome eligibility still applies. The generator lifts a stronghold above the core when it fits. If the hull is too small for the whole stronghold, it keeps the portal room and other complete pieces that fit underground. Use the setting before generation reaches the start chunks.

The dedicated `stronghold-portals` replay used seven- and 24-chunk noise planets. The smaller start kept one portal room on DOWN. The larger kept 126 pieces. The ordinary Overworld returned the same stronghold as the control. Two co-resident control planets found none, one with an empty structure selection and one with the surface setting off. The save stored the setting and both start locations.

Both enabled planets generated all twelve End portal frames. The probe filled eleven frames and used a normal Eye of Ender on the last frame. Each ring created nine portal blocks, which persisted after restart. On each planet, vanilla survival use of an Eye of Ender in open air found the start, consumed one eye and spawned one projectile. The test activated the portals and did not travel to the End.

### Returning from the End to a planet

When a player enters the End through a planet's portal, Cubism saves the planet, portal position, and view direction. Vanilla handles the End exit and credits. After the vanilla respawn event, Cubism lands the player on safe ground near the originating portal. If the immediate area is blocked, it searches the planet's configured arrival chunk. The player can wait at their usual respawn point while the landing site loads. The player's bed and the departure point for `/cubism return` are separate from the portal anchor.

The dedicated `planet-end-anchor-before` control sent a traveler from the EAST portal back to their Overworld respawn point. The candidate returned the traveler to (583, 93, 4) after a server restart. Sealing the portal area moved the landing to (0, 65, 0). The `planet-end-command-stack-retained` replay used Auram's Structure Gel jar and a blue bed. After both planet returns, `/cubism return` reached the original Overworld departure point at (6, 122, 11), and the bed stayed registered. The ordinary End control returned to its Overworld bed.

In `guarded-end-credits-428986b`, a real Forge client entered the End through the EAST portal and dismissed the vanilla credits screen with Escape. After respawn it reached the planet at (583.5, 93, 4.5). The Overworld bed remained registered, and a separate `/cubism return` reached the original departure at (6.5, 122, 11.5). The client used the matched candidate, Auram's Pehkui and Structure Gel jars, the selected AuramBliss settings and GLA 4.6. The window stayed hidden and unfocused, GL reported zero, and macOS recorded no activation for the client.

## Dedicated flat-planet rollback rehearsal

The `restore-flat-development` replay started with a stopped Forge 47.4.10 server, its Cubism jar and a save with one barrel on each face. It copied the save and mod directory and recorded a SHA-256 manifest before upgrading. On the upgraded server it resolved the new noise dimension, replaced the upper barrel's contents with 37 diamonds, verified the change and flushed the save.

After shutdown, the replay archived the upgraded save and mods, restored the original pair and compared all 87 save files and the original jar to the manifest before restarting. On the restored server, six block-data queries confirmed the original north-facing barrels held one through six diamonds respectively. The replay directory contains `backup-manifest.json`, `upgraded.log`, `restored.log` and both snapshots. This rehearsal covered the dedicated flat save. Recovery of the full pack's client artifacts, shaders, Voxy cache and ordinary save still needs a matched rehearsal.

## Full Auram ordinary-save recovery

The `matched-ordinary-restore` rehearsal began with the stopped, disposable shipped-stack Overworld from `full-shipped-repeat`. It backed up `saves`, `mods`, `shaderpacks`, `patched_shaders`, `config`, `defaultconfigs`, `options.txt` and the hidden `.voxy` directory together. The save includes its own client and server Voxy data. Keep the hidden directory when copying the instance. The rehearsal's SHA-256 inventory is `backup-manifest.json`.

With the development jars, shader changes and dimension data installed, a full client entered the flat planet, wrote and verified a barrel with 37 diamonds, returned to the Overworld and flushed the save. After the client closed, the rehearsal archived all eight upgraded paths under `post-upgrade`, restored them from `pre-upgrade` and compared every file before reopening. All 7,419 files matched, including 90 paths containing Voxy data or configuration. A second full client using the restored shipped jars and shader entered the original ordinary Overworld. The server found the player there and the hidden AuramBliss client reported zero GL errors. The upgrade used the well-sampling Core/Cubism pair and the previous Voxy writer. The pre-existing-planet and final release artifacts require their own rehearsal.

## Pregenerating planet terrain

Run `/cubism pregen auram:planet surface` as an operator to generate the columns spanning the nominal surface of all six faces. Use `full` to cover the entire six storage strips, including the margins. Large diameters can require substantially more disk space and generation time. Use `status` to read the completed and pending counts or `cancel` to release this job’s tickets. Starting a second request on a running dimension reports the active job. Each planet processes four columns at a time. Progress lives in memory and generated chunks persist through the usual world save. After restart, rerun the command to revisit saved columns and generate the rest.

In the dedicated Forge replay `pregen-surface`, the ordinary Overworld rejected a planet job. On a seven-chunk planet an operator started and cancelled a full-strip job, then completed the surface job while the server processed console commands. After save and shutdown, an independent region-file read verified chunk coordinates and status `minecraft:full` for all 384 requested columns, 64 per face.

A second dedicated run, `pregen-full-strip`, completed all 9,600 columns in full mode. After shutdown, a region-file scan checked the stored X/Z coordinates and full generation status of 1,600 chunks on each face. The server processed periodic chat commands during the run. This checked Minecraft region files. Neo-Voxy ingest and cache coverage have separate lifecycles.

## Hollow bedrock core

Set `"core_depth": 30` inside the noise generator object when creating a planet to put the top of a two-block bedrock shell 30 blocks below Y=64. Its interior is air. Each face writes its own wedge and features cannot decorate below the shell top. Values range from 2 to 512. The generator limits the effective depth to one less than the planet radius. Choose a dimension build range that contains the requested shell. Omitting both depth fields preserves the original generation path. The existing example datapack omits it.

In the dedicated `core-shell-restore` replay, the seven-chunk planet stored `core_depth=30` in `level.dat`. The six face centers had bedrock at Y=33 and 34 and air at Y=32. An independent region decode checked all 31,228 shell cells and all 117,649 interior cells. The server reopened the planet and read the inventory of the barrel left on the surface. In two same-seed generations with the field omitted, the old and new builds had identical blocks at the 18 center probes, including stone, andesite and coal ore. Across ten full columns, 72 of 983,040 block states differed, including decorative stone and flowing water. This comparison establishes the opt-in shell behavior. It does not establish bitwise deterministic decoration. The core lava sea and upper bedrock scatter remain open.

## Deepslate and ore heights

Set `"deepslate_depth": 12` beside `"core_depth": 30` on a new noise planet to place the deepslate transition near Y=52 and the core top at Y=34. The accepted deepslate depth is 1–511 blocks, capped at one block above the effective core. Supplying only the deepslate option uses a core depth of 128, limited by the radius. The folded noise generator maps its vertical gradients through those bands. Surface rules and features resolve vertical anchors using the generator for their own dimension. Relative-to-bottom offsets count upward from the shell.

In the seven-chunk `layers-dedicated` replay, the six anchor probes returned 64, 52, 34, 39, 304 and 120 before and after restart. The co-resident Overworld and noise planet without the option both returned 64, 0, −64, −59, 304 and 120. A region-file decode found 238,266 deepslate blocks, 537 deepslate diamond ore and 2,352 deepslate redstone ore among 458,465 owned cells between Y=35 and 51. The same-seed core-only control had zero deepslate in that band. Neither run had deepslate at Y=58–64. All 31,228 shell and 117,649 hollow cells passed, and the surface barrel retained its three emeralds after restart. Those measurements precede the placement-count adjustment below.

Uniform and triangular height ranges now scale placement attempts by the ratio of the configured vertical span to the original span. This applies to `height_range` placement modifiers, including ores. Each attempt samples its own height. An unscaled range runs the original sampler and preserves its random sequence. Custom providers and zero-width ranges retain their own placement count.

The `ore-volume` dedicated server exercised the actual placement modifiers 65,536 times per range before and after restart. The configured planet emitted 18,598 attempts in Y=34–52 from the original uniform range −64–0 and 12,285 attempts in Y=52–64 from the triangular range 0–64. The uncompressed range 80–120 emitted 65,536. The Overworld and the unconfigured noise planet emitted 65,536 for each of the three ranges. The saved crust contained 1,051 deepslate iron ore and 619 deepslate gold ore between Y=35 and 51, compared with 4,285 and 2,150 before scaling. Diamond ore in the same band increased from 537 to 604. Individual deposits depend on feature order, available rock and the random sequence. The shell and hollow still passed the full region scan and the surface barrel reopened with its inventory.

### Flat planet structures

Set `generator.settings.structure_overrides` in a `cubism:flat_planet_v1` dimension to select structure sets. An empty list produces the blank fixture. The generator places structures through Forge's biome-decoration stage and checks their bounds against the owning face. Vanilla builds the desert pyramid's burial chamber fourteen blocks below its entrance and lowers the entrance by up to two blocks. The flat generator reserves that depth before accepting a pyramid start. The vanilla flat settings control biome decoration and optional lakes. The folded terrain pass places the base layers.

The dedicated `flat-basement-final` fixture created two desert planets, saved them, stopped the server, reopened them and loaded all six faces and space again. The saved dimensions retained their seven-chunk diameter, original layer list and independent structure overrides. The ordinary Overworld retained its noise generator. A region scan of the selected planet found four pyramids on each face. All 24 contained four chest block entities and nine TNT blocks. The blank dimension contained no pyramid starts, chests or TNT. Neither dimension had any non-air blocks outside its owning wedge in the 751 full chunks scanned per dimension, including the 25 space chunks. On the earlier candidate that used only the advertised bounds, 54 starts produced 210 chest entities and 414 TNT blocks. Other structures with placement outside their declared bounds need their own verification.

The dedicated `modded-witch-huts-0463` fixture used Cubism `f33c66c` with the pack's YUNG's Better Witch Huts 3.0.3, YUNG's API 4.0.6 and Structure Layout Optimizer 1.0.11 on a seven-chunk flat swamp planet. A test structure set used shorter spacing so every face had eligible starts. The region scan found 30 accepted and 48 invalid starts in 751 full chunks. All 27 expected loot chests and 30 brewing stands matched their rotated template positions. The other flat swamp planet had an empty structure selection and generated no huts. The selected planet had zero occupied cells outside the owning wedge.

The first restart loaded all forced chunks together and exhausted the server's 2 GB Java heap. The `modded-witch-huts-0463-small-reopen` retry used the saved regions and loaded one test chunk at a time. It read a saved brewing stand on each face and stopped cleanly. This fixture verified whole jigsaw placement at the tested spacing. Cross-face jigsaw pieces and the pack's standard structure spacing remain open.

### Locate structures across a fold

`/locate structure` ranks the dimension's structure starts by distance over the unfolded cube. The command still prints storage coordinates so its teleport suggestion reaches the correct face. Explorer maps use the same search and reserve only the selected start. An Eye of Ender uses the existing flight and drop decision, with its waypoint recomputed after a face change.

The dedicated `locate-replay-before` and `locate-replay-ticking` servers reopened copies of the seven-chunk pyramid save. At UP (63, 74, −32), the previous jar reported UP (0, −32) at 63 blocks. The updated jar reported EAST (608, −32) at 17 blocks. The ordinary Overworld returned the same stronghold at (688, −1632), 1,771 blocks away, in both runs. The blank planet reported no pyramid.

The first unreferenced lookup selected EAST (608, −32) and the second selected EAST (608, 0). The region scan found one saved reference on each of those starts and zero on the other 22. A test Eye of Ender aimed at the first pyramid crossed from UP to EAST, switched its waypoint from X=77.49 to X=588.37 and completed its flight at tick 81. This exercised the projectile with a known structure target. The test did not generate a planet stronghold or throw an eye through the survival item action.

The `modded-witch-huts-0463-locate` server reopened the flat swamp planets from the witch hut fixture. From UP storage (54, 65, 16), `/locate structure betterwitchhuts:witch_hut` found the saved EAST start at (592, 16) and reported 10 blocks of surface travel. The blank planet returned no structure.


The `flat-vegetation-final-world` replay used the same forest biome and seed on three planets. The decorated grass planet generated 9,127 oak logs, 2,444 birch logs and four bee nests across its six sampled faces. With features disabled, the saved palettes contained only grass blocks, dirt, stone, bedrock and air. With features enabled and an empty layer list the sampled forest dimension remained empty. Each scan covered 751 full chunks after a dedicated restart, with zero occupied cells outside their owner. This replay kept the lake option off. The previous flat structure control, on the jar before structure placement, recorded 54 pyramid starts with zero chest or TNT blocks.

The `flat-lakes-selection` dedicated replay isolated the lake switch on two seven-chunk-diameter forest planets with identical terrain layers, biome decoration disabled and empty structure overrides. After saving and reopening, the lake-enabled planet contained 233 lava blocks and 534 cave-air cells. The dry control contained neither. Each scan covered 121 full chunks per face and 25 space chunks. Both saved worlds had zero occupied cells outside their owning wedges. The region counts are in `flat-lakes-counts.txt` in the replay cache.

### Lodestone compass bearings

A lodestone compass on a planet unfolds the target face into the observer’s surface plane. Adjacent faces share one hinge. For opposite faces the shortest of four two-hinge paths supplies the bearing. Targets on the same face use their ordinary storage positions. SPACE retains the storage bearing.

In `compass-surface-one`, a Forge client evaluated the registered Minecraft compass model property on an actual lodestone-tagged compass stack and an armor stand with a fixed rotation. The probe used all 36 ordered pairs of surface faces. An independent calculation rotated targets 90 degrees about their shared edge lines and compared the resulting angles. Maximum error across the planet samples and 72 ordinary samples before entry and after return was below 0.00000008 turns. This exercise covers the model property; hand animation, recovery-compass target selection and map markers have separate paths.

Auram enables the compass calibration requirement in Quark 4.0-462. In the `quark-compass-control` and `quark-compass-candidate` replays, the client sampled Quark's registered model property with Sable, Create and Auram's Quark settings loaded. The probe tested 36 calibrated lodestone bearings per dimension and subtracted the common wobble for the sample tick. The maximum planet error fell from 0.4798832 turns to 0.000000064 turns. The ordinary readings agreed with the flat control within 0.000000058 turns in both builds. All uncalibrated readings stayed at zero under the pack settings. Both clients completed the return to the Overworld with GL error zero and took no foreground focus. The candidate jar SHA-256 was `4237f2f3a588be1538edfe0b0e2172e1faca74ee7c9778c9c60c08c8ef282617`.

### Player markers on carried maps

A filled map keeps its saved center and scale. Player markers on another face use the shortest unfolded surface path for both position and heading. The `player-map-validated` dedicated server exercised Minecraft’s carried-map update with a Forge fake player holding a filled map. At scale 2, the probe checked the emitted decoration type, both signed position bytes and the rotation nibble for all 36 ordered face pairs and four cardinal headings. An independent calculation rotated about the physical hinges before applying vanilla’s map quantization. The earlier build misplaced all 120 cross-face samples. The new build matched all 144 planet samples and all 144 ordinary Overworld controls. These checks cover the carried-player decoration. Terrain colors require a separate check. Banner and frame results follow below.

## Rebuild the compass and cached-light development stack

The hidden `compass-surface-one` client entered the planet and returned home with the four artifacts below together. The earlier cached-light test used the same Voxy, Core, lighting companion and shader files. The complete pack release rehearsal remains open.

| Artifact | Source revision | SHA-256 of the jar used |
|---|---|---|
| Cubism | `a02166b` | `bfd84dc30ab55d59b2c682bb712ce91165daf0608065b6d1029af3c1ca022e78` |
| Neo-Voxy | `93551205` | `925d3958ce7f3fcf24e42735fb34909521eae25e1f133eaafc3f7f6988c33202` |
| AuramCore | `66e820c3` | `35e910a8dd0cc9250265eb5e3eb2fe620c9ce4191f16cbcffdf559088a978d44` |
| AuramBliss lighting companion | pack `0123ba856bd1f2896cc51e911a1c7aa9d08ae7f7` | `ee7bf8b424a6012e4deef99871ed3b04f79f880494f5b89a55b2733cd8efdedf` |

For the subsequent map and AsyncParticles changes, build Cubism at `1094a04` using the same Forge command. The reobfuscated `map-bounds.jar` used by the carried-map replay and the assembled two-bogey train replay has SHA-256 `9ac03783012feffe7fac5e01e7756dd8ca2b3a6bcac415fbb823bc73ca536416`. The other three jars and the shader revisions in this section also apply to those replays. The dedicated two-client death and restart replay used the earlier compass jar in the table.

All 951 shader-pack files used in the run can be recovered from two pack commits. The first contains the temporal shader tree. The second supplies the pack’s matching lunar exposure vertex shader. This reconstruction matched every shader-pack file byte for byte, excluding Finder metadata. From the pack repository, run the following in a shell. The output is a fresh temporary directory.

```sh
shader_copy="$(mktemp -d)"
shader_dir=minecraft/shaderpacks/AuramBliss
lunar_file="$shader_dir/shaders/dimensions/deferred.vsh"
git archive 0123ba856bd1f2896cc51e911a1c7aa9d08ae7f7 "$shader_dir" | tar -x -C "$shader_copy"
git show "ff3f0ae6d227949adcb9ef63eeb44d37cadf5614:$lunar_file" > "$shader_copy/$lunar_file"
```

Install the resulting AuramBliss directory in the disposable client alongside the pack’s `AuramBliss.txt` options. Keep the Core filename `AuramCore-1.0.314.jar` when replacing it in the full pack so the pack’s optimizer resolves the replacement.

For the subsequent folded-water revision, use `0d4676e998742c1b9cff07c2a9b66bdc78242018` as the first shader archive in the reconstruction above. Keep the same lunar file and the same lighting companion jar. All 953 shader-pack files reconstructed exactly against the `water-color-shared` client input. That production replay ran the `1094a04` Cubism build.

### Carried maps while a destination chunk loads

The dedicated-server replay `player-map-delay-before` sampled a filled map on either side of the same UP-to-EAST transfer. It positioned a Forge fake player in the pending and transferred poses, covering six map centers, eight headings and three pitches. Before the fix, 109 of 144 pairs changed their decoration bytes on transfer. The map now uses the same body center and look rotation as the teleport. In `player-map-delay-after` all 144 pairs matched. The 288 ordinary Overworld decorations matched the prior build byte for byte. The separate `player-map-crossing-regression` replay matched the original hinge calculation for all 144 planet and 144 ordinary samples. The pose-pair replay exercises Minecraft’s carried-map update independently of network or destination ticket latency.

The reobfuscated jar for these dedicated runs was `map-crossing-candidate.jar`, SHA-256 `13bfaab6553482103c1554b7cf2943b9205766fa4dba9c061d45394f146a915a`. The earlier graphics evidence uses the builds named in its respective replay.

For the subsequent planet refraction change, reconstruct AuramBliss using pack revision `93e4991f6237f93bf5a50be261eb6b27750dd4ca` and the same lunar vertex shader from `ff3f0ae6`. The resulting 953 files matched the tested shader tree. The water replay used Cubism `1094a04`. The next matched restore rehearsal pairs this shader with the map update at `78137b3`.

### Banner and frame markers

The Forge map keeps the banner block and hanging frame at their original storage coordinates. It unfolds their decorations onto the map face for range, position and heading. The NBT loader uses the map's saved dimension to reconstruct those decorations.

In `player-map-fixed-after`, a dedicated Forge server toggled a real red banner, updated a framed filled map, reloaded its NBT and removed both markers. Across all 36 ordered face pairs, the three stages matched an independent hinge calculation in 108 planet checks. The earlier jar failed 90 of those checks. All 108 ordinary checks passed on both builds. In `player-map-fixed-reopen`, a second server process reopened four map files from disk. At scale 2 the planet map retained its EAST banner and east-facing frame at (53, −12) with rotations 8 and 12 modulo 16. At scale 0 the markers lay outside its range. The two ordinary maps also retained their original results. These runs used `fixed-marker-candidate.jar`, SHA-256 `d052ee9fcdbde4e4db894f95e6dcd4dba69819fa18e2ee74a6f588e18cfa59d2`.

For the water-depth correction, use pack shader revision `41d5ab4dc09b684bdbb3d2f3bc4e72d92f4e6d13` plus the lunar file from `ff3f0ae6`. The production runs used Cubism `78137b3`. The matched restore rehearsal now uses the banner/frame update at `845d479` with these shaders.

### Customize a planet before creating the world

Enable the dimension datapack under **More → Data Packs**, then open **More → Planet settings**. Choose the dimension and enter its face width in chunks. Done runs Minecraft's datapack reload. The new world's datapacks include a small zip overriding that dimension. Its generator settings retain the source biome, layers and other fields. Cancel discards the edit. Use Re-Create for a new world with different geometry.

The hidden Forge client `editor-diameter-first` used Re-Create on a seven-chunk save. It rejected a width of six, cancelled an edit to 19, then applied 12. Minecraft's world creation context reloaded at 12. The integrated server created the 12-chunk planet alongside a vanilla noise Overworld, and the four flat layers were present in the saved override. A separate fresh creation screen with no planet datapack had no planet settings button. The reobfuscated client jar for these checks was `planet-settings.jar`, SHA-256 `4e3780586fb28abbf5ddae7f7e6a4388b57d99057d622fcf0e89108668f27848`.

Use **Generator settings** for the fields supported by the selected Forge generator. A flat planet exposes its biome, layers, lakes, features and structure sets. A noise planet exposes its biome source, noise settings, structures, landing block and optional crust depths. The editor decodes the draft using the world creation screen's registries. Returning with Done keeps it as a draft until Done on the planet settings screen reloads the datapack.

In `advanced-editor-first` the Forge client stayed in the editor on malformed JSON and an unknown generator ID. It then changed the top layer from grass to gold, applied a width of 12 and created the world. The integrated server read a gold block at (0,64,0) in the 12-chunk planet. The ordinary Overworld used its normal noise generator. The tested jar was `planet-settings-advanced.jar`, SHA-256 `eefdf542d3d54cd3f228705d36e9191bee24845258762f6de5f0bcf48a28c10b`.

The `editor-diameter-reopen-clean` client started a separate process with the editable-generator build. It opened the fresh ordinary creation screen, confirmed the planet button was absent, and then loaded the previously created 12-chunk world. The server recovered the edited diameter and the ordinary noise Overworld. The reference stack for the next full-pack rehearsal is Cubism `4f6bdfe`, Core `66e820c3`, Neo-Voxy `93551205`, the lighting companion at pack `0123ba85`, and shaders from `41d5ab4d` with the lunar file from `ff3f0ae6`. All 953 reconstructed shader files matched the production water-column input byte for byte.

## Choosing the arrival face

In Create New World, open **More → Planet settings** after enabling a planet datapack. Choose the planet dimension and its **Arrival face**, then select **Done**. The selector and **Generator settings** edit the same `spawn_face` value. Use `up`, `east`, `down`, `west`, `south` or `north` when editing a flat or noise planet's JSON directly. Omitting the field defaults to Up.

The arrival ticket and safe-surface search use the center chunk of that face. A noise planet with `water_landing_block` can generate its deck in the same chunk. The return point stays at the departure position in the original dimension.

The hidden Forge replays `spawn-faces-first` and `spawn-faces-reopened` exercised eight entries each, in survival. For seven-chunk flat planets, the server confirmed landings at Y 65 and storage X 0.5, 640.5, 1280.5, 1920.5, 2560.5 and 3200.5 in the face order above. The legacy generator with no field also landed at X 0.5. A submerged noise planet landed the player at (1920.5, 64, 0.5). The second process confirmed oak planks at opposite corners of its saved west-face deck while the player was there. All sixteen returns reached (0.5, 110, 0.5) in the ordinary Overworld. The tested Cubism jar was `spawn-face.jar`, SHA-256 `aeb5d46a961c71fff810d1112145ef1fcdb74acb5566e7094bfc9de9d1794603`.

The `strict-face-editor` replay exercised the field through the generator editor. Entering `"diagonal"` or the number `3` kept the editor open with the invalid input. Entering `"south"` applied the settings. The new world's server read SOUTH, the edited 12-chunk width and a gold top block. Its Overworld used the ordinary noise generator. The reobfuscated jar had SHA-256 `c96162285fa8c9b937b307c0a9ef36b6df00b56e558a1c2bdb6044853a858d15`.

In `arrival-face-editor-origin-cd52a94`, the selector cycled through all six faces and Cancel preserved the original settings. The editor read East from the selector and returned South after a valid JSON edit. The selector then saved North for a 12-chunk planet with a gold surface. After Auram's Kitchen Sink origin selection, `/cubism enter auram:planet` landed at (3680.5, 65, 0.5) on gold. `/cubism return` reached the original departure point in the ordinary Overworld. A fresh client reopened the save and repeated both trips. The saved region contained the gold block below the landing. The dimension datapack and `level.dat` agreed on the face and width, and the Overworld kept its ordinary noise generator.

Both clients used the reduced Auram fixture with GLA 4.6 Metal, AuramBliss and Neo-Voxy. Neither activated a foreground window. The reobfuscated Cubism jar had SHA-256 `25b4c7a2d0b43a079efc13e35fb706a03423e5475993db983d3b35d9ebd9a342`.

## Ordinary save rollback on the full pack

In `compass-pack-restore-ordinary`, the pre-upgrade copy contained the shipped Core, Neo-Voxy and companion, the original shader and an ordinary save. The upgrade used Cubism `4f6bdfe`, Core `66e820c3`, Neo-Voxy `93551205`, companion `0123ba85` and the shader bytes now available at `6e210f79`. The player entered the new planet, the server verified a barrel holding 37 diamonds, and the player returned to the Overworld before saving.

With the game closed, the drill archived the upgraded directories and restored the pre-upgrade mods, shaderpacks, configs, options, saves, Voxy data and patched shaders. All 7,419 restored files matched the backup manifest, including 90 Voxy-related paths. The upgraded save archive retained 30 Voxy-related files. The manifest itself had SHA-256 `e6b03e85e0d1646dd21ac77f2de4e6ce00af065e49bbcbf14fd2f7e2b2751a09`. A second process opened the restored ordinary save with AuramBliss at 1280×720, reported GL error zero, and received the server's player-presence confirmation in the Overworld. This drill covers the ordinary save and the stated upgrade revision.

## Existing planet save rollback on the full pack

The upgrade in `compass-pack-restore-planet` used Cubism `f23de23` and the production water-column shader at `6e210f79`. Its server confirmed that a newly placed barrel at planet storage (0, 104, 0) held 37 diamonds. After the player returned home and the server flushed the save, the drill archived the upgraded save, including 39 Voxy-related save files, and restored the complete matched backup. All 7,577 files matched the pre-upgrade manifest, including 107 Voxy-related paths. The SHA-256 of `backup-manifest.json` was `598a79c53502dea698572fb2a94faab98b4c960718830b0d80223ed6991c40d7`. The manifest contains each original jar digest. The original Cubism jar digest was `bdbe5b7577abb4041392fb8bafbb1b97ace3f8987499325a775bac4a0b2d8c43`.

A second full-pack process loaded the restored save, entered the planet and returned to the Overworld with AuramBliss active and GL error zero. Its negative NBT command emitted no confirmation because the restored cell had no block entity to query. Direct decoding of chunk (0, 0), section Y 6, verified air and no block entity in both the pre-upgrade backup and the reopened save. The archived upgraded chunk contained the barrel and its 37-diamond stack. A subsequent full-pack process ran a positive block-state check at (0, 104, 0). The restored server broadcast `QA_OLD_PLANET_AIR`, and the client returned to the Overworld with GL error zero.


## Rollback from the packaged development kits

### Selective save rehearsal after the village and ancient-city changes

The `cef4238-3387dc5-ac277f4-0f615ef` archive passed both selective rehearsals. Each upgraded save entered the planet, placed a second 37-diamond barrel, returned home, and reopened from the title screen. The server found both the original and the new barrel after reopen. All 985 installed files matched their expected hashes on both copies, including the Optics jar from the base.

Rollback restored all 1,024 files from the ordinary save rehearsal and all 1,030 from the existing planet rehearsal. Each backup included 45 Voxy paths. The restored ordinary save opened at home with the original barrel. The restored planet kept its original barrel and had air where the upgrade placed the new one. Both restored clients ran AuramBliss with GL error zero. macOS recorded zero foreground activations across the four launches. See `kit-cef4238-selective-ordinary` and `kit-cef4238-selective-planet`.

### Selective save rehearsal on Neo-Voxy 0.4.65

The `10f7607-3387dc5-ac277f4-0f615ef` archive passed the ordinary-save and existing-planet rehearsals. The copies used 14 and 15 selected jars respectively, including the lifecycle probe, with GLA 4.6 and a 3 GB Java heap. Each upgrade kept its original 37-diamond barrel, added a second barrel in the planet, returned home and reopened the save from the title screen. The server found both inventories after reopening. All 985 installed files, including the Optics jar from the base, kept their expected hashes in both runs.

Rollback restored all 1,024 ordinary-save files and all 1,030 existing-planet files, including 45 Voxy paths per backup. Fresh clients opened both restored saves with AuramBliss and GL error zero. The ordinary save retained its original Overworld barrel. The restored planet retained its original barrel and had air where the upgrade placed the second barrel. macOS recorded zero foreground activations across the four launches.

### Selective save rehearsal on Neo-Voxy 0.4.64

The `10f7607-c5bce10-ac277f4-476159d` archive passed `kit-0464-selective-ordinary` and `kit-0464-selective-planet`. Each upgraded copy loaded 15 selected jars and used GLA 4.6 with a 3 GB Java heap. The two test saves came from dedicated Forge servers. One started with the ordinary generator, and the other used the earlier Cubism jar and the flat planet datapack. Each fixture had an original barrel with 37 diamonds. Forge's experimental-world confirmation was recorded in the disposable fixtures before taking their backups.

Both upgraded clients added a second barrel, returned home, went to the title screen and reopened the same save. The server found both diamond stacks. All 983 archive files retained their installed hashes after the upgrade runs. Rollback restored 1,024 ordinary files and 1,030 planet files, including 45 Voxy-related paths in each backup.

The first ordinary restore used a test probe that read a field specific to the modified Neo-Voxy build. The restored stock build lacked that field. The retry restored all 1,024 hashes again and swapped in the lifecycle probe before launch. The client found the original barrel and player in the ordinary Overworld. The restored planet kept its original barrel and had air where the upgrade placed its second barrel. Both restored clients opened with AuramBliss, Neo-Voxy and GL error zero. macOS recorded zero foreground activations in all four successful launches.

The earlier full-pack ordinary upgrade on this archive reopened its new planet barrel and read the Create Aeronautics ship's light and Vapor in the Overworld, on UP and on EAST. The full-pack queue stopped before its rollback phase. The current rollback results come from the selective instances.

### Earlier rehearsals

The `9682886-f57df43-ac277f4-4d25d93` archive passed the `kit-0463-portal-grading-ordinary` and `kit-0463-portal-grading-planet` rehearsals. Both full-pack clients entered the planet, saved and returned to the Overworld. On reopen the ordinary save still had its new planet barrel, and the existing planet had its original and new barrels. Survival bucket placement and pickup across the fold succeeded on the existing planet. The ordinary upgrade also verified the ship's light weight of 1.0 and its populated Vapor texture in the Overworld, on UP and after crossing to EAST. All 978 installed files retained their archive hashes on both copies.

Rollback reproduced 7,021 files including 90 Voxy paths on the ordinary copy, and 7,641 files including 131 Voxy paths on the existing planet. A fresh client opened each restored save. The restored planet retained the original barrel and had air where the upgrade had added the second barrel. Both restored clients finished in the ordinary Overworld with AuramBliss and GL error zero. The four upgrade and restore clients exited with zero foreground activations.

The `63978b9-5d2942e4-1bfbc11` archive passed `kit-generation-ordinary` and `kit-generation-planet`. Each full-pack client entered the planet, saved a barrel with 37 diamonds, returned home and reopened the upgraded save from the title screen. All 962 installed files matched the archive after play.

Rollback matched all 7,185 ordinary-save files and 7,633 existing-planet files, including 90 and 124 Voxy paths respectively. A fresh client reopened each restore. The existing planet kept its original barrel at (0, 104, 0) and had air at the upgrade's barrel position (2, 104, 0). The planet and Overworld snapshots used AuramBliss on GLA 4.6 and reported GL error zero.

The `877d040-f5a3f5cf-1bfbc11` archive passed `kit-323-ordinary` and `kit-323-planet` on full Auram with GLA and AuramBliss. In both copies the server verified a planet barrel with 37 diamonds, the player returned home, and the client went to the title screen and reopened the upgraded save. All 962 installed files matched the archive after play.

Rollback restored 7,185 ordinary-save files and 7,633 existing-planet files, including 90 and 124 Voxy paths respectively. Fresh clients reopened both restores. The existing planet retained its original barrel at (0, 104, 0) and had air at the upgrade's barrel position (2, 104, 0).

The `068be40-bedd99a7-115a45a` archive passed `kit-322-458-ordinary` and `kit-322-458-planet`. In both full-pack copies the server verified a new barrel with 37 diamonds, and the client returned home, went to the title screen and reopened the upgraded save. All 962 installed files matched their archive checksums after play.

The ordinary rollback reproduced all 7,185 backup files, including 90 Voxy paths. The existing-planet rollback reproduced all 7,619 files, including 114 Voxy paths. A fresh client reopened the ordinary save at home. A fresh client on the restored planet found the original 37-diamond barrel at (0, 104, 0) and air at the upgrade's test location (1, 104, 0). Both restored runs kept AuramBliss active and reported GL error zero. The drills used disposable copies of the saves and artifacts.

The `a1c3176-bedd99a7-3a8ebf8d` archive passed the full-pack `kit-321-458-ordinary` and `kit-321-458-planet` drills. Both copied saves entered the planet, saved a barrel holding 37 diamonds and returned to the Overworld. Each client saved, went to the title screen and reopened the upgraded world. The archive supplied 962 installed files, which still matched its checksums after both runs.

The ordinary rollback restored 7,185 files, including 90 Voxy paths. The existing-planet rollback restored 7,577 files, including 107 Voxy paths. Both matched every pre-upgrade checksum. A fresh ordinary client reopened at home. A fresh existing-planet client found air at the former test barrel and returned home. All final snapshots kept AuramBliss active with GL error zero. The live Prism instance and its saves were outside both drills.

In `dedicated-321-458`, two hidden clients used the archive's modules, shader and datapacks. The traveler received the planet layout, orbital surface and one furnace source on EAST. The observer visited Auram Zero, the Overworld and the Nether while the traveler stayed on the planet. The observer received no planet layout, surface or furnace source. The initial reconnect reached the fixture's 30-second socket timeout.

The `dedicated-321-458-reconnect` replay continued from the saved server world with Auram's Packet Fixer and connection timeout settings. Rejoining the planet on the same server created a new field session containing the same single furnace source. Death sent the traveler to the ordinary Overworld with an empty source list. A dedicated restart reopened that save and the traveler rejoined in the Overworld. All sampled reconnect and restart views kept AuramBliss active with GL error zero.

The `1f1a3ca-24bcc048-e4e5d4e8` archive passed the ordinary-save drill in `kit-1f1a3ca-ordinary`. The full pack entered the planet and its server confirmed the 37-diamond barrel. The player returned home, saved, left for the title screen and reopened the same world with AuramBliss and GL error zero. Both integrated sessions shut down without the Forge config cast exception. All 962 installed files matched the archive after gameplay. Rollback matched 7,419 files, including 90 Voxy paths. A fresh process opened the restored Overworld and the server confirmed the player was home.

The same archive passed the existing-planet drill in `kit-1f1a3ca-planet`. The upgraded client completed the title-screen reopen and all 962 deployed files matched afterward. Rollback reproduced the hashes of all 7,577 original files, including 107 Voxy paths. The restored full-pack client entered the original planet, confirmed air at the upgrade's barrel position and returned home with AuramBliss and GL error zero.

The dedicated `dedicated-1f1a3ca` replay used the jars, shader and datapacks recovered from that archive's installed copy. The traveler on the planet received the layout, orbital surface and exactly one Vapor source at the EAST furnace. The observer visited Auram Zero, the Overworld and the Nether with no planet state. The traveler received the same source in a new field session after reconnect, then respawned in the Overworld on death. A fresh server process reopened the save. The traveler rejoined the Overworld with no planet state, AuramBliss active and GL error zero.

The earlier `1620e03-569aced7` archive was extracted into an existing planet instance. After the upgrade ran, its archived installation matched all 961 deployed files from the zip byte for byte, including all four jars, both datapacks and 953 shader files. The server placed a barrel at (0, 104, 0) and confirmed its 37 diamonds. The player used the saved return point before the save was flushed. Restoring the original copies matched every hash in the 7,577-file backup, including 107 Voxy paths. A fresh full-pack process entered the planet, confirmed air at the former barrel position and returned to the ordinary Overworld with AuramBliss active and GL error zero. See `kit-container-planet`.

The earlier `f64e480-0bbba27a` archive completed the same upgrade on a copy of an ordinary save. Its restored manifest matched all 7,419 original files, including 90 Voxy paths. The reopened server confirmed the player was in the Overworld. All 961 deployed files also matched that archive after the upgrade ran. See `kit-citadel-ordinary`.

The same `1620e03-569aced7` archive also passed the ordinary-save drill in `kit-container-ordinary`. After the server confirmed the 37-diamond barrel and the player returned, all 961 installed files in the archived upgrade still matched the zip. Restoration matched all 7,419 backup files, including 90 Voxy paths. With the original stack restored, a fresh client opened the ordinary save, received the server’s positive Overworld presence check and reported GL error zero with AuramBliss active.

## Ordinary-save rehearsal for the sculk and container build

The full-pack `kit-published-ordinary` client installed the `be1abcd-a253b334-569aced7` archive with SHA-256 `5fef0b96c980d662001848bceac1b6d9dfbade799559f9a2c3b7bc6a7ba6c056`. It opened its copied ordinary world, entered the opt-in planet, stored 37 diamonds in a barrel, returned home and flushed the save. The server confirmed the inventory. All 961 installed files still matched their archive hashes after gameplay.

Rollback restored all 7,419 files from the backup, including 90 Voxy paths. A newly launched restored client loaded the Overworld with AuramBliss, GL error zero and the player at home (`QA_OLD_HOME`).

The same `be1abcd-a253b334-569aced7` distribution completed the existing-planet drill in `kit-published-planet`. The upgraded server confirmed the 37-diamond barrel. All 961 deployed files matched the archive after play. Restoring the pre-upgrade backup matched all 7,577 files, including 107 Voxy paths. A fresh process entered the restored planet, where the server confirmed air at the upgraded barrel position (0, 104, 0), then returned to the Overworld. The restored AuramBliss client reported GL error zero in both dimensions. The rail changes through `75406c0` postdate this archive.

The dedicated replay `published-dedicated-origin` used the jars and shader from the archive's existing-planet rehearsal and both extracted datapacks. A traveler on UP received exactly one burning furnace from EAST at (578, 71, 0). A concurrent observer in Auram Zero, then the Overworld, Nether and Overworld again, received no planet layout, surface or Vapor source. On reconnect the traveler received the same furnace in a new planet field session. Death returned the traveler to an ordinary Overworld session with no planet state. After a dedicated save, stop and restart, the returning client again reported the ordinary session, AuramBliss and GL error zero. This was a focused two-client lifecycle fixture. The ordinary and planet rollback drills above used the full pack.

### Climate on a noise planet

Set `"temperature": 35` and `"humidity": -22` in the dimension's noise generator to add 0.35 and subtract 0.22 from the respective multi-noise biome coordinates. Each setting accepts integers from −100 through 100. Both default to zero. Add `"climate": "poles"` to cool the two opposite corners on the (1,1,1) axis and warm the equator. The polar temperature adjustment ranges from −0.75 to +0.45 and uses the center of each four-block biome cell. Omitting `climate` selects `even`. These options apply independently to each noise planet.

The dedicated Forge fixture used six dimensions, with default, shifted and polar settings on each generator version. With Tectonic, Terralith and Lithostitched loaded, 108 samples covered both poles, the equator and all six storage frames. The temperature and humidity deltas matched the configured values within 0.000001. Continentalness, erosion, depth, ridges and both density outputs matched their controls exactly. A two-biome source changed 48 selections across the 72 configured samples. The saved generators kept the EAST spawn setting and omitted climate defaults. The reopened save reproduced every sampled biome and channel value.

#### Choose biomes for individual faces

On a multi-noise planet, set `face_biomes` in the generator alongside `diameter_chunks`. This example gives the upper and east faces vanilla biomes and the west face a Biomes O’ Plenty biome.

```json
"face_biomes": {
  "up": ["minecraft:snowy_plains", "minecraft:warm_ocean"],
  "east": ["minecraft:desert"],
  "west": ["biomesoplenty:overgrown_greens"]
}
```

The biome cell's cube-space owner chooses the list. Land picks the nearest eligible land biome using the source's climate parameters. Rivers, ordinary oceans, deep oceans, beaches and shores each keep their own kind. An explicit water biome takes precedence for its kind. Otherwise the face uses the water candidates nearest its land temperatures. Cave biomes retain the underlying source's selection. A face omitted from the map uses the original multi-noise result. TerraBlender region entries are available when the pack loads them.

In a dedicated Forge fixture without TerraBlender, 96 selections covered the six faces of two planets, one with rules and one without. Both storage representations of an UP/EAST tie resolved to snowy plains on the configured planet and desert on the control. Six actual chunk biome cells matched the generator lookups after reopen.

The TerraBlender 3.0.1.10 and Biomes O’ Plenty 19.0.0.96 replay covered 225 climate targets on the west face. The configured planet selected `biomesoplenty:overgrown_greens` for 180 land targets and retained rivers for the other 45. The control selected eight distinct Biomes O’ Plenty land biomes. Both planets preserved `biomesoplenty:spider_nest` in the cave samples. With Tectonic, Terralith and Lithostitched also loaded, six freshly generated face-center chunks matched their positional biome lookup. A separate process reopened the save and reproduced all six stored cells, all 96 face samples and the west-face sweep. The dedicated replays are `face-region-pinned` and `face-region-pinned-reopened`. This fixture used the listed world-generation mods.
