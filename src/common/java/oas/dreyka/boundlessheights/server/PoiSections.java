package oas.dreyka.boundlessheights.server;

import java.util.Optional;
import net.minecraft.server.level.ServerLevel;

/** Added to the store of village points of interest, which the game only made for normal heights. */
public interface PoiSections<R> {
    /** Drops a section that is no longer loaded. */
    void boundlessheights$forget(long section);

    Optional<R> boundlessheights$known(long section);

    /** Null when the store does not belong to a running world. */
    ServerLevel boundlessheights$level();
}
