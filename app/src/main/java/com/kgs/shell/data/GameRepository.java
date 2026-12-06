package com.kgs.shell.data;

import java.util.List;

/**
 * Read model for the library. Implementations must not block the main thread in
 * {@link #refresh()}; the UI layer calls it from a background executor and posts results back.
 */
public interface GameRepository {

    /** Last known snapshot, possibly empty. Never null. */
    List<GameItem> getCached();

    /** Re-scans installed packages and updates the cache. Blocking. */
    List<GameItem> refresh();

    /** Persists a user override (hidden / pinned / custom order). */
    void setHidden(String packageName, boolean hidden);

    /** Package names the user chose to hide from the home screen. */
    List<String> hiddenPackages();
}
