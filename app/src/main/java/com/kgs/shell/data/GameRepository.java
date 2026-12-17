package com.kgs.shell.data;

import java.util.List;
import java.util.function.BiConsumer;

/** Shared game library. UI code reads snapshots and requests scans off the main thread. */
public interface GameRepository {

    /** Immutable visible items in scanner order, empty until the first successful scan. */
    List<GameItem> getCached();

    /** Block a background caller until the scan completes. On scan failure keep the last good snapshot. */
    List<GameItem> refresh();

    /**
     * Deliver the snapshot and last-scan success on the library worker, behind any pending scan.
     * Request a fresh query when returning from another app, reuse the queued scan at cold start.
     */
    void readAsync(boolean rescan, BiConsumer<List<GameItem>, Boolean> callback);

    /** Refilter the last scan immediately and persist the override without querying packages again. */
    void setHidden(String packageName, boolean hidden);

    /** Immutable snapshot of hidden names. Saved preferences are loaded during startup refresh. */
    List<String> hiddenPackages();
}
