# Results

Figures and checks of the last full run, for 1.0.0.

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
`SectionStorageMixin` (cube points of interest saved without end before Minecraft 1.21.4).

Short suites, every cell:

| Cell | Server | Game |
|---|---|---|
| fabric-1.20.1 | 144/144, 0 failed | 15/15, 0 failed * |
| fabric-1.21.1 | 144/144, 0 failed | 14/14, 0 failed * |
| fabric-1.21.4 | 144/144, 0 failed * | 15/15, 0 failed * |
| fabric-1.21.8 | 146/146, 0 failed * | 15/15, 0 failed * |
| fabric-1.21.11 | 146/146, 0 failed * | 14/14, 0 failed * |
| fabric-26.1.2 | 146/146, 0 failed * | 14/14, 0 failed * |
| fabric-26.2 | 146/146, 0 failed * | 15/15, 0 failed * |
| fabric-26.3 | 146/146, 0 failed * | 14/14, 0 failed * |
| fabric-26.4.1 | 146/146, 0 failed * | 14/14, 0 failed * |
| forge-1.20.1 | 144/144, 0 failed | 15/15, 0 failed |
| forge-1.21.1 | 144/144, 0 failed | 15/15, 0 failed * |
| forge-1.21.4 | 144/144, 0 failed * | 14/14, 0 failed * |
| forge-1.21.8 | 146/146, 0 failed * | 15/15, 0 failed |
| forge-1.21.11 | 146/146, 0 failed * | 14/14, 0 failed * |
| forge-26.1.2 | 146/146, 0 failed * | 14/14, 0 failed * |
| forge-26.2 | 146/146, 0 failed * | 14/14, 0 failed * |
| forge-26.3 | 146/146, 0 failed * | 14/14, 0 failed * |
| forge-26.4.1 | 146/146, 0 failed * | 14/14, 0 failed * |
| neoforge-1.21.1 | 144/144, 0 failed | 15/15, 0 failed |
| neoforge-1.21.4 | 144/144, 0 failed * | 14/14, 0 failed * |
| neoforge-1.21.8 | 146/146, 0 failed * | 15/15, 0 failed * |
| neoforge-1.21.11 | 146/146, 0 failed * | 14/14, 0 failed * |
| neoforge-26.1.2 | 146/146, 0 failed * | 15/15, 0 failed * |
| neoforge-26.2 | 146/146, 0 failed * | 15/15, 0 failed |
| neoforge-26.3 | 146/146, 0 failed * | 15/15, 0 failed * |
| neoforge-26.4.1 | 146/146, 0 failed * | 15/15, 0 failed * |

Long tests, one cell per loader:

| Test | fabric-26.4.1 | neoforge-1.21.1 | forge-1.20.1 |
|---|---|---|---|
| Survival scenes (`play.py`) | 59/59, 0 failed * | 59/59, 0 failed | 59/59, 0 failed |
| Several players (`together.py`) | 11/11, 0 failed | 11/11, 0 failed | 11/11, 0 failed |
| Planets (`server.py --planets`) | 42/42, 0 failed * | 42/42, 0 failed | 42/42, 0 failed |
| Settings (`settings.py`) | 25/25, 0 failed * | 25/25, 0 failed | 25/25, 0 failed |

Pictures read on 2026-12-26: the deep room of the game test on Forge 1.21.8 and NeoForge 26.2, and the first page of the
settings screen in French and in English on the same two cells (accents right, no cut text, no raw key).
