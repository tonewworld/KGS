package com.kgs.shell.data;

/**
 * One entry in the game library. Immutable so it is safe to hand to background threads and
 * diff in list adapters.
 *
 * <p>{@code game} is a classification hint, not a guarantee: Android's
 * {@code ApplicationInfo.CATEGORY_GAME} is set by very few apps, so the scanner falls back to
 * heuristics (see {@link AppScanner}).
 */
public final class GameItem {

    public final String packageName;
    public final String label;
    public final boolean game;
    public final long lastUsedMs;
    public final long installedAtMs;
    public final int launchCount;
    /** Accent colour sampled from the icon, as {@code #RRGGBB}; null until sampled. */
    public final String accentHex;

    public GameItem(
            String packageName,
            String label,
            boolean game,
            long lastUsedMs,
            long installedAtMs,
            int launchCount,
            String accentHex) {
        this.packageName = packageName;
        this.label = label;
        this.game = game;
        this.lastUsedMs = lastUsedMs;
        this.installedAtMs = installedAtMs;
        this.launchCount = launchCount;
        this.accentHex = accentHex;
    }

    public GameItem withUsage(long lastUsedMs, int launchCount) {
        return new GameItem(
                packageName, label, game, lastUsedMs, installedAtMs, launchCount, accentHex);
    }

    public GameItem withAccent(String accentHex) {
        return new GameItem(
                packageName, label, game, lastUsedMs, installedAtMs, launchCount, accentHex);
    }

    @Override
    public String toString() {
        return "GameItem{" + packageName + ", label=" + label + ", game=" + game + "}";
    }
}
