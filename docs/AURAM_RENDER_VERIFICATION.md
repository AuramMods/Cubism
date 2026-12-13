# Auram planet renderer verification

## Cached terrain across an edge

The fixture uses the seven-chunk flat planet in `datapacks/auram-cubism`. From its upper face the camera can see a wall whose blocks live in the east strip. On the test Mac, Embeddium reported OpenGL 4.6.0 Metal through GLA 1.0.1. Oculus selected AuramBliss. The hidden client used Forge 47.4.10, Embeddium 0.3.31, Oculus 1.8.0, a 1280×720 window and a five-chunk near distance. The active Voxy depth attachments measured 1088×612.

| Tested artifact | Source revision | SHA-256 of jar used in game |
|---|---|---|
| Cubism Forge | `b354591` | `4dd4787110487192d7c1a65aa784ee25d2cda260c91c86408579fdb08d3b8800` |
| Neo-Voxy Forge client | `ad336039` | `504c71745677266312bdb47eae85f1c91aa4babb2a685658fb87e69c84951193` |

1. Build Cubism with `./gradlew build`. In the Neo-Voxy checkout, build with `./gradlew test slimJar` from `editions/forge-1.20.1-client`. Use the resulting production jars from each project's `build/libs`.
2. In a disposable instance, enter the planet with `/cubism enter auram:planet`. Switch to spectator and teleport to `48.5 83 0.5 -90 51`. Set time to noon and weather to clear.
3. Capture the empty scene. Fill `584 78 -4` through `591 84 4` with magenta concrete, capture the scene, then replace those blocks with air and capture again. Allow the server cache to publish each edit. For the LOD-only run the QA probe suppresses regular terrain draws and their readiness masks throughout the sequence.
4. Read the opaque and translucent depth attachments owned by `IrisVoxyRenderPipeline`. Count captured pixels with red and blue both above 60 and both above 1.4 times green. Compare at the same camera position with regular terrain enabled.

| Capture | Magenta pixels, Voxy only | Magenta pixels, regular reference | Center depth, Voxy opaque | Center depth, Voxy translucent |
|---|---:|---:|---:|---:|
| Empty | 0 | 0 | 1.000000 | 1.000000 |
| Wall placed | 18,655 | 18,505 | 0.997069 | 0.997069 |
| Wall removed | 0 | 0 | 1.000000 | 1.000000 |

The two marker masks had 99.13% intersection over union. In the control build with folded demand and the previous GPU transforms, the same placed wall produced zero magenta pixels with regular geometry suppressed. Every reported depth read returned GL error zero. This scene covers one opaque edit viewed from the upper face. Water, a late near mesh over a deeper surface, orbital views, Vapor, and FloodFill require separate replays.

The local runner inputs, screenshots and raw logs are in `~/Library/Caches/CubismForgeBaseline.zHANSGry`. The Voxy-only replay command from that directory is `zsh replay-fold-gpu.sh <new-work-directory-name>`. Its scene is `fold-lod-scene.txt`; the recorded run is `gpu-marker-verification`. The previous GPU control is `gpu-marker-control` and the regular reference is `near-fold-1`.

## Near mesh handoff and water

Neo-Voxy revision `c78ea646` accumulates the coverage of every regular solid batch in the layer. The QA probe delayed only the east strip's geometry iterator. This kept the upper face active while testing whether cached geometry filled the missing near mesh. On the previous build the published readiness set contained zero upper-face and zero east-face sections with the marker mesh present.

| East mesh state | Ready upper / east sections | Regular depth at the marker | Packed Voxy opaque depth | Magenta pixels |
|---|---:|---:|---:|---:|
| Ready | 20 / 21 | 0.998584 | 1.000000 | 18,512 |
| Delayed | 20 / 0 | 1.000000 | 0.531653 | 18,492 |
| Restored | 20 / 21 | — | — | 18,529 |
| Restored with a three-block slot removed | 20 / 21 | 1.000000 | 1.000000 | 13,200 |

The slot removed 168 blocks at Z = −1 through +1. After the edit the previous renderer still showed 18,654 magenta pixels. Depths above are raw values from separate projections, sampled at the center of the upscaled active viewport. A value of 1 is clear. The local replays are `coverage-control` and `coverage-fixed`.

The water replay used an east-face stone basin and a camera at `91.5 110 0.5` with yaw 90 and pitch 68.2. With the east mesh withheld, 30 upper-face sections remained ready. The packed opaque and front depths were 0.735393 and 0.680035 at the center. Direct reads from the matching opaque and translucent Voxy textures returned the same pair with GL error zero. With the east mesh restored, all 35 east-face sections returned and both packed Voxy channels cleared at the center. The local scene and capture directory are `handoff-water.txt` and `coverage-water`.

## Server Vapor and wind subscriptions

Cubism `25db9da` publishes the field transform for the player's actual level. AuramCore `8454e448` uses it to select Vapor emitters and pulses. AuramCore `649749ee` also selects continuous wind and gusts in that frame. Both retain the machine's storage position in the delivered update. Build Core from the 1.0.314 source line with `./gradlew --offline clean reobfJarJar "-PauramAdaptJar=<absolute path to AuramAdapt-3.0.4.jar>"`. The bundled production artifact is `build/libs/auram-1.0.314-all.jar`.

The integrated-server fixture uses the Kitchen Sink origin, AuramBliss, GLA and a disposable save. At upper-face storage position `52.5 70 0.5`, the player subscribed to an explicit east-face source at `584 75 1`. Both the shipped and modified clients reported that the chunk was loaded and Vapor interest was enabled. A probe at the client receiver recorded the following updates.

| Scene | Shipped AuramCore 1.0.314 | Folded subscriptions |
|---|---|---|
| Overworld source at `55 72 0` | One emitter and pulse, then one removal | Same payloads |
| East-face source viewed from above | No Vapor payload | One emitter and pulse, then one removal at the original anchor |
| Wind source on the east face | — | One continuous source and one gust. Moving to `0.5 70 0.5` cleared the wind frame. Returning restored the source without repeating the gust. Stopping it cleared the frame. |

The raw logs and replay scripts are in the cache directory above. Replay `replay-field-control.sh`, `replay-field-distance.sh` and `replay-field-wind.sh` with a new output directory name. The captured runs are `field-control-origin`, `field-folded-origin` and `field-wind-clean`. Each ended in the planet on AuramBliss with a zero GL error in the snapshot. These captures measure source delivery. Smoke density, obstacle placement, GPU wind direction and lighting need separate cell and image readbacks.

## FloodFill across the upper/east seam

Neo-Voxy `c40d2202` supplied material 196 at cube cell (67,56,1) after placing glowstone and zero after removal. The adjacent control cell stayed empty and an upper-face lamp remained present. Both `field-lpv-scan2` (live section) and `field-lpv-cache2` (east live column withheld from the LPV reader) reproduced the transitions with GL error zero. Replay with `replay-field-lpv-scan.sh` and `replay-field-lpv-cache.sh` in the cache directory.

The lighting source is on the pack's local branch `auram/planet-lighting`, commit `2d84142f`, based on the shipped companion source at `75e22373`. The captures used the disposable copy of the installed shader, including the existing local deferred vertex shader. The tested companion jar SHA-256 is `573e69b85ee75c88b82bb20ef7a03c6b9319aff720f86695ec0b1d869906e21a`, Cubism is `e5fbb2356ce4f2d2e55b303ba4560668fc9e5999803197f95f8d1380648727e7`, and Voxy is `2e42e3da30ed483eb647079d71b436bfcac00f7f3a2446f687b569ca78b68f34`.

On GLA, both 256³ backends gave these RGBA8 texture readbacks. The lamp occupied east cell (64,62,0), and the gate occupied upper cell (62,62,0). RGB at (61,62,0) measures transport through that gate. Replay with `replay-field-chamber.sh` or `replay-field-raster.sh`.

| Gate | Compute RGB | Raster RGB |
|---|---|---|
| Open | 126,77,18 | 126,77,18 |
| Red glass | 126,2,1 | 126,2,1 |
| Stone | 0,0,0 | 0,0,0 |
| Reopened | 126,77,18 | 126,77,18 |
| Lamp removed | 0,0,0 | 0,0,0 |

All five sampled cells went dark after removal. In the independent regular-shadow-material-only replay (`field-light-near`), an open trapdoor gave RGB 113,69,16 behind the gate from either camera face. The top-slab capture returned zero even at the lamp. Directional slab parity therefore remains open. These probes did not measure held-item shading, smoke density or full-pack frame cost.

A second regular-only run (`field-light-pocket`) opened one air block behind the lamp at east storage (578,73,0), exposing a lamp face to the regular mesh even with a closed slab on its opposite side. At (64,62,0) the lamp then remained RGB 255,156,36 through all four captures. The top slab at (63,62,0) extinguished the four sampled cells toward the upper face. With an open north-facing trapdoor, RGB at (61,62,0) was 113,69,16 from both camera faces. A lamp with all emitting faces culled still depends on the cached material contributor. Replay `replay-field-pocket.sh`.

## Vapor density and obstacles

Cubism `7fbc8c4` sends the client strip transforms to AuramCore. Core `cc0fb4bb` retains storage positions for subscriptions, live section lookup and Voxy LOD-0 reads, then assembles canonical cells into one 260³ simulation texture. The pack shader at `b61f8b93` rotates its ray for density sampling and uses the original view-relative sample for FloodFill. The corner replay jars have SHA-256 `1cdb0a39f7c0319f186c7fcd994760bb01b9a7f188fc2f84a7f5d9bfe09914de` (Cubism) and `3ed03b7ec3d6088a90882de0683fb0f5dbd5b12702d4394452b3a4f5bae5da0b` (Core).

In `vapor-planet-first` the server emitted smoke and local-up wind at east storage (584,75,1). The GLA compute backend published density 131 at cube (67,56,1) from both camera faces. The measured volume origins were (−78,−66,−130) and (−60,−70,−130). The density centroid moved outward along cube X. This earlier run used Core artifact `a10136bd8dfcc95947e3619b4562d049f57ce68b4d9d8959af215948cd47977e`.

The corner replay used a continuous source at east storage (578,71,62), a one-shot pulse on startup and no machine wind. A stone obstacle at (578,71,63) touches the source at the seam. The detached-column variant withheld east storage column (36,3) from both regular-section queries in the Vapor session and suppressed live edit notifications for that column. The simulation could only recover its obstacle data from Voxy. The following values are unsigned bytes in the current-density channel, sampled from the actual OpenGL texture.

| Cube cell | Live, stone present | Live, after removal | Cached, stone present | Cached, after removal |
|---|---:|---:|---:|---:|
| East source (63,62,62) | 205 | 183 | 205 | 183 |
| Obstacle (63,62,63) | 0 | 23 | 0 | 23 |
| Upper neighbor (62,63,62) | 8 | 7 | 8 | 7 |

After removal, density reached the south face at (63,62,64). Turning the emitter off before moving the observer to the east strip left 23 occupied smoke cells in both replays. The texture moved from (−78,−66,−78) to (−64,−68,−68). The ordinary Overworld control produced an upright plume centered at X=53, Z=53. All texture reads returned GL error zero. Run `replay-vapor-corner.sh` and `replay-vapor-cache.sh` with fresh output directories. Read the original `vapor-corner-first` and `vapor-corner-cache` textures with `read-vapor-cells.py`. The controlled source exercises the public machine API. Production-machine visuals and weather-driven wind need separate replays.

The CPU solver and raster-lighting replay (`vapor-corner-cpu`) measured 205 at the east source, 8 at the upper neighbor and 0 at the obstructed cell. After removal those densities were 183, 7 and 22. It logged the CPU solver and 256³ raster lighting. The crossing readback had no current CPU snapshot origin, so that capture cannot establish the plume's world position.

The `vapor-lit-scatter` replay isolated the block-lit component of the planet fog output. Its diagnostic shader calls the same production ray clipping, Vapor marching, LPV lookup and scattering function, then displays just the colored smoke. The continuous source was on the upper face at (62,71,0), with a glowstone lamp across the seam at east storage (578,72,0). In a 1280×720 capture excluding the outer 40 pixels, 66,856 pixels from the upper camera and 50,752 from the east camera had red exceeding blue by more than 20. The center pixel was RGB 171,142,75 above and 160,131,67 on the east. Both unlit controls were black at the center and had zero pixels meeting the same threshold. Replay with `replay-vapor-light.sh`; captures are under `minecraft/bliss-frames` in the output. This diagnostic isolates light on smoke from light on the terrain behind it. It does not verify full-composite temporal stability.

![Isolated block-lit smoke from upper and east cameras with the lamp on and off](auram-vapor-seam.png)

## Dedicated two-client route

`dedicated-field-two` ran a loopback Forge 47.4.10 server and two separately launched hidden 800×450 GLA clients with different offline identities. The server used a disposable planet save and seeded Kitchen Sink player profiles. The clients used Cubism `7fbc8c4`, Core `cc0fb4bb`, Voxy `c40d2202`, the matched lighting companion and AuramBliss. This was the focused mod set. The client cap was 20 FPS for concurrent startup on the same Mac.

Both clients first reported the ordinary Overworld. AuramTraveler entered the planet, quit the client process, rejoined in the planet, used the saved return point and traveled to the Nether. During the planet visit, reconnect and subsequent Nether visit, AuramObserver reported `minecraft:overworld` and the same pipeline identity (2044100046). All requested snapshots showed AuramBliss, a live light texture, an unfocused hidden window and GL error zero. Each destination opened its own Voxy multiplayer LOD stream. Run `python3 replay-dedicated-field.py <fresh-directory-name>` in the replay cache. The result is in `dedicated-field-two.log`, with independent server and client logs below `dedicated-field-two`.

The original four-minute second-client launch timeout expired during startup at the original 90 FPS cap. The capped replay completed. These simultaneous-client measurements are functional checks, not a full-pack frame benchmark.

## Crossing and passenger orientation

A dedicated-server replay put a boat and passenger across the upper/east ownership boundary. Before the passenger fix, the boat reached east storage, but its pig kept the old (yaw 0°, pitch 45°) view. After the fix the pig remained mounted, with yaw −45° and pitch 0° in the new frame. A real Forge client riding a boat reproduced that rotation and stayed aboard on the east side at (577.719,75.769,0.5). It then dismounted and returned to the Overworld. The input was a server-commanded move across the boundary. Steering through the seam with latency is a separate test. Replays are `replay-mount.py` and `replay-mounted-player.py`, with captures in `mount-base`, `mount-turn` and `mount-player-turn`.

The `crossing-matrix` server replay moved marker entities through all 12 edges in both directions, approached each of the eight corners from a non-owning face, and exercised orbital exit and re-entry. All 34 arrived within 0.01 blocks of independently computed destination positions. These assertions check server entity positions. Camera history, collisions and input prediction require a moving client.

At each of the six face centers a separate north-facing barrel held one through six diamonds in slot zero. The dedicated server flushed the disposable save and stopped. A second server process reopened it and verified all six block states, slots and counts at their original storage coordinates. The replay is `replay-face-saves.py`, with both startup logs in `saved-faces`.

### Client selection and depth at every fold

The hidden `face-visibility-main` replay used the Optics 0.1.8 archive and the Cubism jar built from `e9e8ef6`, whose source tree matches `5d7a02e`. It placed 54 luminous blocks and sampled 38 camera poses with the world clock held at noon. The client's selection ray hit the expected block at every pose, including six face centers, both directions at 12 edges, and eight corners. The largest difference between packed depth at the crosshair and the expected marker depth was 0.000032.

Regular terrain drew the center marker in 37 views. At the EAST face center, the regular depth was 1.0 and Voxy supplied the marker at opaque depth 0.985715. The client ran AuramBliss and Neo-Voxy on GLA 4.6 Metal. It returned to the Overworld with GL error zero and exited without taking focus. All 1,009 runtime file hashes matched after exit. `face-visibility-report.json` contains the selection and depth readbacks. The three contact sheets contain the corresponding framebuffer captures. Camera positions in this replay were set by command.

### Player-controlled ground crossings at all 12 edges

The `face-flight-main` fixture placed a creative player above one side of each edge. The player landed before the probe held the forward key for 71 ticks. The client crossed into the expected face and the integrated server confirmed all 24 arrivals. The body traveled 0.312 blocks in cube coordinates on the tick that changed storage strips. Its largest step anywhere in the route was 0.433 blocks.

Across 768 rendered views, the camera's forward direction stayed constant in cube coordinates and its eye stayed within 1.021 blocks of the sampled body center. The run used the same renderer and Cubism builds as the marker replay. It returned to the Overworld with GL error zero and matched all 1,009 runtime file hashes. Per-edge values are in `face-flight-main/face-flight-report.json`.

### Creative flight across all 12 edges

The `face-airborne-main` replay placed the player above each edge and held the forward key along a cardinal heading. The client reported creative flight on all 72 sampled ticks of each route. The client crossed into the expected face in both directions at every edge, and the integrated server confirmed all 24 arrivals.

The largest body step on a storage transfer was 0.440 blocks in cube coordinates. The largest step anywhere in the run was 0.544 blocks. Across 813 frames, the camera's forward direction and the up direction used by the renderer stayed constant in cube coordinates within the probe's precision. The client returned to the Overworld with GL error zero and no foreground activation. All 1,009 runtime file hashes matched after exit. See `face-airborne-main/face-flight-report.json` for the per-edge results.

### Projectile hits across the fold

The dedicated Forge `projectile-impact-before` and `projectile-impact-candidate` replays used the same flat planet and ordinary Overworld. Both fired real arrows and a snowball through normal projectile ticks. Before the change, targets across UP/EAST stayed at 10 health. With the folded hitboxes, the outbound and inbound arrows each reduced their target to 6. A piercing arrow reduced both its UP and EAST targets to 6, and a snowball reduced an EAST blaze to 7.

In both jars, a closer UP target took the non-piercing hit and the farther EAST target stayed at full health. The arrows lodged in the UP and EAST stone walls, leaving the target behind each wall untouched. The ordinary-world arrow reduced its target to 6 in both runs.

The full-pack `kit-guarded-orbital-ordinary` rehearsal exposed a conflict with Pehkui 3.7.12. Both mods redirected the projectile target's bounding box, and Forge stopped at the failed Cubism injection. Cubism now transforms the local bounding box after Pehkui and vanilla apply their margins. `projectile-box-vanilla` repeated all ten projectile outcomes above. In `projectile-box-pehkui-settled`, Pehkui reported interaction box width scale 4 for two cows. Off-center arrows reduced those cows to 6 health on EAST and in the ordinary Overworld. Cows at the same offset with default width stayed at 10.

## Forge inventory transfer across the upper/east seam

In the dedicated-server control, a loaded hopper at upper (64,72,0) aimed down at a furnace on east (577,72,0). The coal remained in the hopper. With the Forge item-handler lookup folded into the receiver's frame, one coal moved into furnace fuel slot 1 and the hopper emptied. A second hopper at the same upper position aimed east at another furnace at (576,73,0). Its raw iron stayed in the hopper because the contact was the underside of the furnace. Both inventories were read after 80 server ticks. See the disposable runs `hopper-control` and `hopper-ticks` and `replay-folded-hopper.py`. These checks cover sided Forge capabilities. Opening a menu from another strip and transferring through container-only providers require separate checks.

## Noise generation and wedge ownership

The dedicated 47.4.10 server generated a separate seven-chunk noise planet with seed 472001 and the Overworld biome source and noise settings. The original flat planet and ordinary dimensions coexisted in the same save. In `noise-world-two` the server generated six face centers, edge and corner columns and orbital chunks, placed three emeralds in a barrel, saved and stopped. A second process reopened the dimension and found the same inventory.

An independent region-file scan decoded the palettes and packed block indices of all 225 full chunks. Of 1,124,868 non-air cells, zero occurred outside their owning wedge. The highest naturally occupied center cells in upper, east, lower, west, south and north order were Y=62, 66, 62, 62, 62 and 74. This validates stored ownership and persistence before remapping the density router. It does not measure continuity of biome or cave shapes across the fold. The tested Cubism jar SHA-256 is `ea62b8abb936c076af11450de436a8c8d906d99bea26ecc946b31dfac89635f7`. The raw evidence is in `noise-world-two/occupancy.json`, `console.log` and `reopened.log`. The replay and independent reader are `replay-noise-regenerate.py` and `read-noise-regions.py` in the replay cache.

## Full-pack timings on macOS

The shipped and development copies ran Kitchen Sink at 1280×720 with AuramBliss, 3 near chunks, simulation distance 5, a 120 FPS cap, vsync off and a 16 GiB Java heap. The renderer reported Apple M4 Max, OpenGL 4.6.0 Metal via GLA 1.0.1, 256³ compute colored lighting and compute Vapor. The development set used Cubism `f0d2d34`, Core `cc0fb4bb`, Voxy `c40d2202` and the companion and shader changes described above. Its planet was the seven-chunk **flat fixture**.

Each frame measurement contains 90 samples. The ordinary-world rows give the median of three run medians and the median of the three p95 values. Each planet row is one stationary and one moving measurement. The initial run issued the pack's weather command from the console, which failed. The repeats invoked it as the player, confirmed weather shader effects hidden, disabled the weather and daylight cycles, and set time to 6000. These are shared-host observations. Background generation, another game process and concurrent CPU work varied during the runs. The timing differences do not isolate the cost of the port.

| Full-pack scene | Still frame median / p95 (ms) | Moving frame median / p95 (ms) | Still / moving render-thread CPU median (ms) | Integrated server mean tick (ms) |
|---|---:|---:|---:|---:|
| Shipped Overworld | 21.66 / 33.11 | 22.27 / 44.34 | 17.13 / 20.34 | 16.47–38.74 |
| Development Overworld | 14.34 / 28.18 | 15.59 / 29.63 | 13.82 / 14.99 | 8.57–16.28 |
| Upper-face center | 18.78 / 31.24 | 19.33 / 28.82 | 16.26 / 17.67 | 9.07 |
| Upper/east edge with Vapor | 14.91 / 29.43 | 17.47 / 30.64 | 14.14 / 15.84 | 8.88 |
| Three-face corner | 15.91 / 25.35 | 15.83 / 29.36 | 15.35 / 15.32 | 7.56 |
| Orbital view | 12.55 / 22.83 | 10.13 / 25.66 | 11.86 / 9.25 | 8.61 |

Both development runs reached the planet and returned to the Overworld with zero GL errors at the dimension snapshots. The repeated edge readback had 337 occupied Vapor cells and summed density 2316 in the 260³ texture. The first run measured 336 cells and density 2314. Its composite capture shows the glowstone and plume against the sky. This view does not cover the roof, water or a machine body. GLA's LPV timer reported zero in these runs. GPU duration, cold/warm cache and effect-toggle costs need separate measurements.

Replay outputs are `full-flat-shipped`, `full-candidate-first`, `full-shipped-repeat` and `full-candidate-repeat` under the development cache. Each contains `profiles.json`, `benchmarks.json`, the game log and the scene captures.

The two repeated full-pack copies have per-file SHA-256 manifests in `installed-sha256.json`. The control had 560 mod jars including its QA probe. Comparing the two manifests found only the following jar changes. Six shader source files changed; the saved shader option values were identical after ignoring the generated timestamp comment.

| Artifact | Shipped SHA-256 | Full-pack flat-fixture candidate SHA-256 |
|---|---|---|
| AuramCore | `c384c6bf56296c1c09903ea66b179fe8d193cad6e1c1e08c35267d7d69437196` | `3ed03b7ec3d6088a90882de0683fb0f5dbd5b12702d4394452b3a4f5bae5da0b` |
| Lighting companion | `5e377bd7ed788aed94ad4e4786a01cfef728dc02e79ca790ae8a0a76e5162a4e` | `573e69b85ee75c88b82bb20ef7a03c6b9319aff720f86695ec0b1d869906e21a` |
| Cubism | Absent | `bdbe5b7577abb4041392fb8bafbb1b97ace3f8987499325a775bac4a0b2d8c43` |
| Neo-Voxy | `18ac6e0814c4edd5bd993088514802c2ec163171a639d3799600c908688fbfa1` | `2e42e3da30ed483eb647079d71b436bfcac00f7f3a2446f687b569ca78b68f34` |

## Folded noise and climate

The version 2 noise generator projects 2D fields onto a rounded cube surface, maps the height gradients to radial crust depth, and blends stretched 3D noises near ownership boundaries. The original generator settings holder stays serializable. Each level seeds its own transformed router at ChunkMap construction.

The first dedicated replay found identical climate but a final-density difference of 0.451 on the upper/east seam: vanilla's scaled cave sampler still read storage XYZ. After projecting that sampler, a separate server-side probe queried the real seeded routers on all twelve edges. It evaluated 4,524 pairs of storage addresses representing the same physical point, including corner endpoints, with cube radii from 32 to 80. Temperature, vegetation, continents, erosion, depth, ridges, initial terrain density and final density all matched exactly in every pair. On the version 1 control in the same server the largest discrepancies ranged from 0.322 for temperature to 3.912 for initial terrain density. This measures router values before cell interpolation, aquifers, surface rules, carvers and decoration.

The version 2 dedicated server generated six face centers, two seam approaches and an orbital column, saved, stopped and reopened the barrel holding three emeralds. Its 225 full chunks contained 1,164,430 occupied cells, all inside their owning wedges. Version 1 and the original flat fixture coexisted with it. The tested jar SHA-256 is `1145ff91ca4b2c46ec7e37112bc1397817eeff9c373c648ac84001103dcd30a7`. Evidence is in `noise-folded-seeded`, including the router values from both server processes and an independent region scan. This replay used vanilla Overworld noise settings on Forge.

### Rounded sea generation

The `rounded-sea-default-fluid` and `rounded-sea-source-conversion-off` dedicated replays generated two seven-chunk planets with seed 472001 and the vanilla Overworld noise settings. UP (51, 59, −32) and EAST (589, 60, −32) generated source water in version 2. Both columns have a rounded sea level of 59. With version 3 the UP cell had flowing water and the EAST cell was air. The central control at (0, 62, 0) held a source in both planets. The server repeated the checks after restart and verified the new planet's barrel contained three emeralds.

The region scanner decoded 14,189 edge columns in each version. It counted 4,953 sources above the rounded contour in version 2 in both runs. Version 3 had 85 with normal source conversion and zero with `waterSourceConversion` disabled in the fixture. The latter save held 588,834 occupied cells in 140 full chunks, all in their owning wedges. The saved generator IDs showed versions 1, 2, and 3 alongside the flat planet and `minecraft:noise` Overworld. The production change applies to version 3 generation. The standard water conversion rule still governs subsequent fluid ticks.

Both replays used the same reobfuscated Cubism jar, SHA-256 `02ea58014622979462ded7f028420b5142acb3bfbb6855b66108ea27bd23411a`. The replay and region reader are in `worldgen-sea-repro.0HTvXrLC` in the development cache. Surface materials and deeper cave aquifers need their own seam comparisons.

The first full-pack version 3 entry failed during chunk carving. Better Caves 2.0.7 retrieves its liquid regions from an interface on the original aquifer. The sea correction now adjusts the result on that same aquifer and schedules fluid updates for newly filled cells.

With the corrected jar, the `rounded-sea-bc-minimal-candidate` dedicated replay generated both noise versions with Better Caves and reopened the version 3 barrel. The separate `rounded-sea-aquifer-candidate` replay repeated the plain Forge sea comparison with source conversion disabled and again found zero sources above the rounded contour in version 3. Both used Cubism SHA-256 `64362d8e9f65a65b2c1c22c08b6ae8caca9c55ba112772ad03a38e6248f2bf22`.

The `rounded-sea-better-caves-auram` client used the same Cubism jar with the full pack and Better Caves. It entered `auram:noise_rounded` from a cold landing ticket and returned to its saved Overworld departure. Neo-Voxy bound its Iris pipeline on the planet. The AuramBliss snapshots reported GLA 4.6 Metal, GL error zero, and an unfocused hidden window. macOS recorded zero foreground activations. The camera capture mainly contains sky, so the dedicated region comparison supplies the sea-level evidence.

### Badlands pillars at the fold

The `planet-surface-baseline` and `planet-hoodoo-candidate-replay` dedicated runs both used seven-chunk version 3 planets and seed 472001. Each run generated paired columns with fixed badlands and eroded-badlands biomes. The baseline built a lone stone block at UP (−74, 82, −10) in an otherwise empty column. The candidate left that column empty and kept grounded pillars. Out of 41,984 paired columns, the number of edge columns occupied in eroded badlands and empty in badlands dropped from 3,842 to 15.

All 41,984 columns in the badlands control matched. Of 7,154 eroded-badlands columns on the face interior, eight differed only in exposed ore and one gained a dead bush. The comparison reads finished chunks, including carver and decoration output. The watchdog interrupted the first candidate run during synchronous force-loading. The replay generated the same positions with the test server's watchdog disabled. The completed run used Cubism SHA-256 `6f0d0fef3fd96e8a61e6a2696de8bc331df0e7421e0fbb68d3e2c926e5773d9e`. The route and saved-column reader are in `worldgen-sea-repro.0HTvXrLC` in the development cache.

## Directional redstone fixture

In `redstone-base`, an east-facing repeater on the east storage strip at (577,72,0) powered a lamp on the upper strip at (64,72,0). The dedicated server observed the powered repeater and lit lamp after 80 ticks. Removing the redstone block at east (578,72,0) turned both off. This replay used `f9b1043` and did not require a redstone change. It covers one orientation and one circuit. Comparator output from inventories, piston motion and direct mod capability calls still need their own tests.

The `8ec5092` control and the first neighbor-update candidate reproduced a dark lamp despite a powered repeater. Across the fold, its output points vertically in the lamp's frame. The Forge port now turns the query direction and reads the signal in the source block's frame. It keeps Forge's weak-power hook and the standard diode-only and wire input rules. A direct Java call to the interface default from the first port caused a linkage error after Mixin transformed it. The port uses the 1.20.1 Forge default bodies.

In `folded-signal-defaults`, the EAST repeater lit the UP lamp. The lamp went out when the source was removed. With the repeater powered and facing north, the lamp stayed dark. A separate placement put a stone block between the repeater and lamp and verified that direct power turned the lamp on and off through the block. Both observer drop counts and the ordinary Overworld lamp matched the control. The dedicated server saved every dimension and exited zero. The reobfuscated jar SHA-256 is `8093fa3df806cac148832855f49f965e4f15c0bf5f805925ce242d139d6f0248`.

### Redstone dust across UP/EAST

The dedicated `folded-dust-baseline` and `folded-dust-candidate` replays used four wire cells. UP (63, 72, 0) and EAST (577, 72, 0) shared one support block at the diagonal. The archived `67ad015` build powered the two wires on the source face and left the wires on the other face at zero. The candidate propagated 15, 14, 13 and 12 in both directions. Removing the power source cleared all four wires. Breaking and replacing the EAST wire cleared and restored power on UP. The ordinary four-wire circuit passed the same checks in both runs.

After shutdown, the saved planet region contained power levels 0, 0, 14 and 15 in the archived build and 12, 13, 14 and 15 in the candidate, listed from UP to EAST with the EAST source powered. The dedicated candidate jar SHA-256 is `2155e8a4fdc353afddfbc755c9f5f6addf2357c33e903fe4755e2208ca2011cc`.

Adding a branch on UP exposed a second issue. Breaking the EAST wire cleared power but left UP's east arm connected. The indirect shape update had rotated the notification toward the support below the wire. The fix identifies the receiving wire's horizontal connection from the source position. The `folded-dust-branch-shape` replay saw the east arm removed and restored while the west and south arms stayed connected. A circuit across UP/SOUTH also carried power in both directions and went dark when its source was removed. All 28 block-state checks passed with jar SHA-256 `5fcc6ac03cbcd6e05a18a6c9514e92caa16c66d45773174669abca7d8362eb56`.

The `folded-dust-full-pack` replay installed the `4ec76a2` archive on Auram `d55ea9d4`. The integrated server read the UP branch at power 13 with its east arm connected, at zero with the arm absent, and at 13 with the arm restored. Neo-Voxy bound the Iris pipeline, and the 1280×720 planet and Overworld snapshots used AuramBliss on GLA 4.6 Metal with GL error zero. The client returned home and exited with zero AppKit activations. All 971 installed files still matched the archive.

## Tectonic and Terralith cold generation

The dedicated replay used the shipped Tectonic 3.0.17, Lithostitched 1.4.11 and Terralith 2.5.4 with the Tectonic and Terratonic overlays enabled. Generating ten distant destinations through a batch of synchronous vanilla `forceload add` commands triggered the default watchdog. Reports capture the server waiting in ForceLoadCommand and terrain workers evaluating the folded graph. Adding a frame-independent cache for exact router coordinates and exact projected noise inputs reduced repeated sampling. The ten-command synchronous batch still reached the watchdog; it is unsuitable as a live-server pregenerator.

In `noise-tectonic-tickets` the server requested the same ten destinations through region tickets. All ten reached loaded state, and the server continued to process heartbeat commands during generation. The saved world held a three-emerald barrel after restart. An independent scan found 1,261,933 occupied cells in 225 full chunks and zero cells outside their ownership wedges. Naturally occupied face-center tops ranged from Y=75 to 84. The server processed the first heartbeat at 10:04:17 and all destinations were ready at 10:05:47 on the shared host.

The original and cached implementations produced identical fingerprints (`ab2b847624981374`) for the eight router outputs at all 4,524 sampled pairs. All eight maximum seam discrepancies were zero. The control retained its original fingerprint `d5872e713dc9ab24`. The probe logs are `router-original/console.log` and `router-cache/console.log`. The jar in the successful ticket replay has SHA-256 `9f769a7b2e37a40737270d8e8cc0ea4537b7832a423a3e09a50ba07f0e4d59bd` and includes the pending-arrival travel changes. The dedicated ticket replay did not use a player to start travel.

## Cold entry and survival landing

The full Auram `full-noise-awaited` replay requested a cold noise planet, cancelled, requested it again and received a subsequent server chat message in the ordinary Overworld. QA measured 1.5 ms for the first request, 4.9 ms to cancel and 23.1 ms for the second request. The second request still had not landed after 23 minutes. The replay expired. Three worker samples traced Malum's Weeping Well placement through AuramCore's flatness scan into whole folded terrain columns. The async request kept the server available during this work.

The `survival-landing-observed` dedicated Forge replay covered the 256 columns of the arrival chunk with magma. The survival player stayed in the Overworld. Replacing a single magma block at (3,95,2) with stone let the same player enter. A server position query found the player within 0.2 blocks of (3.5,96,2.5). The hidden Bliss client reported the planet, then reported the ordinary Overworld after `/cubism return`, both with GL error zero. The Cubism jar used for this focused route has SHA-256 `57cd2bb5e00db23ad3061cfab020272c7c015db41fba92fecafcf31d2cd024e7`.

The `folded-well-parity` dedicated run installed Tectonic, Terralith and Lithostitched with the matched Cubism and AuramCore jars. For 64 well-placement queries, the probe evaluated every original column directly, then called AuramCore's actual placement check at the same coordinates. The compact sampling window preserved all nine positive and 55 negative decisions across face interiors and wedge boundaries. The summed direct checks took 10,743 ms and the new path took 638 ms in this run. These timings measure that predicate only. Cubism publishes the first owned Y for noise columns over Forge IMC. AuramCore revision `e44d9d71` uses it when selecting the two cells tested by Malum. The tested Cubism and AuramCore jar hashes are `5384fd52348d003fda8a3cf4eaf65348b34e47e374c28dd50a091ca015d91eb6` and `4d1f817ef203a88547f27411836f8490a555cee57b59230285778c6c84563bd4`.

## Generation postprocessing across a fold

The full-pack corner visit identified a write path that can erase the other face while promoting a generated chunk. Vanilla reads a queued position directly from its chunk, updates the block shape, then writes the result through the level. At a wedge boundary the raw chunk can contain air while the same position through the level resolves to a real block in another strip.

The dedicated control installed a diamond block at east (577,72,0), confirmed that upper (64,71,0) was raw air and that a level read there resolved to diamond. It queued the upper position through Minecraft's packed postprocessing list and ran the real chunk postprocessor. The control replaced the diamond with air. Filtering the list to the chunk's owning wedge preserved the diamond. The two runs are `post-owner-control` and `post-owner-fixed`. The fix also applies when an older save provides the pending list. It cannot recover blocks that an earlier build already erased.

