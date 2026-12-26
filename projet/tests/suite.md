# Test suite

Every test runs on a jar from `build/jars`, or from `build/example` (`./gradlew build -Pexample`) when planets are
needed. A bug found later becomes a new check here. Results go in `results.md`.

| Script | What it starts |
|---|---|
| `server.py [cell...]` | A dedicated server: builds, restarts, checks again |
| `server.py --planets [cell...]` | The same with the two test planets, then an old world |
| `settings.py [cell...]` | A dedicated server per set of settings |
| `client.py <cell> <pictures> [mods...]` | The game: builds, leaves the world, opens it again |
| `play.py [--only <scene>,...] <cell> <pictures> [mods...]` | The game: survival scenes |
| `together.py <cell> <pictures>` | A dedicated server and two games: several players, no mod on one side |
| `players/crowd.py [--without] [players...]` | A dedicated server (Fabric 1.21.1) with 1, 10, 50 and 100 simulated players: time per tick, memory, network |
| `players/limits.py` | A dedicated server (Fabric 1.21.1) with simulated players: far cubes, megabytes of signs, a disk that refuses, damaged files |
| `speed.py <cell> <pictures> [--without]` | The game: time per tick, with or without the mod |
| `jar/jars.py [cell...]` | Nothing: reads each jar, its metadata, its texts and the OasCore inside |
| `oldest.py [cell...]` | A dedicated server on the oldest Fabric loader accepted, then without Fabric API |
| `jar/names.py` | Nothing: looks for the old name of the mod in the tracked files |
| `jar/MixinCheck.java` | Nothing: reads the jar and checks that each mixin finds its target |

`cell` is `<loader>-<minecraft>`, for example `neoforge-1.21.1`; none = all 26. One game or server at a time.

| Folder | What it holds |
|---|---|
| here | The scripts started by hand |
| `lib/` | What they share: versions, server, game, picture |
| `on_server/` | The checks made through the console of a server |
| `in_game/` | The scenes played in the game |
| `players/` | Simulated players, and the scripts that use them |
| `jar/` | What reads the jars and the files, without starting anything |

| N° | Feature | Run | Expected | How it is checked |
|---|---|---|---|---|
| 1 | No ceiling, no floor | `server.py` | Blocks stay from -999,999,000 to 999,999,000 in the three dimensions | `execute if block`, before and after a restart |
| 2 | Past the last block | `server.py` | Refused with a message, no crash | answer of `setblock` at 1,000,000,100 |
| 3 | Saving | `server.py` | Chest, lamp, changed rock still there after unloading and after a restart | `data get`, `if block` |
| 4 | Redstone, pistons, water, falling sand across cubes | `server.py`, `play.py liquids` | As at normal heights | `if block` |
| 5 | Light | `server.py` | 15 above a roof, fading block by block from the edge under it and far below, 14 beside a lamp, 0 to 1 in the dark, at any depth | light condition |
| 6 | Far corner, 990 million blocks on X and Z | `server.py`, `play.py edge` | Stand, walk, build, light, water | commands and mouse |
| 7 | Home planet | `server.py --planets` | Ground up to the four edges and the bottom, nothing past them, water stops | `fill ... replace`, `if block` |
| 8 | Old worlds | `server.py --planets` | Never cut | ground at 50,000 without the size file |
| 9 | Planets of other mods | `server.py --planets`, `play.py planets` | Blocks, climate, gravity, snow of each | commands, pictures |
| 10 | Shade of a planet not loaded | `server.py --planets` | 0 right under it and far under it, 15 beside it | light condition |
| 11 | Plants, monsters, falls, the void | `play.py` | Same as at normal heights | commands |
| 12 | Breaking and placing by hand | `play.py hands` | Works at 5,000 and -700 | mouse, `if block` |
| 13 | Picture | `client.py` | High, deep, across the old ceiling, at 60,000 | pictures read one by one, before and after reopening |
| 14 | Settings untouched | `settings.py` | File and explanation written, every default has its effect | file, `fill ... replace` |
| 15 | Settings changed | `settings.py` | Width, bedrock, ores, caves, ground follow | the same |
| 16 | Settings wrong or unreadable | `settings.py` | Repaired or put aside, the server starts | file, `backup` folder |
| 17 | Settings screen | by hand in mcweb: `/oas boundlesscosmos` | Names in French and English, a change reaches the file | picture, file |
| 18 | Player without the mod | `together.py` | Turned away with a sentence they can read | log of the server, picture |
| 19 | Several players | `together.py` | Each sees what changes far up, also after having been far down; the widths of the settings win over `server.properties` | `if loaded`, pictures |
| 25 | Server without the mod | `together.py` | A player with the mod joins it and plays as usual | `if entity`, picture |
| 20 | Sun and Moon | `server.py`, `play.py astres` | Ground, craters, core and underside there; the Sun burns a cow, not a blaze nor a creative player; landing on the Moon does not hurt | `if block`, `data get`, pictures |
| 21 | Earth, Sun and Moon removed, moved, resized | `settings.py` | A new world is empty, the Moon is at its new place and size | `fill ... replace`, `if block` |
| 36 | Snow on the Sun and the Moon | `settings.py` | The climate of each is snowy when its setting is on, empty when it is off | `if biome` |
| 37 | Air | `server.py`, `client.py` | Above the air plants, fires and creatures die, the undead do not, the sky is that of the night; near the ground nothing changes | `if block`, `if entity`, brightness of a picture |
| 22 | Cave size, lava, amount of ores, time kept loaded | `settings.py` | Ground follows each of them | `fill ... replace` |
| 23 | Opened without the mod, then with it again | `server.py` | Normal heights whole without it; every block at every height back with it, though the plain game saved the chunks | log, `if block` |
| 24 | Distances in width and in height | `play.py distances` | Past the simulation height nothing moves, and it goes on when the player comes; "same height" copies the width; the game's own distances follow | sand, cow, hopper with `execute if`, log, picture |
| 26 | A crowd | `players/crowd.py`, `players/crowd.py --without` | Each player gets its own cubes and nobody else's; they die, visit the Nether, leave and come back where they were; under 50 ms per tick | `tick query`, `if block`, what each connection receives |
| 27 | Lithium, C2ME | `OTHER_MODS="<jars>" server.py <cell>` | The whole server suite passes beside them | log, `if block` |
| 28 | Sodium, Embeddium, Rubidium | game started by hand with one of them | Refused at start with a sentence that names the mod | log |
| 29 | Complete jars | `jar/jars.py` | Icon, licence, OasCore, texts in both languages, right needs | the jar itself |
| 30 | Oldest Fabric loader | `oldest.py` | The server starts | log |
| 31 | Fabric API missing | `oldest.py` | Refused at start with a sentence that names Fabric API | log |
| 32 | Players who see less far than others | `players/limits.py` | The one who sees far still gets its farthest cubes, the other does not | cubes each connection receives |
| 33 | A cube with megabytes of text | `players/limits.py`, `together.py` | Every sign arrives, no message over 1 MB, nobody thrown out | size of the messages, log, picture |
| 34 | A disk that refuses a cube | `players/limits.py` | Said in the log, saved by the next save | log, folder, `if block` after a restart |
| 35 | Damaged files: cubes, list of cubes, index cut short | `players/limits.py` | Said in the log, that cube alone is empty, the server and the players stay. One copy with the original bytes, no second one at the next start | log, `if block`, bytes of the copy |
