# Auram planet rendering costs on the M4 Max

FPS benchmarking is paused while other clients are loading the CPU. These are measurements of the recorded builds and routes. The Neo-Voxy 0.4.64 archive has separate functional replay results. [Renderer verification](AURAM_RENDER_VERIFICATION.md#cached-fields-on-neo-voxy-0464)

Two sequential hidden full-pack clients followed the same route in separate copies of the surveyed ocean save, seed 84756342. Each stationary and moving window contains 90 frames. The client ran Forge 47.4.10 and GLA on Metal, with AuramBliss at 1280×720, five chunks of near render distance, simulation distance five, vsync off and a 120 FPS cap. The moving window displaced the observer four blocks in X and turned the camera 12 degrees. The ordinary control used Kitchen Sink. The planet route used a furnace, glowstone and the same center, edge, corner and SPACE camera positions for each effect setting.

The first launch cleared Voxy caches. The second used the first run’s 35 world cache files and five server cache files. File-name and content digests matched before the second client joined. Neither run had an instance-level `.voxy` directory at that point. Each route warms its own caches as the player travels, so later positions include earlier visits. The survey region files existed at both starts. These measurements describe cold and warm *launches*.

## Frame and render-thread times

Each cell reports median / p95 milliseconds. “Both” enables the pack’s FloodFill and volumetric Vapor options with Voxy rendering enabled. “No Vapor” switches off the shader option. “No FloodFill” switches off LPV lighting. “No Voxy draw” disables the Voxy renderer while its ingest service can still process chunks. The probe read the active flags in every scene.

### Cold launch

| Scene | Frame still | Frame moving | CPU still | CPU moving | Server mean tick (ms) | Chunks received |
|---|---:|---:|---:|---:|---:|---:|
| ordinary | 22.2 / 48.3 | 45.2 / 95.2 | 21.6 / 47.2 | 36.8 / 93.6 | 19.8 | 0 |
| Both · center | 36.1 / 127.4 | 34.3 / 67.0 | 34.9 / 126.8 | 33.6 / 66.6 | 86.8 | 62 |
| Both · edge | 29.0 / 40.1 | 31.1 / 48.6 | 27.3 / 35.0 | 30.5 / 44.2 | 16.8 | 34 |
| Both · corner | 30.5 / 39.5 | 22.1 / 35.8 | 30.0 / 36.6 | 21.8 / 31.2 | 12.3 | 7 |
| Both · orbit | 15.9 / 24.6 | 16.2 / 23.4 | 15.4 / 21.9 | 15.7 / 23.0 | 5.2 | 27 |
| No Vapor · center | 25.6 / 38.6 | 25.0 / 38.3 | 24.7 / 29.4 | 23.9 / 30.2 | 61.1 | 21 |
| No Vapor · edge | 20.9 / 25.9 | 21.8 / 34.5 | 20.1 / 25.3 | 20.8 / 27.1 | 13.4 | 0 |
| No Vapor · corner | 19.0 / 25.4 | 21.4 / 30.2 | 18.3 / 22.3 | 19.9 / 25.3 | 13.6 | 0 |
| No Vapor · orbit | 13.0 / 25.9 | 13.7 / 25.6 | 12.4 / 15.8 | 13.4 / 18.5 | 5.1 | 13 |
| No FloodFill · center | 18.3 / 26.6 | 22.6 / 35.7 | 17.9 / 24.7 | 21.0 / 26.6 | 28.2 | 0 |
| No FloodFill · edge | 11.2 / 18.1 | 13.1 / 22.3 | 10.7 / 16.8 | 12.7 / 19.6 | 10.9 | 0 |
| No FloodFill · corner | 12.6 / 21.3 | 14.5 / 22.1 | 11.5 / 16.4 | 14.0 / 21.1 | 10.5 | 0 |
| No FloodFill · orbit | 9.5 / 20.3 | 8.9 / 16.2 | 9.2 / 12.6 | 8.5 / 13.8 | 4.0 | 13 |
| No Voxy draw · center | 17.8 / 30.9 | 16.1 / 27.0 | 16.5 / 21.3 | 15.2 / 21.8 | 72.7 | 191 |
| No Voxy draw · edge | 13.6 / 24.4 | 13.8 / 26.3 | 13.2 / 18.6 | 13.1 / 21.2 | 45.8 | 0 |
| No Voxy draw · corner | 13.1 / 24.8 | 13.0 / 20.7 | 12.2 / 16.8 | 12.2 / 16.7 | 40.7 | 0 |
| No Voxy draw · orbit | 9.2 / 13.9 | 8.7 / 19.6 | 8.1 / 11.1 | 7.8 / 12.7 | 9.0 | 13 |

### Warm launch

| Scene | Frame still | Frame moving | CPU still | CPU moving | Server mean tick (ms) | Chunks received |
|---|---:|---:|---:|---:|---:|---:|
| ordinary | 20.2 / 37.8 | 20.8 / 30.4 | 20.0 / 28.9 | 20.2 / 27.6 | 8.1 | 0 |
| Both · center | 38.1 / 51.3 | 47.4 / 67.9 | 33.8 / 46.9 | 44.5 / 61.3 | 82.9 | 26 |
| Both · edge | 41.8 / 54.8 | 29.0 / 39.3 | 40.9 / 46.9 | 27.8 / 35.1 | 31.3 | 11 |
| Both · corner | 24.0 / 101.9 | 24.8 / 37.2 | 22.4 / 95.3 | 23.1 / 31.5 | 38.6 | 38 |
| Both · orbit | 18.8 / 31.0 | 19.0 / 31.1 | 15.5 / 21.4 | 16.2 / 23.8 | 37.2 | 60 |
| No Vapor · center | 25.0 / 36.8 | 26.0 / 39.5 | 24.1 / 29.6 | 24.8 / 31.0 | 51.2 | 6 |
| No Vapor · edge | 21.6 / 31.6 | 23.4 / 33.4 | 20.8 / 25.6 | 21.8 / 27.4 | 15.7 | 0 |
| No Vapor · corner | 20.0 / 32.0 | 20.8 / 33.7 | 19.4 / 24.9 | 19.8 / 25.4 | 16.0 | 0 |
| No Vapor · orbit | 13.8 / 24.4 | 15.4 / 25.7 | 13.0 / 16.5 | 13.9 / 18.3 | 6.1 | 13 |
| No FloodFill · center | 20.8 / 33.1 | 22.5 / 37.4 | 19.6 / 24.1 | 20.6 / 27.1 | 85.7 | 342 |
| No FloodFill · edge | 18.7 / 32.3 | 18.5 / 32.4 | 16.9 / 23.8 | 17.8 / 25.2 | 30.0 | 0 |
| No FloodFill · corner | 12.6 / 21.2 | 14.1 / 23.8 | 11.4 / 16.7 | 13.2 / 22.5 | 35.4 | 0 |
| No FloodFill · orbit | 12.4 / 23.4 | 12.6 / 23.7 | 10.9 / 15.4 | 11.2 / 16.0 | 11.4 | 13 |
| No Voxy draw · center | 10.4 / 22.7 | 20.0 / 30.0 | 7.3 / 11.5 | 16.7 / 22.0 | 78.0 | 311 |
| No Voxy draw · edge | 14.8 / 25.4 | 16.4 / 27.7 | 13.0 / 19.4 | 13.8 / 19.9 | 84.2 | 35 |
| No Voxy draw · corner | 14.2 / 26.0 | 14.3 / 25.6 | 13.2 / 18.0 | 13.1 / 19.4 | 102.4 | 0 |
| No Voxy draw · orbit | 9.3 / 21.4 | 10.3 / 21.0 | 8.3 / 11.9 | 8.4 / 12.6 | 22.0 | 43 |

Server values are Forge’s overall mean tick time reported after each pair of windows. Chunk counts span both windows and the short gap between them. The render-thread metric is Java thread CPU time. GLA returned zero for LPV GPU timer queries. A separate Metal trace of the ocean survey is described in the [render verification](AURAM_RENDER_VERIFICATION.md).

## Field allocation and queues

The probe queried the light volume’s two light textures, occupancy and palette, the published Vapor texture and the allocated buffers used by Vapor compute. Values below are the observed ranges in bytes over both runs. Queue entries are endpoint samples and can miss bursts between samples.

| Setting | LPV textures | Vapor texture | Vapor compute buffers | Voxy ingest tasks | Pending Vapor inputs |
|---|---:|---:|---:|---:|---:|
| Ordinary | 168,312,832 | 70,304,000 | 0 | 0 | 0 |
| Both | 168,312,832 | 70,304,000 | 15,851,248–18,603,760 | 0 | 0–1 |
| No Vapor | 168,312,832 | 70,304,000 | 0 | 0 | 0 |
| No FloodFill | 0 | 70,304,000 | 13,246,192–15,851,248 | 0 | 0–2 |
| No Voxy draw | 168,312,832 | 70,304,000 | 15,851,248 | 0–587 | 0–1 |

All 68 frame windows and the endpoint reads reported GL error zero. The memory totals cover the named resources. Terrain meshes, Voxy cache storage, shader attachments and driver allocation overhead fall outside those totals. Raw logs and frame profiles are in `ocean-cost-cold` and `ocean-cost-warm` under the replay cache. Both used the saved-height orbital build and matched companion jars listed in the [orbital replay](AURAM_RENDER_VERIFICATION.md#orbital-surface-from-the-surveyed-save).

## Separate client starts for each cache state

Each row used a separate full-pack client and integrated server, the saved-height orbital build, a five-chunk near distance and both effects enabled. Cold starts removed the disposable client's and server's Voxy caches. Each warm start copied only the Voxy caches from its matching cold run. Both started from the same terrain save. After arrival, each client recorded 90 stationary frames and 90 moving frames, then returned to the ordinary Overworld. Frame and render-thread CPU times are median / p95 in milliseconds.

| Scene | Voxy cache | Frame still | Frame moving | CPU still | CPU moving | Mean server tick (ms) | Chunks received |
|---|---|---:|---:|---:|---:|---:|---:|
| center | cold | 24.7 / 37.6 | 26.7 / 41.2 | 21.7 / 27.9 | 23.9 / 31.4 | 76.5 | 0 |
| center | warm | 32.5 / 96.0 | 35.6 / 93.1 | 25.1 / 78.6 | 24.2 / 71.4 | 755.7 | 0 |
| edge | cold | 27.2 / 75.3 | 38.4 / 50.7 | 26.0 / 54.5 | 36.2 / 43.7 | 59.3 | 215 |
| edge | warm | 41.5 / 103.9 | 38.7 / 55.1 | 37.1 / 96.8 | 34.3 / 46.0 | 92.8 | 0 |
| corner | cold | 28.9 / 58.4 | 30.9 / 53.5 | 23.3 / 31.0 | 23.4 / 29.4 | 378.3 | 0 |
| corner | warm | 21.0 / 34.9 | 21.6 / 37.5 | 17.3 / 24.8 | 18.3 / 27.4 | 65.9 | 0 |
| orbit | cold | 24.4 / 43.9 | 22.2 / 97.5 | 22.7 / 34.2 | 20.6 / 93.0 | 6.8 | 13 |
| orbit | warm | 35.3 / 109.6 | 42.2 / 140.6 | 34.0 / 108.6 | 39.2 / 117.4 | 9.7 | 13 |

Other graphics or QA workloads overlapped parts of this sweep, including the center, warm edge and corner runs. The warm center server reported 755.7 ms mean ticks and 1.32 TPS. These measurements describe those launches. They do not isolate the effect of cache warmth or establish a release budget. The orbit server reported 20 TPS on both launches. Each frame window returned GL error zero. Endpoint queue counts, allocation sizes and raw samples are in the corresponding `isolated-<scene>-<state>` replay directory.

## Selected Auram settings, separate 90-frame windows

These clients copied the pack’s selected settings. Each launch used three near chunks, a Voxy section distance of 64, AuramBliss, Cubism `447e0ff` and Neo-Voxy `93551205`. The moving camera advanced four blocks on X. Frame and render-thread CPU samples are milliseconds. Server tick figures cover ticks completed inside the corresponding frame window, with the number of ticks in parentheses. Tick p95 uses the nearest rank in the sorted samples. Chunk counts are packets received between the scene’s start and end probes.

| Scene | Cache | Frame still median / p95 | Frame moving median / p95 | CPU still median / p95 | CPU moving median / p95 | Tick still median / p95 (n) | Tick moving median / p95 (n) | Chunks received |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| flat | cold | 13.59 / 27.12 | 16.92 / 31.27 | 13.10 / 20.95 | 15.91 / 24.60 | 6.26 / 7.65 (33) | 7.97 / 11.74 (38) | 0 |
| flat | warm | 19.96 / 30.77 | 23.20 / 35.30 | 16.61 / 26.01 | 20.67 / 27.32 | 24.31 / 59.26 (34) | 41.91 / 144.65 (25) | 0 |
| center | cold | 27.70 / 62.10 | 33.74 / 57.55 | 27.20 / 60.87 | 32.10 / 53.66 | 11.23 / 171.22 (73) | 15.31 / 102.77 (68) | 70 |
| center | warm | 38.59 / 53.31 | 33.94 / 44.64 | 36.05 / 43.83 | 32.61 / 41.39 | 35.60 / 320.49 (37) | 30.63 / 264.31 (39) | 0 |
| edge | cold | 24.57 / 39.49 | 27.23 / 45.23 | 24.28 / 37.21 | 26.58 / 39.87 | 12.10 / 75.98 (48) | 11.73 / 51.73 (52) | 0 |
| edge | warm | 28.23 / 43.86 | 31.81 / 60.38 | 26.32 / 35.37 | 30.68 / 55.21 | 55.92 / 154.76 (39) | 33.99 / 155.61 (43) | 11 |
| corner | cold | 22.29 / 39.38 | 25.49 / 40.63 | 20.93 / 29.02 | 24.91 / 32.87 | 23.56 / 171.41 (40) | 11.62 / 124.79 (48) | 78 |
| corner | warm | 32.67 / 52.03 | 33.19 / 50.84 | 31.07 / 45.13 | 31.25 / 39.41 | 31.37 / 126.46 (51) | 81.41 / 164.12 (32) | 71 |
| orbit | cold | 21.76 / 93.04 | 18.61 / 104.77 | 19.82 / 91.17 | 18.16 / 104.49 | 10.13 / 41.55 (67) | 7.43 / 11.58 (75) | 9 |
| orbit | warm | 25.96 / 40.28 | 21.55 / 94.79 | 22.16 / 32.10 | 19.79 / 92.20 | 10.07 / 52.84 (52) | 7.60 / 14.86 (60) | 9 |

The two flat launches finished their measured windows before the comparator server started. Dedicated gameplay QA overlapped the cold and warm center and edge windows. Those numbers include that host load. The flat endpoints reported zero Voxy ingest and queued Vapor work. At cold center the start and end probes reported zero Voxy ingest and 1 then 0 queued Vapor updates. Both flat runs and both center runs reported GL error zero. Full frame and CPU samples, server tick arrays, and allocation counts are in the corresponding `selected-cost-<scene>-<cache>` replay directories.

At the warm edge the client received eleven chunk packets between endpoint reads. Voxy reported zero ingest backlog and Vapor reported zero pending updates at both endpoints. Vapor buffer allocation grew from zero to 15,851,248 bytes. The LPV allocation stayed at 168,312,832 bytes and the Vapor texture at 70,304,000 bytes. Both endpoints reported GL error zero.

At the corner, the cold run received 78 chunk packets and the warm run received 71. The cold windows overlapped the dedicated sculk replay. On the warm moving path, 32 measured ticks had a median of 81.41 ms, above the 50 ms available per tick at 20 TPS. The warm endpoints reported zero pending Vapor updates, zero Voxy ingest backlog and GL error zero.

At cold orbit the camera moved four blocks along X. Both endpoints reported active LOD, LPV and Vapor, zero Voxy ingest backlog and zero queued Vapor updates. The LPV and Vapor textures occupied 168,312,832 and 70,304,000 bytes respectively, with no Vapor buffer allocation. Both reads reported GL error zero. A dedicated Create train rehearsal overlapped the stationary sample and was saving or shutting down around the start of the moving sample. The warm orbit run also received nine chunk packets and recorded the same LPV and Vapor allocations and empty queues at its endpoints. Warm moving frame p95 was 94.79 ms, with 92.20 ms of render-thread CPU at p95. The 60 server ticks in that window had a p95 of 14.86 ms. The separate water reflection client finished before the warm orbit windows.

### Repeat at the face center

The repeat used the same benchmark build and camera path as the table above. The client moved four blocks in planet storage X. Other dedicated gameplay runs finished before each timed window. The cold moving window recorded a 101.59 ms p95 frame and 101.01 ms p95 render-thread CPU time. With the cache carried over, those values were 51.68 and 41.70 ms. Server tick p95 exceeded 140 ms in all four windows. The two endpoint probes reported zero Voxy ingest backlog, zero queued Vapor updates and GL error zero in both launches.

| Cache | Still frame median / p95 (ms) | Moving frame | Still render CPU | Moving render CPU | Still server tick (count) | Moving server tick (count) | Chunks received |
|---|---|---|---|---|---|---|---:|
| Cold | 23.84 / 55.85 | 43.09 / 101.59 | 20.58 / 44.53 | 39.29 / 101.01 | 49.67 / 203.22 (31) | 31.88 / 148.58 (85) | 27 |
| Warm | 30.71 / 44.41 | 39.18 / 51.68 | 28.38 / 35.42 | 35.09 / 41.70 | 11.65 / 149.28 (74) | 33.98 / 157.02 (58) | 70 |

### Repeat at the cold edge

On the four-block edge path, frame median / p95 rose from 34.14 / 91.39 ms while stationary to 49.29 / 140.37 ms while moving. Render-thread CPU rose from 31.65 / 86.82 to 48.12 / 135.72 ms. The 47 stationary server ticks measured 63.07 / 169.08 ms and the 65 moving ticks measured 55.57 / 230.63 ms. The client received 62 chunk packets between reads. Both endpoints reported active LOD, LPV and Vapor, zero queued ingest and Vapor work, and GL error zero. The client allocated 18,079,472 bytes of Vapor buffers by the second read. These are measurements of the benchmark build on a shared development machine.

The warm edge repeat received 16 chunk packets. Stationary frame median / p95 was 30.37 / 37.01 ms and moving frame median / p95 was 29.78 / 47.60 ms. Render-thread CPU measured 28.92 / 35.77 and 28.80 / 47.01 ms respectively. The 67 stationary server ticks measured 18.75 / 81.26 ms. The 55 moving ticks measured 34.42 / 132.18 ms. Voxy reported zero ingest backlog at both endpoints. Vapor had one update pending at the second read, with 15,851,248 bytes of buffers allocated. Both endpoints returned GL error zero. The regional-biome dedicated server had finished its reopen before these timed windows.

### Repeat at the three-face corner

The cold repeat used the same benchmark build and four-block path. The dedicated phantom server and probe build finished before the timed windows. The camera moved from (51.5, 71.62, 51.5) to (55.5, 71.62, 51.5). The client received zero additional chunk packets between the two reads. At both endpoints Voxy, LPV and Vapor were active, Voxy and Vapor reported empty queues, and the GL error was zero. The server recorded only 15 ticks in the stationary window.

| Cache | Still frame median / p95 (ms) | Moving frame | Still render CPU | Moving render CPU | Still server tick (count) | Moving server tick (count) |
|---|---|---|---|---|---|---|
| Cold | 36.34 / 49.96 | 39.70 / 54.92 | 34.18 / 39.54 | 35.05 / 44.02 | 155.49 / 454.31 (15) | 79.11 / 300.20 (30) |
| Warm | 30.92 / 40.25 | 31.58 / 46.24 | 28.81 / 34.77 | 29.63 / 40.18 | 127.58 / 427.14 (14) | 109.67 / 310.26 (19) |

The warm repeat received zero additional chunk packets. The endpoints reported zero Voxy ingest backlog and zero queued Vapor updates. The LPV used 168,312,832 bytes, the Vapor texture used 70,304,000 bytes, and the probe reported zero Vapor buffer allocation at both reads. Both returned GL error zero. With the cache warm, moving frame p95 fell from 54.92 to 46.24 ms. Moving server tick p95 remained above 300 ms in both runs. The separate reflection probe finished compiling just before the warm measurement and its client launched after the return to the Overworld.

### Cold block and fluid reads at a fold

The dedicated `near-alias-before` and `near-alias-after` replays used identical copies of the seven-chunk planet. They read two positions outside the UP storage wedge while their EAST owner chunks were absent. The same block and fluid reads returned air and empty fluid in both builds.

| Read | Previous elapsed (ms) | Updated elapsed (ms) | Previous loaded the UP chunk | Updated loaded the UP chunk |
|---|---:|---:|---|---|
| Block with absent EAST owner | 783.145 | 1.071 | Yes | No |
| Fluid with absent EAST owner | 90.099 | 0.039 | Yes | No |

An alias with a loaded EAST owner still read glowstone without loading the UP chunk. The ordinary Overworld control still loaded the requested ordinary chunk. Other pack clients ran during these measurements. The test establishes which chunks each read loaded.

### Cold launches on Core 1.0.321 and Neo-Voxy 0.4.58

The `release-321-458-perf-baseline` replay used the packaged Cubism build at `a1c3176`. The `release-321-458-perf-candidate` replay substituted only Cubism `068be40`, which stops cold reads from loading an empty storage chunk. Both used copies of the same surveyed ocean save, cleared the Voxy caches before launch and ran in sequence on the M4 Max with GLA 4.6. The full pack used AuramBliss at 1280×720 with the selected three-chunk near distance and Voxy section distance of 64. Each window measured 90 frames. The moving camera advanced four blocks along X and turned 12 degrees.

| Window | Packaged frame median / p95 (ms) | Updated frame median / p95 (ms) | Packaged server tick median / p95 (n) | Updated server tick median / p95 (n) |
|---|---:|---:|---:|---:|
| Ordinary still | 15.69 / 24.50 | 15.94 / 25.73 | 6.76 / 11.78 (31) | 7.79 / 17.74 (31) |
| Ordinary moving | 20.66 / 38.84 | 18.62 / 45.74 | 8.53 / 44.61 (40) | 7.53 / 12.78 (40) |
| Face center still | 16.85 / 44.55 | 32.54 / 44.23 | 7.95 / 14.76 (37) | 9.29 / 25.82 (60) |
| Face center moving | 19.11 / 38.36 | 26.26 / 41.38 | 7.98 / 15.79 (48) | 11.96 / 53.01 (49) |
| Edge still | 16.97 / 27.41 | 16.23 / 29.49 | 7.93 / 17.30 (34) | 8.63 / 15.68 (41) |
| Edge moving | 18.88 / 34.37 | 18.03 / 31.71 | 8.91 / 26.94 (38) | 8.20 / 24.72 (36) |
| Corner still | 15.75 / 24.56 | 13.44 / 19.77 | 7.52 / 12.35 (32) | 5.76 / 8.53 (26) |
| Corner moving | 17.05 / 30.24 | 16.10 / 25.36 | 7.01 / 11.42 (34) | 6.05 / 15.92 (31) |
| Orbit still | 12.83 / 21.54 | 11.49 / 16.08 | 5.82 / 24.61 (26) | 4.66 / 5.83 (22) |
| Orbit moving | 14.26 / 26.54 | 15.80 / 28.06 | 7.30 / 17.44 (30) | 9.79 / 41.57 (32) |

All 20 frame windows reported GL error zero. Voxy, FloodFill and Vapor were enabled throughout. The sampled Voxy ingest queue stayed at zero. FloodFill allocated 168,312,832 texture bytes and Vapor allocated 70,304,000 texture bytes. The sampled Vapor compute buffers used 15,851,248–18,079,472 bytes.

The packaged run recorded a 455.61 ms frame in the moving center window. The updated run recorded a 380.82 ms frame in the stationary edge window. The ordinary control also varied between launches. These paired runs establish current costs on a shared Mac and leave the frame-pacing effect of the chunk-read fix inconclusive. The focused dedicated run above verifies that the fix removes the two unintended chunk loads. The replay directories retain the installed jar hashes, shader tree checks, probe output and timing windows.

## Cold and warm launches on the Core 1.0.322 kit

The sequential `release-322-perf-cold` and `release-322-perf-warm` replays used the same surveyed save and the Core 1.0.322 kit built from `068be40-bedd99a7-115a45a`. Both runs matched the four jar digests and the complete shader tree in the kit. Auram used Adapt 3.0.4, Forge 47.4.10, GLA 1.0.1 on the M4 Max and AuramBliss at 1280×720. Both runs used the selected three near chunks, five simulation chunks, Voxy section distance of 64, VSync on and the 120 FPS cap. The warm launch copied the cold run's Voxy data into a fresh copy of the same save. The route visits the ordinary Overworld before entering the planet. Each window measures 90 frames. The moving camera advances four blocks along X and turns 12 degrees. [Build and artifact hashes](AURAM_DEVELOPMENT.md#earlier-archives)

Frame, render-thread CPU and server tick values are median and p95 in milliseconds. Parentheses give the number of completed server ticks in that window.

| Window | Cold frame | Warm frame | Cold render CPU | Warm render CPU | Cold server tick | Warm server tick |
|---|---:|---:|---:|---:|---:|---:|
| Ordinary still | 15.79 / 74.79 | 18.37 / 87.82 | 15.23 / 72.38 | 17.83 / 79.36 | 6.83 / 11.88 (56) | 8.50 / 28.88 (52) |
| Ordinary moving | 14.61 / 30.32 | 14.60 / 39.76 | 14.24 / 30.14 | 14.19 / 39.52 | 6.89 / 9.15 (33) | 6.52 / 8.49 (46) |
| Center still | 18.96 / 28.41 | 19.02 / 28.12 | 18.02 / 24.43 | 18.58 / 25.83 | 10.02 / 18.14 (37) | 9.37 / 17.48 (36) |
| Center moving | 19.76 / 30.35 | 20.95 / 35.69 | 18.99 / 30.21 | 19.55 / 25.94 | 9.30 / 22.12 (38) | 10.95 / 46.73 (39) |
| Edge still | 18.04 / 28.32 | 17.47 / 26.57 | 15.72 / 22.30 | 16.41 / 23.09 | 11.40 / 65.87 (35) | 10.13 / 17.69 (35) |
| Edge moving | 24.04 / 36.47 | 22.26 / 33.74 | 20.00 / 25.48 | 19.61 / 27.91 | 14.65 / 57.94 (45) | 11.57 / 43.45 (43) |
| Corner still | 18.22 / 30.78 | 16.13 / 25.58 | 15.52 / 22.04 | 15.22 / 22.50 | 14.61 / 104.29 (35) | 10.01 / 72.74 (32) |
| Corner moving | 17.84 / 32.49 | 18.32 / 29.96 | 16.57 / 23.94 | 17.07 / 25.32 | 9.27 / 63.93 (36) | 10.41 / 35.13 (37) |
| Orbit still | 13.48 / 21.12 | 10.64 / 16.42 | 12.67 / 17.30 | 10.49 / 16.12 | 5.63 / 10.12 (25) | 5.48 / 9.47 (21) |
| Orbit moving | 14.17 / 20.67 | 11.48 / 21.01 | 13.65 / 20.44 | 11.35 / 16.78 | 6.33 / 9.67 (29) | 4.91 / 9.85 (24) |

The endpoint reads confirmed Voxy draw, FloodFill and Vapor throughout and reported GL error zero. Both launches received nine chunk packets inside the orbit pair and zero inside each other pair. The cumulative counts at scene starts were 77 in the Overworld, 225 at center, 279 at the edge, 348 at the corner and 453 in orbit. The sampled Voxy ingest queue was empty and the Vapor queue ranged from zero to one. FloodFill textures used 168,312,832 bytes and the Vapor texture used 70,304,000 bytes. Vapor compute buffers used 15,851,248 bytes on the cold planet path and up to 18,079,472 bytes on the warm path. These allocations cover the measured field resources. The two launches characterize variance in the selected settings. They use the same build and provide no A/B regression result.

### Metal trace at the warm edge

After the timed route, the warm client returned to the edge and held the camera still for an Xcode Metal System Trace. A six-second recording request produced a 7.29-second trace. Of the 87,111 exported GPU intervals, 55,761 belonged to the game process. The table uses its 51,483 active depth-zero intervals on the M4 Max.

| GPU channel | Intervals | Median duration (µs) | p95 duration (µs) | Sum (ms) |
|---|---:|---:|---:|---:|
| Compute | 4,715 | 9.63 | 1,347.58 | 874.75 |
| Fragment | 22,646 | 11.63 | 133.71 | 1,292.34 |
| Vertex | 24,122 | 5.19 | 30.29 | 292.71 |

The recorded intervals cover 1,866.94 ms after merging overlaps across channels. A frame contains multiple intervals. GLA's Metal labels identify generic encoders, so the compute numbers include work beyond FloodFill and Vapor and cannot assign time to either. The trace and the exported `metal-gpu-intervals.xml` are in `release-322-perf-warm` under the replay cache. The client returned to the ordinary Overworld after the capture.

### JVM and generation diagnostics on the warm route

The `release-322-perf-profile` replay used the same kit and restored the cold run's Voxy cache. It enabled Java Flight Recorder and Neo-Voxy's generation-ticket logging. Each measurement covered 180 frames. The camera repeated each planet position three times. The ranges below show the minimum and maximum p95 across those repeats. Profiling adds overhead, so use these windows to identify work and variability.

| Scene | Still frame p95 (ms) | Moving frame p95 (ms) | Still server tick p95 (ms) | Moving server tick p95 (ms) |
|---|---:|---:|---:|---:|
| Ordinary Overworld | 38.82 | 41.22 | 47.21 | 41.37 |
| Center | 39.89 to 112.16 | 40.79 to 56.34 | 32.64 to 102.57 | 25.89 to 126.34 |
| Edge | 30.31 to 52.67 | 30.64 to 48.55 | 28.82 to 53.05 | 24.86 to 49.07 |
| Corner | 23.44 to 26.54 | 26.43 to 31.83 | 14.22 to 34.56 | 15.72 to 41.66 |
| Orbit | 19.73 to 24.33 | 19.24 to 27.29 | 11.11 to 39.81 | 8.79 to 65.23 |

The center began with 3,462 queued Voxy ingest tasks and ended with zero. It received 19 chunk packets between those reads. The orbit pair received 61 packets over its three repetitions. All 26 measured windows reported GL error zero. The sampled allocations were 168,312,832 bytes for FloodFill textures, 70,304,000 for the Vapor texture and 24,108,784 for the Vapor compute buffers on the planet.

From launch through return, Neo-Voxy issued 128 generation tickets in the Overworld and 809 in the planet dimension. Of the planet tickets, 331 pointed into the empty space strip around the orbital camera. The generator places no terrain there. The raw trace identifies a generation workload separate from the dedicated server's LOD streaming requests. Java Flight Recorder also sampled server time in Voxy's seam-copy code and captured 51 ms and 64 ms GC pauses around the slowest stationary center window. Those samples identify work during the profile and cannot assign a particular frame to a particular cause. The original recording, frame JSON, ticket log and CPU summaries are in the replay directory.
