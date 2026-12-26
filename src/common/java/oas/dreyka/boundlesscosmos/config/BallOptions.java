package oas.dreyka.boundlesscosmos.config;

import oas.dreyka.boundlesscosmos.planet.sky.SkyPlan;
import oas.dreyka.oascore.api.OptionGroup;
import oas.dreyka.oascore.api.option.BoolOption;
import oas.dreyka.oascore.api.option.IntOption;

/** The settings of the sun or of the moon: there or not, where, how big, how strongly it pulls. */
record BallOptions(BoolOption isThere, IntOption x, IntOption y, IntOption z, IntOption radius, IntOption gravity,
                   BoolOption snows) {
    /** In percent. */
    static final int STRONGEST_PULL = 400;
    /** Leaves room for the largest ball before the end of the world. */
    private static final int FARTHEST = 900_000_000;
    private static final int SMALLEST_RADIUS = 32;
    private static final int LARGEST_RADIUS = 20_000;

    static BallOptions of(OptionGroup group, String name, SkyPlan.Ball normal) {
        return new BallOptions(
            group.bool(name, true),
            group.integer(name + "X", normal.x(), -FARTHEST, FARTHEST),
            group.integer(name + "Y", normal.y(), -FARTHEST, FARTHEST),
            group.integer(name + "Z", normal.z(), -FARTHEST, FARTHEST),
            group.integer(name + "Radius", normal.radius(), SMALLEST_RADIUS, LARGEST_RADIUS),
            group.integer(name + "Gravity", normal.gravity(), 0, STRONGEST_PULL),
            group.bool(name + "Snows", normal.snows()));
    }

    /** Null when it is not there. */
    SkyPlan.Ball read() {
        return isThere.get() ? new SkyPlan.Ball(x.get(), y.get(), z.get(), radius.get(), gravity.get(), snows.get()) : null;
    }
}
