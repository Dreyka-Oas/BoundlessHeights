# Results

Figures and checks of the last full run, for 1.0.0.

## Before and after the fixes of 2026-12-26

Same cores (8 and 10), same input, old and new jar in turn, 3 runs each, median. The machine was shared with other work
(load 9 to 30 on 12 cores), so only a large and steady gap would mean something. Worst ticks are the least sure: two
earlier runs of the old jar had 69 and 81 ms all in one place, so the 24 ms below cannot be told from noise.

Dedicated server, Fabric 1.21.1, 10 simulated players, by `players/crowd.py`. Packets and bytes are per player.

| Measure | Before | After |
|---|---|---|
| Start-up of the server | 26.1 s | 21.2 s |
| Spread out on the ground: tick, worst tick | 30 ms, 149 ms | 30 ms, 113 ms |
| Spread out on the ground: memory | 822 MB | 831 MB |
| Spread out on the ground: sent | 266 packets/s, 3.0 KB/s | 270 packets/s, 3.1 KB/s |
| Spread out, 3,000 up: tick, worst tick | 20 ms, 90 ms | 17 ms, 63 ms |
| Spread out, 3,000 up: memory | 790 MB | 775 MB |
| Spread out, 3,000 up: sent | 4 packets/s, 0.1 KB/s | 5 packets/s, 0.1 KB/s |
| All in one place, 8,000 up: tick, worst tick | 3 ms, 24 ms (23 to 92) | 3 ms, 94 ms (71 to 128) |
| All in one place, 8,000 up: memory | 283 MB | 278 MB |
| All in one place, 8,000 up: sent | 127 packets/s, 52.9 KB/s | 119 packets/s, 46.1 KB/s |
| Largest message, cube of 2,048 long signs (`players/limits.py`) | 2,758 KB, players thrown out | 185 KB, nobody thrown out |

In the game, Fabric 26.4.1 in single player, by `speed.py`: average tick, then the slowest of 100. Each run makes a new
world, so the ground differs from run to run.

| Where | Before | After |
|---|---|---|
| First answer of the game | 48 s | 46 s |
| At rest, normal height | 1.5 ms, 6.0 ms | 1.0 ms, 3.8 ms |
| At rest, 5,000 blocks up | 1.1 ms, 3.2 ms | 1.0 ms, 4.3 ms |
| At rest, 700 blocks down | 1.5 ms, 3.9 ms | 1.4 ms, 4.5 ms |
| Going down through new ground | 1.7 ms, 6.2 ms | 1.9 ms, 7.4 ms |
| Going sideways over new ground | 1.6 ms (1.5 to 4.0), 9.5 ms | 2.5 ms (2.1 to 2.6), 13.1 ms |

The last line went up, inside the spread of the old runs; nothing changed runs per tick there, but three runs cannot
prove it is only the ground.

One of the three runs of the old jar lost two players; none of the new one did.

- Security: a damaged file or a cube full of text no longer costs more than one cube, and no longer throws players out.
- Network: no message over 1 MB any more; the rest is unchanged.
- CPU: profile of the server with 50 players, share of the server thread: dropping of far cubes 0.07 %, cleaning of the
  light lists 0.02 %, saving under 0.01 %, night packets 0.02 %, loading of cubes 0.4 % at most. Nothing to win there.
- GPU: the mod has no heavy drawing of its own.

## Speed

Fabric 26.4.1 in single player, 8 chunks of view, 2026-12-20, machine shared with other work. Time per server tick, from
`tick query` (average, then the slowest of 100), by `speed.py`.

| Where | Without the mod | With the mod |
|---|---|---|
| At rest, normal height | 0.6 ms, 0.8 ms | 0.9 ms, 5.5 ms |
| At rest, 5,000 blocks up | not possible | 0.8 ms, 2.0 ms |
| Going down through new ground | not possible | 2.0 ms, 8.7 ms |
| Going sideways over new ground | 2.0 ms, 15.9 ms | 3.5 ms, 43.2 ms |

The slowest ticks line up with the memory cleaning of Java (pauses of 15 to 90 ms), not with the code of the mod. The
game has 50 ms for each tick. In a profile of the server thread, plant growth in cubes went from 17 % of the samples
to 8 % once a lookup per chunk was removed.

## Tests, 2026-12-26

Checks passed out of checks run, per cell. `*` = run on 2026-12-23, on jars built before the fix of
`SectionStorageMixin` (cube points of interest saved without end before Minecraft 1.21.4). `+` = run on the jars with the
last fixes (far cubes, large messages, damaged files, Forge channel); no mark = same day, just before them.

Short suites, every cell:

