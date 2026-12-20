package oas.dreyka.boundlessheights.api;

/** A part of a world, in blocks, from the first to the last block on each axis. */
public record PlanetBox(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
    public PlanetBox {
        if (minX > maxX || minY > maxY || minZ > maxZ) {
            throw new IllegalArgumentException("The first block comes after the last one");
        }
    }

    /** A cube around a center, reaching {@code radius} blocks on each side of it. */
    public static PlanetBox around(int x, int y, int z, int radius) {
        return new PlanetBox(x - radius, y - radius, z - radius, x + radius, y + radius, z + radius);
    }

    public boolean contains(int x, int y, int z) {
        return x >= minX && x <= maxX && y >= minY && y <= maxY && z >= minZ && z <= maxZ;
    }

    /** Does it hold at least one block of this section (16 blocks on each axis)? */
    public boolean touchesSection(int sectionX, int sectionY, int sectionZ) {
        return touchesChunk(sectionX, sectionZ) && sectionY >= minY >> 4 && sectionY <= maxY >> 4;
    }

    public boolean touchesChunk(int chunkX, int chunkZ) {
        return chunkX >= minX >> 4 && chunkX <= maxX >> 4 && chunkZ >= minZ >> 4 && chunkZ <= maxZ >> 4;
    }
}
