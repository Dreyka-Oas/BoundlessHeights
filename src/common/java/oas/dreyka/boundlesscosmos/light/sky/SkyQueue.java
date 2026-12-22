package oas.dreyka.boundlesscosmos.light.sky;

/** Added to the game's sky light engine: its stored light, and the queues of blocks it still has to brighten or darken. */
public interface SkyQueue {
    SkyStorage boundlesscosmos$layers();

    /** Queues a block that was lit by the open sky and is not any more; the top one darkens every way. */
    void boundlesscosmos$removeSource(long blockNode, boolean isTop);

    void boundlesscosmos$addSource(long blockNode);

    void boundlesscosmos$increase(long blockNode, long entry);
}
