package oas.boundlessy.light;

/** Added to the game's sky light storage: finds the next stored section of a column without walking the gap. */
public interface SkyStorage extends LightStorage {
    int boundlessy$nextAbove(long zeroNode, int sectionY);

    int boundlessy$nextBelow(long zeroNode, int sectionY);

    int boundlessy$bottom();
}
