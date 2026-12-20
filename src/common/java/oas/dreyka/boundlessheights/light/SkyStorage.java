package oas.dreyka.boundlessheights.light;

/** Added to the game's sky light storage: finds the next stored section of a column without walking the gap. */
public interface SkyStorage extends LightStorage {
    int boundlessheights$nextAbove(long zeroNode, int sectionY);

    int boundlessheights$nextBelow(long zeroNode, int sectionY);

    int boundlessheights$bottom();

    /** Sections made since the last call: no light has crossed their sides yet. */
    long[] boundlessheights$takeMade();
}
