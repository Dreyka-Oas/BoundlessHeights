package oas.dreyka.boundlesscosmos.cube;

import net.minecraft.world.level.chunk.LevelChunkSection;

/** One loaded 16x16x16 piece of the world outside the normal height range. */
public final class Cube {
    private final int y;
    private final LevelChunkSection section;
    private volatile boolean lit;
    /** Set again by the thread of the files when a write fails. */
    private volatile boolean unsaved;
    private long keepUntil;

    public Cube(int y, LevelChunkSection section) {
        this.y = y;
        this.section = section;
    }

    /** Section height: block height divided by 16. */
    public int y() {
        return y;
    }

    public LevelChunkSection section() {
        return section;
    }

    /** True once the light engine has finished with this cube, so it can be shown to players. */
    public boolean isLit() {
        return lit;
    }

    public void setLit() {
        lit = true;
    }

    public boolean isUnsaved() {
        return unsaved;
    }

    public void setUnsaved(boolean value) {
        unsaved = value;
    }

    /** Game time until which this cube stays loaded even with no player around. */
    public long keepUntil() {
        return keepUntil;
    }

    public void keepUntil(long gameTime) {
        keepUntil = Math.max(keepUntil, gameTime);
    }
}