## Generated ocean arrival and cached edits

All 256 top blocks in the unmodified arrival chunk of `full-noise-selected` were water; the origin surface was Y=62. A manually built dock let the client enter. The `noise-center.png` capture shows reflective water and the dock. The oblique `noise-corner.png` capture is mostly sky with a narrow exposed section. Neither establishes a continuous handoff or a complete orbital silhouette. The orbit teleport stalled during fluid updates and the replay expired before return.

In `full-noise-dock`, the same full pack generated the oak deck from dimension data. With survival mode active, the client cancelled one cold entry, requested it again and reported `auram:noise_folded` in AuramBliss with GL error zero. The server verified deck blocks at opposite corners (0,63,0) and (2,63,2) and found the player within one block of (0.5,64,0.5). The tested Cubism jar hash is `219c9a93bb479234b93d34e5169f610a7d490cc169f36f214f9a01841248464a`. The unfiltered structure-set run `full-noise-well` also reached the dimension after building a dock by command.

During the stalled orbit attempt, the integrated watchdog sampled SQLite coverage queries on the server thread under each folded block notification. Neo-Voxy revision `8264d07d` coalesces repeated notifications per column and reads coverage on its worker. The dedicated `unloaded-voxy-changes` replay loaded only the eastern owner. The owner's and the absent upper column's on-disk LOD-0 material IDs both changed from 4 to 6 for a diamond edit and both reached zero after removal. A final server query confirmed the upper column remained unloaded. The jar hash is `b321a07648eecb85ec03c7d2d9879296af6828e86cb759df01382c0f6a30047f`. The build also passed the Neo-Voxy test suite. This replay establishes cache repair; it does not measure orbit time with the new writer.

The survival fixture produced a later capture named `noise-orbit.png` at storage (−9999839.5,156,160.5). Its HUD reads **Planet EAST**. The player re-entered the east face at that altitude. The picture shows a distant patch of ocean and the dock. It does not demonstrate SPACE coverage. The earlier flat-fixture timing used a different position at storage Y=365.

The ocean watchdog stacks also showed Minecraft ticking newly generated fluid inline in `LevelChunk.postProcessGeneration` during a synchronous chunk request. Planet chunks now submit that fluid to the level's ordinary scheduled tick queue. The focused `generated-fluid-inline` and `generated-fluid-queued` dedicated replays placed the same source at (4,134,4) and exercised the actual postprocessor. The old path filled the block below before returning. The new path returned with the block below still empty and the source scheduled. After normal server ticks, the block below contained water in both runs.

## Space biomes and cross-face ambient vents

Two dedicated Forge servers generated and saved the same six full chunks on seed `472001`. On the old noise generator the space chunk at (−9999520, 480) contained beach, and the out-of-strip chunk at (8100, 0) contained lukewarm ocean and lush caves. The old flat generator stored plains at both locations. With void biome generation enabled, all 24 build-height sections at each of those four sites contained only `minecraft:the_void`. The face centers retained the same biome palettes in both runs. Existing chunks keep their saved biome sections. The raw comparisons are `void-biomes-control` and `void-biomes-fixed`.

In the hidden `ambient-vent` replay, the camera stayed on the upper face at (60.5, 70, 0.5). An east-face patch of magma at storage Y 74 contributed 83 puffs in 64 calls to the actual client ambient sampler. Removing the magma yielded zero matching puffs in the next 64 calls. This checks ambient source selection before simulation. The test used AuramCore `e5bfb315` (jar SHA-256 `25f5af32d460383df7d97752403415dd24438c35ab99781045f3186115d8c230`).

A separate upper-face observer stayed at (60.5, 70, 0.5) while the server summoned one stationary blaze on the east face at (578.5, 74, 0.5). With the same multi-window ambient sampler, the former entity tracker produced zero matching sources in 64 calls. With folded tracking, each call produced exactly one blaze source; killing the blaze brought the count back to zero. Both runs used the normal client entity registry and a real server summon. This checks tracking and emission, while rendering the blaze model in the folded camera frame is a separate task. Replay directories are `ambient-entity-control` and `ambient-entity`.

## Full-pack rollback of an existing flat planet

The upgraded hidden client placed a barrel containing 37 diamonds at (0, 104, 0), returned home, and saved. Restoring the prior development stack and its save reproduced the pre-upgrade SHA-256 manifest for all 7,577 files, including 107 paths containing “voxy”. Reading the region files independently showed air in the backup and a barrel with the 37 diamonds in the archived upgraded save. A restored client joined the same planet and returned to the Overworld with AuramBliss active and GL error zero.

The first restored client used an inventory-data command at the old barrel location. It produced no success marker. A second client run checked for the actual expected block, received the server marker `QA_OLD_PLANET_AIR`, and returned home. The comparison covers mods, shaders, patched shaders, configs, options, saves and caches in the disposable instance. The manifests and both game logs are in `matched-planet-restore`.

## Generated ocean, native rendering and orbital coverage

The full-pack replay `true-orbit-resized` used the four ocean-route builds in the [development guide](AURAM_DEVELOPMENT.md). At the same upper-face camera position, the client captured first AuramBliss and then the actual Voxy `NormalRenderPipeline` with shaders disabled. Both show the dock. The native capture shows abrupt rectangular changes beneath the water. Pixel ownership and water-depth parity in that frame remain open.

The client resized the native viewport to 1024×576, enabled AuramBliss again, returned to 1280×720 and reloaded the shader. The snapshots reported the requested renderer, dimensions and GL error zero. A cold spectator teleport took 56.37 seconds and triggered the integrated-server watchdog. After 30 seconds, the server confirmed the player within two blocks of (−9999649.5, 253, 350.5). The HUD independently reported SPACE. The orbital capture shows a top patch with disconnected terrain underneath. A continuous orbital silhouette remains open. The client returned to the ordinary Overworld with AuramBliss active and saved. This run used a copy of the previously generated planet dimension without a full six-face Voxy cache.

![The same ocean dock with Bliss on and off, restored Bliss after resizing, and partial orbital terrain](auram-ocean-orbit.jpg)

## Using a remote barrel

A creative player on the upper face looked east from (61.5, 70, 0.5). A normal five-block client ray hit (65, 71, 0), the image of an east-face barrel at (577, 73, 0). On the previous build the same ray hit the barrel, but using it opened no menu. In `barrel-ray`, the server handled the use at the owning block, and the client read 17 diamonds from the open container four seconds later. Moving back to X 30.5 closed it. The test exercised the vanilla client game-mode call, packet handler and menu synchronization. It used a local connection. A previous cold attempt missed the barrel before the remote block was observable. The successful run recorded both client block reads and the actual ray hit.

In the subsequent `planet-break` survival replay a client ray hit the slime block at the same seam image. The server confirmed air at the owning position after the mining packet. A second ray hit the exposed stone one block farther away. Placing against its west face in the player's frame put cobblestone at (577, 73, 0) in east storage, and the held stack decreased from six to five. The five-block-radius drop query three seconds after mining produced no marker. The saved east-face entity region contained a dropped slime block at (594.14, 65.0, 0.84). The client returned to the Overworld.

## Ordinary ticks during a cold space crossing

Two focused dedicated servers started with the destination column unloaded and a marker at (201.5, 348.5, 205.5). A Forge tick observer recorded the position immediately before and after the crossing handler. The former implementation loaded the target and moved the marker within that tick. With the ticketed crossing, the first tick ended with the marker still at the source. Three ticks later it reached (−9999798.5, 348.5, 205.5). The comparison used natural Cubism crossing; vanilla command teleports have a different loading path. The 34 edge, corner and space destinations also passed. An initial fixed-delay replay sampled too early; the repeat waited for server-side arrival reports. See `cold-cross-control`, `cold-cross-fixed` and `matrix-ticketed`.

The dedicated `latency-positioned` run inserted 90 ms of one-way delay on each direction of the loopback TCP connection. A survival client opened the remote barrel, read its 17 diamonds, and closed the menu after the server moved it out of range. It mined the slime block and placed cobblestone on the exposed face. The server reported all three markers for the removed block, the dropped slime block and the replacement with five held blocks remaining. The client returned to the ordinary Overworld. The imposed delay was 180 ms round trip in addition to game and network processing time.

## Local time on daylight detectors

With a clear sky and fixed world time 6000, the earlier Forge build produced power 15 on all six faces. With local solar phase, the actual block powers were 15, 0, 0, 12, 0 and 12 in face order UP, EAST, DOWN, WEST, SOUTH and NORTH. At time 18000 they were 0, 12, 15, 0, 12 and 0. Inverted detectors measured 11 on dark faces and zero on bright faces. The ordinary Overworld detector retained its original outputs at both times. Both dedicated replays sampled the block states after at least 60 game ticks. See `daylight-control` and `daylight-fixed`. This measures the daylight detector. Celestial rendering and bed wake time require their own checks.

## A second player's held torch across the seam

Two separate hidden clients connected to a dedicated server. The observing player stood on the upper face. A creative player on the east face equipped a normal torch and then emptied their hand. In `remote-hand-synced` the observer's Bliss held-light source count changed from zero to one and back to zero. The one source had relative grid coordinates (6, −1, 0) and palette ID 1024. The actual published 3D texture at that cell measured RGB (0, 0, 0), then (245, 125, 87), then (38, 4, 4) after ten seconds without the torch. At the cell three blocks toward the observer the readings were (0, 0, 0), (97, 49, 33) and (18, 3, 3). This demonstrates remote held-item emission and decay. The last read still contained residual light. The replay used the focused mod set and the tracked-entity implementation in the barrel interaction build.

The hidden `planet-clock` client held an actual clock with world time fixed at 6000. The registered item-model property returned 0 in the ordinary Overworld, 0 at the UP face center, 0.5 at the DOWN face center and 1 at UP after the return across the dial. Back in the Overworld it read 0 again. Values 0 and 1 meet at the same point on the clock dial.

## Witchery and remote entity tracking

The original folded tracker redirected the same player-position call as Witchery's scrying mixin. The full pack failed on player join. The revised tracker transforms the separation vector after Minecraft has obtained the observer position. The full Auram client joined the Overworld and surveyed all six ocean faces with Witchery installed. In the focused replay `entity-delta-debug`, the upper-face observer tracked one east-face blaze and sampled a Vapor source on all 64 queries. After removal the client tracked zero blazes and all 64 queries returned zero. An earlier seven-second sample missed the blaze. Active scrying through a Witchery device still needs an in-game check.

## Orbital view after surveying all six faces

The full-pack `surveyed-witchery` replay loaded 64 surface columns on each face and moved the player to each center for a capture. From SPACE at cube position (350, 244.5, 350), the screenshot still shows separated plates, exposed interior colors and sky through the expected silhouette. Visiting the faces did not resolve orbital coverage. The camera used a near distance of five chunks. The earlier cold capture used three. The client returned home with Bliss active and zero reported GL errors. The fixture forced columns through vanilla commands, which blocked the server during generation. Its elapsed time does not measure normal flight. [Orbital frame](auram-surveyed-orbit.jpg)

A six-second Xcode Metal System Trace attached to the full-pack Java process during the survey. The exported `metal-gpu-intervals` table contains 34,097 rows attributed to that process. Active, depth-zero M4 Max GPU intervals had the following durations. Intervals can overlap and a frame contains multiple intervals.

| Metal channel | Intervals | Median (ms) | p95 (ms) |
|---|---:|---:|---:|
| Vertex | 14,009 | 0.0056 | 0.0861 |
| Fragment | 11,371 | 0.0160 | 0.5383 |
| Compute | 3,360 | 0.0128 | 1.2990 |

The trace and exported table are in `ocean-survey.trace` and `ocean-metal-intervals.xml` in the replay cache. These samples combine all work submitted by the game during a changing scene. Comparing individual effects requires matched runs with those effects toggled.

## Seeing an entity across the fold

Two focused hidden clients replayed the same scene separately. With the player on UP at (60.5, 70, 0.5), the server spawned a magenta block display on EAST at (578.5, 74, 0.5), replaced it with a stationary blaze and finally removed the blaze. The control already had folded server tracking. Neither model appeared in the control. With the camera and frustum projected into entity storage and the model rotated into the view, both models appeared at the seam with Bliss, and the magenta display also appeared with shaders disabled. After removal the model disappeared. Both clients returned to the Overworld. The block display exercises an entity renderer. A chest or machine uses the separate block entity dispatcher. [Control on the left and projected models on the right](auram-remote-entities.jpg)

## Cooking on a neighboring face

In `cooking-corner` the upper-face observer stood at (51.5, 70, 51.5). The east-face furnace at (578, 71, 62) started empty. After the operator inserted eight raw iron and two coal, the server reported a lit furnace with four iron ingots in the output slot. AuramCore delivered one `auram:furnace` source with the original anchor, vent (578, 72, 62) and rate 0.14. The fixture used the furnace's normal tick path.

On the 260³ GPU Vapor texture the summed current density rose from 2 to 362. The scan found 360 units on the east face and two on the south face. After the furnace was removed, the observer received the matching source removal and density fell to 2, both units on the south face. This directly tests emission on the east face as seen from UP. The south-side residual also existed after removal and does not establish smoke transport from this furnace onto SOUTH. The observer returned to the Overworld with Bliss active and zero reported GL errors.

## Chest renderer across a fold

The focused replay placed a north-facing chest at EAST (578, 74, 0) and confirmed its server inventory contained 13 emeralds. The UP observer stood at (60.5, 70, 0.5). Embeddium had already compiled and selected the chest section, but the old draw placed the model about 512 blocks behind the view origin. Projecting the render bounds, viewer range and block entity pose brought its draw-space Z to −5.533. The chest appeared in native and Bliss captures and disappeared after removal. The final snapshot was in the Overworld with Bliss active and GL error zero. The client logged a NightConfig cast exception during server config unload after that snapshot. Large modded renderers, moving contraptions and their shadow passes still need separate checks. [Control above and corrected draw below, native left and Bliss right](auram-remote-chest.jpg)

The full-pack runs named `surveyed-witchery`, `orbit-map-first` and `orbit-map-session` retained the shipped AuramCore after Mods Optimizer removed the differently named candidate. Their captures establish the reported Cubism, Witchery and orbital observations. Use the later same-name replacement runs to assess the modified Core.

## Local bed eligibility

In the focused Forge replay `local-bed-eligibility`, the player used a red bed on UP and another on DOWN at global tick 6000. The server reported the player awake on UP and sleeping on DOWN. Holding the sleep percentage at 101 prevented an automatic night skip. Changing the global time to 18000 then woke the DOWN sleeper. The final Overworld snapshot reported Bliss active and GL error zero. This exercises bed use and the sleeping player's tick. Skipping time to the local dawn with an ordinary-world player online is a separate case.

## Orbital surface from the surveyed save

At seed 84756342, the upper, south and east faces form a continuous ocean silhouette from SPACE at cube (350, 244.5, 350). The server sends a six-sample preview and a dimension-keyed 16×16 map per face. The client draws their shared-corner mesh in the sky pass while the player is in SPACE. [Surveyed ocean before and after enabling the map](auram-orbital-map.jpg)

| Full Auram replay | Preview sampling | Detailed sampling | Detailed result |
|---|---:|---:|---|
| `ocean-map-stages`, generator only | 4,637 ms | 666,146 ms | All 1,536 cells at height −2 relative to Y=64 |
| `ocean-saved-heights`, saved heightmaps with generator fallback | 15 ms | 417 ms | 1,529 cells at −2 and seven higher cells on EAST or DOWN |

An independent region-file decode matched all 1,536 client heights across 384 saved full chunks. These elapsed values measure map sampling on this save. New terrain still incurs generator sampling. Both runs captured Bliss, native and reloaded Bliss, then returned to the Overworld with zero GL errors. The fast run had already received the detailed map when its first screenshot was taken.

The tested saved-height jar SHA-256 was `c7fe3ff0078d64076f2a537bfb2aac135743328aa920fcef4a11540db406b569`. Its installed partners were Neo-Voxy `b321a07648eecb85ec03c7d2d9879296af6828e86cb759df01382c0f6a30047f`, AuramCore `7d7582e8f77cf90b7ba3a56ac87f6339ae454d3111b312b1368f061e6a19b5a1`, and lighting companion `573e69b85ee75c88b82bb20ef7a03c6b9319aff720f86695ec0b1d869906e21a`. The committed sampler also checks for level unload between cells. This map uses stored heights and biome colors as a backdrop. Newly placed blocks are sampled after the chunk is saved and a fresh map is generated. Near/LOD depth ownership, day-dependent face shading, native clouds and re-entry still need their own rendering checks.

## Sleep through the night on a planet

The dedicated replay `calendar-two-worlds` connected two hidden clients and confirmed their dimensions before bed use. With both clocks at tick 6000, AuramTraveler used a bed on DOWN while AuramObserver stayed in the ordinary Overworld. The server confirmed the traveler was asleep. At the normal sleep threshold the planet advanced to its local morning. When time was frozen for measurement, the Overworld was at 6132 and the planet at 12030. Both clients reported GL error zero and the traveler returned home.

After stopping and reopening the dedicated server, independent time queries returned 6132 and 12030 again. The planet's `data/cubism_calendar.dat` contained the 5898-tick offset. The planet continues to follow the ordinary day clock between skips. If multiple planet faces have sleepers, the first sleeping player in the level's player list determines dawn. Simultaneous sleepers on opposing faces were not exercised.

## A working furnace lights the wall and its plume

Two hidden Forge clients ran the same furnace scene in an ordinary dimension and across the UP/EAST edge. Each furnace smelted six iron ingots while the observer stayed still. AuramCore reported one continuous source at the furnace’s storage position and removed it when the furnace was removed. The camera looked past the furnace toward a quartz wall. A glowstone block beside the working furnace supplied the additional light.

| Sample, mean 8-bit RGB | Idle furnace | Smelting | Smelting + glowstone | After removing glowstone |
|---|---|---|---|---|
| Flat quartz, production Bliss | 26, 37, 51 | 153, 131, 38 | 188, 158, 80 | 163, 140, 51 |
| Folded quartz, production Bliss | 19, 29, 41 | 149, 126, 30 | 186, 154, 76 | 159, 135, 43 |
| Folded plume, isolated block-lit fog | 0, 0, 0 | 71, 63, 26 | 102, 84, 37 | 88, 77, 31 |

The production samples cover pixels x=695–724, y=295–324 at 1280×720. The plume sample covers x=625–659, y=350–382 in the separate diagnostic replay. That replay used the production Vapor march and returned the block-light contribution from the planet fog pass. The ordinary control retained its normal composite. The lamp made both the wall and smoke brighter while the furnace continued burning. The removal capture was ten seconds later. Rain was visible in the flat capture, so the two production rows have different ambient conditions.

The standard GPU readback found 72 occupied Vapor cells in the flat scene and 94 across the fold, both with and without glowstone. Summed density bytes were 367/364 on flat terrain and 732/742 at the edge. The difference in density between scenes remains measurable. Both clients used compute Vapor, returned to the Overworld with Bliss active and reported GL error zero. This replay covers a near wall. LOD-only walls, blocked cells behind a sealed wall and train emissions require their own fixtures.

Rows show flat terrain, folded terrain and isolated folded smoke. Columns show the lit furnace alone, the added glowstone and its removal. Replay directories are `furnace-wall-standard` and `furnace-wall-scatter`.

![Six terrain captures and three block-lit smoke captures from the furnace replay](auram-furnace-wall.jpg)

## Opaque roof, open slot and edited floor

An UP observer looked at a magenta EAST roof in front of a lime floor. The scene cut a five-block slot in the roof, then replaced the visible stripe of floor with blue concrete. At each stage the probe sampled the center of the same camera view twice, first with the EAST near mesh available, then with its draw delayed. After the last edit it restored the near mesh and reloaded Bliss. The first setup had remained in Auram’s origin-selection dimension. In the successful replay the client selected Kitchen Sink, entered the planet, placed both surfaces and returned to the Overworld with GL error zero.

| Center pixel | Regular RGB | Cached RGB | Regular packed near | Cached packed opaque | Voxy framebuffer depth |
|---|---|---|---:|---:|---:|
| Intact roof | 215, 103, 200 | 216, 103, 200 | 0.998533 | 0.515400 | 0.515183 |
| Slot over lime floor | 138, 201, 84 | 141, 204, 85 | 0.999017 | 0.670084 | 0.669787 |
| Slot over blue floor | 94, 98, 198 | 93, 97, 199 | 0.999018 | 0.670231 | 0.670084 |

The regular and Voxy depths use different projections. Within each projection the floor is farther away than the roof. At render scale 0.85 the packed near channel cleared to 1 when EAST was delayed. The Voxy framebuffer was 1088×612. Reload restored the regular near depth of 0.999017 and the center stayed blue (93,97,197). This fixture checks opaque handoff and cache updates at one view. Its source and raw evidence are under `two-depth-origin` in the replay cache.

![Regular and cached views of the roof before opening, after opening, and after replacing the deeper floor](auram-roof-floor.jpg)

## Billboard particles across an edge

A tick function emitted six normal-range magenta dust particles at EAST (578.5,74.5,0.5) per tick. A spectator on UP at (60.5,70,0.5) watched the source using Embeddium with shaders off, then with Bliss. The original server found zero eligible recipients. A first change delivered the packet but missed Embeddium’s fast billboard draw. The Forge port now projects recipient distance, client spawn distance and frustum bounds and supplies the projected camera origin during the actual sprite draw.

The `billboard-arrival-baseline` captures had zero magenta pixels. In `billboard-arrival-folded`, the native frame had 8,257 and the Bliss frame had 8,039. Eight seconds after emission stopped, the Bliss frame had zero. The mask required red > 80, red > green + 30 and blue > green + 25. Both clients returned to the Overworld with Bliss active and GL error zero. Custom mesh particles still need a replay.

The full-pack replay `full-pack-dust-tick` used AsyncParticles 2.4.0-beta.3, Cubism `1094a04` and the temporal AuramBliss revision. The tick function ran for 397 enabled ticks and the last emission command succeeded. The same color mask found 6,605 pixels with native rendering, 7,146 with Bliss and zero after the source stopped. The client returned to the ordinary Overworld with Bliss active and GL error zero. An AsyncParticles negative-alpha warning originated in the Ars Nouveau sky pass before the player entered the planet.

![Baseline and projected dust in the native view, Bliss view and after emission stops](auram-particles.jpg)

### Campfire smoke motion across a fold

The hidden `particle-motion-pinned` replay used the Optics 0.1.8 archive with Cubism `4dec30c`. Campfire smoke hit a wall in both directions across the UP/EAST fold. The particle stayed in its departure strip for all 14 sampled ticks, so its velocity and local vertical axis also stayed in that face's frame.

The candidate replays replaced the Cubism jar and ran with AuramBliss, Neo-Voxy and GLA reporting OpenGL 4.6.0 Metal. The smoke turned on tick 2 in both directions. Its previous sample matched the preceding tick in cube coordinates. The receiving collision box reached the wall at local `y=75` on tick 7 and stayed outside it. The Overworld control hit `x=67` on tick 7 in every run. `particle-motion-candidate-default` ran on the render thread. `particle-motion-candidate-async` used the AsyncParticles 2.4.0-beta.3 tick worker. Both clients returned to the Overworld with GL error zero. These samples cover vanilla campfire smoke using `Particle.move`.

### Mixed sections and drained water

The `mixed-depth-stage` replay withheld EAST section column 36 (roof) or 37 (floor) separately on the draw iterator. The intact cached roof won over the available near floor, RGB 215,107,199 and packed Voxy depth 0.515508. With the slot open, delaying the roof column exposed the regular floor at packed near depth 0.999017. Delaying the floor column exposed its cached surface at packed opaque depth 0.670084. Replacing lime with blue preserved those owners and produced center colors 96,100,200 and 93,97,198 respectively.

The replay then filled a stone basin with water, switched between regular and cached EAST geometry, restored the regular mesh, drained the basin and reloaded Bliss. With water present, the packed cached front was 0.680254 and its opaque floor was 0.735580. The Voxy framebuffer independently read 0.680473 and 0.735761. After draining, the two packed depths coincided at 0.735942. The cached water center (58,72,99) had less blue than regular water (57,71,125). Depth ownership passed this check. Wave normals, reflections and water color across faces still need a visual match. The final Overworld snapshot showed GL error zero.

## Bliss TAA at a storage-strip change

Auram pack revision `0123ba85` supplies the previous camera face and the floating-point physical camera displacement to the active TAA program. It rotates a sky direction into the previous face without translation. For a surface, it adds the physical displacement in cube axes and then rotates the result into the previous face. A missing previous planet frame uses current color. The change applies to the pack’s TAA pass in `dimensions/composite5.fsh`, which the Overworld profile loads as `world0/composite6.fsh`.

The hidden `temporal-draw` replay read uniforms from the linked program immediately before its full-screen draw. Moving the camera from upper storage X=60.5 to east X=578.5 produced previous/current faces 1/2 and camera delta (3.12, −1.12, 0). Returning to the original position produced faces 2/1 and the exact opposite delta. The next stationary frames reported zero displacement. Entry and the first frame following shader reload had no previous face. On return to the ordinary Overworld both face uniforms were zero, the client retained its resized 1104×672 viewport and GL reported zero. The matching companion jar SHA-256 is `ee7bf8b424a6012e4deef99871ed3b04f79f880494f5b89a55b2733cd8efdedf`. The shader tree retains the fixture’s user-modified deferred vertex shader. This measures the actual inputs at the strip transition. A moving disocclusion test, reflection history and coarse orbital surfaces remain open.

## Create mechanical bearing in the full pack

Two hidden Auram clients assembled the same Create 6.0.8 mechanical bearing on EAST at (578,73,0), turned a magenta concrete block and moved the UP observer beyond the five-chunk near range. Both servers reported bearing speed 4.8, the assembled entity and the returned block on disassembly. The candidate’s bearing advanced from 4.8° to 120.0°. Neo-Voxy retained a built snapshot mesh after the live contraption stopped tracking at the far camera.

Neo-Voxy revision `93551205` computes live-versus-snapshot distance and the distant model transform from the source and observing faces. Snapshot persistence continues to use storage coordinates. At the far camera, the native control had no magenta marker pixels. The candidate drew four on the upper edge of the machine, x=638–641 at y=355, and removed the snapshot after disassembly. The control still listed its old snapshot at the same post-disassembly sample. The Bliss far capture showed only a few muted pixels at this distance and did not clear the native magenta threshold. This verifies the distant bearing’s native pose and snapshot lifecycle. A larger Bliss target, moving trains and Flywheel instancing still need direct evidence.

Replay directories are `bearing-orbit-control` and `bearing-orbit-folded`. Both returned to an ordinary Overworld with AuramBliss and GL error zero. The tested Neo-Voxy jar SHA-256 is `925d3958ce7f3fcf24e42735fb34909521eae25e1f133eaafc3f7f6988c33202`.

### A burning furnace outside the client chunk cache

In `lod-furnace-far-one`, the server kept east chunk (36,0) loaded. Its furnace at (578,71,0) smelted nine iron ingots. The observer moved to upper storage (52.5,98,−85.5) with two chunks of near draw distance. At each of the dark, lit and lamp-removed captures, the client chunk cache returned null for (36,0) at FULL status with creation disabled. The broader level availability predicate returned true at the same time. The test used Neo-Voxy `93551205`, Core `6349b169` and the temporal Bliss/companion pair from pack revision `0123ba85`.

At the center of the active 1088×612 viewport, packed near depth was 1.0 and packed Voxy opaque/front depths were 0.912175/0.912175 before the lamp edit. Both the direct Voxy depth read and the return to the ordinary Overworld reported GL error zero. The compute texture contained 94 nonzero current-density cells near the real furnace in each capture, with summed bytes of 734, 741 and 746. This establishes a real source and cached foreground at the sampled ray. The lighting effect of editing a lamp in an absent client chunk still needs separate material and RGB measurements.

The full texture read also exposed 94 stale density cells displaced from the source by the camera move. They retained the same summed density of 732 in all three captures. The solver had moved its working bounds while the previously written texture region kept its old values. The readback establishes stale published texels. Whether a particular frame samples them also depends on its active ray bounds.

Core `66e820c3` clears the previously written texture region on a grid move. The solver still reads the prior density from its working buffer. The otherwise identical `lod-furnace-clear-one` run produced nine ingots and 94 current-density cells in each capture. An independent scan of all 260³ cells found them all at X=64–69, Y=58–66, Z=−4–4 with summed density 734, 745 and 746. The old footprint at Z≈−86 was empty in all three captures. The client cache still lacked the furnace chunk and the player returned to the ordinary Overworld with Bliss active. Core jar SHA-256 is `35e910a8dd0cc9250265eb5e3eb2fe620c9ce4191f16cbcffdf559088a978d44`. Both runs logged the same earlier `glTexImage2D` error while Minecraft constructed its main target. The in-world texture and depth readbacks reported GL error zero.

### Cached lamp edits with a burning furnace

In `cached-material-confirm` the player saw the folded room close up with the lamp on, then observed it from (52.5,98,−85.5) while the server removed and replaced the lamp. Each distant capture followed a read of the actual Voxy LPV material texture at cube (65,62,2). It changed from glowstone 196 to air 0 and back to 196 while FULL client chunk (36,0) stayed absent. The standard shader kept the near depth at 1 and the Voxy opaque/front depth near 0.9122. The furnace produced eight ingots. A second run with the block-lit Vapor scattering diagnostic produced eleven.

| Fixed 75×55 room crop at screen (605,335), mean RGB | Lamp on | Removed | Replaced |
|---|---:|---:|---:|
| Production AuramBliss | 48.3, 48.5, 43.4 | 36.8, 41.5, 38.4 | 48.2, 48.6, 42.9 |
| Block-lit scattering diagnostic | 8.2, 7.5, 5.3 | 7.0, 7.0, 4.6 | 9.0, 8.2, 5.5 |

All six density readbacks had zero current-density bytes beyond the wall plane at cube X=70. The viewport remained at 1088×612 inside the 1280×720 output, and both clients returned home with GL error zero in their in-world readbacks. The two runs used Core `66e820c3`, Neo-Voxy `93551205`, Cubism `40ccd5e` and the companion/shader pair from pack revision `0123ba85`. The diagnostic changed the fog output in the disposable shader copy. These runs establish the effect after the edited material reaches the GPU. In the earlier fixed-wait replay, the 16-second read after removal still saw glowstone.

## Dedicated reconnect, death and ordinary respawn

In `settled-multiplayer`, two hidden clients joined a focused Forge 47.4.10 dedicated server using the four artifacts pinned in the development guide. The observer entered Zero through fresh-player onboarding, selected Kitchen Sink, then visited the Nether and the ordinary Overworld. At every stop their client reported no planet descriptor, surface map or planet furnace. The traveler stayed on the planet and saw one furnace source at (578, 71, 0). The client logs recorded AuramBliss, Voxy's multiplayer stream and its Iris terrain pipeline. Vapor used the OpenGL compute backend.

The traveler disconnected on the planet and rejoined before the server stopped. The initial authoritative Vapor packet included the furnace. The server inventory then contained ten iron ingots. After death, the traveler respawned at their ordinary Overworld spawnpoint with an empty source list and no planet layout or surface. The observer remained in their ordinary field session. The server saved and stopped, then a new process opened the same save. The traveler joined at home again with empty sources, ordinary geometry and GL error zero.

These connections used a loopback relay with a one-second delay on the first server reply. Earlier direct and relayed attempts intermittently timed out during Forge login. This run exercises successful game-session transitions. It does not establish login reliability or measure frame/tick performance.

## Full-pack particle engine startup

The `assembled-station-route` instance failed before joining a world. Cubism's required redirect found zero calls to vanilla's frustum visibility method in Forge's particle draw loop. Auram's AsyncParticles 2.4.0-beta.3 replaces that loop and calls its own frustum utility. Both implementations obtain the particle's bounding box at the visibility test. Cubism now transforms that box at its point of use and lets each renderer run its own culling method.

With the same mod set and the pack’s synchronous particle rendering and AABB culling settings, `station-bounds-route` opened the Overworld, entered the planet, switched to native rendering and back to Bliss, and returned home. The final Overworld snapshot recorded GL error zero. This replay verified startup and renderer switching. The first train fixture entered assembly mode but produced no carriage.

## Create station and two-bogey carriage

In `station-bridge-test` a real Create 6.0.8 station on the EAST strip assembled a carriage with two standard small bogeys four blocks apart, a slime-block deck and controls. The station reported two bogeys at offsets 0 and 4 and no assembly exception. A dedicated entity-selector command in the integrated server found a `create:carriage_contraption`. The observer viewed it from the UP strip.

Neo-Voxy reported one train snapshot near the observer with a live carriage and mesh. After the camera moved beyond near range, the snapshot retained its identity and mesh with no live carriage. That state persisted after switching from Bliss to native rendering. On returning, Create disassembled the train, the server found the restored bogey at (587, 83, 0) and Voxy's snapshot count fell to zero. The player returned to the ordinary Overworld. This replay used the focused Create and renderer stack and a stationary train. A cached snapshot alone cannot verify individual bogey draw calls or motion under a schedule.

### Folded water normals before the shader change

The `water-unblended-before` replay holds wave time fixed on the EAST basin and writes the normalized view-space water normal into a tagged color attachment. It reads that attachment before compositing, then delays the EAST near mesh and restores it. The mean at the regular water surface was (−0.0020, −0.9289, 0.3648) across 72 tagged samples. With Voxy owning the water it was (0.0039, −0.9294, 0.3725) across 72 samples. The restored regular surface measured (−0.0034, −0.9305, 0.3595) across 63 samples. Every read reported GL error zero.

An earlier diagnostic used alpha 0.85 to identify water. The regular pass blended its diagnostic RGB by that alpha while the Voxy pass wrote RGB directly. Switching off blending on only the diagnostic attachment removed that measurement bias. The remaining difference in normals is substantially smaller than that first read suggested. The production color and refraction paths require their own comparison.

Auram pack revision `0d4676e9` samples the planet wave field in fixed cube axes. The regular pass and the Voxy pass reconstruct a position, use the surface normal to choose its two tangent axes, and apply the resulting bump to the normal used for reflection. The ordinary shader path retains its existing wave basis. In the matched `water-unblended-after` GPU readback, the difference between mean regular and cached normal vectors decreased from 0.0097 to 0.0022. Comparing cached against restored regular geometry gave 0.0150 before and 0.0027 after. The returned client reported the ordinary Overworld with Bliss active and GL error zero.

In the production `water-color-shared` capture, mean absolute RGB differences in the central 9×9 patch were 5.1, 3.0 and 2.3 intensity levels between regular and cached water. Across 65×65 pixels they were 16.6, 13.5 and 8.8. Two regular captures alone differed by 4.7, 2.3 and 8.6 in the larger patch. Waving water, reflections and other time-dependent shading remain active in that route. This change verifies the wave-normal handoff at the EAST basin. Final water color, refraction and other face orientations remain open.

### Moving carriage viewed across a fold

In `train-driver-counted`, the EAST station assembled one carriage with bogeys at offsets 0 and 4. The UP observer moved beyond entity tracking. A Forge fake player then operated the carriage through Create's control method. The server accepted 32 consecutive forward inputs. Its carriage X moved from 587.5 at the first input to 583.78 at the last. The distant snapshot moved from 587.5 to 581.0 and retained that position in the settled sample. It kept the same ID and mesh, with no live client carriage at all three distant samples.

| Interval ending at sample | Distant body draws | Distant bogey draws |
|---|---:|---:|
| Near, live carriage | 0 | 0 |
| Far, before input | 913 | 1,826 |
| Far, after input | 657 | 1,314 |
| Far, settled | 702 | 1,404 |

The counters cover completed draw calls between samples. The observer returned to the ordinary Overworld with AuramBliss active. This focused-stack route exercised manual controls on straight track. Timetabled travel and crossing a track joint between faces remain unverified.

### Refraction at the near-to-cache water handoff

At fixed noon the foreground pool on EAST appeared in the Voxy translucent depth buffer at 0.6796, ahead of the opaque floor at 0.7350. Before the change, both refraction textures were clear at the center during the cached draw. In `refraction-bliss-after` the active texture reported alpha 1. Its packed tangent components decoded to means of −0.219 and −0.224 and its source alpha to 0.558 over 81 pixels. Restoring near geometry returned the center of the Voxy depth buffers to 1.0. This supplies inputs that Bliss reads for distortion and biome tint. The 65×65 mean absolute near-to-cache RGB difference at noon was 2.59/2.25/2.14 before and 2.58/2.18/2.08 after. Other views still show larger differences.

