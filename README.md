# Boundless Cosmos

Minecraft cuts its worlds into columns: X and Z load a piece at a time, Y never did. Boundless Cosmos gives Y the same
treatment. Cubes of 16 blocks load, generate, save, light up and show around each player in all three directions, so you
build as high and dig as deep as you like, and only what is near you costs anything.

It is also a base for other mods. They can add planets that float in the same world, each with its own ground, biomes,
weather and gravity, and players fly from one to the next without a loading screen.

| Minecraft | Java | Fabric | NeoForge | Forge |
|---|---|---|---|---|
| 1.20.1 | 17 | yes | no | yes |
| 1.21.1, 1.21.4, 1.21.8, 1.21.11 | 21 | yes | yes | yes |
| 26.1.2, 26.2, 26.3, 26.4.1 | 25 | yes | yes | yes |

The mod is needed on the server and on each player's game. Fabric also needs Fabric API. OasCore, which holds the
settings, is inside the jar.

## What changes in a world

The old rules about height are gone, in worlds you already have as in new ones.

- There is no ceiling and no floor. Blocks, creatures, fluids, redstone and light work at any height.
- Under the old bedrock the ground goes on, with caves and ores, as far down as the planet goes.
- A new world is a square planet, 100,000 blocks wide and 50,000 deep. Past its edges there is only space. The size is a
  setting, and 0 gives a world without an edge. Worlds made before the mod are never cut.
- The border of the game at 30 million blocks is gone too. Positions are whole numbers inside the game, which puts the
  real end at one billion blocks from the center, up, down and sideways.

## Sun, moon and earth

New worlds and old ones have a sun and a moon made of blocks, on top of the ones drawn in the sky. The Sun is 60,000
blocks west of the center, a ball 3,000 blocks wide that glows and sets fire to whoever comes close. The Moon is 60,000
blocks east, 1,000 blocks wide, grey, full of craters, with a sixth of the normal gravity. Both hang at a height of
2,000, and you can fly to them, land, dig and build.

Each can be moved, resized or removed in the settings. So can the Earth: a new world without it is empty space. Choose
the places before playing, because ground nobody has changed is made again from the settings each time it loads.

## With other mods

Sodium, Embeddium and Rubidium draw the normal heights only, so the game refuses to start with them instead of showing
holes in the sky. Lithium and C2ME work; the few parts of Lithium that know nothing of the cubes switch off by
themselves.

## Files

Cubes are kept in `boundlesscosmos/` inside the folder of each dimension. The normal heights stay in the game's own
files, so a world still opens without the mod: what was built above and below simply does not show, and is back as soon
as the mod is. One warning: the game itself cannot hold chunks past 30 million blocks, so before you take the mod out,
run `/forceload remove all` until `/forceload query` finds none.

## Settings

Open them with `/oas boundlesscosmos` or the OAS button of the pause menu. On a server they belong to operators.