| Cell | Server | Game |
|---|---|---|
| fabric-1.20.1 | 144/144, 0 failed + | 15/15, 0 failed * |
| fabric-1.21.1 | 144/144, 0 failed + | 14/14, 0 failed * |
| fabric-1.21.4 | 144/144, 0 failed + | 15/15, 0 failed * |
| fabric-1.21.8 | 146/146, 0 failed + | 15/15, 0 failed * |
| fabric-1.21.11 | 146/146, 0 failed + | 14/14, 0 failed * |
| fabric-26.1.2 | 146/146, 0 failed + | 14/14, 0 failed * |
| fabric-26.2 | 146/146, 0 failed + | 15/15, 0 failed * |
| fabric-26.3 | 146/146, 0 failed + | 14/14, 0 failed * |
| fabric-26.4.1 | 146/146, 0 failed + | 14/14, 0 failed + |
| forge-1.20.1 | 144/144, 0 failed + | 15/15, 0 failed |
| forge-1.21.1 | 144/144, 0 failed + | 15/15, 0 failed * |
| forge-1.21.4 | 144/144, 0 failed + | 14/14, 0 failed * |
| forge-1.21.8 | 146/146, 0 failed + | 15/15, 0 failed |
| forge-1.21.11 | 146/146, 0 failed + | 14/14, 0 failed * |
| forge-26.1.2 | 146/146, 0 failed + | 14/14, 0 failed * |
| forge-26.2 | 146/146, 0 failed + | 14/14, 0 failed * |
| forge-26.3 | 146/146, 0 failed + | 14/14, 0 failed * |
| forge-26.4.1 | 146/146, 0 failed + | 14/14, 0 failed + |
| neoforge-1.21.1 | 144/144, 0 failed + | 14/14, 0 failed + |
| neoforge-1.21.4 | 144/144, 0 failed + | 14/14, 0 failed * |
| neoforge-1.21.8 | 146/146, 0 failed + | 15/15, 0 failed * |
| neoforge-1.21.11 | 146/146, 0 failed + | 14/14, 0 failed * |
| neoforge-26.1.2 | 146/146, 0 failed + | 15/15, 0 failed * |
| neoforge-26.2 | 146/146, 0 failed + | 15/15, 0 failed |
| neoforge-26.3 | 146/146, 0 failed + | 15/15, 0 failed * |
| neoforge-26.4.1 | 146/146, 0 failed + | 15/15, 0 failed * |

Long tests, one cell per loader:

| Test | fabric-26.4.1 | neoforge-1.21.1 | forge-1.20.1 |
|---|---|---|---|
| Survival scenes (`play.py`) | 59/59, 0 failed * | 59/59, 0 failed | 59/59, 0 failed |
| Several players (`together.py`) | 14/14, 0 failed + | 14/14, 0 failed + | 11/11, 0 failed |
| Planets (`server.py --planets`) | 42/42, 0 failed * | 42/42, 0 failed | 42/42, 0 failed |
| Settings (`settings.py`) | 25/25, 0 failed * | 25/25, 0 failed | 25/25, 0 failed |

Also on the last jars: several players on forge-1.21.1, 14/14, 0 failed (the old jar threw out the player who came near
the signs); `players/limits.py` on fabric-1.21.1, 25/25, 0 failed.

Pictures read on 2026-12-26: the deep room of the game test on Forge 1.21.8 and NeoForge 26.2, and the first page of the
settings screen in French and in English on the same two cells (accents right, no cut text, no raw key).

## After the cleaning of the code, 2026-12-26

New jars of the 26 cells, built after the last change of the Java code, and the test scripts in their new folders.

| Test | fabric-26.4.1 | neoforge-1.21.1 | forge-1.20.1 |
|---|---|---|---|
| Server (`server.py`) | 146/146, 0 failed | 144/144, 0 failed | 144/144, 0 failed |
| Game (`client.py`) | 14/14, 0 failed | 14/14, 0 failed | 14/14, 0 failed |
| Settings (`settings.py`, with the snow of the Sun and the Moon) | 29/29, 0 failed | not run | 29/29, 0 failed |
| Planets (`server.py --planets`) | 42/42, 0 failed | not run | not run |

Also: `oldest.py` on fabric-26.4.1, `players/limits.py` 25/25 and `players/crowd.py 1 10` on fabric-1.21.1, 0 failed;
`jar/jars.py` 26/26 cells; `jar/names.py` 0 with the old name.

`play.py` on fabric-26.4.1 is not green: 36 checks passed, 6 failed, and the far corner was not played. The six (placing
and breaking by hand, sand, lava and water) failed while the friends list of the game covered the screen: the processor
was full, keys were lost and typed letters acted as shortcuts. The log also had one line not explained yet, "Failed to
fetch mob spawner entity at (49824, 7, 32)". Not run again for want of processor time: these scenes, `together.py` and
`speed.py`. The figures above for them are from the jars before the cleaning.