An ordinary Overworld pool exercised the same handoff. The first candidate capture reached the opaque background before the water had entered cache. Reopening the saved pool in `ordinary-refraction-saved` produced the same settled translucent/opaque depths as the baseline (0.500563/0.558372). Cached ordinary water left the refraction attachment clear. Near water before and after the handoff wrote alpha 1 with decoded source alpha 0.706. All reported texture readbacks had GL error zero. Both planet launches logged the previously observed startup texture-allocation warning.

### Full-pack stationary carriage

`station-pack-counted` assembled a carriage with two bogeys on EAST. During the stationary near window, Voxy reported a live carriage and issued zero distant body or bogey draws. Beyond near range it retained one non-live mesh. In the stationary Bliss window it issued 165 body draws and 330 bogey draws. With the native renderer the counts were 167 and 334. Create then disassembled the train. After settling, the observer had zero snapshots and the distant renderer issued zero draws of either kind. The client returned to the Overworld with Bliss active.

### Water depth on a neighboring face

In the EAST pool, the camera on UP saw through four water blocks along a ray about 10.6 blocks long. The volumetric pass projected that ray onto the observer's Y axis. Its reported vertical thickness at the center pixel was 9.85 blocks for regular terrain, 9.79 for cached terrain and 9.85 after restoring the near mesh. Deriving local up from the reconstructed water surface gave 3.89 blocks at all three samples. The measured ray lengths stayed at 10.60, 10.54 and 10.54. The sun-path estimate changed from 12.05 to 26.10 blocks. The diagnostic encoded these three quantities into the fog attachment and displayed it through the final pass.

The production replay returned to the Overworld on GLA with Bliss active. Its 65×65 near-to-cache RGB difference at noon was 2.42/2.16/2.00. The saved ordinary pool again gave settled Voxy front and floor depths of 0.500563 and 0.558372. The readbacks reported GL error zero. Raw runs are `column-planet-water-refract-column-diagnostic`, `column-planet-water-column-column-diagnostic`, `column-planet-water-column` and `ordinary-column-saved`.

## Wall visibility during a change of face

A hidden GLA client viewed a seven-block-wide magenta wall across the UP/EAST fold. The route alternated the same two camera poses and captured frames 0, 1, 2, 4, 8, 16, 32 and 64 after each storage-strip change. Both the original Bliss run and a control with the final TAA history weight set to zero lost all magenta pixels at frames 1–8 on the inbound leg. In three of four repeated crossings before the fix, the client received forget packets for columns (36, −1) and (36, 0). Embeddium discarded the built wall section and created a new one after the server sent the folded subscription.

The Forge tracker now waits until it knows the player's local and folded subscriptions for the tick before dropping a column left by vanilla movement. In `crossing-repeat-after`, all 64 samples across four round trips retained the same built section. Neither wall column received a forget packet. With production Bliss, inbound frame 1 retained 51,993–52,027 magenta pixels against 52,602–52,613 at frame 64. At most 25 frame-1 pixels lay outside the settled mask. Frame 0 still showed a softer silhouette. The run returned to the ordinary Overworld after a resize and shader reload. A current-frame-only control also retained the wall through frame 64 and received both expected forget packets after moving away into space. These measurements cover the marked wall and fixed camera route. Jar SHA-256 was `b6c98f927ae5bfd47f073d696c63f3b4b4c9d740380980e658275084aea856bc`.

### Re-entry after a full unload

The `reentry-before-62` and `reentry-after-62` clients left the wall's subscription by travelling into SPACE and then returned to the same UP camera pose. Both received forget packets for (36, −1) and (36, 0) in space. The earlier build had the wall ready at the first sample, 12 seconds after returning. With the repaired tracker the 12-second client read was void air and Embeddium had no section. At 32 seconds the client read magenta concrete, the built section contributed 53,527 magenta pixels, and the server confirmed the saved wall. At 62 seconds the same section was still visible. Each client returned to the Overworld after resizing and reloading Bliss. Host workloads overlapped both runs. These two timings establish eventual delivery after a real unload, but leave the cold arrival delay unresolved.

### Volumetric cloud decks from space

The space camera stood 3,000 blocks along the positive cube X axis, outside all three configured cloud decks. Looking up and away at pitch −45°, the old shader still rendered the infinite horizontal Overworld deck. In the central 640×360 pixels, 193,706 pixels had cloud opacity above 8/255. Pack revision `5ac9fbbe` intersects the view ray with the owning face wedges, marches each deck within its segment, and combines the segments front to back. The outward view then had zero pixels above the threshold. Facing back toward the planet at pitch 0°, 61,561 pixels contained cloud.

The diagnostic sampled the cloud march before atmospheric and cave blending, with a constant green attachment marker present in all 230,400 pixels. Mean opacity on the upper planet face changed from 121.1 to 120.9 on the 0–255 scale. The ordinary Overworld controls before entry and after return stayed within 0.2 of their original means. The uninstrumented production run also captured all five views and returned home with AuramBliss active and GL error zero. Replay directories are `cloud-deck-control`, `cloud-deck-folded` and `cloud-deck-production`. The projected shadows and weather fields have separate sampling paths and remain under verification.

### Voxy mesh levels visible in orbit

In `current-mips-full`, the hidden full pack opened a surveyed ocean save. The diagnostic opaque fragment wrote a marker and the mesh's encoded level from bits 8–11 of `interData.w` into the specular attachment. Immediately before each measured frame the probe cleared both alternate attachments. It then counted only freshly drawn tags and matched them against the opaque Voxy depth texture from the same rendering pass. An earlier run without the clear retained old tags after the camera moved.

| Camera | Fresh level-1 pixels | Level-1 pixels with same-frame Voxy depth | Center packed near / opaque / front |
|---|---:|---:|---|
| SPACE at storage (−9999649.5, 253, 350.5) | 231 | 231 | 1 / 0.969836 / 0.969584 |
| SPACE at storage (−9999299.5, 506, 700.5) | 54 | 54 | 1 / 0.985467 / 0.984591 |
| Higher camera, repeated | 56 | 56 | |
| Same position facing empty sky | 0 | 0 | |

The orbital samples contained no opaque level-0 tags. At surface re-entry both the fresh opaque count and the Voxy opaque depth count were zero. Packed depths were separate reads at the active 0.85 viewport scale. The probe used Cubism `f23de23`, Neo-Voxy `93551205` and the production water-column shader with only its opaque Voxy specular output tagged. The client returned to the ordinary Overworld with GL error zero. This measures mesh selection and depth. It leaves the baked-light fallback, cold-cache handoff and translucent mesh levels as separate checks.

### Sun, moon and selected shadow light

At fixed time 6000, an Oculus diagnostic encoded the sun and moon directions in cube coordinates, the selected shadow light, the shadow model-view Z axis and the local solar phase. Before the change the noon sun pointed in six different cube directions as the camera moved between storage strips. After the change all six faces encoded the same sun RGB (75, 232, 75) and opposite moon (180, 23, 180). UP, WEST and NORTH selected sunlight. EAST, DOWN and SOUTH selected moonlight. The encoded shadow axis matched the selected light on all six faces, at NORTH midnight and in space. The ordinary Overworld encoded (128, 232, 201) for the noon sun in both builds and after the player returned. See `celestial-control-linked` and `celestial-after`.

With shaders disabled, the camera aimed at the predicted noon sun on UP, WEST and NORTH. In `native-sun-cloudless` the center pixel was pure white in each aimed view. The central 300×220 rectangle contained 4,624, 4,608 and 4,608 pure-white pixels respectively. Turning 50 degrees in yaw gave blue sky (120, 167, 255) at the center and zero pure-white pixels in that rectangle on every face. Vanilla clouds partially obscured the same shots in `native-sun-facing`.

The uninstrumented shader at Auram revision `5ac9fbbe` rendered all ten captures in `celestial-production` and returned to the Overworld with GL error zero. The focused production and control clients both logged a Forge NightConfig cast exception during server config unload after saving all dimensions. The observations cover the active renderer through the return trip. They do not verify a clean process shutdown, individual terrain shadow silhouettes, or the appearance of stars and moon phases.

### Projected cloud shadows on regular terrain, Voxy and fog

AuramBliss `6bba8bba` traces toward the light from each terrain or fog sample. For each active cloud layer it intersects a cube at that layer's sample height, then evaluates the cloud density on the face it hit. A ray from outside can cross two sides. The deck renderer and its shadow sampler subtract the field's half-cell offset to use the same geometric center.

At world time 6000 and shader clock 1, `cloud-shadow-centered` drew a diagnostic grid with a fog ray toward a fixed cube light and a surface ray toward the selected light. Across a common 790×240 pixel region, moving the camera from UP to NORTH or to space changed either attenuation channel by at most 1/255. The previous shader's mean absolute fog difference was 121.82/255 on NORTH and 74.69/255 in space. For 52,800 samples outside the planet aimed farther away, the candidate gave zero attenuation on all three views. The previous shader attenuated those rays by an average of 42.1/255 from UP and 69.85/255 from space. In the ordinary Overworld both builds gave 49.94/255 on the same outward diagnostic.

The lower portion of the diagnostic sampled the production composite's actual terrain shadow factor. With the EAST near draw withheld, 5,949 corresponding screen pixels switched from near depth to Voxy depth. Mean attenuation was 42.76/255 on near terrain and 42.70/255 on Voxy. Median absolute difference was zero, p95 and p99 were 1/255, and the maximum was 25/255. This measured the shadow on the opaque surface in the water fixture. Direct light on individual Vapor voxels, weather-map continuity and exact edge tangencies remain separate cases.

Both diagnostic clients used a direct teleport home after their scripted camera move interrupted pending entry. The uninstrumented `cloud-shadow-production` replay waited for confirmed planet entry before moving the camera. It completed the near, delayed, restored, NORTH and space views, then returned via `/cubism return` with AuramBliss active and GL error zero. All 953 production shader files match the pinned development shader directory.

### Cold Voxy handoff at an EAST roof

In `cold-server-handoff`, the UP camera looked through the EAST roof toward a second floor. The disposable client started without planet LOD data. The probe held the integrated server's LOD work for 1,873 ticks and disabled client ingest until after the first three observations. The regular roof was magenta. With its near draw withheld, all three center depths cleared to 1. Restoring the near draw brought back the same RGB (205, 93, 193) and packed depth. Withholding only client ingest in the comparison run left the integrated server's cache active. Its roof depth was 0.515400 while the near draw was withheld.

| Stage at the same roof camera | Near | Voxy opaque | Voxy front | Center RGB |
|---|---:|---:|---:|---|
| Cold, near ready | 0.998533 | 1 | 1 | 205, 93, 193 |
| Cold, near withheld | 1 | 1 | 1 | 159, 163, 169 |
| Cold, near restored | 0.998533 | 1 | 1 | 205, 93, 193 |
| Ingest and server work resumed, edited blue roof cached | 1 | 0.515075 | 0.515075 | 81, 87, 194 |
| Open slot, roof column withheld, near yellow floor | 0.999017 | 1 | 1 | 178, 148, 69 |
| Open slot, floor column withheld, cached yellow floor | 1 | 0.669787 | 0.669787 | 176, 146, 69 |
| Repainted floor, near after shader reload | 0.999017 | 1 | 1 | 57, 67, 161 |

At the water camera, cached opaque and front depths were 0.735942 and 0.680693. After draining the basin the first near read still had a far front value of 0.728294. The subsequent cached-only read gave matching opaque and front depths of 0.735580. The final reload capture had no accompanying depth request. The run used Cubism `48bf07f`, AuramBliss `5ac9fbbe`, a five-chunk near distance and 0.85 render scale. It returned to the Overworld with GL error zero. The held work reproduces empty cache ownership on demand; its duration is a fixture setting.

The `cold-0460-roof` replay used the current archive with the same roof and floor fixture, GLA 4.6 Metal, and 0.85 render scale. With server LOD work and client ingest held, the regular roof read 0.998491. Withholding its near draw cleared all three center depths to 1.0. Restoring the draw brought back the same magenta roof.

After resuming LOD work and repainting the roof blue, the cached center read 0.515291 in both LOD channels. Opening the slot showed the yellow floor at regular depth 0.998975 or cached depth 0.669787. After repainting the floor blue, both rear samples showed the new color. The regular floor still showed blue after shader reload. The client returned home with AuramBliss active, zero GL errors, and zero AppKit activations.

#### Cold and mixed terrain on Neo-Voxy 0.4.69

The `selective-0469-cbfabab-cold-roof` replay used Cubism `cbfabab`, Neo-Voxy `a4bed81`, Core `ed27cac`, and AuramBliss `b718bbd` on GLA 4.6 Metal. The test started from an ordinary save copy with no planet or planet LOD files. It paused client ingestion and held Voxy's LOD work for 1,176 integrated server ticks. With the EAST regular mesh held, all three packed center depths cleared to 1 and the 96×96 center region contained no terrain. Restoring the mesh brought back the magenta roof, with the center crop within one RGB value of the initial capture.

After resuming ingestion, the cache supplied the blue roof at the original camera. The controller re-entered the saved planet, rebuilt the solid blue roof, and repeated the opening with a single roof column withheld. The probe inverted each renderer's projection and measured distance along the center ray in blocks.

| View | Regular distance | Voxy distance |
| --- | ---: | ---: |
| Roof from regular chunks | 32.99 | — |
| Roof from Voxy | — | 33.06 |
| Floor through the opening, regular | 48.50 | — |
| Floor through the opening, mixed | 48.44 | — |
| Floor through the opening, Voxy | — | 48.49 |

The mixed depth read counted 2,961 regular and 4,477 Voxy opaque pixels in the 96×96 center region. The center showed the yellow floor and the cached roof remained visible around it. Repainting the floor changed the Voxy image from yellow to blue at the same depth. On restoring the regular mesh and reloading Bliss, the regular floor showed the blue edit at 48.49 blocks. The frame immediately after reload was brighter across the scene.