| Setting | Default | What it does |
|---|---|---|
| `homeWidth` | 100000 | Width of the planet new worlds are, in blocks; 0 for no edge |
| `generateBelow` | true | Ground under the normal bottom of the world |
| `openBedrock` | true | New chunks have rock in place of the bedrock floor |
| `deepCaves`, `caveSize` | true, 100 | Caves in that ground, and their size in percent |
| `deepLava` | true | Lava at the bottom of those caves |
| `deepOres`, `oreAmount` | true, 100 | Ores in that ground, and how many in percent |
| `earth` | true | New worlds start on the Earth; off, they are empty space |
| `sun`, `moon` | true | The two balls of blocks |
| `sunX` `sunY` `sunZ`, `moonX` `moonY` `moonZ` | -60000 2000 0, 60000 2000 0 | Where their centers are |
| `sunRadius`, `moonRadius` | 1500, 500 | Half their width, in blocks |
| `sunGravity`, `moonGravity`, `spaceGravity` | 100, 16, 100 | How strongly things fall there, in percent |
| `sunBurns` | true | The Sun sets fire to creatures and players |
| `sunSnows`, `moonSnows` | false | The weather of the world reaches them, as snow |
| `air`, `airTop` | true, 1000 | No air in space, on the Sun, on the Moon, and from that height up on the world's own ground |
| `airlessNight` | true | Where there is no air, the sky is black and starry and the light is that of the night |
| `airSeconds`, `airDamage` | 30, 2 | How long a player lasts without air, then the damage each second |
| `playersSuffocate`, `creaturesSuffocate` | true | Who needs air. Creative and spectator players never do; undead, golems, shulkers, the dragon and armor stands neither (entity tag `boundlesscosmos:needs_no_air`). Creatures that need air do not spawn without it |
| `plantsNeedAir`, `fireNeedsAir` | true | Without air plants die, and no plant, fire or torch can be placed |
| `weatherTop` | 192 | Height of the clouds: nothing rains or snows from there up |
| `viewWidth`, `viewHeight` | 0, 8 | How far players see, sideways in chunks and up and down in cubes; a width of 0 keeps the setting of the game |
| `simulationWidth`, `simulationHeight` | 0, 8 | How far creatures, plants and machines live, counted the same way |
| `sameHeight` | false | One switch to give both heights the value of the widths, up to 24 |
| `cubesPerTick` | 48 | Most cubes sent to one player in a tick |
| `keepSeconds` | 10 | How long a cube stays loaded once nobody is near |

## Adding a planet from another mod

Everything is in `oas.dreyka.boundlesscosmos.api`. The shortest way is a ball: say where it is, how big, and which
block goes at which depth. Register it while your mod starts, in the code shared by the server and the players:

```java
public final class Mars extends RoundPlanet {
    private static final BlockState SOIL = Blocks.RED_SANDSTONE.defaultBlockState();
    private static final BlockState ROCK = Blocks.STONE.defaultBlockState();

    public Mars() {
        // Name, center and radius, highest hill, blocks of air around it.
        super("mymod:mars", new Sphere(0, 3_000, 80_000, 400), 0, 64);
    }

    @Override
    public BlockState rock() {
        return ROCK;
    }

    @Override
    protected BlockState block(int x, int y, int z, int depth) {
        return depth < 6 ? SOIL : ROCK;
    }

    @Override
    public ResourceKey<Biome> biome(int x, int y, int z) {
        return Biomes.BADLANDS;
    }

    @Override
    public double gravity() {
        return 0.38;
    }

    @Override
    public float rain(Level level, float normal) {
        return 0;
    }
}
```

```java
Planets.register(new Mars());
```

Override `relief` for hills and hollows. For any other shape, implement `Planet` and `PlanetGround` yourself.

The biome decides the temperature, the colours of the sky and the fog, the music and the creatures: give one of your own
to change them. `Planets.at(level, x, y, z)` tells which planet a block is on, and `Planets.setSpace` changes what it is
like between planets. `burns()` makes a place set fire to who is there. `Planets.remove(Planets.SUN)` takes the Sun away, and
the same goes for `MOON`, `EARTH` or any other planet by its name. `src/example` holds two small planets, built into test jars with `./gradlew build -Pexample`.

Three things to know:

- Sections are made on several threads, in any order. `fill` must give the same blocks every time for the same section.
- Light falls straight down, so a planet above another one hides the sky from it. Put them side by side.
- Between the normal heights of the world, a planet can only stand outside the home planet.

## Building

```
./gradlew build                        every jar, in build/jars
./gradlew :neoforge-1.21.1:build       one of them, :<loader>-<minecraft>:
```

`src/common` is the mod itself, `src/<loader>` its entry points, and `src/compat` the parts that differ between
versions; `versions/<loader>/<minecraft>/gradle.properties` says which of those a version takes. OasCore must be in the
local Maven repository. `projet/tests/suite.md` lists the tests and how to run them.

## Reporting a problem

Bugs and ideas go to the [issues](https://github.com/Dreyka-Oas/BoundlessCosmos/issues), in English or in French. Say
which Minecraft version, loader and mods you run, and attach `latest.log`.

## Support

Boundless Cosmos is free. If it helps you, you can support its author on [Patreon](https://www.patreon.com/DreykaOas).

## License

MIT, in `LICENSE`.
