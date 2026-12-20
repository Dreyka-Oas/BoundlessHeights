package oas.boundlessy.server;

/** Added to the store of village points of interest: drops a section that is no longer loaded. */
public interface PoiSections {
    void boundlessy$forget(long section);
}