One cold direct read of the Voxy translucent texture returned out-of-range values away from the center. Bliss's packed read counted zero cached depth samples in (0, 1), and the center stayed clear with the regular roof held. The follow-up traced the raw values to the diagnostic's direct texture read. The client returned home with Bliss active and GL error zero, all 1,009 runtime hashes matched, and macOS recorded zero activations of the test client. The raw logs, `roof-handoff-verification.json`, and the capture sheet are under `selective-0469-cbfabab-cold-roof` in the QA cache. [Depth readback comparison](#gla-depth-texture-readback)

#### Cold and mixed terrain on Neo-Voxy 0.4.71

The hidden `reduced-core379-roof-handoff` client used Cubism `493387c`, Neo-Voxy `735735cd`, Core `9175eb2d` and AuramBliss `5b14cbe2` on GLA 4.6 Metal. The fixture ran without Create and Optics. Cold entry started from an ordinary save. The probe paused client ingest and held server LOD work for 1,190 ticks. With the EAST regular mesh withheld, all three packed center depths read 1 and the center patch contained no terrain. Restoring the mesh brought back the magenta roof with a center color within one display value of the first view.

After ingest resumed, Neo-Voxy drew the blue roof at the same camera. The regular and cached roof distances were both 33.03 blocks. Removing a slot in the roof exposed the yellow floor at 48.47 blocks in regular chunks, 48.49 in the mixed view, and 48.44 in Voxy. The 96×96 mixed patch contained 6,814 regular pixels and 671 Voxy opaque pixels. Repainting the floor blue updated the cached view. The regular view showed the same edit after reloading Bliss. The client returned to the Overworld, reported GL error zero, and exited without taking focus. All 1,009 installed runtime files matched after shutdown.

#### GLA depth texture readback

The `selective-0469-depth-copy` replay used the same archive. The probe initialized the readback buffers with known values, compared depth and stencil immediately after Voxy's opaque-to-translucent copy, and repeated the comparison after Bliss compositing. It read each attachment both through `glGetTextureImage` and from the bound framebuffer with `glReadPixels`.

With the cache held cold, `glGetTextureImage` left every output element untouched for the translucent attachment and reported GL error zero. The first window produced 426,300 untouched elements. Resizing increased the count to 539,429, and reloading Bliss reproduced that count. Framebuffer reads wrote every element. Both attachments had depth 1 throughout and exactly matching packed D24/S8 values at both stages. The earlier diagnostic had allocated its buffer without initializing it, which let it report the previous contents of CPU memory as depth values.

After Voxy drew the roof, both read methods filled their buffers and matched. Both attachments held 13,517 depth pixels and the same stencil. The client returned to the Overworld with Bliss active and GL error zero. The replay checked all 1,009 runtime hashes and exited without a foreground activation.

The corrected probe reads the framebuffer with `glReadPixels`, checks that every depth value is finite and in [0, 1], and restores the previous framebuffer and pixel-pack state. In `selective-0469-depth-copy-water`, the two attachments matched immediately after the copy. After Voxy rendered the basin water, 2,116 depth pixels differed at 870×490 and 2,663 differed at 979×551. Stencil matched throughout. Draining the basin brought both complete depth images back into agreement. Both replays kept the same production jars and shader tree.

#### Water handoff on Neo-Voxy 0.4.72

The reduced `reduced-core382-voxy072-water` client reused the saved EAST basin. It used the Neo-Voxy 0.4.72-beta.1 and AuramCore 1.0.382 jars from Auram `e7152422`. Both jars match their GitHub release checksums. The release tags resolve to `8ec31573` and `ca9393d9`. Cubism `493387c`, AuramBliss `5b14cbe2` and the lighting companion were the same as in the roof replay. Create and Optics were absent. Two assemblies of the candidate overlay matched SHA-256 `fde9ad708d03f374ad429358572d49ec8e731f841485795ceb80eb6345ae107d`.

With the EAST regular mesh withheld, the center packed depths were 0.999170 for the basin and 0.998996 for the water surface. Direct framebuffer reads matched both values. The two depth attachments matched immediately after Voxy's copy. Water rendering then changed 2,116 depth pixels at 1024×576. After resizing to 1152×648, it changed 2,663. Stencil matched at both sizes.

The first sample after draining still showed water. The next sample had the basin floor in both depth channels. After restoring the regular mesh and reloading Bliss, the regular front and opaque depths agreed and the cached channels cleared. The client returned to the Overworld with GL error zero and exited without taking focus. All 1,009 runtime file hashes matched after shutdown.

### Native daylight, twilight and monster spawning

The shader-off client now derives the vanilla daylight curve from solar elevation above the rounded cube surface. The sky, cloud color, light texture and star brightness use that curve. At twilight the sky fan and fog tint follow the sun's local horizontal direction. In the unchanged `native-light-control`, the noon sky patch over UP and EAST had the same RGB (120, 167, 255). In `rounded-light-local` it stayed blue over UP and measured (0.1, 0.1, 0.1) over EAST. The noon light-texture input was 1.0 over UP, WEST and NORTH and 0.2 over the other faces. Star brightness was zero and 0.5 respectively. At midnight the readings reversed on UP and DOWN. The ordinary Overworld daylight values before entry and after return matched.

At time 4000 a WEST camera facing the sun averaged (169.2, 108.2, 89.5) in a 320×100 sky patch. Turning 180 degrees gave (66.4, 90.0, 134.7). At time 8000 the neighboring UP and EAST cameras near the fold produced intermediate light-texture inputs of 0.425 and 0.295. The client restored Bliss and returned GL error zero. These camera readings cover local daylight and directional twilight. The mixed-face replay below measures the texture used by regular and cached terrain at the same camera position.

On a dedicated Forge server the probe invoked the registered natural zombie placement rule 1,024 times per position using the same random seed. Every test pad had raw sky light 15. At noon the unlit EAST, DOWN and SOUTH pads each passed 265 attempts. The other faces passed none. At midnight the result reversed. The ordinary Overworld gave zero at noon and 265 at midnight in both builds. Raising block light to 14 rejected all attempts on all pads. The earlier build gave every planet face the Overworld result. These are spawn eligibility checks, independent of a mob cap or a nearby player. See `monster-light-control`, `monster-light-local` and the rounded build replay.

### Shader-off daylight across visible faces

Both reduced replays used Forge 47.4.10, AuramCore 1.0.386 and the same AuramBliss options on GLA OpenGL 4.6 Metal. The control used the corrected Neo-Voxy 0.4.81 archive. The candidate changed the Cubism and Neo-Voxy jars. The fixed-noon camera saw white concrete on UP and EAST from storage (100.5, 210, 0.5).

The control bound the camera texture for both Embeddium batches and the Voxy draw. A readback of its sky level 15, block level 0 texel returned RGB (251, 251, 251). The candidate bound (251, 251, 251) on UP and (236, 236, 242) on EAST. Voxy used those same rows in one atlas. With regular terrain hidden, the same cached UP crop matched pixel for pixel. The 42-pixel cached EAST crop averaged (122, 125, 126) in the control and (115, 118, 122) in the candidate.

Night vision raised the EAST texture sample to (246, 246, 252) on both renderers. The low-altitude and ordinary Overworld draws used the camera texture and matched the control. The candidate re-enabled Bliss on the planet and restored the ordinary shader-off path on return. These replays cover the altitude blend and the owning face in each renderer. The upstream per-block blend between neighboring face lightmaps and lighting on entities and particles remain outside this change.

### Natural spawns on the owning face

The dedicated Forge replays `planet-spawn-owner-night` and `planet-spawn-owner-candidate` each ran 4,096 seeded natural spawn attempts per site. A stone block on EAST supported the spawn at UP (63, 62, 0) through the folded block read, even though the spawn cell itself belonged to EAST. The archive spawned 33 zombies in that cell. Applying the ownership check before spawn placement brought the count to zero.

Both builds spawned 33 zombies at the ordinary Overworld site. At the enclosed EAST site, both builds spawned 137 zombies with the fixture player on EAST and 137 with the player on UP. The probe counted actual mobs in Minecraft's after-spawn callback and removed each immediately. This exercised natural spawn placement with the sites loaded on a dedicated server. Chunk-generation spawns and the ordinary server tick's spawn scheduling were outside this replay.

### Chunk-generation spawns on the owning face

Three dedicated servers ran the `cc4e9ef` source tree with the saved seed 792056235. Each force-loaded an 8×8 set of columns on each face of a seven-chunk planet, plus an 8×8 set in an ordinary noise dimension. Both dimensions used Plains so their creature lists matched. The verifier checked every planet mob in Forge's chunk-generation spawn event against an independent ownership calculation and compared the event totals by entity type with the stopped save's entity region files.

| Noise generator | UP | EAST | DOWN | WEST | SOUTH | NORTH | Closest cell to the fold |
|---|---:|---:|---:|---:|---:|---:|---:|
| V1, sharp edges | 32 | 37 | 27 | 19 | 34 | 16 | 2 blocks |
| V2, folded noise | 12 | 8 | 14 | 10 | 21 | 9 | 18 blocks |
| V3, rounded seas | 16 | 8 | 14 | 10 | 21 | 9 | 2 blocks |

All 317 planet mobs occupied their owning face at spawn and in the saved entity data. Each ordinary control saved 36 mobs with matching totals by type. The engine used its chunk-generation placement path with live natural spawning disabled. Replay directories are `planet-chunk-spawn-sharp`, `planet-chunk-spawn-survey`, and `planet-chunk-spawn-rounded-sea`.

### Natural spawn scheduling and despawn across a fold

With the only player at (40.5, 82, 0.5) on UP, the EAST chunk at (36, 0) was ticking but vanilla's storage-distance lookup excluded the player from both the scheduler and the local mob cap. The Forge hooks use the player's folded simulation tickets and apply the normal chunk spawn radius in the receiving face. The replay counted the UP player once for the EAST chunk. An EAST player at the same-face control, the distant orbital player, and the ordinary Overworld controls returned their original results.

Over 300 normal dedicated-server ticks, the old build reached zero spawn placement checks on EAST even though the target chunk could tick for 298 of those ticks. The combined fix reached 1,502 placement checks and spawned 41 mobs on EAST. All 41 remained alive and registered in the world at the end of the run. A separate call to Minecraft's despawn check showed that the old distance calculation discarded a nearby EAST zombie with a UP player. The folded distance kept it alive, and the distant planet and ordinary Overworld zombies still despawned.

See `planet-spawn-chunks-ticket-control`, `planet-spawn-despawn-candidate`, `planet-live-spawns-retained-control`, and `planet-live-spawns-retained` in the QA cache.

### Cached furnace and lamp at the selected pack settings

In `selected-material-full` the hidden full-pack client used the selected three-chunk near distance, simulation distance 5, Voxy distance 64, VSync, 120 FPS limit, Oculus shadow distance 0 and LPV size 8. This replay used Cubism `48bf07f` and shader `5ac9fbbe`. GLA reported GL 4.6 Metal on M4 Max and Vapor selected OpenGL compute. The furnace produced five iron ingots. The client reported its source chunk unloaded at each observation.

| Lamp state | Cached LPV material at (65, 62, 2) | Center Voxy opaque and front depth | Nonzero smoke cells | Summed density |
|---|---:|---:|---:|---:|
| Present | 196 | 0.824242 | 4 | 7 |
| Removed | 0 | 0.824273 | 94 | 645 |
| Replaced | 196 | 0.824320 | 98 | 741 |

Near depth was 1 throughout. The furnace and wall materials settled at 194 and 1 respectively. The smoke field kept its 260-cell side and origin (-78, -38, -216). The lamp cell briefly held its previous material while the edit propagated. These observations establish that cached occupancy followed both edits while a live furnace supplied smoke. Measuring the smoke's RGB response requires a separate readback. The client returned to the Overworld with GL error zero and the runner exited successfully.

### Sampling surface light on EAST

AuramBliss `0bbba27a` rotates the normal displacement into the cube field before sampling a surface's FloodFill light. The previous shader added a camera-face vector to a cube-grid position. On UP those axes coincide. On EAST that moved the sample along the wrong axis.

In the diagnostic image the left half encoded the sampling displacement. The blue channel distinguished near opaque (96), cached opaque (191) and near translucent (159). On the EAST platform the corrected shader produced 58,128 near opaque pixels with a positive X displacement. Holding back the near mesh produced 429,994 cached pixels with that displacement. Adding glass produced 140,154 translucent pixels with it. The original shader produced zero positive X samples for those three groups. Both builds produced 183,921 positive Y near samples on UP. For these counts a positive axis encoded above 180 and the perpendicular axis was within two of 128. The EAST solid center happened to be Voxy-owned in the corrected run.

The uninstrumented shader drew all five captures and returned to the ordinary Overworld with GL error zero at the final snapshot. Both comparison clients also logged a GL_INVALID_VALUE texture allocation message. These focused runs used Cubism `0560fea`; loading that jar with Citadel exposed a conflicting redirect in the native sky draw before the full-pack replay could reach a world.

### Native twilight with Citadel installed

The full pack stopped at LevelRenderer transformation with Cubism `0560fea`. Citadel and Cubism both redirected the first getTimeOfDay call in renderSky. Cubism `f64e480` changes the phase passed to the dimension's sunrise-color function and preserves the incoming value in ordinary dimensions.

In `native-citadel-twilight` the focused client loaded Citadel and recorded fourteen native light observations across the ordinary world, planet and return. Both 1280×720 WEST twilight images and the noon EAST image matched the earlier focused run without Citadel in every RGB channel. The ordinary daylight inputs before entry and after return matched. The client re-enabled AuramBliss and returned GL error zero at the final Overworld snapshot.

### Diffuse skylight on an adjacent face

The UP camera looked down at the side of an EAST wall stored at x=590–591. Before AuramBliss `569aced7`, the light calculation treated this wall as upward-facing because it pointed up in the observer's frame. The corrected shader derives up from the owning face at the reconstructed surface position. An upward-facing surface viewed from its own face keeps the previous lighting.

| Center sample | Previous | Corrected |
|---|---:|---:|
| EAST wall, near opaque | 205 | 80 |
| Same wall, cached Voxy opaque | 202 | 79 |
| Same wall replaced with stained glass, near translucent | 213 | 79 |
| EAST top viewed directly from EAST, near opaque | 203 | 203 |
| EAST glass top viewed directly from EAST | 213 | 213 |

Values encode the diffuse skylight multiplier times 255/3. The diagnostic also recorded sky lightmap 255 and separate near, Voxy and glass markers at those pixels. The near and cached opaque observations came from `skylight-pixels-original` and `skylight-pixels-corrected`. The glass observations came from `glass-skylight-original` and `glass-skylight-corrected`. The uninstrumented `folded-skylight-production` run rendered both views and returned to the Overworld with Bliss active and GL error zero.

### Cached lamp lighting a furnace plume beyond near range

The hidden full-pack replay `cached-smoke-rgb` used the selected settings from the cached furnace scene, Cubism `f64e480` and AuramBliss `0bbba27a`. On the planet the diagnostic returned just the production Vapor march's block-lit scattering through the normal display pipeline. The field origin stayed at (-78, -38, -216); the source chunk was unloaded on the client at each readback. Near depth at the image center was 1. Voxy opaque and front depths agreed at 0.82436, 0.82427 and 0.82427.

| Furnace running | Lamp material | Occupied smoke cells | Summed density | Mean displayed smoke RGB |
|---|---:|---:|---:|---|
| Glowstone present | 196 | 95 | 748 | 22.21, 19.95, 12.03 |
| Glowstone removed | 0 | 95 | 748 | 13.36, 13.27, 8.36 |
| Glowstone replaced | 196 | 95 | 741 | 17.72, 16.34, 10.46 |

RGB is the mean of the central 25×25 pixels at 1280×720. The first two measurements had equal total smoke density. Removing the cached lamp reduced all three color channels; replacing it raised all three. The field continued to evolve between observations. The images show the central 64×64 pixels, enlarged threefold, in the same order as the table.

![Voxy-only furnace smoke with the lamp present, removed and replaced](auram-cached-plume.png)

### Rain and thunder above the atmosphere

The native client retained a full storm in space before the change. In `orbital-rain-control` and `orbital-rain-faded` the fixture supplied rain 1 and thunder 0.8 directly to the client at each camera position. The corrected build returned 1 and 0.8 over both face centers and at EAST storage eye height 319.62. At 329.62 the readings fell to 0.5821 and 0.4657. At 340.62 and in space both were zero. The space result was the same with AuramBliss enabled. Re-entry and the ordinary Overworld restored 1 and 0.8. The final Overworld snapshot reported GL error zero.

The fade uses the rounded surface distance in cube coordinates and spans the 20 blocks above the atmosphere. This measures the client weather inputs used by the vanilla renderer. AuramCore's local precipitation window is separately configured by dimension. The fixture did not change its precipitation allowlist.

### Rain draws across adjacent terrain faces

In the focused Forge client, the unmodified precipitation draw at the UP/EAST/SOUTH corner only supplied vertical UP columns. The folded build queried each contributing face’s biome and heightmap, then submitted the columns in camera axes. In `rain-draw-finite`, the native edge draw supplied 273 UP and 168 EAST quads. Both the native and AuramBliss corner draws supplied 169 UP, 88 EAST and 80 SOUTH quads. Each folded quad had a finite, nonzero top-to-bottom vector in the buffer. Mean unit vectors on the three faces were (0.547, 0.631, 0.547), (0.621, 0.557, 0.549) and (0.545, 0.559, 0.624). The return snapshot showed the ordinary Overworld, AuramBliss and GL error zero.

The replay forced client rain. The measurements cover submitted geometry, not the frequency of storms under Auram’s weather rules. Ordinary levels and face interiors use the vanilla billboard path, including its original degenerate camera-center quad.

In `rain-pack-finite`, the full pack with the selected instance settings used GL 4.6 Metal, bound Voxy’s Iris pipeline and returned home with AuramBliss and GL error zero. Native rendering submitted 17 UP and 168 EAST quads at the edge. Native and Bliss each submitted 9 UP, 88 EAST and 80 SOUTH quads at the corner. The server then changed 392 biome entries per face to snowy plains. The next Bliss draw retained that three-face coverage. All measured edge and corner directions were finite. The probe sampled geometry without identifying the bound precipitation texture.

With AsyncParticles 2.4.0-beta.3, the Cubism height redirect skipped AsyncParticles' cached height lookup. AsyncParticles also culled columns in their storage coordinates before the folded passes could transform them. Cubism now reads the height after lookup and disables this culling during folded passes.

The `reduced-rain-hotfix-control` and `reduced-rain-candidate-async` replays used the same terrain, cameras and AsyncParticles settings. Both drew 112 ordinary Overworld quads with shaders disabled. At the edge, UP went from 2 to 273 quads and EAST went from 161 to 168. The native and Bliss corner draws went from 9 to 169 UP quads and kept 88 EAST and 80 SOUTH quads. All candidate edge and corner directions were finite. Both clients returned to the Overworld with GL error zero and exited without taking focus.

The `reduced-rain-candidate-sable-create` replay added Auram's Sable, Veil and Create 6.0.8 jars. It submitted the same 169 UP, 88 EAST and 80 SOUTH quads with Bliss. Exported bytecode showed Sable wrapping AsyncParticles' height lookup and Cubism reading the result afterward. The client returned home with GL error zero and exited without taking focus.

### Three-face furnace, colored light and sealed cell

In `corner-furnace-lit`, a burning furnace on EAST and a verdant froglight on SOUTH illuminated air on all three faces. Five screen strips sampled the production LPV after propagation and encoded each channel as RGB/(1+RGB), displayed on a 0–255 scale. The same block arrangement on flat terrain, translated up 128 blocks, produced exactly the same samples in all five stages.

| Furnace and lamp state | UP | EAST | SOUTH | Sealed air | Distant air |
|---|---|---|---|---|---|
| Idle, lamp absent | 0,0,0 | 0,0,0 | 0,0,0 | 0,0,0 | 0,0,0 |
| Burning | 185,168,4 | 192,175,4 | 120,99,0 | 0,0,0 | 0,0,0 |
| Burning, lamp added | 189,187,39 | 193,181,9 | 168,219,149 | 0,0,0 | 0,0,0 |
| Burning, lamp removed | 187,171,12 | 193,178,9 | 132,116,13 | 0,0,0 | 0,0,0 |
| Burning, chamber opened | 188,172,12 | 194,178,9 | 133,117,11 | 177,159,4 | 0,0,0 |

The server recorded six smelted ingots on flat terrain and nine on the planet. With the lamp present, GPU readback found 88 occupied smoke cells on flat terrain and 67 on the planet. All 67 planet cells lay on EAST, rising away from its surface. The sealed cell had zero density, including after the chamber opened. The opening therefore establishes light transmission only. The final Overworld snapshot reported GL error zero.

### Smoke at the three-face apex

In `corner-apex-scatter`, a real furnace at cube cell (62,62,62) supplied smoke below a sealed air cell at (62,65,62). The verdant froglight occupied (62,62,65) on SOUTH. The flat control used the same arrangement translated up by 128 blocks. Both furnaces produced nine iron ingots. In both dimensions the diagnostic isolated the production Vapor march’s block-lit scattering, then passed it through the normal display pipeline.

| Field readback | Flat control | Folded planet |
|---|---:|---:|
| Idle density sum | 0 | 0 |
| Burning with lamp, current-density sum | 428 | 380 |
| Burning with lamp, occupied cells | 61 | 45 |
| Sealed chamber density byte | 0 | 0 |
| Chamber density after opening the bottom wall | 249 | 249 |

The planet field used a 260³ texture at origin (-76,-64,-78). With the lamp present, UP contained 43 occupied cells totaling 376 density bytes. EAST and SOUTH each contained one cell with density 2. This records a narrow overlap on both neighboring faces. The plume rose predominantly along the source face. Removing the lamp preserved the same cell counts and summed densities on all three faces. The isolated smoke’s mean display RGB in a fixed 500×400 crop changed from (3.95,4.85,2.88) with the lamp to (4.23,4.16,2.38) after removal. Flat control values were (4.09,5.17,3.04) and (4.41,4.29,2.41). The final Overworld frame used AuramBliss and reported GL error zero.

The `apex-raster-input` replay disabled compute LPV transport, initialized raster colored lighting at 256³ and retained OpenGL compute for Vapor. A synchronized read of the Vapor worker’s continuous-source inbox found zero sources at idle, and exactly one at each burning stage, on both worlds. Its rate was 0.14 at (62,191,62) on flat terrain and (62,63,62) on the planet. The raster lighting path reproduced the planet density split of 376/2/2 across UP/EAST/SOUTH, the 0→249 chamber opening and the green-channel response of the plume, 4.76 with the lamp and 4.07 after removal. The final home snapshot recorded GL error zero. The driver issued a one-time warning about an unloadable unsigned 3D sampler on unit 3 during raster propagation at startup. In the subsequent sampler trace below, Voxy had no complete texture until its first upload.

### Baked block light on coarse orbital Voxy terrain

The full-pack `fresh-albedo-full` client ran AuramBliss on GLA 4.6 Metal over the surveyed noise planet. The server confirmed sea lanterns on UP, EAST and SOUTH. A diagnostic put the submitted Voxy mesh mip in the albedo bytes of its packed terrain attachment, preserving the normal, light map and material channels. It cleared both albedo attachments, then read the next draw’s material tags and Voxy depth at the same coordinates. At the first orbital camera, 290 mip-1 pixels had nonempty Voxy depth, alongside 1,600 mip-0 pixels. At the higher camera 68 mip-1 pixels and 388 mip-0 pixels had depth. The center at that camera belonged to mip 1.

A separate composite readout in the same replay compared the production block-light result with the baked torch curve, including exposure, on Voxy-owned coarse terrain outside the LPV. The first orbital capture had 267 matching output pixels, including 102 with light-map red above 8/255 and nonzero block-light output. The higher capture had 46 matches, 20 lit; a repeat had 43 matches, 21 lit. Those three captures had zero mismatch-colored pixels. The counters are from separate frames and stages. The sky control had zero tagged geometry and zero matching output. When the server replaced the lanterns with white concrete, the high camera drew mip 0 only. That frame cannot quantify a coarse-mesh response to lamp removal. The client returned to the ordinary Overworld with AuramBliss and GL error zero.

### Updating baked light in the orbital Voxy cache

In `orbit-mip-edit-3a022b6-fbo`, a hidden reduced-pack client stayed in orbit above UP while the server replaced sea lanterns with white concrete and then put the lanterns back. Cubism was `3a022b6` and Neo-Voxy was `a4bed81`. A read-only SQLite connection decoded the stored block light at UP storage (−14, 96, 4) as each edit reached the Voxy cache.

| Voxy mip | Lit | Removed | Relit | Reopened |
|---|---:|---:|---:|---:|
| 0 | 15 | 0 | 15 | 15 |
| 1 | 14 | 0 | 14 | 14 |
| 2 | 13 | 0 | 13 | 13 |
| 3 | 10 | 0 | 10 | 10 |
| 4 | 6 | 0 | 6 | 6 |

The saved rows advanced revision on both edits. The fresh process read the same revisions as the prior relit stage. Both clients used AuramBliss and Neo-Voxy on GLA 4.6 Metal without foreground activation. The replay also recorded nonempty Voxy framebuffer depth while the camera stayed in orbit. The color readback in that replay yielded no mip tags.

The follow-up `orbit-mip-edit-3a022b6-composite-read` used the same stack, a fixed orbital camera over UP and the 0.85 shader render scale. The probe inserted its mip tag after Oculus preprocessed the opaque shader include, when Neo-Voxy's per-fragment mip data was available. It read the linked draw's attachments and reported the result of Bliss's production block-light function in a separate output. Regular depth stayed at 1 at the center. Packed Voxy opaque and front depth matched there to the recorded precision throughout the edits.

| Lamp state | Voxy mip-2 pixels with depth | Mip-2 pixels with baked block light | Lit Bliss output pixels in the center crop |
|---|---:|---:|---:|
| Present | 7,089 | 1,014 | 1,380 |
| Removed, first sample | 7,081 | 0 | 0 |
| Removed, second sample | 7,085 | 0 | 0 |
| Replaced | 7,082 | 1,014 | 1,380 |
| Fresh client after save and reopen | 7,090 | 1,014 | 1,380 |

At 1,011 fixed framebuffer pixels, the drawn mip stayed at 2 and its baked block light dropped from level 12 or 13 to zero before returning. The 250×250 output crop had 1,334 fixed screen pixels with the same lighting response and mip. All tagged crop pixels were outside the FloodFill volume and matched the baked torch curve, including the exposure term. Both clients exited without foreground activation. The fresh client returned to the ordinary Overworld with AuramBliss active and GL error zero. The replay and comparison scripts in the QA cache are `replay-orbital-composite-0469.py`, `compare-orbital-draws.py` and `compare-orbital-bliss-pixels.py`.

### Picking up items and XP across a fold

In the dedicated Forge replay `touch-control`, a fake player ran the normal player AI step and picked up three nearby emeralds. Five emeralds and an experience orb just across UP/EAST stayed in the world. In `touch-candidate` the same step picked up all eight emeralds and removed the orb. Seven emeralds farther away on EAST stayed in place. The ordinary Overworld gave the same result under both builds: three nearby emeralds collected, with both distant stacks and the orb left in the world. This fixture exercises the server contact query and vanilla pickup callbacks.

Auram's launch log reported an argument-index error in Malum 1.6.7 when its pickup aura mixin applied after Cubism's redirect of `Player.aiStep`. The redirect added the `Level` receiver to the call arguments. Cubism now leaves the level query in place, records the bounds after Malum modifies them, and adds folded hits to the query result. The transformed `Player` class in the selected GLA client showed those calls in order, and the client opened the copied world with Malum loaded.

In `touch-malum-candidate`, a dedicated Forge server exercised the actual `Player.aiStep` with Malum, Lodestone, and Curios. Eleven emeralds beyond ordinary reach stayed in the world before Poseidon's Grasp. With the effect active, the player collected them in the ordinary Overworld and across UP/EAST on the planet. The farther stack stayed in both worlds. The planet's original seam stack and experience orb remained collectible. The `touch-malum-log-65e99fa` and `touch-malum-log-24a2545` replays repeated those checks on the exact archived jars with Malum 1.6.7. Both worlds passed the pickup checks and both servers shut down cleanly.

The hidden clients in `pickup-draw-control` and `pickup-draw-candidate` rendered a controlled pickup at three ages with the player on UP. With the item one physical block away on EAST, the original draw offsets along camera X were 498.3611, 384.4500 and 156.6278 blocks. With the fix, the offsets were 0.9722, 0.7500 and 0.3056. All three XYZ positions matched the same-face item under Bliss and the cross-face item with shaders disabled. Ordinary draws matched before and after planet travel. Both clients returned to the Overworld with AuramBliss and GL error zero. These samples measure the center passed to the item renderer.

### Sword sweeps across UP and EAST

The dedicated Forge replays `sword-sweep-baseline-forced` and `sword-sweep-candidate-forced` ran `Player.attack` with Malum 1.6.7, Lodestone, and Curios. The fixture held both storage strips loaded and verified that the secondary target was visible to its local entity query. The archived Cubism jar left that target at 20 health. With the folded query and reach check, a sweep lowered the secondary target to 19 health in both directions across UP and EAST. An UP attacker hitting a primary target on EAST also swept a secondary target on UP.

The allied target and the target outside Forge's three-block entity reach stayed at 20 health in all three scenes. Both runs produced identical Overworld health and knockback samples.

In the cross-face attacks, the Forge knockback event reported horizontal inputs of approximately (0, −0.707107) for both the sweep and Knockback II. The original direct hit passed (0.707107, −0.707107) from the attacker's face. The separate base damage knockback samples matched the original. The fixture called the server attack method with a Forge fake player and measured damage and events before the next tick.

The `sword-sweep-apothic-baseline` and `sword-sweep-apothic-candidate` replays added Apothic Attributes 1.3.7 and Placebo 8.6.3. Both sets of health and knockback results matched their respective replays. The exported candidate `Player` class included both mods' sweep hooks. The candidate jar SHA-256 was `983a9cfa571754ee88e378dcc2909e6283adebad1a536938342034b4826bf1dc`. All four runs saved the world and stopped.

### Mob weapon knockback across UP and EAST

The dedicated `mob-knockback-control` and `mob-knockback-candidate` replays used a zombie's ordinary melee attack with a Knockback II sword. Both runs loaded Malum and Apothic Attributes. The control applied the attacker's horizontal direction directly to the victim. The candidate turned the extra knockback into the victim's frame. From UP to EAST, Forge received horizontal inputs (0, −0.707107) and the victim's resulting velocity was (0.093149, 0.400000, 1.176984). From EAST to UP, Forge received (0, 0.707107) and the resulting velocity was (−0.131137, 0.400000, −1.151007).

Base knockback and damage matched the control. The ordinary Overworld, same-face, and unenchanted attacks also matched. Cancelling the extra Forge knockback event produced exactly the same final velocity as the unenchanted attack. The probe called the zombie's melee attack directly and sampled the result before the next tick.

The player sweep replays used the same candidate jar, SHA-256 `1bbc47b97e73f361c9e0b4601b02de20e93fee20627dc1c7f430315e2e2c3c85`. The fixture set the test player's Apothic critical chance to zero. Every player health and knockback sample matched the earlier sword sweep jar on the same fixture.

The `mob-melee-targeting-regression` run let vanilla zombie AI choose and attack its targets with the same candidate. The wall kept the EAST villager at 100 health. Opening it dropped health to 73, and closing it stopped further damage. In the reverse attack the UP villager dropped to 79. With two targets visible, the closer villager dropped to 82 and the farther villager stayed at 100. The ordinary Overworld attack also landed.

### Hoglin and zoglin throws across UP and EAST

The dedicated `hoglin-fold-control` replay used Cubism `65e99fa`. Both mobs' shared throw helper resolved the horizontal push from the distance between storage strips. From UP to EAST, the victim's velocity was (0.13743745, 0.47305933, −0.45851175). From EAST to UP it was (−0.13743745, 0.47305933, 0.45851175).

The `hoglin-fold-candidate` replay measured (0.46941314, 0.47305933, −0.09366630) toward EAST and (−0.43557625, 0.47305933, 0.19848276) toward UP. Both vectors matched the corresponding flat controls to eight decimal places. The same-face and ordinary samples matched the control jar. Each replay seeded the world random source before calling the actual Forge throw helper used for adult melee and shield recoil.

The `hoglin-fixed-melee-control` and `hoglin-fixed-melee-candidate` replays spawned the mobs and called each adult's melee entry point with attack damage set to 0.5. Every attack left the victim at 19.5 health. With the fix, both directions matched the flat control's combined base knockback and throw velocity. The ordinary and same-face attacks matched the original build. These runs cover server-side melee and the shared throw helper. They leave natural AI pursuit and live blocking with a shield for separate checks. The tested Cubism jar had SHA-256 `193f05808d97de88a5ce142b33eb1c0cc6349e83aaffab7cd8109e0682ecd521`.

### Ravager roar and shield recoil across UP and EAST

The `ravager-fold-control` replay used Cubism `24a2545`. It ticked a ravager with its saved roar timer one tick from activation. The roar damaged the ordinary and same-face villagers for six health and missed the villagers across UP/EAST. The strong recoil branch of the shield callback gave the across-fold villager about 0.008 blocks per tick of horizontal velocity because it measured the distance between storage strips.

In `ravager-fold-candidate`, the ravager's roar damaged the cross-fold villagers for six health and pushed pillagers without damaging them. Other ravagers and the out-of-range controls took no roar damage or knockback. In the victim's frame, the strong shield recoil measured (0.86767896, 0.2, 1.64859002) toward EAST and (−1.04224240, 0.2, −1.20015792) toward UP. Each vector matched its flat control to eight decimal places. The ordinary and same-face samples matched the previous jar. The replay called the server shield callback with a fixed random seed. Live player blocking and the random stun branch still need separate checks. The tested jar had SHA-256 `cfdd1777c012f446c18f3daf9603911cbd8036267af61ac922b53e7948327d97`.

### Raised shields across UP and EAST

In `folded-shield-control` on Cubism `b9eeff6`, a shielded villager used the ordinary server item-use and damage methods. On both sides of UP/EAST, facing the incoming attack let a six-damage melee hit through. Turning away blocked it. The arrow facing check returned the same reversed result because the shield measured the damage source in storage coordinates.

The `folded-shield-candidate` replay returned the same facing decisions in both directions as the flat controls. Front hits left the villager at 20 health with shield recoil, and rear hits left it at 14. The arrow check matched melee and the sonic boom still bypassed the shield. Ordinary Overworld and same-face results matched the original jar. The replay exercised the real server melee damage path and inspected the same facing check for arrows. It leaves live player shield prediction and shield durability for a separate replay. The tested jar had SHA-256 `57420090186cf47100a76e81fc846bec001ab20cd85c6a62448fbdd357e5fbbc`.

### Player shields and entity interactions across UP and EAST

In `combat-client-6f715dd-named`, a hidden Forge client raised a shield through Minecraft's normal item-use method. The client began using it immediately, and both sides reported a raised shield before the attack. A six-damage front hit cost seven points of shield durability and left the player at full health. The rear hit cost six health and left the shield undamaged. The ordinary Overworld and both directions across UP/EAST produced the same readings on the client and integrated server.

That archive's crosshair selected the ordinary husk and lowered its health to 16.06. The client had both planet targets loaded and aimed at their folded bounds, but the crosshair missed them and both stayed at 20 health. In `combat-client-entity-fix-b`, normal left-clicks selected and damaged both husks to 16.06, matching the ordinary control. The wall still took priority over the entity, and Forge reported the distant target outside the server's permitted reach.

Normal right-clicks sent the same target-relative hit points to Forge on both sides. The recorded offsets were (−0.300000, 0.532853, 0) into the EAST entity and (0.300000, 0.784340, 0) into the UP entity. Both replays entered and left the planet with AuramBliss and Neo-Voxy active on GLA 4.6 Metal. All 1,009 runtime hashes matched after each replay, and the clients exited without a foreground activation. The fix's Cubism jar had SHA-256 `a6ea88110eb73c02e6c62c5852c25eef4543b65e4640c651debdae5c9e9a09c8`. The interaction replay used the integrated server and a reduced mod set. Dedicated-server latency and the full pack's reach modifiers still need a replay.

### Voxy occupancy between terrain uploads

At the first raster transport draw in `transport-bind-sample`, the OpenGL program’s Voxy occupancy sampler on unit 5 had texture ID 0 and width 0. RF and fluid lighting each had a 64-wide texture. The first terrain upload later supplied a 256-wide occupancy texture. The driver emitted its unsigned 3D sampler warning inside the raster propagation draw.

Neo-Voxy `a253b334` supplies a complete one-cell integer texture with zero occupied bounds during that interval. The `transport-published` replay observed texture 96 at width 1, then a 256-wide terrain texture, and repeated the transition on entering the planet and returning home. The final Overworld snapshot reported GL error zero with AuramBliss active. The unsigned 3D warning was absent. The driver still emitted a float 2D sampler warning from an Oculus fullscreen composite draw, also observed with the preceding build. Neo-Voxy’s Forge tests and distributable jar build passed.

### Comparator inventory and frame inputs

On dedicated Forge 47.4.10, a comparator at UP (64, 72, 0) watched a barrel on EAST (576, 73, 0). In `comparator-inventory-control`, inserting 64 emeralds raised the face-center control from 0 to 1, while the edge comparator stayed at 0. In `comparator-inventory-candidate` both rose to 1 after insertion and fell to 0 after removal, without touching the comparator. The log records the barrel contents and the comparator block entity’s output after 80 server ticks.

In `comparator-frame-tick`, both comparators also read 1 through one stone block. Replacing the barrel with a fixed item frame containing an emerald at rotation 4, then updating the comparator’s neighboring block, produced signal 5 on both faces. The center frame faced east and the EAST frame faced local up. The neighbor update exercises the frame lookup. This scene does not measure a player rotating the frame.

### Sticky pistons across UP/EAST

A dedicated server extended a sticky piston east from UP (63, 72, 0) into a diamond block. At the face center the piston pushed and pulled the block. At the fold, the original build left a moving piston at EAST (576, 73, 0) after 80 ticks. In `piston-block-final` both pushes finished with the extended piston, its head, and the diamond in the destination cell. After power removal, both pistons retracted, returned the diamond to its original cell and left the destination empty.

In `piston-stairs-control`, a piston extended into a north-facing stair on the other face and also extended when the payload was a stair with no rotated equivalent. In `piston-stairs-candidate` both pistons stayed retracted. The server confirmed the original stair, diamond and destination in the obstructed case, and the untouched stair and empty destination in the second case. These dedicated replays cover settled block states. They do not measure client animation or moving-block collisions with entities.

### Water and lava across a diagonal

UP (64, 72, 0) and EAST (577, 72, 0) share a side at the same physical altitude. The UP storage frame sees EAST as the cell below. On the original build a source on UP supplied water at block level 1 or lava at block level 2 to EAST. Swapping the source to EAST left UP dry for both fluids. The dedicated `fluid-branch-resume` and `fluid-reverse-resume` servers exercised both directions on the same copied terrain. Each fluid reached the equal-height cell at its ordinary sideways level. With two outlets open, both the local and folded outlet filled. The higher cell stayed dry. The flows drained after source removal. The final jar in the ordinary Overworld replay, `fluid-ordinary-resume`, gave water level 1 and lava level 2 in the next cell. Both drained after source removal.

The `fluid-unload-diagnostic` server saw a retry while the destination chunk was absent, then a tick when the chunk was readable but its entities were still inactive. That build failed to restart the stream. The corrected `fluid-unload-resume` server kept the source on EAST while UP was unloaded. After its force-load ticket returned, both cells were loaded and the receiving cell reached water level 1 without another source edit. It drained after the source was removed. The retry follows the same chunk availability rules as the Forge server’s fluid tick queue.

### Reading fluid across a fold while chunks load

In `rounded-sea-better-caves-auram`, the synchronous chunk profiler recorded waits of 37.6, 8.6, 15.3 and 8.5 seconds in `FlowingFluidMixin.cubism$seamInflow`. The server's full-chunk ticket check could succeed while the chunk's future was still pending. Folded fluid reads and the destination read for a pour now obtain the chunk and use its state in the same operation. The existing tick retry still waits for the two strips to become tickable.

The `fluid-chunk-read-long` dedicated replay measured lava level 2 at both the local and folded outlets. The initial water check found no water at either outlet. The uphill cell stayed dry for both fluids. The unload fixture kept an EAST water source while UP was absent. Restoring the UP ticket brought back water at level 1 without another source edit. Removing the EAST source drained the receiving cell. Both ordinary Overworld fluids flowed at their expected levels and drained after source removal. The dedicated server saved every dimension and exited cleanly.

The `fluid-outlets-warm-candidate` and `fluid-outlets-warm-control` replays started from copies of the same save and cleared the outlets before placing the source. Both the candidate and the `85e148e` control measured water level 1 at both outlets at 20, 80 and 160 server ticks. After source removal, both cells were empty. Both servers saved and exited cleanly. The first cold water observation remains unresolved.

In `rounded-sea-fluid-chunk-view`, a hidden Auram client joined the dedicated server, entered version 3, and verified a source at (0, 62, 0). It returned to its saved Overworld position (55.5, 122, 0.5) with an empty planet layout, map and Vapor source list. Neo-Voxy bound its Iris pipeline on the planet. AuramBliss reported GLA 4.6 Metal and zero GL errors. macOS recorded zero foreground activations. The stopped server's player file confirmed the return position. The replay expired during its final `save-all flush`, so it did not verify a completed terrain save.

Both captures show water or terrain alongside gaps in chunk coverage. The copied region files started with 36 full chunks in the 7×7 window around the center camera and 38 around the fold camera. These are counts from disk. Client receipt and mesh readiness still need a separate trace. The fixture disabled Voxy's background terrain generation and did not read back near or LOD ownership.

The tested Cubism jar SHA-256 is `16ffc37be27ab20f95b45bd6b91d363752344ea2d15731ca95558bbc25ab6ed4`. The shader, lighting companion, Core and Neo-Voxy files came from the `85e148e` development overlay. The logs and captures are in `rounded-sea-fluid-chunk-view` in the development cache.

### Rounded-ocean chunk residency and neighbor delivery

In the first `rounded-sea-residency-8ec5092` attempt, the server logged a 7.2-second full-chunk wait in `NeighborStateMixin.cubism$notifyOwner`. The client diagnostic also crashed because its helper was in the probe's mixin package. The corrected diagnostic ran in `rounded-sea-residency-probe-fixed` and `rounded-sea-residency-neighbor-candidate` against copies of the same server save.

Both runs measured 45 ready meshes among 49 sampled UP columns and 15 among 25 EAST columns. The first center capture showed an unbroken shoreline in both runs. At the later fold sample, the 680×383 active viewport had 101,831 regular opaque depth texels and 5,968 Voxy opaque depth texels on the control. The candidate read 101,942 and 5,953. Both verified the water source, cleared the planet and Vapor state on return, flushed terrain and shut down. The clients used AuramBliss and Neo-Voxy on GLA 4.6 with GL error zero and zero macOS foreground activations. This comparison used saved and incoming terrain with Voxy background generation disabled.

The candidate dispatches folded neighbor notifications through the state in the available owning chunk. Its jar SHA-256 is `7dd9f24fefc2e7e1788e6acdd12f63b6c31217939c68a460735194a8704b2a9d`. In the separate dedicated `folded-neighbor-chunk-control` and `folded-neighbor-chunk-read` replays, observers on the same face and across UP/EAST each transferred one emerald on placement and another on removal. The ordinary Overworld lamp switched on and off in both. The folded repeater became powered in both runs, and the lamp across the fold stayed dark.

### Rounded ocean from a cold Voxy cache

The `rounded-sea-cold-distant-signal` replay used the redstone jar with AuramBliss, Neo-Voxy and GLA 4.6. The copied save contained previously generated regular terrain and started with an empty Voxy cache. The server enabled Voxy background generation and used a 24-chunk radius. At the face center, Embeddium had 15 ready meshes among 49 sampled columns at both samples. The early capture showed terrain gaps. By the later capture, Voxy opaque depth grew from zero to 84,178 texels and most of those gaps had filled. The fold view eventually had 45 ready UP meshes and 15 ready EAST meshes, with 6,155 Voxy opaque depth texels.

In SPACE at storage Y=360, regular opaque depth was empty across the 680×383 active viewport. Voxy opaque coverage grew from 5,965 to 8,208 texels. The later center pixel read regular depth 1.0, Voxy opaque depth 0.9469146 and Voxy front depth 0.9467553. The client returned to its exact Overworld departure with an empty planet and Vapor session. Forge completed the save and stopped. All sampled frames reported GL error zero, and the client exited with zero macOS foreground activations.

### Folded shape updates during fresh terrain generation

The earlier ocean diagnostic used `ClientLevel.hasChunkAt` for its received-column count. In 1.20.1 the underlying client method always reports success. The revised probe queries the actual client cache and reports Embeddium's raw block and light flags separately.

In `rounded-sea-cold-light-control`, all 49 sampled UP columns and all 25 sampled EAST columns had both readiness flags. The light queue was empty at the sampled center and fold views. Applying Embeddium's 3×3 neighborhood rule to the flags reproduced its 45 UP and 15 EAST ready-mesh counts.

The `rounded-sea-fresh-light-control` replay regenerated version 3 terrain on a copy of the same save. At first arrival, 19 of 49 UP columns had both flags and only five had the complete 3×3 neighborhood. The next view caught 13 queued light updates, including three sampled columns with block data and no light flag. The queue drained and the center reached 45 ready meshes. The server separately logged waits of 2.0 and 5.2 seconds when a folded shape update tried to read an unfinished owning chunk. The candidate checks the available owner before queuing that update and reads analog notification targets directly from their available chunks.

In `folded-shape-chunk-parity`, torches placed on UP, across UP/EAST and in the ordinary Overworld all broke when their supports were removed. The same-face and folded comparators read 0 with an empty barrel, 1 with 64 emeralds, and 0 after removal. The dedicated server saved every dimension and exited zero.

The `rounded-sea-fresh-shape-candidate` replay started with 19 of 49 UP columns in the client cache and five meshes ready. At the next center sample it had 24 columns and eight ready meshes, with 143,395 Voxy opaque depth texels. The center later reached 49 columns and 45 ready meshes. At the fold it reached 45 ready UP meshes and 15 EAST meshes. The shape-update wait from the control was absent from the candidate log. A separate 0.5-second wait occurred while checking the landing's collision bounds. The reobfuscated candidate jar SHA-256 is `a2d787dbe0fd56ff4a57b6f7d00160999018054c24b1e137e598a09940f01ac6`.

The later SPACE capture had 9,368 Voxy opaque depth texels and zero regular opaque depth texels. The client cleared the planet layout, orbit map and Vapor sources on return. The stopped save stored the player at the original Overworld coordinates (55.5, 122, 0.5). The client used AuramBliss on GLA 4.6, reported GL error zero and exited without a macOS foreground activation.

### Cold landing and terrain delivery

The `60ee616` entry trace waited 509 ms for a neighboring column during the collision check. Queuing the landing until the surrounding full chunks were available removed that trace in `rounded-sea-ready-travel`. That replay logged a separate 634 ms wait when the connection restored the player's old movement coordinates inside the planet. Queued landings now run at the end of the server tick, after the connection has finished ticking the player. Neither travel wait appeared in `rounded-sea-server-tick-travel`. The trace still recorded 194 ms in a block-neighbor update and 1,794 ms in the fixture's ordinary `/tp` into SPACE.

The first center capture had one of 49 columns in the client cache and neither regular nor Voxy opaque depth. The next depth capture showed 27,883 regular and 42,703 Voxy opaque texels. By the later center sample all 49 columns had arrived and 45 meshes were ready. In SPACE the later capture read 9,454 Voxy opaque depth texels and zero regular opaque texels. The client returned to (55.5, 122, 0.5) in the ordinary Overworld, cleared the planet and Vapor state, and exited with GL error zero and no macOS foreground activation. Forge flushed the save and stopped. A first terrain packet and a drawable near neighborhood are separate milestones on cold entry.

In `cold-travel-anchor-fixed` and `cold-travel-fallback-fixed`, a player cancelled a pending entry and stayed in the Overworld. In survival they rejected an arrival chunk covered in magma and landed on its sole safe stone block at (3.5, 96, 2.5). Both clients dismissed the vanilla End credits with Escape. The intact route returned to EAST (583.5, 93, 4.5) after loading the portal area. Removing the platform beneath the portal queued the cold arrival site and landed at the stone block. Both routes retained the Overworld bed. The player-permission command and the console's `execute as` command each queued a cold return and reached the saved departure (1008.5, 151, 1024.5). A second command confirmed the saved departure had been consumed.

The three replays used the same reobfuscated Cubism jar, SHA-256 `1c4f04999452d44199c9a216fd1ade2d0909170957a45ac1adec9693dfb71a5f`. A second Gradle assembly reproduced the jar byte for byte. The focused Forge instances ran Neo-Voxy and AuramBliss on GLA 4.6. The clients reported zero GL errors and exited without a macOS foreground activation.

### First playable frame on a cold planet

The first-frame probe runs after Oculus finishes rendering and samples frames with the terrain loading screen closed. On `0c18e97`, the cold spectator arrived at (0.5, 63, 8.5) with one of nine local columns in the client cache. Regular and Voxy opaque depth were both empty on frames 1, 4, and 20. The survival control showed the landing on frame 1 with regular depth at the center pixel.

Keeping the loading screen open for surface spectators brought some terrain into the first playable frame, but the center could still be empty. Embeddium 0.3.31 checks its mesh at eye height. In this scene the eye was in section Y=4 and the ground was in section Y=3. Cubism now waits for both relevant sections on a planet landing and uses the ordinary spectator behavior in SPACE and outside the owned terrain.

In `cold-entry-support-spectator`, both sections were compiled when the terrain screen closed. Frame 1 read 259,760 regular opaque texels and regular depth 0.9720570 at the center of the 680×383 active viewport. The survival replay had 196,771 regular and 4,646 Voxy opaque texels on frame 1, with regular depth 0.9720542 at the center. Both players returned to (55.5, 122, 0.5) with the planet layout, map and Vapor sources cleared. The spectator also entered SPACE at storage Y=315 while both local sections were still uncompiled, and returned to the Overworld again. Both Forge clients reported GL error zero and exited without macOS foreground activation.

The tested Cubism jar has SHA-256 `a5183f1afc12707f62a0b8568e406c4037a79e56c509d3176644effe0ac09b73`. A second Gradle assembly reproduced it byte for byte.

### Create Aeronautics and Sable compatibility

Auram `6deaaab0` includes Create Aeronautics 1.3.3 and Sable `2.0.5-port.1`. The full-pack launches exposed overlapping redirects in creative flight and in particle range on both sides of the connection. Sable also replaces the compass angle calculation. Cubism now applies planet lift at the velocity assignment, projects the particle and camera positions before the distance checks, and folds the lodestone target before the compass calculation. Sable can use its own orientation and distance calculations for moving sublevels.

The `full-sable-suite` client opened the current pack on GLA 4.6 with AuramBliss and Neo-Voxy. The server accepted the normal-range EAST particle for the UP observer and rejected the distant source. A held jump key took the creative player from (104.5, 112, 0.5) to approximately (116.11, 125.50, 0.5) on the planet. In the Overworld the same input took the player from (0.5, 154, 0.5) to (0.5, 171.81, 0.5). The server confirmed both end ranges. The client finished the route in the ordinary Overworld with GL error zero and no macOS foreground activation.

The focused `sable-compass-with-create` replay kept Sable, Veil and Create 6.0.8 and exercised Minecraft's lodestone compass property. All 36 planet and 36 Overworld readings matched the independent bearing calculation within `7.75 × 10⁻⁸` turns. The same reobfuscated Cubism jar ran in both fixtures. A second build reproduced SHA-256 `6aaa454069f42e85dda69ed57b4ed903bac2e890b06a575cdd63d2416c49e15a`.

On the fresh rounded planet, the original replay reached Forge's 30-second loading screen timeout with one of nine nearby columns in the client cache and neither local section built. The first playable frame had 38 regular opaque depth texels and a clear center pixel.

### Aeronautics rigid-body crossing control

The dedicated `aeronautics-body-control` server loaded Create Aeronautics 1.3.3 and Sable `2.0.5-port.1` with Rapier. It assembled a 3×3 platform with an Aeronautics envelope and applied the same horizontal velocity in the Overworld and at UP (128.5, 144.5, 0.5). At tick 32 the planet platform was still in UP storage at (158.17, 131.11, 0.5), with its original orientation. Its physical center had already crossed into EAST.

The disposable `aeronautics-body-ready` and `aeronautics-gravity-ready` probes turned the same body after a Sable physics substep. They preserved its identity and moved it to approximately (505.5, 144.8, 0.5) in EAST storage. Its quaternion recorded the quarter-turn about Z and it continued along the rotated velocity. The gravity probe also used Cubism's gravity direction before each substep. Both successful probes kept the destination loaded. In the earlier cold-destination attempt, Sable unloaded the transferred body and the diagnostic read its retired physics handle. The Overworld trajectory matched the control at the sampled precision.

Sable publishes poses and tracks passengers in its own update loop. The transfer needs the destination physics columns before the turn and a consistent frame for the body, its attached entities and the client's interpolation. These first dedicated probes used an airborne body with no riders. The `bf33fbd` overlay contains the control behavior.

Cubism's Sable listeners now prepare the destination columns during approach and transfer the body after a physics substep. `sable-handoff-cold` crossed UP to EAST and `sable-handoff-reverse-ready` crossed EAST to UP without forcing the receiving columns. The return test remained in EAST while the destination loaded, then retained the same body ID on UP with a −90° Z rotation. In `sable-handoff-roof`, a stone roof at EAST Y=150 stopped the transferred body. At tick 16 its center was at Y=148.47 and it was moving down. The same run without the roof reached Y=156.60 by tick 32 and was still moving up. The ordinary Overworld samples matched the control. These server runs used Cubism jar SHA-256 `727bc58b18d1748f9d19813dd26b2c72997adf76e40c80e30242b643af061621`.

The `sable-visible-folded-model` replay used GLA 4.6, AuramBliss and Neo-Voxy. A fixed UP camera captured the same 3×3 Aeronautics platform before and after its stored position moved from X=132.5 to X=505.2. Sable drew one chunked section in each capture, and the platform remained beside the same cloud bank. A separate call through Sable's loaded snapshot interpolator sampled a fold between two pose packets. It returned UP (138.0, 144.5, 0.5) at the midpoint and preserved the physical orientation. The client returned to the Overworld with GL error zero and took no foreground focus. The same jar also loaded a planet on a dedicated server with Sable absent. The tested Cubism SHA-256 was `41c5612152b0d015486a4e2527a0ed4bd7613151e17123ccb852da6ca0745b44`. The replay exercised chunked terrain.

The `sable-seated-eye` replay installed the packaged Cubism `2f378ae` build. A player in a Create seat crossed UP to EAST with the same platform. The server checked Sable's vehicle association and the player's eye position in plot coordinates during motion, on the transition tick, and after the platform stopped. The association held and the eye anchor matched to 0.001 blocks. The client dismounted, returned to the Overworld, and closed with GL error zero and no foreground activation.

The dedicated `sable-docking-linked-aligned` replay used two Aeronautics sublevels joined with Simulated docking connectors. The connectors locked through their normal redstone and physics path. Both bodies crossed from UP to EAST in the same four-tick sample window. They stayed locked for all 40 ticks of the flight and held a separation of 4.66667 blocks at every sample. In `sable-docking-matched-restart`, the server saved with both bodies on EAST and shut down. After restart, both original body IDs were present on EAST and Sable reported the same two-body connection.

In `sable-standing-contacts`, a pig with AI disabled stood on the deck and exercised Sable's contact path with controlled downward movement. Sable tracked it against the same body before and on the UP-to-EAST transfer. Its eye moved 0.11 blocks relative to the deck between the last pre-transfer sample and the transfer sample, then held that position on the stopped craft. This covered a standing entity on the dedicated server.

### Sable single-block lighting and render interpolation

The pinned Optics-era stack drew a lone lectern through Sable’s single-block path and rendered its book through the block-entity path. On the original Cubism jar, one partial frame blended the two storage positions directly. The lectern appeared 115.23 blocks above the UP camera before settling about 2.67 blocks below it. Once settled on EAST, Sable’s single-block wrapper read light at the projected UP cell (136, 143, 0) while the lectern occupied EAST (505, 144, 0).

The fix applies the folded pose interpolation both to network snapshots and to Sable’s per-frame blend. The `sable-lectern-partial` replay sampled the midpoint of the actual crossing tick. The tick’s poses were at storage X=136.660671 and X=505.108276. The midpoint was X=136.796965 in UP, with zero measured position and orientation error at the printed precision. Both the baked lectern and its book used the expected transform in the ordinary Overworld and on both planet faces. The largest position error in the recorded draws was 0.000005 blocks. The EAST light lookup used (505, 144, 0). The client returned home with AuramBliss on GLA 4.6 and GL error zero. The macOS audit recorded zero foreground activations.

### Concurrent dimensions and restart on the Sable archive

The `dedicated-sable-lectern` replay loaded all four jars, AuramBliss and both datapacks from the archive pinned to Cubism `67ad015`. While the traveler was on UP, the client received one Vapor source from the EAST furnace at (578, 71, 0). A second client joined in Auram Zero with no planet layout, orbital map or sources. After origin selection it received only the Overworld furnace at (56, 122, 0). In the Nether it received no sources. The traveler's planet layout, map, Vapor session and source held through those transitions.

The traveler disconnected and rejoined while the observer stayed in the Overworld. The traveler received the same furnace in a new Vapor session and the observer's session held. After the dedicated server saved and restarted, a fresh client reopened the planet with a map and the same furnace. The return command reached the departure at (55.5, 122, 0.5). Death on a subsequent planet visit respawned the player in the ordinary Overworld with only its local furnace.

Sampled views used AuramBliss on GLA 4.6 Metal and reported GL error zero. Neo-Voxy bound its Iris pipeline in the enabled dimensions. Launch logs also show a texture-size probe error and a sampler fallback during first rendering, both present in the preceding `2f378ae` dedicated replay. All four test clients stayed hidden and unfocused. The AppKit audit recorded zero activations.

### Arrival neighborhood in the full pack

The `full-sendable-arrival` replay used the same pack revision, GLA 4.6, AuramBliss and Neo-Voxy. The planet entry ticket now makes all nine landing columns available to Forge's chunk sender before transferring the player. Both the fresh visit and re-entry received nine columns before frame 1. The eye and supporting ground sections were compiled when the screen closed. The first frames read 338,505 and 338,515 regular opaque texels at an active viewport of 1088×612, with regular depth 0.9720355 at the center of each. The last Overworld snapshot had no planet layout, surface map or Vapor sources and reported GL error zero. The client exited with zero macOS foreground activations.

The dedicated `sendable-landing-safety` replay used the same travel jar. It cancelled a pending entry, rejected an all-magma landing in survival, and used the sole safe stone block after it was placed. After removing the original planet portal platform, returning from the End also used that stone block. The Overworld bed and saved departure survived the round trip. The client reported GL error zero and never took foreground focus.

The FTB Chunks map worker logged a missing palette entry during the first full-pack planet visit. The route completed. The tested travel jar SHA-256 was `a56909d6e6656238d3b16772b3820a9c239414e54ae57cf682c7040b40775d12`.

### Refreshing a planet chunk during an asynchronous map read

A replacement chunk packet can reuse the visible block palette when the old and new packets use the same bit width. Minecraft reads the palette entries before the packed block indices. A map worker reading a chunk in that interval can look up an old index in the new palette.

The `planet-palette-control` replay sent two same-width palettes into the live client chunk cache. It paused the second packet between reading its entries and its indices. At that point, reading a block whose old index was outside the new palette produced the same exception as FTB Chunks. With the candidate, the read returned the old block during the packet and air after it finished. The chunk kept its identity in the cache. The client returned to the Overworld with AuramBliss active, GL error zero and no foreground activation.

The same jar ran `full-palette-arrival` with FTB Chunks enabled in Auram `6deaaab0`. Both rounded planet visits reached frame 1 with nine columns, the two landing meshes, and nonempty regular depth at the center pixel. The client returned home without a missing palette exception or macOS foreground activation. The tested jar SHA-256 was `6cda10100815bd79617b8a52451444bcf14d419ad81a5f7c9e8184aac223e2c0`.

### Barrels held open from another face

A Forge fake player opened a normal chest menu backed by a barrel. On the original build, the planet barrel switched to closed when its block entity ran its normal opener recheck, even though the player still had the menu open across UP/EAST. The same-face ordinary barrel stayed open. In `barrel-openers-candidate` both barrels stayed open through the recheck and closed when the viewer dismissed the menu. In `touch-openers` the shared entity search also collected eight emeralds and an XP orb on the planet and three emeralds in the ordinary control. Both runs left the farther stack alone.

### Sculk vibration range and wool occlusion

A powered note block produced frequency 10 at a sculk sensor four blocks away on the same face. In `sculk-control` the sensor across UP/EAST read 0. In `sculk-candidate` it read 10. A wool block between the note and the sensor brought both readings down to 0, and the far sensor stayed at 0 in each setup. The probes read the block entities’ saved last vibration frequency after 80 server ticks.

At a three-face corner, `sculk-three-face` put the source on UP, EAST and SOUTH in turn. Both sensors on the other two faces recorded frequency 10 for each source. The six directed tests exercised the transformed event origins and the ordinary listener distance calculation. In the ordinary Overworld control at Y=180, the local sensor also recorded 10 in open air and 0 behind wool. A sensor placed hundreds of storage blocks away stayed at 0. The earlier ground-level ordinary run recorded frequency 1 from another vibration before the reading.

### Powered rail range across a fold

An eleven-rail east–west line crossed from UP to EAST. Power at its first rail reached only five rails on the previous build. Reversing the supply reached six. The same-face control powered the supply and the next eight rails in either direction. In `powered-rail-candidate`, both directions at the fold matched that nine-rail count and all eleven turned off after power removal. Forge continued the signal search in the receiving face’s frame. Neighbor changes notified the actual rail at its stored position.

In `powered-rail-types`, replacing the first EAST powered rail with an activator rail stopped the signal. The last UP rail was powered while the activator rail and the powered rail beyond it were off. The same-face control gave the same result. These fixtures use aligned tracks and check power independently of minecart travel.

### Support removal and observer pulses

An upright torch on EAST at (576, 73, 0) stood on a stone block stored on UP at (64, 72, 0). Removing the stone broke the same-face control torch, but the EAST torch stayed in place in `torch-before-shape`. Both torches broke in `torch-after-shape`. The server queued the shape update at the torch’s position with the supporting side in the torch’s frame.

In `observer-candidate`, an UP observer detected stone placement and removal on EAST. A dropper sent one emerald, then a second, to its barrel. The same-face observer produced the same counts. This scene also passed on the preceding build. The comparator and piston regression scenes retained their item-frame readings, sticky push/pull behavior and both protected stairs.

### Rail shape at the UP/EAST joint

Placing two ordinary rails and then adding a south branch produced the expected straight and curved shapes at the face center. At the edge, both checks failed in `rail-joins-control` and passed in `rail-joins-candidate`. The same jar powered nine rails from either end, reset after removing the supply and stopped the signal at an activator rail in both fixtures. An empty cart on the powered track reached EAST from UP. In reverse it stopped at EAST storage X=575.754 before reaching the UP checkpoint.

### Minecart travel across connected rails

In the dedicated server trace before the handoff, the eastbound empty cart left the UP track and fell onto EAST. The westbound cart reached X=575.754 and stayed there with westward velocity. With the handoff in `rail-ride-guided`, both carts reached the checkpoint on the receiving face. At the eastbound crossing the last two sampled rail positions were X=64.246 on UP and X=576.125 on EAST, both at Y=73.0625. The next EAST sample was X=576.525. The reverse cart arrived on UP at X=64.875 and continued to X=64.475.

The reobfuscated jar in `rail-rider-final` carried a pig passenger through the UP/EAST joint in each direction. In `rail-rider-rotated` the cart changed between north–south track on EAST and east–west track on SOUTH, again reaching both checkpoints with its passenger aboard. In `rail-rider-uphill` the server confirmed an ascending east rail at the joint, and the passenger reached the elevated EAST checkpoint and the return checkpoint on UP. The same jar passed both straight and curved shape checks in `rail-shapes-final`. These replays measured server travel. First-person motion, rail gravity and Create train routing have separate coverage.

### Create trains on a shared face edge

The test used Create 6.0.8 from Auram, an assembled carriage with two bogeys four blocks apart, and 160 server ticks of forward input at the carriage controls. Before the change the EAST train stopped at X=572.000 and never reached UP. A graph-only prototype joined the track but carried the carriage 30.57 physical blocks in one tick when its wheels occupied different faces. Create was measuring wheel and bogey separation in storage coordinates.

In `create-train-anchors` the same train transferred from EAST storage (566.563, 82.141, 0.5) to UP (73.286, 83, 0.5) and reached X=50. In `create-train-rotated` the train changed from a westward heading on SOUTH to a northward heading on WEST and reached (1920.5, 83, 50). Both runs recorded 160 accepted control ticks. The largest physical displacement between successive carriage samples was 1.133 blocks in each run. Their storage coordinates were transformed into the planet frame before measuring displacement.

At a separate UP/EAST joint, Create previously saved the two track ends as separate graphs at X=65 and X=576. The patched server reopened one connected line. Removing the EAST rail split it into two networks. Restoring the rail rejoined them. A separate same-face line stayed connected throughout. The save snapshots are in `create-track-edit-reopen`. A dedicated server launched without Create also passed its ordinary rail join and curve checks at both the face center and edge. These fixtures cover straight rails used by a single carriage. The two-carriage test below measures coupling separately.

An upgrade from the original disconnected Create graphs exercised stored rail data. On the first prototype, reopening rebuilt the working UP/EAST line but left the old EAST endpoint at X=576 with zero connections. Breaking the EAST rail then saved that endpoint as a third, empty railway. In `create-track-upgrade-clean` the old endpoint disappeared after Create rebuilt its edges. The working line reopened with five nodes, broke into two networks on rail removal and rejoined on replacement. The separate three-node control retained its original nodes at every save.

The hidden `train-joint-render` client used Cubism `61b74c2` with the matched Voxy, Core, companion and AuramBliss files. Beyond entity tracking range, Voxy drew one cached carriage on EAST at X=587.5. The server drove it across the joint and confirmed it on UP. The same snapshot ID and mesh then appeared at UP X=50 with no live client carriage. The moving interval issued 711 carriage body and 1,422 bogey draws. The settled interval issued 1,251 and 2,502. The player returned home with AuramBliss and GL error zero. The endpoint reads and draw totals do not resolve the rendered position of each wheel during the interpolated frame at the joint.

### Distant train replay exposed a spurious track branch

The server saved a three-way junction on a straight EAST/UP line. A carriage sometimes took an eight-block dead end and stopped on EAST at X=573. In the two-stage dedicated replay, the EAST-only line had a node at X=568. Adding the UP rail joined the fold directly to X=576 while leaving the old X=576 → 568 edge attached. Create's forced-node rule also promotes the preceding rail, which depends on the direction its graph builder approaches the fold.

The Forge hook now retains the shared endpoint in Create's graph-node predicate. In `rail-junction-steps` the joined line had seven nodes, exactly two ends, and no branches. A separate two-bogey carriage crossed SOUTH → WEST on rotated track during 160 accepted control ticks. Its largest physical step was 1.133 blocks. Loading an older graph with the extra branch preserved that saved branch. Removing and replacing the EAST rail at (567,82,0) split and rejoined the line and removed the branch. See `rail-junction-upgrade` and `rail-junction-rotated`.

### Two-carriage Create train across SOUTH and WEST

The dedicated Forge fixture used Create 6.0.8, two carriages with two bogeys each, and a six-block coupler spacing. At the SOUTH station in `coupled-trains-folded-assembly`, Create found all four bogeys but assembled no train. Its scan walked past the last SOUTH node at X=2496 and missed the shared node saved at WEST (1920.5, 82, 74). Cubism now resolves the node lookup in the graph's frame while the station keeps scanning in its own frame.

With only that fix, `coupled-trains-shared-station` assembled both carriages. During the first crossing, the spacing calculation measured two anchors in different storage strips. A carriage moved 58.898 physical blocks in one tick and the consist derailed before the return. Cubism now measures that distance in the coupled carriages' actual dimension and puts both anchors in the same face frame.

The `coupled-trains-framed-spacing` server accepted all 190 outbound and 230 return inputs. Both carriages reached WEST and returned to SOUTH. The maximum spacing error was 0.813 blocks outbound and 0.592 on return. The largest physical step was 1.050 and 1.502 blocks, respectively. The ordinary control's first 190 step records matched those from the station-only build exactly. It accepted the same 230 return inputs and reached the same endpoint.

The stopped save retained both two-carriage trains with six-block spacing and `Derailed` set to zero. A separate server without Create opened the planet and saved successfully. These runs used the reobfuscated jar with SHA-256 `0bfeb3c7a285c0ecfa6eba8fef03cdad4a7a2625ed27eb7757995674a4fc6cc4`. The replay covers server assembly and movement on straight track. Bezier junctions still need coverage. [Multi-carriage rendering](#two-carriages-in-neo-voxy-and-optics)

### Dedicated lifecycle with the 61b74c2 distribution

The `dedicated-61b74c2` replay used the artifacts extracted during the existing-planet upgrade. The planet traveler received a surface, layout and one furnace at EAST (578,71,0). The simultaneous observer saw no planet state or sources in Auram Zero, the Overworld or the Nether. The traveler reconnected to a new field session and recovered the furnace. After death, the traveler returned to the Overworld with no planet state. A second dedicated process reopened the save, and a fresh client confirmed the ordinary Overworld session and AuramBliss with GL error zero.

### Biome sampling below the clipped terrain

A dedicated Forge biome source returned one of three biomes from quart X/Y/Z and counted its real lookups. In each control chunk the source ran 1,536 times. The noise planet now samples down to the section boundary at least 16 blocks below the lowest owned cell. Each of its 16 quart columns copies that bottom sample through the discarded part of the wedge.

| Planet chunk X/Z | Lowest sampled block Y | Lookups after change |
|---|---:|---:|
| 0 / −1 | −16 | 1,344 |
| −12 / −1 | 160 | 640 |
| 18 / −1 | 272 | 192 |

All biome cells at and above those floors matched the original source output. Every lower cell matched its column's bottom sample. The three ordinary-world chunks preserved all 4,608 biome values and calls. Replays `biome-floor-direct-base` and `biome-floor-direct-changed` measured lookups at the BIOMES generation stage.

### Distant Create carriage positions through the fold

The hidden client observed an EAST-to-UP train from beyond entity tracking range on AuramBliss, GLA 1.0.1 and OpenGL 4.6 Metal. In both replays the server accepted 140 control ticks and confirmed arrival on UP. The carriage moved from storage X=587.5 to X=50. Its largest step in planet coordinates was 1.133 blocks.

| Replay | Draw-position samples in the empty strip gap (75 < X < 565) | Moving interval, body / bogey draws |
|---|---:|---:|
| `train-junction-baseline`, Voxy `a253b334` | 91 | 715 / 1,430 |
| `train-junction-candidate`, Voxy jar `286f4f66` (SHA-256 prefix) | 0 | 618 / 1,236 |

Within each replay the distant mesh kept its snapshot ID through the crossing. Each client returned to the Overworld with GL error zero. These samples cover position for the integrated server's distant snapshot path. They do not measure body rotation or dedicated-server snapshot delivery.

### Phantoms use the night on each player's face

Forge 47.4.10 supplies a phantom spawner to the Overworld. The custom planet had none in `face-phantom-ready-control`. In `face-phantom-ready-candidate` the planet and Overworld each had one, and the ordinary Nether had zero. Two Forge test players stood under open sky at the UP and DOWN centers. The fixture exercised the registered spawner twelve times per time of day and allowed the Forge spawn event to bypass the players' rest statistics. It counted both event deliveries and phantom entities entering the level.

| Time | UP attempts / phantoms | DOWN attempts / phantoms | Ordinary Overworld attempts at each site |
|---|---|---|---|
| 6000 | 0 / 0 | 12 / 8 | 0 / 0 |
| 18000 | 12 / 10 | 0 / 0 | 12 / 12 |

The Overworld had sky darkness 0 at noon and 11 at midnight on both builds. Each nighttime Overworld site spawned phantoms. The test advanced the spawner's countdown between trials to exercise the face selection independently of the normal insomnia wait.

### Experience orbs pull toward players across an edge

On the dedicated server in `orb-pull-tick-control`, the nearest-player query found a player across UP/EAST in either direction. Both orbs stayed still because their attraction vector used the distance between storage strips. In `orb-pull-fresh-candidate`, the EAST orb moved (−0.018500, −0.013973, 0) in its first tick toward UP, and the UP orb moved (+0.018500, −0.013973, 0) toward EAST. Each matched vanilla's attraction law applied to the rotated player target within 0.00000001 blocks. The same-face pull on both worlds matched the control exactly, and the out-of-range player attracted neither orb.

### Distant Create carriage rotation through SOUTH and WEST

In `train-junction-west-final`, the hidden AuramBliss client rendered Voxy `24bcc048` outside the carriage's entity tracking range. The same distant mesh traveled from SOUTH (2507.5, 83, 0.5) to WEST (1920.5, 83, 50). The server accepted 140 control ticks and confirmed arrival on WEST. During the moving interval Voxy drew the body 566 times and bogeys 1,132 times. The position probe recorded zero samples in the empty strip gap.

The body draw probe expressed 2,727 successive orientations in the same cube frame. Fifteen samples interpolated between poses from different faces, with interpolation factors from 0.040 to 1.145. The shortest quaternion angle between the last SOUTH draw and the first WEST draw was 0.772°. The largest angle between any consecutive measured draws was 5.963°. The orientation probe sampled the body only. A final Overworld read reported AuramBliss on the hidden window and GL error zero.

### Distant bogey anchors on the matched archive

The hidden `matched-grass-create-train` replay used Create 6.0.8 and the cached-grass archive on GLA 4.6 Metal. The carriage body reached WEST, and the moving interval issued 139 body and 278 bogey draws through AuramBliss. The bogey position probe caught 18 samples in the empty storage gap. Neo-Voxy had averaged the individual wheel positions before accounting for their different storage faces.

The `matched-grass-bogey-anchor` replay used Neo-Voxy `3840c88a`. The snapshot reused Create's bogey anchor, which Cubism computes in the leading wheel's frame. The same carriage route issued 139 body and 278 bogey draws through the linked Bliss program, with zero positions in the storage gap. The snapshot kept its identity and mesh from SOUTH (2507.5, 83, 0.5) to WEST (1920.5, 83, 50). The client was beyond entity tracking range. The body pose had five samples interpolating between the two faces. The orientation changed 9.830° between the last SOUTH sample and the first WEST sample in cube coordinates.

After return, the ordinary Overworld had zero planet snapshots and zero distant train draws during the observation window. A second two-bogey carriage then traveled along ordinary track from (24.5, 161, 0.5) to (−11, 161, 0.5). Its distant interval issued 349 body and 698 bogey draws through Bliss. The server accepted all 140 inputs on each route. Both clients shut down without foreground activation and reported GL error zero. The replay used an integrated server. [Neo-Voxy fix](https://github.com/AuramMods/voxy/pull/3)

### Create trains through an Optics portal on dedicated Forge

In `dedicated-portal-train-origin`, an Overworld observer viewed a saved Create 6.0.8 carriage on WEST in `auram:planet`. The reduced Forge 47.4.10 server and client used the matched Neo-Voxy `3840c88a` archive with Optics Portals 0.1.8. The client opened the planet's Voxy portal stream while its main world remained the Overworld. Its Optics draw log included the carriage body and both bogeys.

The server accepted 160 control ticks. The carriage moved 29 blocks along WEST. The three snapshots kept their actor IDs and geometry revisions. Both bogey wheel angles increased from zero to about 4,090° in the received poses, and the Optics draw log recorded those angles. Optics held zero planet actors before the link, three during both measurements and zero four seconds after the observer moved away.

The hidden client captured the stationary train and its closer position after driving. AuramBliss ran on GLA 4.6 Metal. The final Overworld read reported GL error zero, and macOS recorded zero activations of the test client. The server saved, both processes exited, and all 1,017 runtime file hashes matched. The test used a single carriage on straight track on WEST. [Multi-carriage portal replay](#two-carriages-in-neo-voxy-and-optics)

### Two carriages in Neo-Voxy and Optics

In `voxy070-coupled-carriages`, the integrated Forge server assembled two Create 6.0.8 carriages with two bogeys each and six-block coupler spacing. It accepted all 190 outbound controls. The hidden client moved beyond entity tracking range while the train was on SOUTH. Both snapshot IDs survived the turn to WEST. The WEST snapshot put the bodies at (1920.5, 83, 45.91) and (1920.5, 83, 35.91) with neither live entity loaded.

Bliss issued 237 body draws for each distant carriage and 948 bogey draws in the interval through the turn. The position probe recorded no draws with positions in the storage gap. After the player returned to the Overworld, the active Voxy view contained zero planet train snapshots. The final Overworld read reported GL error zero on GLA 4.6 Metal. The 1,010 checked kit and Create files kept their installed hashes.

The dedicated `optics070-coupled-carriages` replay opened that saved train on WEST. Optics Portals 0.1.8 opened a Neo-Voxy stream to the planet for an observer who stayed in the Overworld. It drew both bodies and all four bogeys. All six actors kept their IDs and geometry revisions after the server drove the train 17.625 blocks. The draw log recorded wheel rotation of about 2,486° on each bogey. Optics held zero planet actors before the portal was linked and cleared all six when the observer moved away.

The dedicated server saved and stopped. The hidden client finished in the Overworld with AuramBliss and GL error zero. All 1,017 checked runtime files kept their hashes. Both client launches recorded zero foreground activations. The portal replay drove the train along WEST after the integrated crossing. [Matched archive](AURAM_DEVELOPMENT.md#development-archive-for-coupled-create-trains)

### Watching a train cross the fold through Optics

The `voxy071-coupled-carriages` replay drove the two-carriage train SOUTH to WEST on the Neo-Voxy 0.4.71 and Core 1.0.363 archive. Both bodies kept their snapshot IDs beyond entity tracking range. Bliss submitted 478 body and 956 bogey draws in the crossing interval. The active Overworld view contained zero planet train snapshots after return.

The dedicated `optics071-coupled-fold` control started from that saved train. Its operator drove WEST to SOUTH while an Overworld observer stayed at a WEST-facing portal. The server accepted all 230 controls. The five moving snapshots contained six, three, three, three, and zero actors. A second portal aimed at SOUTH recovered both bodies and all four bogeys with the same IDs.

Cubism supplies dimension-specific storage frames to Optics. In `optics071-coupled-fold-fixed`, both carriages and all four bogeys kept their IDs and geometry revisions in all five moving snapshots. After both carriages settled on SOUTH, the WEST portal kept all six actors. Its draw probe recorded the two bodies near WEST X=1921 at Y=31.5 and Y=41.5, with the rotated bogeys beside them. The render and shadow passes share the same destination-relative pose. Optics cleared the stream after the observer moved away.

The final Overworld read reported AuramBliss and GL error zero. Both dedicated runs stopped cleanly and matched 1,019 runtime file copies. The patch replay replaced the Cubism and Optics jars from the archive. The opt-in planet and the track layout stayed the same.

### Screen-space water reflections across UP/EAST

The client looked over a pool toward a red concrete wall, crossed from UP to EAST and returned twice on GLA 4.6 Metal. Bliss traces each reflected ray against the current depth buffer and samples its color from the previous frame. The old water shader subtracted camera positions in different storage strips. In all four crossing frames it placed every measured reflected hit outside the previous image.

The diagnostic in `water-history-mask` evaluated both projections for the same water fragments. An independent calculation transformed the absolute hit using the saved seven-chunk layout. From UP to EAST, an absolute point (x,y,z) maps to (649−y,8+x,z). The reverse is (y−8,649−x,z). A match required less than a quarter-pixel of UV error and less than 0.01 blocks of view-depth error.

| Crossing frame | Water ray hits | Old projection matched reference | New projection matched reference | New projection accepted history |
|---|---:|---:|---:|---:|
| First UP to EAST | 14,288 | 0 | 14,288 | 14,288 |
| First EAST to UP | 41,884 | 0 | 41,884 | 40,500 |
| Second UP to EAST | 14,046 | 0 | 14,046 | 14,046 |
| Second EAST to UP | 41,626 | 0 | 41,626 | 40,586 |

The production pack revision is `e4e5d4e8`. With the optional LabPBR material and screen-space reflection settings enabled in `water-history-materials`, the linked material pass received camera deltas (4.12, −2.12, 0) and (−4.12, 2.12, 0). The client reloaded Bliss and returned to the Overworld with GL error zero. All 954 shader files loaded by that client match the distribution. The per-fragment results cover regular water. Voxy water in this shader uses sky and direct-light reflections. The LabPBR replay measured the linked pass inputs only. Both focused clients logged a Forge config cast exception while unloading server configs during runner shutdown, after the final Overworld read.

### LabPBR reflection pixels across UP/EAST

The reduced `labpbr-history-336-first` client loaded the arrival-face archive with Neo-Voxy and AuramBliss on the M4 Max's GLA 4.6 Metal renderer. The fixture put a smooth LabPBR iron floor in front of a concrete wall and enabled Bliss's optional specular and screen-space reflection settings. Two disposable shader edits recorded the material channels, ray hits, previous-frame projection and sampled reflection color from the opaque composite pass. The four runtime jars, both datapacks and the rest of the bundled shader tree matched the archive.

The camera teleported between the UP and EAST viewpoints. On the first rendered frame at each destination, every measured iron-floor ray hit matched the independent storage-face transform within 0.25 pixels and 0.01 blocks of view depth. Every hit sampled history. The former storage-position subtraction put all these hits outside the previous image.

| Wall and direction | Ray hits that matched the folded projection | Median sampled RGB after mapping each linear channel with `c / (1 + c)` to bytes |
|---|---:|---:|
| Red, UP to EAST | 6,273 | (201, 82, 112) |
| Red, EAST to UP | 17,754 | (100, 40, 112) |
| Blue, UP to EAST | 6,235 | (85, 100, 204) |
| Blue, EAST to UP | 17,680 | (37, 64, 195) |

Changing the wall changed the reflection color in both directions. The first EAST-to-UP frame with the red wall had a purple tint, and its median red channel exceeded blue two frames later. This was a regular-chunk LabPBR test with Voxy active. The current Voxy shader supplies default roughness and reflectance in place of texture-pack LabPBR values for cached geometry. All readbacks reported GL error zero. The hidden client reloaded Bliss, returned to the Overworld and shut down without taking focus. The QA cache contains `replay-labpbr-336.py`, `verify-labpbr-336.py`, and the framebuffer captures.

### Cached grass diffuse lighting

The previous shader expected a macro that Neo-Voxy defines after Oculus preprocesses AuramBliss. The linked shader consequently wrote zero grass diffuse weight. Neo-Voxy `208c8c30` supplies the mesh mip, unrotated model face and squared horizontal distance in the owning face. AuramBliss `5b14cbe2` reads these inputs and biases the diffuse normal toward the surface's local up. The shadow-bias normal retains the geometric orientation. Dedicated distant blocks declare the same fragment fields and carry no terrain mip.

The `grass-context-candidate` client used the matched release jars, shader and save datapacks with only the QA observer added. On the M4 Max with GLA 4.6 Metal, the observer read the alpha channel of the normal attachment directly from Voxy's opaque framebuffer. The planet readbacks withheld regular chunk draws. The ordinary Overworld fixture included grass inside, across and beyond the 64–80 block fade.

| View | Zero weight | Partial weight | Full weight |
|---|---:|---:|---:|
| UP | 0 | 0 | 55,097 |
| EAST | 0 | 0 | 53,406 |
| EAST after shader reload | 0 | 0 | 53,316 |
| Ordinary Overworld | 2,393 | 245 | 26,467 |

Both dedicated distant block variants linked before planet entry and again after returning to the Overworld. A separate Cubism-free copy with the currently shipped Core, Neo-Voxy and lighting companion loaded the revised shader tree. In `grass-context-legacy-matched`, all 29,176 cached grass samples kept weight zero. Both distant block variants linked and Bliss reloaded with GL error zero. Moving distant Create models still need a replay. The hidden clients exited without foreground activation. [Neo-Voxy change](https://github.com/AuramMods/voxy/pull/2) · [AuramBliss change](https://github.com/AuramMods/Auram/pull/163)

### Integrated server config lifetime on Forge 47.4.10

In the reduced client, returning to the title screen reproduced the config exception after all dimensions saved. The failure began on login. Forge sent `S2CModData` and declared the handshake complete before sending `S2CModList`. The client logged a vanilla connection and loaded in-memory defaults for the Auram, Create, Forge and Voxy server configs. Each still held a `SimpleCommentedConfig` at the title screen. On close, Forge tried to save it as a `CommentedFileConfig`. With the pack's Silent's Gems login payload present, the first login sent the mod list and closed cleanly. The second login in that process skipped the mod list and reproduced the failure.

The client-side Forge hook lets the integrated server dispatch its last login payload before completing negotiation. The sender still waits for acknowledgements and pending negotiation tasks. In `local-handshake-candidate`, the reduced client sent and acknowledged the mod list on both logins. All four configs were file-backed in the Overworld, on the planet and after return. They cleared at the title screen and reopened as file-backed configs. Both shutdowns saved every dimension and completed without the cast exception. The reopened Overworld rendered AuramBliss with GL error zero. This replay exercised local connections. Dedicated-server clients use TCP.

### Survival walking with a delayed connection

The first UP/EAST stone-walkway replay let a survival player fall through the folded floor and change strips three times in one crossing. The collision patch made dedicated queries hit the correct half of a bottom slab on each side of the fold. The client then crossed once, but finished on Y=80, embedded in the walkway. The server now checks the turned body against the destination blocks and uses the entity's normal step height to clear an intersecting floor. In `standing-clearance-mob`, zombies landed at Y=81 in both directions. A third zombie stayed on the source face while a full block obstructed its landing and crossed after the obstacle was removed.

In `walk-standing-delayed`, the hidden GLA 4.6 client held the ordinary forward key for 132 ticks per direction with 90 ms of TCP delay each way after login. The server confirmed both crossings beyond the walkway joint at Y=81. The client changed strips once per direction. Median displacement in cube coordinates was 0.216 blocks per input tick. The largest steps were 1.280 blocks outbound and 0.793 inbound, both on the tick that received the new coordinates. This run verifies continuous walking past the joint with delayed server updates. The client still receives a correction at the seam. The dedicated marker regression also kept all 34 expected arrivals, covering 24 directed edges, eight corner approaches and both orbital transitions.

The client now predicts the walking turn before sending movement in the destination face. It sends the old-face position through normal server movement validation first. The server derives the face and landing again using its own blocks. In the matched camera runs, the server-only build received one vanilla position correction each way during the 132-tick walks. With prediction it received zero. The dedicated server confirmed both landings at Y=81, and a turn request sent away from the seam triggered a normal position correction without moving the player to another face. The player returned to the Overworld with GL error zero.

Across the predicted crossings the camera's forward vector stayed aligned in cube coordinates. Its eye still moved 1.27 and 1.24 blocks between adjacent rendered frames because the eye offset changed with the storage frame. The server-only control measured 1.12 and 1.40 blocks. All 258 measured frames of the predicted route reported GL error zero. The walk tested keyboard movement by an unmounted survival player. Flight, mounted prediction and continuous eye position require further work.

The camera and player rays now place the eye along the gravity field through the center of the body. The eye stops at collision shapes along the move from its vanilla position. In `walking-eye-obstacle`, the stationary and interpolated ray origins matched. The open eye moved from X=73.75 to 74.253. A stone block at X=74 stopped it at X=73.94. The ordinary Overworld and the face-center control both kept their vanilla eye positions.

In `walk-camera-eye-return-predicted`, the camera moved 0.312 blocks on UP→EAST and 0.286 on EAST→UP between the frames that changed faces. The forward vector remained aligned in cube coordinates in both directions. All 258 frames reported GL error zero. Neither walk needed a server position correction, and both reached Y=81 beyond the joint on the server. The server rejected an out-of-seam turn with a normal position correction. The client then returned to the Overworld. This route covers walking in first person.

### Cross-face interaction with the gravity-aligned eye

The `folded-eye-interaction-retry` replay used Cubism `d97e149` with 90 ms of TCP delay each way after login. The survival client opened the EAST barrel from UP and read 17 diamonds. The menu closed after the server moved the player out of reach. The client then mined the EAST slime block and placed cobblestone against the newly exposed side. The server confirmed the removed block, the dropped slime block and the placed cobblestone, with five blocks left in the player's hand. The client returned to the Overworld with AuramBliss and GL error zero. The preceding run timed out during Forge login before reaching the scene.

### Selection and mining cracks across UP/EAST

In `block-feedback-focused-control`, Cubism `4ec76a2` drew the outline of EAST obsidian at (577, 73, 0) from UP. The ray hit its UP alias at (65, 71, 0). The server's stage-five crack update stopped at the join because its range check used the distance between storage strips. The ordinary Overworld control received and drew the stage-five update at (58, 123, 0), then cleared it.

`BlockDestructionAudienceMixin` measures range in the block's frame and sends the original position. `BlockFeedbackViewMixin` stores progress under the owner, uses folded range to choose draws, and rotates the outline and crack model into the camera frame. Cubism positions the terrain decal after the translation call that Sable uses for moving sublevels. In `block-feedback-focused-pose`, the outline, stage-five decal and local mining decal all landed at (3.7028, 0.0305, 0) relative to the UP camera. The outline and stage-five decal used the same quarter-turn in AuramBliss and with shaders disabled. The clear packet removed the draw, and a server update 40 blocks along the edge stayed outside the 32-block range.

In the central 104 × 104 pixels, 874 pixels in the candidate's Bliss frame changed by more than eight levels in at least one color channel after the crack arrived. The same comparison changed 44 pixels in the archived control and 690 in the candidate with shaders disabled. The ordinary control changed 494 pixels on the archived build and 504 on the candidate. The matched screenshots and draw logs are in `block-feedback-comparison.png` and the replay directories. The candidate passed all 34 cases in `block-feedback-final-headless`. The tested jar SHA-256 is `5507a873b4c3349d9dac7e3f74637f0b1c1e458fc2315e8e9581e4d773e152b8`.

The first full-pack replay received the EAST packet and drew the outline. The native framebuffer showed zero changed pixels at the block when the crack arrived. The exported renderer showed that Flerovium 1.2.17 consumes the crack list itself and culls each entry using its storage position. The Forge mixin plugin passes that list to the folded renderer on planet levels. Ordinary levels continue to use Flerovium's optimized draw.

In `block-feedback-full-optimized`, the full Auram pack drew the ordinary crack at (58, 123, 0) through Flerovium. On the planet, the UP outline and both the local and server-sent EAST decals shared the center (3.7028, 0.0305, 0) and the same quarter-turn. The replay checked the clear packet and server range again, with AuramBliss and with shaders disabled. Neo-Voxy bound its Iris and native pipelines, and all sampled GL error codes were zero. The player returned to the Overworld and the client exited with zero AppKit activations. The final jar passed all 34 crossings on the dedicated server and reproduced byte for byte after a clean task rerun. Its SHA-256 is `d3df509bcd50586ab698f102089d50ed566dc5c3f1cd6c92b7091f018bd9fa9e`.

### Water buckets across UP/EAST

In `bucket-owner-control`, Forge's bucket event saw the UP image at (65, 72, 0) with a west-facing hit. The server's general block-write hook could place the water, while the event received the image. The first fix supplied the owning hit in `BucketDestinationMixin`. The shared item ray now supplies that hit before Forge dispatches the event. `BucketDestinationMixin` still resolves the placement cell after vanilla checks permissions using the original side and adjacent cell.

In `bucket-owner-current-pack`, both client and server reported the EAST hit at (576, 73, 0) with its DOWN side. Placement resolved to the UP cell (64, 72, 0). The server placed and picked up the source and returned the filled bucket. The client missed prediction for those two operations. At Z=16, client and server placed and picked up the source at EAST (577, 73, 16). The ordinary Overworld control also passed on both sides. The run used AuramBliss, Neo-Voxy 0.4.59-beta.1, Core 1.0.324 and Create Aeronautics 1.3.4 on GLA 4.6 Metal. The player returned to the Overworld with Neo-Voxy's Iris pipeline active and GL error zero. The client exited with zero AppKit activations. The tested jar SHA-256 is `bdb5266d4123cb517261aad1820817c78737ff3c003873c85d9659a89d0fcc7d`.

The resumed `kit-core-325-current-planet` run reused the same Cubism jar with Core 1.0.325 and Neo-Voxy 0.4.59-beta.1. After reopening the existing planet, the client had the target UP cell loaded. The render and server threads both reported successful placement in that cell. The next interaction predicted pickup on the client, and the server confirmed the cell was air and the player held a filled bucket. The player returned to the Overworld with AuramBliss active and GL error zero.

### Creative and elytra flight across UP/EAST

The local client runs creative and elytra travel in the gravity frame near an edge, then rotates movement back for vanilla collision. Creative ascent uses the same up vector. The server checks an airborne player's turned collision box at the destination. Client and server must use the same movement channel version.

The dedicated `fly-camera-airframe` replay crossed UP/EAST in both directions with creative flight. The client logged zero vanilla position corrections during either input window. The preceding build logged two in total. In `fly-lift-resumed`, 50 ticks of jump input from (104.5, 112, 0.5) moved the player to (116.51, 125.91, 0.5). The dedicated server confirmed the result and the player returned to the Overworld.

In `fly-elytra-independent` the player began each approach after landing. The server confirmed one gliding crossing in each direction. The first frame on the new face moved 0.48 and 0.52 blocks in cube coordinates. The look vector turned less than 0.02° across each change, and all 156 sampled frames reported GL error zero. The earlier attempt teleported between approaches during a glide and never reached the second start pose. These flight runs used the direct dedicated connection with AuramBliss on GLA 4.6 and the candidate jar with SHA-256 `89d3154602be25663b730d97600c782cc29efc1fa3ae1fdbf71be605f0c1e08d`. They cover unmounted flight across the UP/EAST joint.

### Immediate FloodFill edits with Neo-Voxy 0.4.58

Neo-Voxy resolves each incoming block position to the same texture cell as its volume snapshot. On a planet it transforms the owning storage block into cube coordinates. The point upload uses the block state from the client chunk at its storage position.

The full-pack `release-320-458-material` replay used Cubism `a1c3176`, AuramCore `5bd22aa`, Neo-Voxy `bedd99a7` and the shader and companion trees now pinned at Auram `3a8ebf8d`. The hidden 1280×720 client used the pack's selected options on the M4 Max with GLA 4.6. The EAST lamp at (578, 73, 2) mapped to cube cell (65, 62, 2). Its GPU material jumped to 196 while the CPU snapshot still held 0. On removal the GPU returned 0 while the snapshot still held 196. Replacing the lamp returned 196 on the GPU before the snapshot refreshed.

The player then moved past near draw distance. The client no longer held the EAST lamp chunk. The same cell changed from 196 to 0 and back to 196 through cached LOD-0 occupancy. At the center pixel the packed near depth was 1 and Voxy's opaque and front depths agreed at about 0.824. This table describes the combined scene through the normal Bliss composite.

| Cached lamp | Occupied Vapor cells | Summed Vapor density | Mean scene RGB in central 25×25 pixels |
|---|---:|---:|---|
| Installed | 94 | 746 | 91.62, 85.48, 73.22 |
| Removed | 94 | 739 | 74.75, 74.28, 63.59 |
| Replaced | 94 | 746 | 89.71, 83.97, 73.32 |

All texture reads and the return to the ordinary Overworld reported GL error zero. The renderer selected OpenGL compute for Vapor. The brightness measurement includes the terrain behind the plume.

The full-pack `release-321-458-material-retry` run repeated the scene with the exact Core 1.0.321 release overlay. It measured 95 occupied Vapor cells at each distant stage and summed densities of 748, 741 and 745. The matched near and cached material edits completed, and the return to the Overworld reported GL error zero. A preceding launch threw an array bounds exception in a server-start listener before the player joined. The retry enabled JVM exception stack traces and did not reproduce that exception.

### Raster FloodFill with Core 1.0.321

The hidden `release-321-458-raster-corner` client used the four pinned release jars and the matched shader at 1280×720. It forced raster FloodFill transport at 256³. Vapor selected OpenGL compute. The client received one source at the active furnace, at cube cell (62, 63, 62) with rate 0.14. The smoke occupied 43 UP cells and one each on EAST and SOUTH with the lamp on or off. The corresponding summed densities were 376, 2 and 2.

The sealed chamber's density byte stayed at 0 until the lower block was removed, then reached 249. All five field readbacks and the return to the Overworld reported GL error zero. The first fallback attempt reached raster initialization and then failed in the old test probe while the occupancy texture was empty. The completed replay removed that probe and read the actual Vapor texture and source inbox.

### Water depth with Neo-Voxy 0.4.58

The hidden `release-321-458-warm-depth` replay used Core `d5e5315`, Neo-Voxy `bedd99a7`, the shader and companion at Auram `3a8ebf8d`, and the Cubism change that avoids loading empty storage strips. With the regular EAST water mesh available, the packed center pixel had near depth 0.999178. With that mesh withheld, Voxy reported opaque depth 0.735393 and water front depth 0.680035. After draining the pool, the cached opaque and front depths agreed at 0.735211. Reloading Bliss retained those depths. The client returned to the Overworld with GL error zero.

The first roof capture in this replay included a stone tank left by the preceding water fixture. It showed cached terrain but did not isolate the intended roof.

In `release-321-458-clear-roof`, the replay cleared the tank and placed a blue EAST roof in front of a yellow floor. With the EAST near mesh withheld, the center showed the cached blue roof at packed opaque and front depth 0.515508. Opening the slot exposed the yellow floor at near depth 0.998974 or cached depth 0.670084, depending on which column the probe withheld. Replacing the floor stripe with blue changed the center color in both paths. The blue floor remained after shader reload, and the return to the Overworld reported GL error zero.

### Cached lighting and Vapor during resize and reload on Core 1.0.322

The full-pack `release-322-458-material-adapt304` replay used Cubism `068be40`, Core `115a45a`, Neo-Voxy `bedd99a7`, and the companion and AuramBliss from Auram `3a8ebf8d`. It used the pack's three-chunk near distance, Voxy section distance of 64, and Adapt 3.0.4. The M4 Max render thread reported GLA 1.0.1 with OpenGL 4.6.0 Metal and selected OpenGL compute for Vapor.

| View | FloodFill lamp material | Occupied Vapor cells | Summed current density |
|---|---:|---:|---:|
| Cached lamp present | 196 | 94 | 748 |
| Cached lamp removed | 0 | 94 | 741 |
| Cached lamp restored | 196 | 94 | 746 |
| Resized to 1024 × 576 | 196 | 94 | 748 |
| Bliss reloaded while the furnace burned | 196 | 94 | 748 |

The furnace's full chunk was absent from the client at every sample. At 1280 × 720, both Voxy depth targets measured 0.824242 at the center through the lamp edits. The Vapor origin stayed at (−78, −38, −216). The client resized back to 1280 × 720 and returned to the Overworld. All readbacks and dimension snapshots reported GL error zero. This route used a stationary camera for the material reads.

The dedicated `core-322-phantom-pack-replay-ready` control observed twelve vanilla insomnia attempts on the dark face and zero on the lit face at both sampled times. AuramCore denied all attempts and the server spawned no phantoms in the test planet or the Overworld. This covers the vanilla insomnia policy on the two sampled planet faces.

### Furnace smoke during walking and creative flight

The hidden `release-322-motion-compute` replay used the 1.0.322 candidate archive's jars and shader on the restored Adapt 3.0.4 pack. The client held the forward key through the UP/EAST fold in both directions. The integrated server confirmed both survival landings at Y=81 and both creative flight landings above Y=113. A first outbound flight attempt stepped off the walkway after the player landed during setup. The retry teleported the spectator to the starting height and switched to creative while airborne.

The probe sampled the same cube-space box around the furnace plume on both storage faces. It read each of the two density channels from the 260³ Vapor texture. The table gives summed current-channel density at the route start, first frame on the new face, two frames later, and end.

| Route | Start | Cross | Two frames after | End |
|---|---:|---:|---:|---:|
| Walk UP to EAST | 744 | 746 | 747 | 744 |
| Walk EAST to UP | 744 | 744 | 744 | 743 |
| Fly UP to EAST | 747 | 597 | 632 | 829 |
| Fly EAST to UP | 817 | 818 | 819 | 817 |

Each sample held one continuous source and retained the same Vapor session and compute solver. The previous density channel also remained populated, and no read reported a GL error. The origin moved by at most four cells per axis between the first crossing frame and the sample two frames later. After flight, the client moved beyond the furnace's regular chunk range. Voxy opaque and front depth both read 0.824320 at the center. The Vapor texture still held 120 occupied cells, and the return snapshot reported AuramBliss in the Overworld with GL error zero.

The `release-322-motion-raster` replay repeated the route with raster FloodFill at 256³ and OpenGL compute Vapor. It read the propagated light texture at fixed cube cells as the camera changed storage faces. The RGB values stayed at (255, 156, 36) at the lamp (65, 62, 2), (174, 112, 17) across the fold at (62, 65, 2), and (216, 148, 11) beside the plume at (64, 62, 0). These values held before, on the first frame after, and two frames after all four crossings. One Vapor source remained in the same simulation session. The cross-frame densities were 746 and 745 on foot and 523 and 796 in flight. All samples reported zero GL errors.

In `release-322-motion-compute-light`, the standard compute FloodFill transport produced the same RGB values at those three cells. All 16 samples taken at the starts, crossings, two frames after the crossings, and ends of the four routes matched the raster readbacks. The samples reported GL error zero.

### Voxy projection in the Bliss TAA pass

The focused `release-322-voxy-history` replay read `vxProjInv` and `vxProjPrev` from the linked TAA program. The player walked UP→EAST and EAST→UP while the probe withheld regular terrain draws. Before the walk the Voxy framebuffer contained 177,304 depth pixels. On each crossing the program retained the previous face and reported a cube-space camera displacement shorter than 0.104 blocks.

During the walks and the change from 1280 × 720 to 1104 × 672, the maximum element difference between the linked previous projection and the inverse of the preceding frame's `vxProjInv` was 0.00000013. The post-walk camera was looking at the sky during resize and reload, so those samples verify the linked projection and texture dimensions. The client returned to the Overworld with AuramBliss and GL error zero.

The `release-322-voxy-flight-fixture` replay started with the EAST furnace’s full chunk on the client. The camera faced the fixture as the player held backward in creative flight. The furnace chunk left the client on tick 101 at storage Z=−48.04. The player released the key on tick 170 at Z=−85.19 and drifted across the NORTH fold. At the far camera the furnace chunk remained unloaded, the folded lamp material was present and both Voxy depth targets contained 87,055 pixels. The Vapor texture held 264 occupied cells before and after the flight, with summed current density 2,816 and 2,815 respectively.

The far view retained 75,721 Voxy depth pixels after resizing to 1104 × 672 and 75,585 after reloading Bliss. Its linked previous projection differed from the preceding projection by at most 0.0000016 during consecutive samples. The readbacks reported GL error zero.

### Dedicated reconnect and restart on Core 1.0.322

In `dedicated-322-458-reconnect`, a fresh TCP client joined a server running the candidate kit with the pack's 600-second login settings. It resumed on the planet, then disconnected and rejoined. The client created a new Vapor session and received the same single EAST furnace source at (578, 71, 0). Death returned it to the ordinary Overworld without the layout, map, or source. A fresh client after a full server shutdown and restart reproduced the ordinary state. All inspected views used AuramBliss and reported GL error zero.

The two-client `dedicated-322-458-direct` fixture kept the traveler's planet layout, map and furnace source active as the observer moved through Auram Zero, the ordinary Overworld, the Nether and back to the Overworld. The observer recorded no planet layout, map or source in any of those views. The traveler rejoined the planet with a new session and the same source, then died and respawned in the ordinary Overworld. An earlier attempt through the replay's forwarding socket stalled during Forge login. This fixture used a direct TCP connection to Forge.

### Dedicated Voxy streaming in orbit

The `dedicated-7607-selected-before` and `dedicated-7607-selected-after` replays used fresh clients and copies of the same dedicated server with its saved Voxy terrain. The clients used Auram's selected Voxy section distance of 64, AuramBliss and GLA 4.6 on the M4 Max. Each client teleported from the ordinary Overworld to the space strip at (−9999649.5, 253, 350.5), moved four blocks in orbit, then observed the planet from the surface before returning home.

The control client requested 191 distinct Voxy tiles present in the server's original planet cache while in orbit. It received zero of them. The new pair of jars compares the requested section's clipped bounds and the player in the same physical cube frame. All offer, payload and edit-subscription checks use that range. The updated client received 198 distinct tiles from the original cache in the orbital window. Seven of those tiles reached actual draw commands. The surface windows received 710 and 743 previously stored tiles respectively. Both clients opened an Overworld Voxy stream on return and reported GL error zero.

The replays used Neo-Voxy `bedd99a7` for the control and `f5a3f5cf` for the update. The updated Voxy jar SHA-256 was `5e4dfcbb572bed0732ac95eadd6c539522793419afbd0686d5402133f36c6163`. The paired Cubism jar SHA-256 was `3a6fc2a2eaadbc49c9a25644b590b160910e926cb2715c12ca77dd1f7248b073`.

### Cold Voxy generation across planet faces

The dedicated `folded-generation-before` and `folded-generation-after` replays cleared planet region files and Voxy data from copies of the same flat planet. Both used a six-chunk radius and the same configured idle anchor in the space strip, near the projected UP/EAST edge. The control completed ten columns, all in the space strip. With Cubism `63978b9` and Neo-Voxy `5d2942e4`, all 144 completed columns belonged to terrain strips. The resulting Voxy database contained LOD-0 tiles at surface height on both UP and EAST. The two runs stopped after observing their respective ticket targets.

The hidden `cold-folded-orbit` client joined a dedicated server with no planet region files or Voxy cache at launch. The orbital view at Y=352 received 366 distinct server tiles. Four of those tiles reached draw commands. The route then visited the surface and returned to the ordinary Overworld with AuramBliss active and GL error zero on GLA 4.6. The server had a 40-chunk generation radius and the client kept Auram's 64-section Voxy setting. This replay includes regular chunk generation on the planet before the orbital sample.

In `cold-bound-orbit-initialized`, the player joined in the Overworld and visited the cold orbital view at Y=448, beyond the reach of regular terrain tickets. Neo-Voxy issued 236 distinct generation tickets during the orbital visit, all in terrain strips. The client received 230 distinct server tiles and drew zero during the orbital sample. The mesh service rejected 156 distinct tiles with incomplete input coverage. One requested UP LOD-2 tile needed 64 columns and 46 tickets for it had released by descent. The surface visit then recorded 168 first-draw commands, and the Overworld return reported GL error zero. The fixture used one generation job at a time while other clients were running.

The `cold-orbit-depth` replay installed the exact pinned archive and used Auram's four generation jobs with the same 40-chunk server radius. The player returned to Y=448 with fresh planet region and cache directories. Neo-Voxy issued tickets for 1,037 distinct columns while the player stayed in orbit, all inside the six terrain strips. The client received 532 distinct server tiles and drew two of them before descent. Both Voxy depth attachments contained 2,440 pixels at 680 × 382. The center depth was 0.959140 and GL error was zero. The player visited the near surface and returned to the ordinary Overworld with AuramBliss still active. This replay establishes cold orbital draw and depth coverage after generation supplies the required inputs.

The `cold-0460-aero135` replay repeated the cold start with the current archive's Neo-Voxy 0.4.60-beta.1 and a reduced dedicated mod set. The copied planet had no region or Voxy data at startup. From Y=448, the server requested 689 distinct columns, all in terrain strips. The client received 408 distinct tiles and drew two before descent. The first populated opaque depth read contained 2,488 pixels at 680 × 382 and the center pixel was still clear. With the pack's selected clouds, the atmospheric layer obscured most of the orbital view. The surface capture showed regular terrain, and the client returned home with AuramBliss active, zero GL errors, and zero AppKit activations.

### Orbital map and Voxy depth

The `guarded-orbit-handoff` control and `guarded-orbit-sky-fixed` candidate used a copied seven-chunk flat planet, Neo-Voxy `5d2942e4`, and GLA 4.6 Metal. They compared the same camera at Y=328 on UP and in the space strip. Both storage positions are stable at that altitude. Volumetric clouds were disabled in the copies to expose the terrain outline.

In the control, the map still covered the face in SPACE after Voxy wrote 10,018 opaque pixels, including the center at depth 0.940530. Oculus used its line program for the map at Forge's after-sky event. Bliss composited that output over opaque terrain. Cubism now selects Oculus's sky program for the map. AuramBliss `3d1061a8` reads it only in the sky branch, where regular and cached opaque depth both leave the pixel uncovered.

In the candidate's first SPACE view, both packed opaque depths read 1.0 and the coarse silhouette was visible. After Voxy arrived, packed near depth remained 1.0 and packed Voxy depth was 0.940530 at the center. The green terrain masks in UP and SPACE overlapped by 99.39%. The native renderer's masks matched exactly and Bliss reloaded before the Overworld return. The guard verified prohibited AppKit activation for each client PID. The macOS activation monitor recorded neither PID, and the in-game snapshots reported hidden, unfocused windows and GL error zero.

At Y=448 in `cold-0460-roof`, the earlier archive's clouds substantially obscured the surface. Turning off volumetric clouds revealed the terrain in the same view. The center opaque Voxy depth stayed between 0.959139 and 0.959146 across both option changes. The grass crop averaged RGB (176.4, 180.4, 179.3) with clouds and (126.4, 163.7, 116.1) without them. Restoring clouds reproduced the first frame's color within one display level on every channel. The earlier cloud layers spanned both sides of this viewing altitude.

### Planet clouds from low orbit

AuramBliss `8f126a0a` fits the configured cloud decks into a planet-specific band between Y=112 and Y=272. The marcher converts heights for density sampling and keeps ray distances in world blocks. Projected terrain and fog shadows and both water renderers intersect those same cloud shells.

The hidden `orbital-cloud-profile-first` client exercised regular and cached water. The regular water sample had center depth 0.999176. With the near mesh delayed, Voxy's opaque depth was 0.735211 and its water-front depth was 0.679816. The return to the Overworld reported GL error zero, and the client exited with zero AppKit activations.

The `orbit-profile-same-name` replay loaded both shader trees under the `AuramBliss` name so both used the same companion integration. At Y=448, the surface crop had zero green-dominant pixels with the earlier profile and 91% with the new profile. Voxy wrote 12,647 opaque depth pixels and a center depth of 0.959147 in both views. Cloud patches stayed visible around the planet and the outward view was clear. The Overworld's mean absolute display RGB difference was (0.268, 0.256, 0.404) on a 0–255 scale. Repeating the Overworld baseline produced (0.354, 0.345, 0.512). The client returned home with GL error zero and exited with zero AppKit activations.

The `cloud-profile-archive-fields` replay installed all 972 runtime files from the rebuilt archive. The three-face furnace used OpenGL compute Vapor with both compute and raster FloodFill. The current-density sums on UP, EAST, and SOUTH were (376, 2, 2) under both lighting backends. Removing the lamp kept those density sums. The sealed cell read zero with both backends and 249 after the wall opened. The client returned to the Overworld with AuramBliss active, GL error zero, and zero AppKit activations.

### Dedicated lifecycle on Core 1.0.323

The direct two-client replay `dedicated-323-folded-direct` used the Core `1bfbc11` build, Neo-Voxy `f5a3f5cf` and the matched shader and companion. The traveler received one EAST furnace source. The observer kept ordinary state through Auram Zero, the Overworld and the Nether. A reconnect on the planet supplied a new Vapor session with the same one source. Death and a subsequent server restart both returned ordinary layout, map and source state. The checks used AuramBliss on GLA and reported GL error zero.

### FloodFill and Vapor motion on Core 1.0.323

The `release-323-fields-verified` compute replay used Cubism `877d040`, Core `1bfbc11` and Neo-Voxy `f5a3f5cf`. The player walked and flew across UP/EAST in both directions. Each crossing retained one furnace source, the same Vapor session and the same OpenGL compute solver. Both density channels stayed populated. Readbacks just before, on and two frames after the turn agreed at all three FloodFill cells. The RGB samples were (255, 156, 36), (168, 104, 19) and (191, 118, 25). Each server landing passed its position check.

In `release-323-cache-raster`, continuous flight began with the furnace's full chunk resident. The probe confirmed the full chunk was absent at the end of the flight and at the far field readback. The Vapor texture retained 284 occupied cells and a summed density of 2,020. Voxy had 86,970 depth pixels at the far view, 75,617 after resizing, and 75,721 after reloading AuramBliss. The server-directed return reached the ordinary Overworld with GL error zero.

The standalone `release-323-raster-walk` replay used the same four jars. It cleared and rebuilt the walkway in a fresh copy. Both directions crossed with raster FloodFill and OpenGL compute Vapor. The three RGB samples matched the compute replay before, on and after both turns. Each sample held one furnace source and both density channels. The server confirmed both landings, then the client returned to the ordinary Overworld with GL error zero.

### Archived build on the seam and at Voxy range

The focused `guarded-fields-428986b-cleared` fixture installed the four jars, shader tree and datapacks from the pinned archive. It used three near chunks, five simulation chunks, Voxy distance 64 and GLA 4.6 Metal on the M4 Max. The server confirmed both walking and both creative flight landings with compute FloodFill. It confirmed both walking landings again with raster FloodFill. The first replay left the elevated walkway before reaching its landing checkpoint. The rerun cleared the walkway, set the starting position in spectator mode and restored the fixture's 120 FPS cap.

Each of the six crossings kept one furnace source, the same Vapor session and nonzero current and previous Vapor density. Each set of FloodFill samples stayed constant before, on and after the turn. The values are RGB bytes at fixed cube cells. The raster pass followed a resize and shader reload.

| FloodFill | Lamp | Across the fold | Beside the plume |
|---|---|---|---|
| Compute | 255, 156, 36 | 168, 104, 19 | 191, 118, 25 |
| Raster | 255, 156, 36 | 161, 96, 20 | 188, 115, 26 |

At the far UP capture, the furnace's full chunk was absent. The opaque and translucent Voxy targets each had 154,424 filled pixels and center depth `0.824314`. The plume still occupied 114 cells with a summed density of 776. A separate uninterrupted flight moved the furnace out of the client chunk cache. The far sample still contained 115 occupied smoke cells. The Voxy opaque target had 136,596 filled pixels there, 96,765 after resizing to 1104 × 672 and 96,795 after reloading Bliss. All listed readbacks and the final Overworld snapshot reported GL error zero. The client stayed hidden and unfocused and recorded zero macOS foreground activations.

The separate no-GUI `headless-matrix-428986b` server used the same Cubism jar and flat datapack. Marker entities reached every receiving face within 0.01 blocks for all 24 directed edge crossings, all eight corners, orbital exit and re-entry. This measured server positions. The moving client replay above covered UP/EAST.

### Terrain at the storage strip boundary

The `boundary-column-control` and `boundary-column-candidate` replays placed a magenta wall in the UP strip at (0, 319, 307), then observed it from SOUTH. Both clients received block and light data for the wall's column. Embeddium 0.3.31 saw the same neighboring status grid in both runs. The six columns inside the strip had both data flags. The three outside the strip had no data. The archived `428986b` build never created a render section for the wall. The candidate used empty padding and built the section under both native rendering and AuramBliss. The cyan wall one row inward built in both runs.

The replays disabled Voxy draws to isolate the regular terrain mesh. The native candidate capture contained 249,088 magenta pixels under a mask requiring red above 65, red more than 25 above green, and blue more than 20 above green. The control had zero. Bliss showed the same wall in darker purple against the sky. Both clients opened and returned to the ordinary Overworld, where the sampled column had complete data and a compiled section. The final snapshots reported GL error zero, and neither guarded client activated on macOS. The candidate jar SHA-256 was `2bc4ec4d1b6271470722ec95cae733f9b317b5087c43d9c752e3e8a6f22aa4be`.

### Block and light samples across a storage fold

The `mesh-neighbor-control` and `mesh-neighbor-candidate` clients recorded values on the Embeddium mesh worker after it copied the section data. The sample at UP (64, 71, 0) reads the EAST block at (577, 72, 0). The planet fixture entered with AuramBliss, isolated the regular mesh with shaders and Voxy drawing disabled, then restored Bliss before the final edit. Both builds sampled glowstone with block light 15 on the ordinary Overworld control.

| Edit at the EAST owner | Archived `b8be2ad` | Candidate |
|---|---|---|
| Place glowstone | Air, block and sky light 0 | Glowstone, block light 15 and sky light 0 |
| Replace with an X-axis oak log | Air, block and sky light 0 | Y-axis oak log, block and sky light 0 |
| Clear the opening | Stone, block and sky light 0 | Air, block light 11 and sky light 10 |

The cross-face edits queued new mesh builds. The worker used cloned sections captured with that build's ordinary Embeddium snapshots. The neighbor state supplies occlusion and light inputs. The mesher emits each cell only in its owning strip. The final Overworld snapshots reported GL error zero. Both clients exited without macOS foreground activation. The candidate jar SHA-256 was `c91c6f62dcd01af1102fa0cc3328bdbdc10fdb7d6515150619fe3cdd4b482c0f`.

The `folded-mesh-water-candidate` replay enabled the matched Neo-Voxy renderer with AuramBliss. With the EAST mesh withheld in the farther view, the packed center pixel at render scale 0.85 recorded Voxy opaque depth `0.735761` and water-front depth `0.680473`. After draining the tank, both depths measured `0.735761`. After reloading Bliss, regular terrain covered the center and the packed near depth moved to `0.999179`.

The closer `folded-mesh-water-near` view held the camera on UP at (86.5, 98, 0.5) while the same EAST batches were withheld and restored. Packed near depth was `0.998456` before withdrawal, `1.000000` while withheld and `0.998456` again after restoration. The cached opaque depth was `0.503744` while withheld. This view sampled an opaque surface at the center. The farther view supplies the separate cached water-front measurement.

### Fluid rim at a fold

The `fluid-seam-baseline` and `fluid-seam-candidate` replays froze fluid ticks at the test cells and counted outward quads on Embeddium's mesh worker. They isolated the near mesh with shaders and Voxy drawing disabled. UP water at (64, 72, 0) sampled air at its EAST neighbor's owning position, (576, 73, 0). Adding water above the UP source covered the interior side. Clearing that upper cell exposed the rim again.

| Mesh input | Archived `c6ee45c` | Candidate |
|---|---|---|
| Exposed planet water | 1 outward quad | 1 outward quad |
| Covered planet water | 1 outward quad | 0 outward quads |
| Reopened planet water | 1 outward quad | 1 outward quad |
| Covered water with air beside it in the ordinary Overworld | 1 outward quad | 1 outward quad |

UP's alias at (72, 70, 0) sampled EAST at (578, 80, 0). The worker read water there when the cell one section below contained water, then air after that water was cleared. Both edits triggered a new mesh on UP. The archived build read air in both cases. These reads use cloned sections. The fluid simulation and saved blocks are unchanged by the mesh inputs.

The `fluid-rim-handoff-ready` replay kept AuramBliss and Neo-Voxy `5d2942e4` active on GLA 4.6. With the EAST near batches withheld, the cached basin's packed opaque depth was `0.735580` and the water front was `0.680254`. After draining, both read `0.735580`. The replay waited for each depth change before proceeding. The nearer view after restoring the batches and reloading Bliss read regular terrain at `0.998455`. The client returned to the ordinary Overworld with GL error zero.

All clients exited without a macOS foreground activation. The candidate jar SHA-256 was `c3fc541137fbca646c30b3a4936f58b37d067a40199786f0bcbb49c0e1e22728`.

### Fluid padding in Neo-Voxy

The `fluid-cache-baseline` and `fluid-cache-candidate` replays read seam aliases from Neo-Voxy's LOD-0 writer. The archived build kept the submerged alias at UP (65, 72, 0) as air. The candidate wrote water while the source was covered and wrote air after reopening it. An alias beside fluid in a different horizontal section and an alias beside a pair of vertically stacked fluids that crossed a section boundary made the same air-to-water-to-air transition. UP (72, 70, 0) followed the water placed and removed below its EAST owner. An independent read of the reopened database found the canonical source water and air at all four cleared aliases. The existing planet cache file kept the same SHA-256. The candidate wrote the padded voxels and their mips under a new encoding.

The `fluid-cache-mesh` replay also read Voxy's generated quad buffer for that LOD-0 section. The source at UP (64, 72, 0) emitted one eastward water quad while exposed, zero while submerged, and one after the upper cell was removed.

The `fluid-cache-fields` replay reopened that disposable save. AuramBliss at scale 0.85 read a cached opaque depth of `0.735580` and a water front of `0.680254` with the EAST near mesh withheld. Draining the basin made both depths `0.734848`. After restoring the near mesh and reloading Bliss, the closer view read regular terrain at `0.998455`.

In the same replay, the EAST lamp and furnace column was absent from the receiving client's regular chunks. The FloodFill texture at cube cell (65, 62, 2) read materials 196, 0, and 196 as the lamp was installed, removed, and replaced. Vapor's OpenGL compute field contained 96 occupied cells at each stage, with summed densities of 821, 815, and 821. The mean red channel of the central 25×25 pixels, which includes the terrain behind the plume, read 88.32, 66.36, and 88.32. Both routes returned to the ordinary Overworld with GL error zero. macOS recorded zero foreground activations for the replays.

### Directional shade at rounded edges

Embeddium's block mesher reads the current block's shade in the frame of the rounded surface near a fold. The same world slice handles cardinal directions and Forge's normal-based queries. Flat parts of the planet use the regular shade. The worker uses the planet layout captured with the chunk snapshot and clears the current block before running section mesh appenders.

The `rounded-shade-control` and `rounded-shade-candidate` fixtures used GLA 4.6 and measured all four vertex brightness values after Embeddium shaded the quad. The top of white concrete at UP (64, 73, −3) and the west side at EAST (576, 73, 3) both point in the same cube direction. With shaders off, the archived build read `1.000000` and `0.600000`. The candidate read `0.865046` and `0.827085`. The two cell centers sit on opposite sides of the diagonal. Glowstone exercised Embeddium's flat light pipeline and read `0.880697` and `0.803597` on the candidate. Cardinal and normal reads agreed at the test faces. The ordinary Overworld, UP face center, and explicit unshaded reads all returned `1.000000`.

After enabling AuramBliss again, the tested flat and smooth quad brightness values were `1.000000` in both strips. The client drew the planet and returned to the ordinary Overworld with GL error zero. Neither client took foreground focus. The candidate jar SHA-256 was `5993b94fa045d261efabd1d0c32856f7a87edd5ff10c6e325beb6396637c851d`.

### Folded smoke and terrain on Core 1.0.324 and Neo-Voxy 0.4.59

The candidate uses Cubism `2f378ae`, Core `d7b40248`, Neo-Voxy `25229a82` and AuramBliss `3ebf644a` with the shipped Optics Portals 0.1.0 jar. Both clients ran on GLA 4.6 Metal. The compute replay walked and flew across UP/EAST in both directions. The server confirmed all four landings. Each crossing kept one furnace source, one Vapor session and one compute solver, with both density channels populated. Readbacks of the three FloodFill cells stayed at RGB (255, 156, 36), (168, 104, 19) and (191, 118, 25) across the turns.

The first replay stopped when the depth probe looked for an unused field from Neo-Voxy 0.4.58. The follow-up removed that lookup from the disposable probe. The client flew until the furnace column was outside the full client chunk cache. It read 70,175 populated samples in the Voxy opaque depth texture at 1088×612 and 61,016 at 938×571 after resize and shader reload. The direct and packed depth reads reported GL error zero. The Vapor volume still held 1,111 occupied cells after the flight.

The same follow-up switched FloodFill to raster and walked both ways with the same source and density continuity. The three RGB values stayed stable across each turn at (255, 156, 36), (174, 112, 17) and (216, 148, 11). The raster run used the resized 1104×672 viewport and the compute walk used 1280×720. The client returned to the Overworld with AuramBliss active.

The follow-up also opened an Optics aperture from the ordinary Nether into the Overworld. A distant wool marker changed from green to magenta through the aperture and matched the sign of the color change in the direct view. The 89 center depth reads reported 118.50 blocks with GL error zero. The stock replay expects the wall at about 132 blocks in its fixture. This copy had foreground dirt and grass at Z=114, confirmed in its saved region. Both clients closed with zero macOS activations.

The `optics-cache-fluid-fields` replay withheld the EAST near mesh and filled a basin. At scale 0.85 the packed center pixel had opaque depth 0.735942 and water-front depth 0.680693. Draining the basin brought both depths to 0.734848. Bringing the regular mesh back and reloading Bliss moved the center sample to regular depth 0.998455.

At a fixed camera 85.5 blocks away along Z, the EAST furnace column was outside the full client chunk cache. Cached terrain still covered the center at depth 0.824273 while the near depth read 1.0. The cached light input changed from glowstone material 196 to air and back to 196 as the lamp was removed and replaced. The Vapor readback held 214 occupied cells at each stage, with summed density 1,667, 1,667 and 1,663. The GPU readbacks reported GL error zero.

### Cached water and furnace smoke on Core 1.0.325

The focused `core-325-cache-fluid-fields` replay installed Cubism `806f673`, Core `f1d56c14`, Neo-Voxy `25229a82`, the lighting companion and AuramBliss from the rebuilt archive. GLA reported OpenGL 4.6 Metal, Vapor used the compute backend, and Neo-Voxy bound the Iris terrain pipeline. With the EAST near mesh withheld, the 0.85-scale center pixel read Voxy water-front depth 0.679816 and opaque depth 0.735211. Draining the basin brought both values to 0.735393. Restoring the near mesh and reloading Bliss moved the sampled foreground to regular depth 0.998455.

The client then sampled a working EAST furnace from 85.5 blocks away along Z. The full furnace chunk was absent from the client cache at all three samples. The cached lamp cell at (65, 62, 2) read materials 196, 0 and 196 across removal and replacement. Voxy's direct opaque framebuffer held 52,805 to 52,909 populated samples at 1088×612. Vapor kept 93 occupied cells in the same 260³ volume, with density sums of 819, 813 and 819. The sampled GL error codes were zero. The player returned to the Overworld and the client exited with zero AppKit activations.

### Concurrent levels and dedicated restart on Core 1.0.325

In `dedicated-core-325-frozen`, two hidden GLA clients used the exact Core 1.0.325 archive with a focused mod set and Optics Portals 0.1.0. The traveler retained its `auram:planet` layout, orbital surface and EAST furnace source while the observer visited Auram Zero, the ordinary Overworld and the Nether. The observer saw its own Overworld furnace source at (56, 122, 0). Reconnecting the traveler restored the planet and its furnace under a new Vapor session while the observer's session stayed in place.

The server saved, restarted and reopened the traveler on the planet. `/cubism return` put the player at the saved Overworld position (55.5, 122, 0.5). After going back to the planet and dying in survival, the player respawned in the Overworld with the ordinary furnace source and with the planet layout and orbital surface cleared. All four client launches exited with zero AppKit activations. The snapshots reported GL error zero.

### Cached clear glass and Optics on Neo-Voxy 0.4.60

The focused `core-325-0460-optics-011` replay used GLA 4.6 Metal, Neo-Voxy `2e464fb5` and Optics Portals 0.1.1 with the shader tree at Auram `4d88c046`. With `FORCE_TRANSLUCENT_GLASS` enabled and the EAST near mesh delayed, the packed center pixel read clear-glass front depth 0.694845 and opaque depth 0.735580. Removing the glass moved both depths to 0.735030. Restoring the near mesh moved the foreground to regular depth 0.998455. The earlier water steps also passed at the same view.

The EAST furnace column was absent from the full client chunk cache at all three distant samples. The cached lamp material changed from 196 to 0 and back to 196. Vapor retained 93 occupied cells at the same origin, with density sums of 819, 813 and 819. The sampled GL error codes were zero. The player returned to the Overworld and opened an Optics aperture to another location in that same dimension. Replacing lime wool with magenta wool 128 blocks beyond the exit changed the mean RGB in the aperture's marker crop from (97.6, 134.2, 111.7) to (121.1, 110.5, 143.0). The neighboring white panel stayed within one display level per channel. The client exited with zero AppKit activations.

Neo-Voxy `1836f55b` packages the same 895 jar entries in the same order. The only content difference from the replay jar is the sort order of the generated Forge access rules. The final slim jar SHA-256 is `8d8a2d9cba6138b82c0748e10bcae23235aff2546eb48d41431f34569459b575`.

The `core-325-0460-portal-direct-by-id` replay loaded that final jar and reopened the same scene. Optics confirmed removal of the linked opening before the direct capture. The marker crop read mean RGB (121.4, 110.5, 143.0) through the aperture and (175.1, 82.7, 164.9) in the direct view. The marker remained visible in both. The aperture's display color still differed from the direct capture. The client closed with zero AppKit activations.

### Portal occlusion on the planet shader branch

AuramBliss `3ded4fe` applies the Optics screen-space shadow fix on top of the planet cloud profile. The `optics-shadow-isolation-replay` switched the five affected files under the same `AuramBliss` name with TAA upscaling at 85%. A magenta wool wall one block beyond the exit filled most of the aperture. Removing it exposed the distant marker. Optics owned about 248,000 pixels in all five portal captures, and the wall changed the aperture color in both shader variants.

The probe read Optics' pixel ownership texture and the SSAO output from `colortex14`. In the 12,616 floor pixels along the bottom of the aperture that Optics never claimed, wall removal changed occlusion by more than 256 out of 65,535 in 3,653 baseline pixels and zero candidate pixels. Inside the aperture, all 223,672 sampled candidate pixels kept the unoccluded value in both scenes. A repeat of the baseline wall scene also varied at the rim, so the baseline count measures this capture pair. The default SSAO path was active. The alternative indirect-light options did not have separate pixel comparisons.

After removing the portal, the mean absolute display RGB difference between the two shader trees was (0.698, 0.541, 1.007) on a 0–255 scale. The repeated baseline differed by (0.679, 0.529, 1.013). The player returned from orbit to the Overworld with AuramBliss active, the probe read GL error zero, and macOS recorded zero foreground activations for the client.

The first orbital comparison drew cached terrain in both trees, with different readiness at the center depth pixel. The `optics-archive-orbit-fields` replay used a warm cache and installed all 972 runtime files from the archive. A baseline, candidate and repeat baseline captured at Y=448 measured center depths of 0.959146, 0.959139 and 0.959145 with GL error zero. The candidate's mean absolute display RGB difference was (0.097, 0.077, 0.144) on a 0–255 scale, and the repeated baseline differed by (0.098, 0.077, 0.143).

On return from orbit, the first corner read with compute FloodFill found an empty Vapor texture. The raster FloodFill replay kept OpenGL compute Vapor and found density sums of (376, 2, 2) on UP, EAST and SOUTH. Removing the lamp left those sums intact. The sealed cell held zero smoke and reached 249 after opening the chamber.

The `optics-vapor-return` replay repeated the orbit reloads and returned to the same furnace with compute FloodFill active. The server and client confirmed the furnace was lit. The client received one source and merged one source in all four captures. Three reads before reload and one after reload measured 45 occupied cells and a total current density of 380. The empty first read did not recur. Both clients returned to the Overworld with GL error zero and zero macOS foreground activations.

### Portal world texture baking on Neo-Voxy 0.4.61

Neo-Voxy `4c53d4cc` gives each model factory its own mip-generation scratch buffer and queue. The Forge edition passed 131 tests with one skip, including the concurrent texture baking test inherited from the Auram release.

In `voxy-0461-planet-candidate`, GLA 4.6 and AuramBliss `3ded4fe` drew both cached water and clear glass while the EAST near mesh was withheld. The clear glass front depth read 0.695057 with opaque depth 0.735761. Removing the glass made both depths 0.735211. Restoring the near mesh and reloading Bliss brought back regular depth 0.998455.

An Optics aperture from the Nether displayed a distant Overworld wool marker. Changing its color turned 673 pixels magenta in the marker crop. Voxy's destination depth probe read 118.50 blocks with GL error zero. The client returned to the Overworld with AuramBliss active and macOS recorded zero foreground activations.

### Dedicated lifecycle on Neo-Voxy 0.4.61

The `dedicated-0461-current` replay installed all four jars and both datapacks from the rehearsed archive in a reduced dedicated fixture. The traveler crossed UP/EAST and back with the same planet layout, surface and EAST furnace source. The observer kept only its ordinary Overworld furnace and received neither the planet layout nor the map in Auram Zero, the Overworld or the Nether.

The traveler's first reconnect stalled during Forge login. The server sent the login payloads and the client's TCP receive queue held 228,643 bytes. The live client channel reported automatic reading enabled with a selector interest mask of zero. A diagnostic read request on that same connection drained the queue and completed login. The traveler received a new planet field session and the same furnace. The observer's field session stayed in place.

A fresh client joined after the dedicated server saved and restarted. It recovered the planet and furnace, returned to its saved Overworld position and respawned in the Overworld after dying on the planet. The four clients used GLA 4.6 and the matching AuramBliss tree. They stayed hidden and recorded zero foreground activations. The first reconnect required the diagnostic read request described above.

### Dedicated reconnect with the NIO login fix

In `dedicated-0461-nio-login`, Cubism moved the NIO login read pause onto the Netty event loop. This keeps a queued interest-mask removal from taking effect after Forge enables reads. The replay used the reobfuscated Cubism jar with SHA-256 `01b6a039d4240c7b2e3f9b4dcf05c4957fbf8910101e760dfae0b17816a74f76`, plus the Neo-Voxy 0.4.61 kit's Core, shader, companion and both datapacks.

The traveler disconnected and rejoined the same dedicated server without a diagnostic read request. The new Vapor session received the layout, orbital map and exactly one source from the EAST furnace at (578, 71, 0). The observer stayed online with its original Overworld Vapor session and its own furnace at (56, 122, 0).

After saving and restarting the server, the traveler rejoined on the planet with the same furnace. `/cubism return` restored the saved Overworld position (55.5, 122, 0.5). Death on a second visit respawned the traveler in the Overworld with ordinary layout, map and source state. Both servers exited successfully. All four clients bound Neo-Voxy's Iris pipeline on GLA 4.6 and exited with zero foreground activations. The world snapshots reported GL error zero.

### Fractional Voxy viewport on Core 1.0.326

The `fractional-0462-lit-cache` replay installed Cubism `1102c08`, Core `666fe86e`, Neo-Voxy `ae3a0023`, the lighting companion `3a8ebf8d`, and AuramBliss `bac663d6`. With a 1276×717 view and 85% render scale, Neo-Voxy's opaque and translucent depth attachments were 1085×609. The client bound the Iris terrain pipeline on GLA 4.6 Metal and used OpenGL compute for Vapor. The probe withheld EAST near terrain for the first three samples.

| Center sample | Regular depth | Voxy opaque depth | Voxy front depth |
|---|---:|---:|---:|
| Cached water | 1.000000 | 0.734549 | 0.679011 |
| Drained basin | 1.000000 | 0.735464 | 0.735464 |
| Cached clear glass | 1.000000 | 0.735464 | 0.694720 |
| Near terrain restored after shader reload | 0.998455 | 1.000000 | 1.000000 |

From 85.5 blocks away along Z, the furnace column was outside the full client chunk cache. The cached lamp material read 196, 0 and 196 through removal and replacement. Vapor held 93 occupied cells at the same origin in a 260³ volume, with density sums of 819, 819 and 813. The adjacent regular and Voxy depth reads and the field samples reported GL error zero. The player returned to the Overworld with AuramBliss active. The client exited with zero foreground activations and all 972 installed files still matched the archive.

### Cached glass on Core 1.0.328 and Neo-Voxy 0.4.63

On the `06a7ac2` kit, the probe withheld the EAST near draw. The server drained the cached basin and filled its top layer with clear glass. The four sampled LOD-0 storage cells contained glass and Voxy baked its model as translucent. The center pixel of the raw framebuffer still read the opaque floor. A 96×96 region in the same frame contained 1,210 pixels with front depth at least 0.01 closer than opaque depth. Their largest depth gap was 0.058408. After removal, all four stored cells read air and the region had zero separated pixels. A shader reload and the restored EAST mesh then produced near depth again.

The separate `fractional-0463-glass-model` replay placed clear and white stained glass in the empty basin. The Voxy framebuffer had distinct center depths for stained glass, 0.736657 opaque and 0.679647 front. Packed depth also recorded a clear-glass center sample at 0.735580 opaque and 0.694848 front. The following raw clear-glass center sample had coincident depths. The clear model has transparent pixels, so use the paired depth attachments across an area for its acceptance check. The client returned to the Overworld and exited with zero foreground activations.

The `fractional-0463-transition` route also tested a furnace outside the full client chunk cache. The GPU and CPU material for the EAST lamp both read 196, 0 and 196 as the server removed and replaced it. The three Vapor samples retained the same origin and 93 occupied cells in a 260³ volume. Density sums were 819, 819 and 813. The field and terrain depth readbacks reported GL error zero on the GLA 4.6 Metal context.

In the fixed-camera captures, the 14×12 pixel region around the lamp averaged RGB (163, 135, 85), (107, 93, 60) and (163, 135, 84) through the same edits. The client returned to the Overworld with AuramBliss active and exited without taking focus.

The `fractional-0463-raster-lamp` follow-up used the same archive and initialized raster FloodFill at 256³ on GLA 4.6. Vapor stayed on the OpenGL compute backend. The cached lamp material again read 196, 0 and 196 on both the CPU and GPU. The same pixel region averaged RGB (167, 139, 86), (103, 90, 61) and (160, 133, 86). The world Vapor volume retained 93 occupied cells with a density sum of 819 through all three edits. The client returned to the Overworld with GL error zero and exited with zero foreground activations.

### Dedicated lifecycle on Neo-Voxy 0.4.62

The `dedicated-0462-current` replay installed the pinned archive on a reduced Forge server and two GLA clients. The traveler walked across UP/EAST in survival in both directions and kept the same Vapor session and EAST furnace at (578, 71, 0). The simultaneous observer stayed in the Overworld. Its field session held only the ordinary furnace at (56, 122, 0).

The traveler disconnected and rejoined on the same server. Forge login completed unaided. The traveler had the same planet layout and orbital map, and the new Vapor session restored the EAST furnace. The observer's Overworld session stayed in place.

After a save and dedicated restart, a fresh client rejoined on the planet with the layout, map and furnace. `/cubism return` restored (55.5, 122, 0.5) in the Overworld. Death after another planet visit respawned the traveler in the Overworld with the ordinary furnace and cleared the layout and map. All four clients bound Neo-Voxy's Iris pipeline with AuramBliss on GLA 4.6. Sampled views reported GL error zero, and both servers and all four hidden clients exited with zero client activations.

### Zombie targeting across UP/EAST

The dedicated `folded-mob-target-baseline` replay placed a stationary zombie on UP and a villager on the adjacent EAST face. The ordinary Overworld zombie reduced its villager's health from 100 to 76. Across the fold, the original jar left the villager at 100 with either an open ray or a stone block in the way.

The `folded-mob-target-separated` replay used the reobfuscated jar and the same scene. With the stone in place, the villager stayed at 100. Removing it let the zombie attack from UP, reducing the villager's health to 73. Restoring the stone stopped attacks even though the zombie had already acquired the target. A zombie attacking from EAST reduced the UP villager's health to 79. With two villagers visible, the zombie hit the nearer EAST villager and the farther UP villager stayed at 100. The ordinary control again ended at 76. The stationary zombies exercised targeting, sight and melee reach. [Base knockback replay](AURAM_PORT_COVERAGE.md#cubismmixinsjson)

### Ground pursuit across UP/EAST

The `folded-pursuit-release` dedicated replay tested the reobfuscated jar with SHA-256 `1f0fd998953f07500cb07366525d1d22f1b04686fd713c1cf83b8b807a19c84f`. Villager-attributed damage gave each zombie a target before the gate opened. With the gate closed, both zombies stayed on their starting face and the villagers stayed at 100 health. When the gate opened, the UP zombie reached EAST at X=577.91 and the EAST zombie reached UP at X=64.29. Both targets dropped to 97 health. The ordinary Overworld zombie also reduced its villager to 97.

The `standing-grazing-release` replay measured both receiving positions at Y=81. A two-block obstruction kept the third zombie on UP. Removing the obstruction let it land at (569.025, 81, 2.5) on EAST. The `ground-recompute-release` probe queued an old-face target just before each turn, then read the navigator at the start of the first tick on the receiving face. Both directions had a null target and a cleared recomputation flag. The base knockback replay with this jar matched all three ordinary and folded velocity samples from the original test. Wall climbing and brain-driven pursuit still need gameplay coverage.

### Bee pursuit across UP/EAST and UP/WEST

The `folded-west-bee-baseline` replay provoked a bee on UP with villager-attributed damage. The villager waited above WEST. In 281 ticks the bee stayed on UP and the villager stayed at 100 health. The reverse route and the ordinary Overworld control both recorded a sting.

The `folded-bee-pursuit-release` replay used the reobfuscated jar with SHA-256 `74e12dbd9fae66ec3cbf7c2c4a4c26d372003202f110404b6f817879fda8bdcb`. Bees entered the other face and damaged their target on all four directed routes. On UP-to-WEST, the bee reached X=2000.77 on WEST and the villager dropped to 98 health. The ordinary Overworld control also ended at 98. The `folded-pursuit-flying-release` replay with the same jar repeated the zombie gate test and passed both directions and the ordinary control.

### Spider fallback across UP/WEST

The `wall-fallback-air-release` replay asked each airborne spider to navigate toward the villager that had damaged it. Forge used its direct fallback because the airborne spider had no ground path. With Cubism jar SHA-256 `bed4ca9b5330b68aab82c6e5a39cf8b687c3874ca1cd528a97cb580eaba6e0cd`, the UP spider aimed at (−90, 87, 0) and the WEST spider aimed at (2010, 88, 0). A probe placed each spider beyond the seam, then read a null fallback target at the first navigation tick on the receiving face.

With the previous jar, both spiders aimed at the villager's remote storage coordinates and retained those targets after turning. The ordinary Overworld spider aimed at (10, 174, 0) with both jars. This replay exercised the actual navigation fallback and receiving state with probe-driven positioning. A natural wall-climbing chase still needs a gameplay replay.

### Villager sensing across UP/WEST

The `brain-sensor-release` dedicated replay read the villager's brain memories after the vanilla living-entity sensor ran. The Cubism jar SHA-256 was `7724ab63bb47a66367efb9baa2bfb596b7d886e0c836a0829d804a2ca89fcd38`. A villager on either side of UP/WEST listed the physically closer villager across the fold before the farther villager on its own face. Adding a stone wall kept both in the nearby memory and left only the farther villager in the visible memory.

With the previous jar, only the same-face villager appeared in either memory. Both jars ordered the ordinary Overworld pair by distance and saw both villagers.

### Villager walk targets across UP/EAST

The `brain-walk-tick-release` replay set one vanilla `WALK_TARGET` memory per villager and let the normal brain and navigation execute it. With jar SHA-256 `15f1c6a613a07ea08af451dcddb3e2d9ccfb74ab0d8c16c3c50c8cf2774d578d`, villagers arrived within one block of their destinations in both directions across UP/EAST and in the ordinary Overworld. On EAST-to-UP, the previous jar left the villager on EAST at (568.50, 81, 3.39).

The `brain-follow-tick-release` replay used an entity-backed walk target. The server moved the target four blocks after issuing the walk memory. The followers reached (582.05, 81, 0.5) on EAST and (59.96, 81, 0.5) on UP, each within one block of the relocated target. The Overworld follower also reached the new destination. The probe supplied the vanilla walk memory and measured the result at tick time.

### Skeleton arrows across UP/WEST

In `skeleton-bow-provoked-release`, villager-attributed damage gave each stationary skeleton an attack target across UP/WEST. The villager stayed at 100 health behind the stone wall. After removal, the skeleton fired from its starting face and the villager fell to 96 health in both directions. With the previous jar, the villager stayed at 100 after removal for more than 200 ticks. Both jars landed the ordinary Overworld control shot. The reobfuscated candidate jar had SHA-256 `c1c583fcabba986d2faf598d6fe08545e51624a83b65041970e52548b35d6c9e`.

### Crossbows across UP/WEST

The `pillager-crossbow-release` and `piglin-crossbow-release` replays used the same wall and provocation fixture. In both directions the villager stayed at 100 health with the wall present and dropped to 96 after removal. The pillagers and piglins fired from their starting faces. Both Overworld controls dropped to 96 as well. The stationary pillager exercised the crossbow goal. The stationary piglin exercised the brain's range and visibility checks. The reobfuscated jar had SHA-256 `a539a3dab082be03725bdf78e8477da15e24d95c40aea5ef5938d0d7bcf6a650`. The `skeleton-bow-crossbow-release` replay passed the bow fixture with the same jar.

### Witch potions and snowballs across UP/WEST

The reobfuscated Cubism jar had SHA-256 `19b06dcd665b22e514028bf6194b9fd09fa47109d7234597bb8477c77314f266`. In `witch-potion-release`, the villager stayed at 100 health behind stone and dropped to 99 after the witch could throw across the fold. Both directions and the ordinary Overworld control passed. The witch fired from its starting face in both planet runs.

In `snow-golem-short-release`, a snow golem damaged the blaze on the other face after the wall came down. Health fell from 100 to 94 on UP-to-WEST and from 100 to 97 on WEST-to-UP. The ordinary target also dropped to 97. The first fixture at a longer range produced only a WEST-to-UP hit within the observation window.

The `potion-splash-release` replay broke a splash potion against a block on UP. Its WEST recipient dropped from 100 to 96 health, matching the same-face control. The splash water potion brought a WEST blaze to 99. The farther recipients stayed at 100 in all three cases. With the previous jar, both WEST recipients stayed at 100.

### Blaze fireballs across UP/WEST

The `folded-blaze-muzzle-short` replay measured health and fire ticks on both sides of the fold. The villagers stayed at 100 health and zero fire ticks behind stone. After removal, a blaze hit from each starting face. Both targets dropped to 95 health and caught fire. The ordinary control also dropped to 95 and caught fire. Initial longer-range replays landed a hit in only one direction per run. The closer replay used the reobfuscated jar with SHA-256 `434b99e60f31dedd44a3e3c1fa8881215df1b8ba30e49aafceaba35205ee4db7`.

### Lingering potion effects across UP/WEST

In `lingering-cloud-release`, a lingering harming potion broke on UP and formed a cloud whose edge reached a villager on WEST. The villager dropped from 100 to 94 health, matching the ordinary Overworld control. A villager inside the broad query box but outside the cloud's radius stayed at 100. With the previous jar, both WEST villagers stayed at 100. The candidate jar had SHA-256 `7ab49cf1de73a1fc86fde06801ba308f833201f3c293a3bfcb00b5ed8cf35bb6`.

### Docked craft on Create Aeronautics 1.3.5

The focused `sable-docking-135-restart` server used the pinned Cubism, Core 1.0.325, and Neo-Voxy 0.4.60-beta.1 jars with Create Aeronautics 1.3.5, Sable `2.0.5-port.1`, and Optics Portals 0.1.1. Both craft crossed UP to EAST in the same four-tick sample window. The docking connectors stayed locked, and the craft held a separation of 4.66667 blocks through tick 40. The first restart found the same connected pair on UP. The final pre-save position was unsampled while the craft still had velocity.

The `sable-docking-135-parked` replay repeated the crossing and stopped both craft above a stone landing pad at tick 40. They held their measured X positions at 513.720 and 513.704 through tick 60. After a dedicated-server restart, both original IDs were present at those EAST positions and each still had a two-craft connection. The replay used a reduced dedicated-server mod set.

### Concurrent levels and seam walking on Neo-Voxy 0.4.60

The `dedicated-0460-aero135` replay used the archive's Cubism, Core 1.0.325, Neo-Voxy 0.4.60-beta.1 and lighting companion. Both clients used AuramBliss on GLA 4.6 Metal, with Create Aeronautics 1.3.5, Sable, and Optics Portals 0.1.1 in the reduced mod set.

The traveler held forward in survival across UP/EAST in each direction. The dedicated server confirmed both landings. The traveler kept one Vapor session and the same EAST furnace source throughout the walk. The observer visited Auram Zero and the Nether, then remained in the Overworld for both crossings. The observer kept the same Overworld furnace and Vapor session through the walks and the traveler's reconnect. At each observation, only the traveler had a planet layout and orbital map.

Reconnecting after a dedicated-server restart restored the traveler to the planet. `/cubism return` reached the saved Overworld position (55.5, 122, 0.5). After another trip to the planet, death respawned the traveler in the Overworld with its furnace source. The return and death snapshots reported no planet layout or orbital map. All four client launches bound Neo-Voxy's Iris pipeline, reported GL error zero in the snapshots, and exited with zero AppKit activations.

### Ghast fireballs across UP/WEST

The dedicated `folded-ghast-height` replay kept each ghast stationary and used a Forge fake player as a live target. The target was six storage blocks above each ghast but only three blocks below it after projection into the ghast's face. A stone wall prevented a direct hit during each four-second control. After removal, natural target selection and charging produced a direct fireball hit in each direction. The ordinary Overworld control also hit after its wall came down.

The impact probe recorded the ball on the receiving face with its propulsion rotated. UP-to-WEST hit with local power approximately (−0.0450, 0.0893, 0). WEST-to-UP hit with (0.0420, 0.0908, 0). The fixture observed the direct fireball damage source. Cross-face blast effects and client fireball interpolation still need their own checks. The reobfuscated Cubism jar had SHA-256 `1180c461d8359ddc8ec0269e539c940a8129dd2d2ca20daf251a35a928688b4d`.

### Explosions across UP/WEST

The dedicated `folded-blast-open` replay detonated a power-four blast with an off-face Forge fake player and a wool block on the receiving face. UP-to-WEST recorded 10 damage and WEST-to-UP recorded 18. The server destroyed the owning wool block in both directions. The obsidian control left the wool intact and reduced the blast to vanilla's minimum 1 damage and zero knockback. The ordinary Overworld control recorded 29 damage and removed its wool.

Each recipient's real explosion packet round-tripped through the 1.20.1 encoder and decoder. It retained the near block positions and its impulse matched the server's vector to within `1e-6` per component. Normal server block updates carry changes too far from the projected center for the packet's signed-byte offsets. The fixture did not exercise client audio. The tested jar had SHA-256 `95b5291dcd04817afa1b07a5e2d8526e3eaf1871fdf29b26bf592caf9135e470`.

### Boats across UP/EAST

The dedicated boat probe ran the vanilla boat tick with the `06a7ac2` control and a reobfuscated build with the boat port. At the UP edge the new build changed airborne velocity by approximately (−0.0134, −0.0377, 0). The old build and both Overworld controls added (0, −0.04, 0). The no-gravity test stayed at zero in both dimensions.

A water block over only the side of the hull counted as submersion in the Overworld and cleared the submersion flag at the planet edge. Water over the center submerged both. A spawned boat with a pig in its passenger list crossed UP/EAST in both directions on the dedicated server. Both receiving-face checks found the same passenger still seated. Player steering and continuous travel over a generated sea were outside this fixture. The tested jar had SHA-256 `46990ca685f85cf8e4d2dd15efdbc664a64129bb3ad4a77593ef2c42aa86410e`.

### Boat and lily pad placement across UP/EAST

On Forge 47.4.10, the `water-item-1eda52e-control` replay aimed a player's normal item-use ray at a source of water across the fold. Both rays returned a projected block position in the player's strip. Neither direction planted a lily pad above the source. The boat failed going from UP to EAST and spawned in the wrong strip going from EAST to UP.

The `water-item-folded-candidate` replay returned the owning EAST block at (577, 72, 0) and the owning UP block at (63, 73, 8). Both lily pads placed one block above their source. The saved entities contained the two new boats at X 577.507 and 63.788, with their headings rotated into the respective faces. Both item stacks were consumed once per placement. The Overworld control returned the same hit, lily pad position and spawn heading on both builds. The reobfuscated jar had SHA-256 `00ca95aae85860a97c7f331d5562cb023b80b1ca22ced8532a059df5ba1d7950`.

Shoulder Surfing 5.3.1 replaces the vanilla ray constructor. Cubism now enables folded shapes on the constructed ray so that Shoulder Surfing can supply its camera ray and Sable can perform the traversal. In `water-item-sable-compatible`, the dedicated server with Sable 2.0.5-port.1 and Create Aeronautics 1.3.5 repeated the ray and lily pad cases. Both boats spawned in the expected region. Forge's bucket event received the real source position and DOWN side in both directions, and using an empty bucket removed each source and returned a water bucket. The ordinary control also passed all three item uses. The jar had SHA-256 `575dae5dd2dcba871816792cb98ff0afe8d8e79bb0146f34e3c48131278ae00b`.

The `selective-0468-water-item-shoulder-reopen` client loaded that jar with Shoulder Surfing 5.3.1 in first-person mode, Iceberg 1.1.25, Malum 1.6.7 and Optics Portals 0.1.5. On GLA 4.6 Metal with AuramBliss and Neo-Voxy, both client and server hit the DOWN side of the EAST stone at (576, 73, 0) and placed water at (64, 72, 0) on UP. Pickup returned a water bucket and the server confirmed that the destination was air. The client returned to the Overworld with GL error zero. The active shoulder camera and multiplayer placement remain outside this replay.

### Fire starters across UP/EAST

The `folded-fire-old` replay used the normal Forge item-use path with a fake player and a netherrack fixture. The earlier jar returned `FAIL` with both fire starters in both directions on the planet. The Overworld control placed fire with each item.

In `folded-fire-first`, flint and steel and a fire charge each placed fire at EAST (576, 73, 0) from UP and at UP (65, 73, 0) from EAST. The Forge sound event used the owning block's center. Flint and steel took one durability damage and the fire charge was consumed. The Overworld control matched the earlier build. The replay verified server placement and the sound event position. Client playback and portal ignition remain separate checks. The tested jar had SHA-256 `10f8f0ddcdb509520f5f791d03500fd4b1a7dce551eb89df913840b474f7f167`.

### Barrel placement across UP/EAST

The dedicated `placement-0463-baseline` replay used Forge item use with a fake player. An adjacent folded barrel lost its custom name, direct hits on the owning faces oriented barrels in the player's storage frame, and a pig across the fold failed to block placement.

In `placement-0463-candidate`, the adjacent barrel kept its name and faced down on EAST. Direct hits placed barrels facing down on EAST and east on UP. The pig caused placement to fail and the player kept the item. After removal the barrel placed with its custom name. The Overworld barrel faced west and kept its name in both runs. The replay verified server item use. The candidate jar had SHA-256 `0dc36fecd0123941095c32ee8717d71c63278539c3d0b259008eae56d248a679`.

That candidate collided with Sable's redirect of the direction lookup and stopped the dedicated server during startup. Cubism now rotates the lookup's result before the clicked-side adjustment. The `placement-0463-sable` replay started with Sable 2.0.5-port.1 and Create Aeronautics 1.3.5, repeated the same six operations with the same results, and saved on shutdown. The replacement jar had SHA-256 `9020baca1ffedd79d0da5311a289e24cb0e300e0c18a6e23c3ceb64040382c0c`.

On the minimal Forge server, the first placement probe ran while the pig's section was outside the entity index. The server accepted the entity, but its bounding-box query returned zero pigs and placement went through. With the same jar and an entity-ticking chunk, the query returned one pig, the placement failed and the held item remained. Removing the pig allowed placement. The settled replay passed all six operations.

### Ship smoke in the world volume after crossing

The guarded full-pack `ship-leak-0463-current` replay used the `1e91c6d` archive with Core 1.0.328, Neo-Voxy 0.4.63-beta.1, and AuramBliss on GLA 4.6 Metal. Ship Vapor remained populated and ship light reached a weight of 1.0 in the Overworld, on UP, and after the UP ship crossed to EAST. The largest measured ship basis error was 0.00000002. In separate 17³ reads of the nearby world Vapor texture, 100, 136 and 222 cells held smoke. The EAST sample can include smoke that escaped before the turn. The GPU reads reported GL error zero and the client exited with zero foreground activations.

The follow-up `ship-fresh-deposit-0463-sable` used the `9682886` archive on the same full Auram base. It read the pending deposits in the world Vapor session after the ship solver flushed. The probe found four nearby deposits in each scene. After the same ship crossed and stopped on EAST at storage X 505.4593, the first deposit was at X 503. The nearby world texture held 116, 131 and 233 occupied cells in the Overworld, on UP and on EAST. All three GPU reads reported GL error zero.

The same run placed a barrel through Forge item use in the ship plot in the Overworld and on UP. Each attempt consumed the item and the resulting block was read from the plot. The player returned to the Overworld with AuramBliss on GLA 4.6. The client exited with zero foreground activations and every installed archive file matched its original checksum.

### Dedicated seam walking and reconnect on Neo-Voxy 0.4.63

The `dedicated-0463-sable-kit` replay used the `9682886` archive with AuramBliss `752a9472`. Both clients ran GLA 4.6 Metal and bound Neo-Voxy's Iris pipeline. The server confirmed survival walking across UP/EAST in both directions. The traveler kept one EAST furnace source and its original planet Vapor session through both turns. The concurrent observer kept only its own Overworld furnace and Vapor session.

The traveler reconnected unaided and recovered the planet layout, orbital map and furnace in a new field session. The observer then visited the Nether. It had an ordinary field session with no planet layout, map or furnace, while the traveler kept its planet session. The fixture then tried to send the same observer to Auram Zero after it had already chosen an origin. AuramCore rejected that travel, and the observer's saved dimension was still the Nether.

The `dedicated-0463-portal-grading-zero` replay reopened that world on the same jars with AuramBliss `4d25d933`. The traveler rejoined the planet with its furnace. A first-join observer started in Auram Zero with no planet layout, map or Vapor session. Choosing an origin placed the observer in the ordinary Overworld. The observer visited the Nether and returned, while the traveler kept one planet Vapor session and source.

After the restart, `/cubism return` brought the traveler back to (55.5, 122, 0.5). After another planet visit, death also respawned the traveler in the Overworld with only the ordinary furnace source. The observer's Overworld session stayed active. Both clients used Neo-Voxy's Iris pipeline on GLA 4.6, reported GL error zero and exited with zero foreground activations. The dedicated server saved and exited cleanly.

### Portal grading and cached fields

The `portal-grading-0463-fields` replay used the `9682886` archive with AuramBliss `4d25d933`. The shader includes Auram's portal path and endpoint grading changes. The GLA 4.6 client bound Neo-Voxy's Iris pipeline, drew cached water, drained the basin and restored near terrain after a shader reload. The cached framebuffer measured 1085×609 at 85% scale in a 1276×717 window.

With the furnace column absent from the full client cache, removing and replacing the EAST lamp changed its CPU and GPU material from 196 to 0 and back to 196. Vapor stayed at 93 occupied cells in its 260³ world volume, with density sums of 819, 819 and 812. The field and depth readbacks reported GL error zero.

The `portal-grading-0463-raster-fields` replay used the same archive and forced raster FloodFill at 256³. Vapor kept the OpenGL compute backend. The same cached lamp material read 196, 0 and 196 on the CPU and GPU. The fixed 14×12 pixel crop at (624, 350) around the lamp averaged RGB (166.5, 141.5, 93.7), (115.6, 102.2, 70.1) and (156.4, 132.6, 95.4). Under compute FloodFill that crop averaged (165.8, 140.9, 94.7), (123.1, 108.5, 70.3) and (164.1, 139.4, 93.4). Vapor held 93 occupied cells with density sums of 819, 819 and 815 through the raster replay. The readbacks and final Overworld snapshot reported GL error zero. The client exited with zero foreground activations.

In the Overworld the distant wool marker changed from lime to magenta through an Optics aperture. All 845 pixels that gained at least 19 red and 13 blue levels and lost at least 19 green levels were inside the marker's 16×53 pixel bounds. The fixture already contained a portal at the intended baseline camera, so the captures establish the marker edit through a single aperture at its default grade. The final Overworld snapshot reported GL error zero and the client exited with zero foreground activations.

### Optics surface shading and planet fields

The `optical-surface-0463-fields` replay used AuramBliss `d3e3fa0` with the committed portal filtering, haze, warp and parent-depth reflection changes from Auram `678c8288`. On GLA 4.6 Metal, Neo-Voxy drew cached water, drained the basin and drew clear glass with the EAST near mesh held. The 96×96 glass probe found 1,131 pixels with distinct front and opaque depths. The largest depth separation was 0.058268. After removing the glass, the count was zero. Restoring the near mesh and reloading the shader brought back regular depth.

The cached EAST lamp edit changed the same 14×12 pixel region from mean RGB (165.4, 140.5, 94.4) to (112.0, 99.6, 70.5) and then (164.5, 139.7, 93.5). Compute Vapor retained 93 occupied cells in all three stages with density sums of 819, 819 and 813. The readbacks reported GL error zero.

In the Overworld an Optics aperture showed the server's lime-to-magenta wool edit. The edit changed 850 pixels inside the marker's 16×54 footprint with the same channel thresholds as the preceding run. This fixture used one default aperture. Optics Portals 0.1.2 supplies `AURAM_OPTICS_PORTALS`. Held views require the separate frame cache macro and runtime data from an Optics build that supplies them. The client returned to the ordinary Overworld with AuramBliss active and exited with zero foreground activations.

### Near terrain handoff on Neo-Voxy 0.4.68

The `selective-0468-core333-depth-light-portal-readiness` client used Cubism `0fd0ebe`, Neo-Voxy `60ee5ae`, AuramCore `561268a`, and AuramBliss `e0b793e`. The selected mod set included Optics Portals 0.1.4, Malum 1.6.7, Lodestone, and Curios. The client bound the Voxy Iris pipeline on GLA 4.6 Metal in the Overworld and on the planet.

Neo-Voxy 0.4.68 uses one set of visible built sections for opaque and translucent ownership. The original draw-delay probe hid the EAST mesh while reporting it built. Voxy excluded the section from its draw in that run. The updated probe held the same columns out of the built-section query and the regular draw. The coverage table reported zero EAST sections. At 85% render scale, the wet center read 0.735363 opaque depth and 0.679997 front depth. After draining, both depths read 0.734717. Releasing the column and reloading Bliss produced a near depth of 0.998455 with Voxy depth at 1.0.

The distant furnace column remained outside the full client chunk cache during the lamp edits. CPU and GPU material reads returned 196, 0, and 196. The 260³ compute Vapor texture held 93 occupied cells in all three reads, with density sums of 819, 813, and 819. Every field read reported GL error zero. The client returned to the Overworld with AuramBliss active. The Optics aperture showed the lime-to-magenta wool edit across 846 pixels within the 16×53 marker. The client exited with zero foreground activations.

The `selective-0468-core333-raster-readiness` replay used the same archive inputs and switched FloodFill to its 256³ raster backend. During the cached lamp edits the material reads again returned 196, 0, and 196. The lamp crop averaged RGB (162.0, 137.2, 95.3) with the lamp present, (133.4, 116.9, 69.6) after removal, and (161.7, 137.2, 93.9) after replacement. Compute Vapor held 93 cells at all three stages. The corresponding density sums were 819, 813, and 813. The sampled GL error was zero and the client exited with zero foreground activations.

White stained glass wrote a separate front depth at 2,627 pixels in the 96×96 region. The first read after the removal command still found glass in all four sampled cache cells and the same depth difference. The follow-up `selective-0468-glass-edit-readiness` sampled the original view while the EAST regular columns stayed held. Its first matching stained-glass read found 1,175 pixels with separate front depth. After removal the differences fell to zero, and all four sampled cache cells read air. The client exited with zero foreground activations.

### Three-face furnace on the pinned archive

The `selective-0468-early-layout-corner` replay used the `1eda52e` archive with Core 1.0.335, Neo-Voxy 0.4.68-beta.1 and the unmodified AuramBliss files from the archive. The client bound Neo-Voxy's Iris pipeline on GLA 4.6 Metal. The real furnace at cube cell (62, 62, 62) produced ten iron ingots. A verdant froglight at (62, 62, 65) on SOUTH lit air in all three faces. The ordinary control translated the same furnace, chamber and lamp up by 128 blocks.

Five cells were read directly from the published 256³ FloodFill texture. With the lamp present, compute matched the ordinary control byte for byte. Raster differed from folded compute by one red level in the EAST cell. The three rows show the green channel before and after removing the lamp at UP (62, 63, 62), EAST (64, 62, 62) and SOUTH (62, 62, 64).

| World and backend | UP | EAST | SOUTH |
| --- | --- | --- | --- |
| Ordinary compute | 173 → 149 | 187 → 135 | 226 → 136 |
| Planet compute | 173 → 149 | 187 → 136 | 226 → 136 |
| Planet raster | 173 → 149 | 187 → 136 | 226 → 136 |

The Vapor worker read one continuous furnace source at every burning sample. With either lighting backend, the 260³ Vapor texture held 45 occupied cells on the planet while the chamber was sealed. Summed current-density bytes on UP, EAST and SOUTH were (376, 2, 2) with the lamp on or off. The sealed air cell at (62, 65, 62) read zero in both light and density. Opening the chamber under raster FloodFill raised its light to RGB (135, 99, 1) and its density byte to 249. The opened ordinary control reached the same values. These samples cover the loaded corner fixture.

All eight field samples reported GL error zero. The final Overworld snapshot also reported GL error zero, and the hidden client exited with zero foreground activations. The run verified all 1,009 installed artifact hashes after play. The production captures, console log and `field-verification.json` are under `selective-0468-early-layout-corner` in the QA cache.

### Joining a saved planet on Core 1.0.335

In `dedicated-0468-core335-joint`, Cubism `0fd0ebe` walked from UP to EAST while the Overworld observer kept its own Vapor session and furnace. On the reverse walk the server confirmed stone at (72, 80, 0) on UP. The traveler saw void air at the same position and no collision at the projected EAST block (568, 80, 0). The server recorded its final feet at (568.57, 81, 0.5), still on EAST. The traveler then disconnected and rejoined in the same client process. It recovered the planet layout and its EAST furnace in a new Vapor session. The Overworld observer kept its original session. The observer's move to the Nether cleared its furnace while the traveler kept the planet field. The next step tried to move that existing player to Auram Zero. AuramCore restricts Zero to origin selection, which this player had already completed, and the replay stopped before the dedicated restart.

In `dedicated-0468-core335-chunk-trace`, the client received the UP joint column once during login before installing the layout. It received no drop for that column. The client had stored it in the ordinary chunk cache. Once the local view moved to the EAST strip, the first column was out of range and the planet cache had no copy. The server still had the stone at the joint.

Cubism now sends layouts in Forge's login datapack sync, before the first terrain packets. `dedicated-0468-core335-early-layout` used the same world and runtime jars with this change. After walking onto EAST, the client read stone at both the owning UP block and its folded EAST position. The EAST collision probe found the floor. The server confirmed both walking directions and the client ended the reverse walk at (59.36, 81, 0.5). The same Vapor session kept one EAST furnace through both turns. The GLA client reported zero foreground activations and the dedicated server saved and stopped. The tested Cubism jar SHA-256 was `49f4545173cc391fe06c3cb05f271b689c52aad9fcab91d53472dc563fb8c2f9`.

The exact `1eda52e` archive also completed both crossings in `dedicated-0468-early-layout-reconnect` with an Overworld observer connected. Each client kept its own furnace and Vapor session during the walks. The traveler disconnected and rejoined in the same JVM. It recovered the planet layout and furnace in a fresh session while the observer's Overworld session stayed intact. The observer then visited the Nether and returned home without changing the traveler's session.

The server saved the traveler on the planet and restarted. The first reconnect arrived while Forge still reported that the server was starting. A retry after startup completed rejoined from the same client process. Both clients recovered their respective furnace sources. `/cubism return` brought the traveler to (55.5, 122, 0.5). On another planet visit, death respawned the traveler in the Overworld with its ordinary furnace source. The observer's Overworld field stayed active. The server saved and stopped again, and both clients exited with zero foreground activations.

### Dedicated restart on Neo-Voxy 0.4.69

The `dedicated-0469-pinned-restart` replay used Forge 47.4.10 with the exact three server jars and both optional datapacks from the pinned archive. Both hidden clients loaded all 1,000 packaged runtime files byte for byte, including AuramBliss and the lighting companion. The selected set also included Twilight Forest 4.3.2508, Malum 1.6.7, and Create Aeronautics 1.3.5 with Sable 2.0.5-port.1.

On login, the traveler recovered the saved planet layout, orbital surface and EAST furnace. The observer saw only the Overworld furnace at (56, 122, 0). The observer entered `twilightforest:twilight_forest`, where Oculus created a new pipeline and Neo-Voxy opened an independent multiplayer LOD stream. Its field had no planet layout or orbital surface. After starting a local furnace it contained only the source at (9, 124, 0). The Nether visit cleared that source, and returning to the Overworld restored the original furnace. Through those visits the traveler's planet session retained only the EAST furnace at (578, 71, 0).

The walker reached UP from EAST on the prepared floor. In the other direction, the first input started immediately after a spectator teleport. The traveler crossed onto EAST during the fall and ended at (605.01, 65, 0.5), below the planned checkpoint. In `dedicated-0469-supported-walk-serial-init`, the spare client confirmed loaded stone and collision below the UP start at (65.5, 81, 0.5) before switching to survival. The server confirmed the arrival on EAST at (587.96, 81, 0.5). Forge initialization was limited to one worker in that disposable client after a startup retry hit a `ConcurrentModificationException` in Create's Ponder sprite registry.

After a traveler disconnect and reconnect, the new client field session recovered the same planet furnace and left the observer's session intact. The dedicated server saved and restarted while the traveler was on the planet. Both clients rejoined without relaunching and recovered their own furnace. `/cubism return` restored the traveler to (55.5, 122, 0.5). A second trip followed by death respawned the traveler in the ordinary Overworld while the observer kept its session. The saved server and all clients exited. The hidden runs recorded zero foreground activations. Sable logged an unreachable UDP port in the ephemeral-port fixture, so this verifies the Forge TCP session.

In `matrix-0469-pinned-release`, the dedicated server ran the archive's Cubism jar and flat planet datapack and reached all 34 markers for both directions at 12 edges, eight corners, orbit and re-entry. This checks server transforms independently of the client walks.

### Near clipping on Neo-Voxy 0.4.69

The `selective-0469-near-and-fields` replay used Cubism `2ae2810`, Neo-Voxy 0.4.69-beta.1 at `a4bed81`, Core 1.0.335, and AuramBliss at `b718bbd`. The client on GLA 4.6 Metal watched a magenta wool wall on EAST from the UP face. The probe withheld EAST's built sections and draw submissions while keeping its cached terrain. All three depth samples used the same camera and the 0.85 render scale.

| EAST mesh | Voxy near plane | Packed regular depth | Packed Voxy opaque depth |
| --- | ---: | ---: | ---: |
| Ready | 16 blocks | 0.989002 | 1.000000 |
| Withheld | 0.05 blocks | 1.000000 | 0.988996 |
| Restored | 16 blocks | 0.989000 | 1.000000 |

The center pixel remained magenta throughout. The initial and restored samples matched at RGB (196, 73, 152). The Voxy sample measured (201, 75, 159). The GLA shadow program reported `GL_LINK_STATUS` true in all three cases, and the terrain depth reads reported GL error zero. Neo-Voxy passed 134 tests with the opt-in compression benchmark skipped.

The same client moved beyond regular chunk range of the EAST furnace and edited its neighboring lamp. CPU and GPU cached material reads both returned 196, 0, and 196. The lamp crop averaged RGB (173.0, 145.4, 95.7), (134.8, 114.7, 70.6), and (172.3, 144.2, 96.3). Compute Vapor read 73, 73, and 74 occupied cells in its 260³ texture, with density sums of 885, 885, and 892. All field reads and the final Overworld snapshot reported GL error zero. The client exited with zero foreground activations.

### Dedicated restart on the folded contact archive

The `dedicated-0469-contact-restart` replay used Cubism `3bf4283` from the pinned archive. The client confirmed loaded stone and collision underfoot before each survival walk. The dedicated server confirmed both UP/EAST crossings. The traveler kept the same planet layout, orbital map and EAST furnace throughout the walks. The Overworld observer kept its own furnace and Vapor session. When the traveler disconnected and rejoined in the same process, the client recovered the planet and exactly one EAST furnace in a fresh session.

The observer visited Twilight Forest, the Nether and the Overworld while the traveler remained on the planet. Voxy opened a dimension-specific multiplayer LOD stream on each visit. The Twilight Forest session acquired its local furnace. The Nether session had an empty source list. The Overworld session recovered its original furnace at (56, 122, 0). The traveler's planet session stayed active through all three visits.

Both clients reconnected after the server saved and restarted. The traveler recovered the planet, map and EAST furnace at (578, 71, 0). The observer recovered the Overworld and its own furnace. The return command sent the traveler to the saved departure at (55.5, 122, 0.5). On the next visit, death respawned the traveler in the Overworld with the ordinary furnace and cleared the planet map and layout. The observer's Overworld session stayed active.

The sampled views used AuramBliss on GLA 4.6 Metal and reported GL error zero. Two server processes saved and stopped, and both hidden clients exited with zero AppKit activations. The archive and base-mod hashes matched 2,022 installed file copies after shutdown. This fixture used Forge TCP. Sable reported an unreachable UDP port with the fixture's ephemeral server port.

### Sprint particles and cached fields on Neo-Voxy 0.4.69

The `contact-render-candidate` fixture used Cubism `3bf4283` with Neo-Voxy 0.4.69-beta.1, Core 1.0.335 and AuramBliss `b718bbd`. On GLA 4.6 Metal, Forge created red-bed particles beside the player on UP and resolved the sprite at the bed on EAST. The ordinary control still used its original bed position. [Contact coordinates](AURAM_DEVELOPMENT.md#block-contact-across-upeast)

With the EAST mesh withheld, the wall's center switched from packed regular depth 0.989000 to packed Voxy depth 0.988994. Restoring the mesh returned the depth to 0.988999 on the regular path. Voxy's near plane changed from 16 to 0.05 blocks and back to 16. The shadow program linked in all three states.

At the distant furnace, the full client column stayed absent. The lamp material read 196, 0 and 196 on the CPU and GPU. The lamp crop averaged RGB (175.6, 147.8, 96.3), (137.5, 117.0, 70.4) and (174.3, 146.9, 96.0). Compute Vapor kept 73, 73 and 74 occupied cells through the edits. All field reads and the final Overworld snapshot reported GL error zero. The client exited with zero foreground activations.

### Compute and raster FloodFill on the folded contact archive

The `selective-0469-contact-corner` replay used the pinned `3bf4283` archive with Neo-Voxy 0.4.69-beta.1 and Core 1.0.335 on GLA 4.6 Metal. It sampled five cells directly from the published 256³ FloodFill texture for both backends. For each backend the five lit samples matched the flat control byte for byte. On the sealed planet, compute and raster differed by one red value with the lamp on. After removal, all three faces darkened. Folded compute still differed from flat compute by up to eight green values at the former lamp cell. Folded raster matched flat raster in that sample.

OpenGL compute Vapor received one furnace source throughout. With either FloodFill backend, the sealed planet plume occupied 45 cells in the 260³ texture. The density sums on UP, EAST and SOUTH were (376, 2, 2) while the lamp was on and after it was removed. The sealed chamber sample stayed at zero in all four world and backend combinations. Opening the hatch raised that cell to 249 in all four. The furnace on the planet produced 13 iron ingots.

All 12 field samples and the final Overworld snapshot reported GL error zero. All 1,009 runtime file copies retained their hashes after play. The client exited with zero foreground activations. The captures, raw field readbacks and comparisons are under `selective-0469-contact-corner` in the QA cache.

The `selective-0469-contact-cached-raster` replay used the same archive with raster FloodFill and OpenGL compute Vapor. The furnace column stayed outside the regular client cache. The sampled pixel had Voxy opaque depth and clear regular depth. CPU and GPU lamp material both read 196, 0 and 196 through removal and replacement. The lamp crop averaged RGB (166.7, 141.7, 93.9), (116.9, 102.9, 69.8) and (155.1, 131.2, 94.6). Vapor held 93 occupied cells at each stage, with density sums of 819, 819 and 813.

The cached readbacks and final Overworld snapshot reported GL error zero. All 1,009 runtime file hashes matched after play, and the hidden client exited with zero foreground activations.

### Combined smoke and colored light on the entity interaction archive

The `selective-4dec30c-combined-corner` replay installed the `4dec30c` archive and entered `auram:planet` from the ordinary Overworld. All five lit FloodFill cells matched their flat controls byte for byte with both lighting backends. After lamp removal the sampled faces darkened. The largest remaining flat-to-planet difference was four green values with compute and zero with raster.

Both lighting configurations kept one furnace source and 45 occupied Vapor cells with the hatch sealed. Density summed to (376, 2, 2) on UP, EAST and SOUTH when the lamp was present and after removal. The sealed sample stayed zero and rose to 249 after opening the hatch, matching the flat controls. The furnace produced 13 iron ingots. All 1,009 installed runtime files retained their hashes. The GLA 4.6 Metal client returned to the Overworld with AuramBliss and Neo-Voxy active, reported GL error zero and exited without taking focus.

The selected-mods `selective-4dec30c-composite-and-cache` replay used the same archive with the live instance's saved Bliss options copied into the fixture. It captured the final Bliss image with Vapor enabled and disabled, both with and without the green lamp at the three-face corner. With the lamp lit, the visible plume gained 6.42 green values relative to red after subtracting the matching background captures. In the 184 plume pixels with nearly unchanged backgrounds, green rose by 1.39 values on average.

The replay then switched lighting to raster and moved the camera beyond the machine's near chunk. The center pixel used Voxy depth with no near surface. Removing and replacing the lamp changed the cached material from 196 to 0 and back to 196 in both the CPU and GPU reads. Vapor still occupied 93 cells in each capture. The hidden client returned to the Overworld with GL error zero, saved and exited without a foreground activation. All 1,009 runtime file hashes matched after exit.

### First-person items on the side and underside

Two reduced clients used the `4dec30c` archive on GLA 4.6 Metal. The player held magenta concrete in the right hand and cyan stained glass in the left. The replay compared framebuffer captures with the same held items present and with only their model draws suppressed. At the centers of UP, EAST and DOWN, the concrete stayed on the right in Bliss's solid hand pass and the glass stayed on the left in its translucent hand pass. The same passes drew the items in the ordinary Overworld control. Both models also appeared on all three faces with shaders disabled. The native replay returned to the Overworld, reloaded Bliss and saved without taking focus. All 1,009 runtime file hashes matched after exit.

### Optics Portals 0.1.8 and planet fields

The `selective-4dec30c-optics018` client used Optics Portals 0.1.8 and AuramBliss `c86e0c86` with the `4dec30c` Cubism archive's matched mods. The three-face furnace ran on GLA 4.6 Metal with compute lighting and Vapor. The final Bliss image with the green lamp gained 6.27 green values relative to red across the measured plume after subtracting the captures with the smoke draw suppressed.

With raster lighting, the distant furnace column was outside the full client chunk cache and Voxy supplied the center pixel's depth. Removing and replacing the lamp changed the sampled material from 196 to 0 and back to 196 on both CPU and GPU. Vapor held 94 occupied cells in all three snapshots. In the Overworld, the projected view changed 835 marker pixels from lime to magenta after an edit at the portal destination. The client reported GL error zero, saved and exited without taking focus. All 1,009 runtime file hashes matched after exit.

### Dedicated restart with Optics Portals 0.1.8

The `dedicated-4dec30c-optics018-restart` replay used Forge 47.4.10, the pinned optional archive and a disposable server save. The traveler walked UP to EAST and back in survival. In the same planet visit, the observer took the Overworld furnace into view, visited Twilight Forest and the Nether, and returned. The observer's Vapor source list followed each dimension while the traveler kept the planet furnace and did not create a new Vapor session on the fold.

Both clients rejoined after the server saved and restarted. The traveler's earlier disconnect and reconnect also used the same client process. The saved planet and its furnace came back after both reconnects. The traveler returned to the original Overworld coordinates and respawned there after dying on the planet. Both clients opened Voxy multiplayer streams with AuramBliss on GLA 4.6 Metal, and all snapshots reported GL error zero. Both server phases saved every dimension and exited. The hidden clients took no foreground focus. The stopped fixture matched 2,022 deployed file copies to the archive and pinned base mods.

### Neo-Voxy 0.4.71 smoke and cached lighting

In `selective-voxy071-core363-fields`, the reduced client used Cubism `ecdaab7`, Neo-Voxy 0.4.71-beta.1, and Core 1.0.363 from Auram `f09b7869`. The active Forge config disabled distant generation in `config/serverconfig`. The older instance and save config files enabled it. Voxy reported generation disabled and reused existing chunks.

The three-face furnace used compute FloodFill and Vapor on GLA 4.6 Metal. With the colored lamp present, the composited plume gained 6.168 green values relative to red after subtraction of the surrounding scene. After switching FloodFill to raster, the furnace column was outside the regular client chunk cache. The CPU and GPU both read lamp material 196, 0, and 196 when the lamp was removed and replaced. All three reads held 475 occupied Vapor cells. The center pixel took its packed opaque depth from Voxy.

The hidden client saved and exited after returning to the Overworld with AuramBliss and GL error zero. All 1,010 runtime files matched their installed hashes, and macOS recorded zero foreground activations. [Matched archive](AURAM_DEVELOPMENT.md#development-archive-for-forge-managed-voxy-settings)

### Neo-Voxy 0.4.70 smoke and cached lighting

In `selective-voxy070-core342-fields`, the reduced client used Neo-Voxy 0.4.70-beta.1 at `845b25a4` and Core 1.0.342 at `96baa6b8`. The server reported distant generation disabled and reused 493 saved chunks in its first report. The instance's `config/voxy-server.toml` disabled generation while the copied save's old config enabled it. All 81 Vapor classes matched Core 1.0.344 byte for byte.

On GLA 4.6 Metal, the three-face furnace used compute FloodFill and compute Vapor. The visible plume gained 6.175 green values relative to red after subtraction of the surrounding scene. After switching FloodFill to raster, the full furnace column stayed outside the regular client chunk cache. Cached lamp material read 196, 0 and 196 on both the CPU and GPU through removal and replacement. The field held 113 occupied cells through all three reads. Voxy supplied the opaque depth at the sampled pixel.

The ordinary Overworld portal showed the marker edit in 845 pixels within a 16×53 footprint. The final Overworld snapshot reported GL error zero. All 1,009 runtime files matched after the hidden client saved and exited, with zero foreground activations.

### Core 1.0.336 smoke and cached lighting

The reduced `selective-4dec30c-core336` client used the Optics 0.1.8 archive with a single replacement, the Core 1.0.336 jar built from `52919797`. Compute lighting and Vapor shaded the three-face furnace on GLA 4.6 Metal. After subtraction of the corresponding captures with the smoke draw suppressed, the lit plume gained an average of 6.32 green values relative to red.

With raster lighting and the far machine outside the near chunk cache, both CPU and GPU sampled the lamp as 196, 0, and 196 across removal and replacement. Vapor held 104 occupied cells at all three reads. The client returned to the Overworld with AuramBliss and Voxy bound, reported GL error zero, and exited without taking focus. All 1,009 runtime file hashes matched after exit.

### FloodFill through stained glass across UP and EAST

The `selective-0469-transmission` replay used Cubism `65e99fa`, Neo-Voxy 0.4.69-beta.1, Core 1.0.335, and AuramBliss on GLA 4.6 Metal. A sealed stone tunnel held a sea lantern at cube cell (61, 62, 0) on UP and a removable filter at (63, 62, 0) on EAST. The flat control translated the same blocks 128 cells up. The probe sampled the published FloodFill texture, the regular terrain occupancy atlas, and Voxy's LOD-0 material texture.

With both strips loaded, all seven sampled RGB values matched the flat control for the open tunnel, red stained glass, blue stained glass, and stone. At the first cell after the filter, the open tunnel measured (45, 95, 126), red glass measured (100, 6, 8), blue glass measured (1, 1, 123), and stone measured (0, 0, 0). The two occupancy producers agreed on material IDs 315 for red glass, 303 for blue glass, and 1 for stone.

The follow-up `selective-0469-transmission-settled` reopened the same copied save. From the distant camera, the EAST filter column was absent from the full client chunk cache. The UP lantern column remained resident, but both the lantern and filter cells read zero in the regular occupancy atlas. Voxy supplied their materials to FloodFill. The probe checked actual chunk objects because `ClientLevel.hasChunk` returns true regardless of residency.

The settled compute readings matched the flat control at all seven cells. The initial far replay sampled blue material while downstream light was still red. On the repeat, the first downstream blue sample read (2, 1, 122), then settled at (1, 1, 123). Removing the lantern cleared all seven samples. With the red filter in place, returning the lantern restored (100, 6, 8) at the first downstream cell.

Raster FloodFill matched the compute results for blue glass and stone. With red glass, the largest difference from the flat compute control was one green value. Both clients returned to the Overworld with AuramBliss active and GL error zero. All 1,009 runtime hashes matched in each replay, and macOS recorded zero foreground activations.

### Directional FloodFill through slabs on EAST

The `selective-0469-directional` replay used the same archive and the sealed tunnel from the stained-glass test. The flat control turned the tunnel upright so that light entered the slab along its local up axis in both worlds. On the planet, EAST's local up points along positive cube X. The sea lantern remained on UP and the slab occupied cube cell (63, 62, 0) on EAST.

All seven sampled RGB values matched byte for byte across the flat control, the loaded planet chunks, and the cached planet samples for both FloodFill backends.

| Filter | Cell before filter | Filter cell | Cell after filter |
| --- | --- | --- | --- |
| Air | (76, 161, 212) | (60, 128, 169) | (45, 95, 126) |
| Top slab | (76, 160, 211) | (47, 98, 129) | (0, 0, 0) |
| Bottom slab | (76, 160, 211) | (0, 0, 0) | (0, 0, 0) |

The regular atlas and Voxy agreed on material IDs 407 and 408 when the EAST column was resident. From the distant camera, the full client cache had no EAST filter column and the regular atlas read zero at the filter and source. Voxy supplied the correct slab and lantern IDs. The replay covers one UP/EAST tunnel with light entering from UP. All 18 samples and the final Overworld view reported GL error zero. All 1,009 runtime hashes matched after play, and the client exited without a foreground activation.

### Water handoff on the folded contact archive

The `selective-0469-contact-water-handoff` replay used Cubism `3bf4283`, Neo-Voxy 0.4.69-beta.1, Core 1.0.335, and AuramBliss `b718bbd` on GLA 4.6 Metal. From UP the camera looked into an EAST basin. With the EAST regular mesh held out of both submission and coverage, Voxy drew the basin floor and a separate water front. The water front survived a resize from 1276×717 to 1024×576. Draining the basin made the two depths equal. Refilling restored the front depth, which persisted through a Bliss reload.

Releasing the EAST mesh restored regular depth at the center pixel and cleared both Voxy depths there. The view returned to the Overworld with AuramBliss active and GL error zero. All 1,009 runtime file hashes matched after play.

The `selective-0469-water-view-depth` replay inverted the actual regular and Voxy projection matrices before comparing depth. At 85% render scale, two center samples placed the opaque floor at 60.15–60.34 blocks through the regular renderer and 60.20–60.39 blocks through Voxy. Voxy placed the water front at 49.80–49.95 blocks. The sampled Voxy near plane dropped from 16 blocks to 0.05 while the regular mesh was withheld. These samples cover one basin and camera position.

The follow-up `selective-0469-water-glass-view-depth` also read the regular depth after translucency. Two regular samples put the water front at 49.66–49.81 blocks. The two Voxy samples measured 50.00 blocks. After draining, Voxy measured 60.08 blocks for both the front and the floor.

With the EAST regular mesh still withheld, placing white stained glass brought the Voxy front back to 49.56 blocks. The opaque floor measured 60.27 blocks. After removal, the four sampled Voxy cache cells read air and both center depths measured 60.15 blocks. Direct texture reads found zero pixels with a nearer translucent depth in the central 96×96 region after removal.

The glass probe initially waited for a 0.01 normalized-depth gap from the older projection. The largest gap with the glass present was 0.000182. The follow-up controller continued the same client using the published cache states and depth separation. The client returned to the Overworld with AuramBliss active and GL error zero. All 1,009 runtime file hashes matched, and macOS reported no activation of the test client.

### Cached fields on Neo-Voxy 0.4.68 and Optics Portals 0.1.5

The `selective-0468-optics015-water` replay used Cubism `f46a841`, AuramCore 1.0.335, Neo-Voxy 0.4.68-beta.1, and the revised AuramBliss files committed at `b718bbd`. The client loaded Malum 1.6.7 and Optics Portals 0.1.5 and ran Neo-Voxy's Iris pipeline on GLA 4.6 Metal. Plain glass still used the native cutout model. The replay exercised cached water, draining, regular chunks returning after the hold, and shader reload.

The EAST furnace column was outside the regular client chunk cache at all three field samples. Removing and replacing the lamp changed the cached material on the CPU and GPU from 196 to 0 and back to 196. The 260³ Vapor texture held 93 occupied cells throughout. Density sums were 819, 813 and 819. The lamp crop averaged RGB (163.7, 139.0, 92.4), (114.7, 101.6, 69.9) and (162.8, 138.1, 93.2). The field readbacks all reported GL error zero.

After returning to the ordinary Overworld, the Optics aperture showed the lime-to-magenta wool edit at 846 pixels inside the 16×53 marker. The final Overworld snapshot reported GL error zero. The hidden client exited with zero foreground activations. This replay used the plain portal edge.

### Cached fields on Neo-Voxy 0.4.67 and Core 1.0.333

The `selective-0467-core333-depth-light-portal` and `selective-0467-core333-raster` replays used Cubism `277bf8f`, the planet builds of Neo-Voxy 0.4.67-beta.1 and AuramCore 1.0.333, and Optics Portals 0.1.4. Both used 16 selected jars, including the readback mod. Neo-Voxy bound the Iris pipeline on GLA 4.6 Metal and used a 1085×609 framebuffer in a 1276×717 window.

With the EAST regular column held, cached water wrote a distinct front depth. Draining the basin made the front and opaque depths agree. Plain glass used the native Voxy cutout model. White stained glass used the translucent model and wrote a separate front depth at 2,627 pixels in the 96×96 probe region. The largest separation was 0.058361. Removing the stained glass cleared the separation at all sampled pixels. Releasing the regular column and reloading Bliss restored regular depth in the compute replay.

The EAST furnace column remained outside the full client chunk cache during the lamp edits. The cached lamp's CPU and GPU material reads returned 196, 0, and 196 after removal and replacement. The fixed 14×12 crop around the lamp measured these mean RGB values.

| FloodFill backend | Lamp lit | Lamp removed | Lamp replaced |
| --- | --- | --- | --- |
| OpenGL compute | (164.8, 140.1, 93.9) | (114.6, 101.6, 70.5) | (166.0, 141.0, 94.4) |
| Raster | (166.5, 141.6, 94.1) | (118.3, 104.2, 69.8) | (156.5, 132.5, 95.4) |

Vapor used OpenGL compute in both runs. The 260³ texture held 93 occupied cells throughout the edits, with density sums of 819, 819, and 813. The depth and field readbacks reported GL error zero. The Overworld portal showed 846 lime-to-magenta pixels within the 16×53 wool marker. Both clients exited with zero foreground activations.

The first phase of `dedicated-0467-core333` used the same runtime artifacts with Create Aeronautics 1.3.5 and Sable 2.0.5-port.1 on a reduced Forge server. The traveler entered the planet and received exactly one furnace source from EAST at (578, 71, 0). The simultaneous first-join observer in Auram Zero reported an empty source list and no planet layout or map. Reading the observer left the traveler's planet Vapor session intact. The replay's origin confirmation left the observer in Zero. This phase establishes dimension isolation at first join. The origin transition needs a separate replay that observes the server's origin preparation state.

The `dedicated-0467-core333-resume` replay reopened that dedicated save from a copy. The traveler reconnected on the planet and recovered its layout, orbital map, and single furnace source. The second client reached the connection screen at the end of the harness's startup deadline. This run ended before the survival walking and concurrent return checks. The next replay allows client startup to finish before measuring the connection timeout and uses the saved Voxy data to reduce background generation.

Both clients joined in `dedicated-0467-core333-reduced`. A survival walk from UP to EAST reached the server's expected location. The traveler kept the same Vapor session and EAST furnace while the observer kept its Overworld session and furnace. On the return walk the client reached UP at (59.36, 81, 0.5). The server's player data after shutdown recorded (59.10, 81, 0.5), inside the expected receiving area. The single reverse-position query produced no marker, so the harness stopped before the post-walk checks and reconnect phase. The retry checks the receiving area repeatedly while the server processes the final movement packets.

The headless `crossing-277bf8f-0467-matched` replay extracted the Cubism jar and flat planet datapack from the committed archive. The server confirmed all 34 marker positions, covering both directions at 12 edges, eight corners, orbit, and re-entry. These markers exercise server seam transforms. The survival walking and camera checks use clients.

### Cached fields on Neo-Voxy 0.4.65

The selective `selective-0465-depth-light-portal` replay used Cubism `10f7607`, Core 1.0.328, Neo-Voxy `3387dc5`, Optics Portals 0.1.3 and AuramBliss `0f615ef`. On the M4 Max, Neo-Voxy bound the Iris pipeline on GLA 4.6 Metal with a 1085×609 Voxy framebuffer in a 1276×717 window.

With the EAST regular section held, the packed center sample read 0.735579 for cached opaque depth and 0.680257 for the front of the water. Draining brought both depths to 0.735579. The glass fixture produced distinct depths at 1,119 pixels in a 96×96 region, with a maximum separation of 0.058221. Removing the glass cleared all of those differences. Releasing the regular section and reloading Bliss restored regular depth.

The EAST furnace column was outside the full client chunk cache at all three lamp reads. OpenGL compute ran both FloodFill and Vapor. The lamp material read 196, 0 and 196 on the CPU and GPU through removal and replacement. The 14×12 lamp crop averaged RGB (164.6, 140.0, 93.9), (113.7, 100.7, 70.3) and (166.5, 141.6, 95.0). Vapor kept 93 occupied cells with density sums of 819, 819 and 813. The field readbacks reported GL error zero.

In the ordinary Overworld, the portal showed the lime-to-magenta wool edit. All 845 pixels that gained at least 19 red and 13 blue levels and lost at least 19 green levels were in the marker's 16×53 footprint. The final Overworld snapshot reported GL error zero. macOS recorded zero foreground activations.

The selective `selective-0465-raster-fields` replay used the packaged archive and forced raster FloodFill at 256³. Vapor kept the OpenGL compute backend. The cached lamp's CPU and GPU reads again returned 196, 0 and 196. The same lamp crop averaged RGB (165.9, 141.2, 93.9), (120.0, 105.5, 69.5) and (156.9, 132.8, 93.7). Vapor kept 93 occupied cells with density sums of 819, 819 and 813. The Overworld return and the GPU readbacks reported GL error zero.

### Cached fields on Neo-Voxy 0.4.64

The `depth-history-0464-fields` replay used Cubism `f33c66c`, Core 1.0.328, Neo-Voxy `c5bce10` and AuramBliss `476159d8`. Neo-Voxy bound its Iris pipeline on GLA 4.6 Metal. The glass probe found 989 pixels with distinct front and opaque depths in a 96×96 region. The largest depth separation was 0.058128. Removing the glass cleared that separation from every pixel. Releasing the held EAST mesh and reloading AuramBliss restored near depth.

With the source chunk absent from the full client cache, the EAST lamp's CPU and GPU material read 196, 0 and 196 through removal and replacement. The 14×12 lamp crop averaged RGB (164.7, 139.9, 93.5), (113.1, 100.3, 70.4) and (158.1, 133.8, 94.4). OpenGL compute Vapor held 93 occupied cells and a density sum of 819 through all three reads. Every read reported GL error zero.

The Overworld portal showed the wool edit in 847 pixels inside the 16×53 marker. This replay used Optics Portals 0.1.2, whose Voxy integration calls the standard portal draws. Cropped draws and held views need a compatible Optics runtime and their own fixture. The final Overworld snapshot reported GL error zero. macOS recorded zero foreground activations.

The selective `selective-raster-0464-fields` replay used the final archive with Cubism `10f7607` and forced raster FloodFill at 256³. OpenGL compute still ran Vapor. CPU and GPU material reads returned 196, 0 and 196 for the cached lamp. The same lamp crop averaged RGB (166.7, 141.6, 94.1), (115.8, 102.3, 70.2) and (155.5, 131.4, 94.8). Vapor held 93 occupied cells with density sums of 819, 819 and 815. The readbacks and final Overworld snapshot reported GL error zero. The client exited with zero foreground activations.

### Sound across UP/EAST

The `folded-audio-0463-matched-control` server emitted a block sound and an entity sound at EAST storage (578.5, 73.5, 2.5) while the listener stood on UP. Neither sound reached an OpenAL channel. The ordinary Overworld point sound reached its channel at (2.5, 174.5, 2.5). Both positional loops kept their EAST storage coordinates while the fixture teleported the listener from UP to EAST and back.

In `folded-audio-0463-candidate`, with Sable 2.0.5-port.1 and Sound Physics Remastered 1.5.1 installed, both EAST emissions reached OpenAL at (65.5, 70.5, 2.5) in the UP listener's frame. A stationary loop moved to the EAST storage coordinates when the listener crossed and back to the UP image on return. The same OpenAL channel remained active. A ticking loop also followed its changing Z coordinate through the turns. A third channel kept its listener-relative flag and its original coordinates at all three stops. The ordinary point sound matched the control. The probe used OpenAL's No Output device and all reads reported audio error zero. The reobfuscated Cubism jar had SHA-256 `98cadcde8f124d08cc9692172ff2ba7f6421d691eb8e2bf60d5c5d9c240123a2`.

The same client returned to the Overworld, reloaded AuramBliss with FloodFill disabled, and captured the Optics portal view with Neo-Voxy's Iris pipeline active and GL error zero. macOS recorded zero foreground activations.

The full-pack `kit-0463-folded-audio-full` replay reproduced a second problem with Cubism `ea31219`. The ordinary point sound and listener-relative loop played. Dynamic Surroundings 0.3.3 pruned the cross-fold one-shots and positional loops because it compared their storage positions to the listener's storage position before Cubism positioned their channels.

Cubism now measures that pruning distance in the listener's face. In `kit-0463-audio-pruning-fix`, Dynamic Surroundings kept pruning enabled. The EAST entity sound reached OpenAL at (65.5, 70.5, 2.5) from UP. The fixture teleported the listener from UP to EAST and back. The fixed and moving loops kept their channels and moved to the expected positions at each stop. The ordinary sound and relative loop matched the control. The block one-shot still had no OpenAL channel in that run. The full-pack client exited with zero foreground activations and reported GL error zero after returning to the Overworld and reloading AuramBliss with FloodFill disabled. The reobfuscated jar SHA-256 was `405c0e42b2373a05abed36f18e46731705cc1fdc855a3d112ce4032c6db7de9a`.

The follow-up traced both positional packets to the client's Forge sound event. Flerovium 1.2.17 applied a second distance check before that client created the sound instance. Cubism `10f7607` uses the same folded distance for this check. The `kit-0464-full-audio-filters` replay used the full Auram `ef3b9bf7` mod set and Neo-Voxy 0.4.64. EAST amethyst and calcite block sounds and the EAST entity sound reached OpenAL at (65.5, 70.5, 2.5). The ordinary point sound matched the control. Three loops kept their channel IDs through UP, EAST and the return to UP. The stationary and moving loops followed the listener's frame. The relative loop kept its position and relative flag.

All OpenAL reads reported error zero on the No Output device. Dynamic Surroundings pruning stayed enabled. The client returned to the Overworld with AuramBliss active, reloaded with FloodFill disabled and reported GL error zero. macOS recorded zero foreground activations. All 983 installed runtime files matched the archive after the replay. The exact Cubism jar also passed all 34 dedicated crossing checks and rebuilt byte for byte with SHA-256 `73337123813bca735dd3716b6b7c1f24d7819ae925e4d02a9bcbce1b8706825f`.

## Mouse control in a shaft and above corners

On Cubism `4601d6f`, a 6° downward mouse input in a one-block shaft on WEST produced 6° of upward motion on screen. Against the wall, a pure pitch input moved the view sideways by 5.16°. Holding W above the UP/EAST/SOUTH corner at Y 168 flipped the screen’s up direction by 180° with the mouse still. The camera rolled with gravity while mouse input used the storage axes. In flight the changing horizon could pass through the look direction and reverse the forward heading.

The `planet-look-v2` and `planet-look-v2-edges` replays used jar SHA-256 `74244898c36e1ce27ddd8cc311c710047944f5d8a0adf52bbf73b7697d9bf1ed`. Both used reduced Forge 47.4.10 instances with AuramBliss on GLA 4.6 Metal, installed Neo-Voxy `62fddfc2…` on its Iris pipeline, Core 1.0.410 with compute Vapor, JEI, Smooth Third Person Camera and Shoulder Surfing in first person. The probe sent deltas through the local player’s `turn` method and recorded Forge’s final camera angles. It compared look and screen up in cube coordinates across storage changes.

- In the shaft, the sign of both mouse axes matched the screen on foot and in creative flight. The 6° pitch steps away from the limits were accurate to 0.000004°. The largest sideways error during pure pitch, including sweeps to the limits, was 0.000112°. Starting at (1920.5, 10.8, −2.5), the player looked up and held Space alone. The server confirmed the exit and the player reached Y 70.58.
- The server confirmed both walking directions across UP/EAST and both directions of creative flight across all 12 edges. Screen up changed by at most 1.20° at the walking handoffs and 1.38° at the 24 flight handoffs. Four UP/EAST crossings at the ±89.9° pitch limits stayed within 0.61° at handoff.
- At Y 168, all eight corner routes switched face once. Screen up changed by at most 0.59° at those switches. The original diagonal flight peaked at 0.60° between frames. Four additional diagonal runs included steering and a return approach. Their largest step was 5.99° or less over nearly five blocks of movement between samples.

Both clients returned to Atum with ordinary mouse response. Across 5,897 sampled frames and 74 hidden snapshots, the runs recorded zero foreground activations and all snapshots read GL error zero. Each launch logged the same early `GL_INVALID_VALUE in glTexImage2D` as the baseline before the integrated server started. These runs covered first-person walking and creative flight. Mounted, detached third-person and elytra views still need separate checks with these changes.
