package oas.dreyka.boundlesscosmos.server;

import java.util.Optional;
import net.minecraft.server.level.ServerLevel;

/** Added to the store of village points of interest, which the game only made for normal heights. */
public interface PoiSections<R> {
    /** Drops a section that is no longer loaded. */
    void boundlesscosmos$forget(long section);

    Optional<R> boundlesscosmos$known(long section);

    /** Null when the store does not belong to a running world. */
    ServerLevel boundlesscosmos$level();
}
