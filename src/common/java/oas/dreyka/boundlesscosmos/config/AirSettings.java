package oas.dreyka.boundlesscosmos.config;

import oas.dreyka.oascore.api.OptionGroup;
import oas.dreyka.oascore.api.option.BoolOption;
import oas.dreyka.oascore.api.option.IntOption;

/** The settings of the air: where it stops, and who or what suffers without it. */
public final class AirSettings {
    /** Air or weather ending this high leaves the game as it is. */
    static final int HIGHEST_TOP = 2_000_000_000;

    private final BoolOption matters;
    private final IntOption top;
    private final IntOption seconds;
    private final IntOption damage;
    private final BoolOption playersSuffocate;
    private final BoolOption creaturesSuffocate;
    private final BoolOption airlessNight;
    private final BoolOption plantsNeedAir;
    private final BoolOption fireNeedsAir;

    /** The order here is the one of the file and of the screen. */
    AirSettings(OptionGroup group) {
        matters = group.bool("air", true);
        top = group.integer("airTop", 1000, -HIGHEST_TOP, HIGHEST_TOP);
        seconds = group.integer("airSeconds", 30, 1, 3600);
        damage = group.integer("airDamage", 2, 0, 1000);
        playersSuffocate = group.bool("playersSuffocate", true);
        creaturesSuffocate = group.bool("creaturesSuffocate", true);
        airlessNight = group.bool("airlessNight", true);
        plantsNeedAir = group.bool("plantsNeedAir", true);
        fireNeedsAir = group.bool("fireNeedsAir", true);
    }

    public boolean matters() {
        return matters.get();
    }

    /** Height from which the ground of the world itself has no air left. */
    public int top() {
        return top.get();
    }

    /** How long a player lasts without air. */
    public int seconds() {
        return seconds.get();
    }

    /** Half hearts lost each second without air. */
    public int damage() {
        return damage.get();
    }

    public boolean playersSuffocate() {
        return playersSuffocate.get();
    }

    public boolean creaturesSuffocate() {
        return creaturesSuffocate.get();
    }

    public boolean airlessNight() {
        return airlessNight.get();
    }

    public boolean plantsNeedAir() {
        return plantsNeedAir.get();
    }

    public boolean fireNeedsAir() {
        return fireNeedsAir.get();
    }
}
