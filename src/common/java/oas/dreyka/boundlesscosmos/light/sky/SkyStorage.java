package oas.dreyka.boundlesscosmos.light.sky;

import oas.dreyka.boundlesscosmos.light.LightStorage;

/** Added to the game's sky light storage: finds the next stored section of a column without walking the gap. */
public interface SkyStorage extends LightStorage {
    int boundlesscosmos$nextAbove(long zeroNode, int sectionY);

    int boundlesscosmos$nextBelow(long zeroNode, int sectionY);

    int boundlesscosmos$bottom();

    /** Sections made since the last call: no light has crossed their sides yet. */
    long[] boundlesscosmos$takeMade();
}
