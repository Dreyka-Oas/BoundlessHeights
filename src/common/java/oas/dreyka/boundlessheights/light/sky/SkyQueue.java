package oas.dreyka.boundlessheights.light.sky;

/** Added to the game's sky light engine: its stored light, and the queues of blocks it still has to brighten or darken. */
public interface SkyQueue {
    SkyStorage boundlessheights$layers();

    /** Queues a block that was lit by the open sky and is not any more; the top one darkens every way. */
    void boundlessheights$removeSource(long blockNode, boolean isTop);

    void boundlessheights$addSource(long blockNode);

    void boundlessheights$increase(long blockNode, long entry);
}
