package oas.dreyka.boundlessheights.client;

import net.minecraft.world.phys.Vec3;

/**
 * The point sounds are placed from. The sound library keeps places in short numbers, which are wrong by whole blocks
 * millions of blocks away: the listener and the sounds around are both counted from this point instead.
 *
 * <p>Sound thread only. A sound still playing while the point moves is lost, once every 65,536 blocks.
 */
public final class SoundOrigin {
    private static final double STEP = 65_536;
    private static Vec3 origin = Vec3.ZERO;

    private SoundOrigin() {
    }

    public static Vec3 follow(Vec3 listener) {
        origin = new Vec3(snap(listener.x), snap(listener.y), snap(listener.z));
        return fromOrigin(listener);
    }

    public static Vec3 fromOrigin(Vec3 place) {
        return place.subtract(origin);
    }

    private static double snap(double place) {
        return Math.rint(place / STEP) * STEP;
    }
}
