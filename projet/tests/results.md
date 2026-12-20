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
