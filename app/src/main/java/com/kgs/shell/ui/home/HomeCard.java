package com.kgs.shell.ui.home;

import com.kgs.shell.data.GameItem;

/** Row-qualified identity lets the same game have distinct library and recent focus targets. */
public final class HomeCard {
    public enum Kind { GAME, ACTION }

    public final String id;
    public final String title;
    public final String subtitle;
    public final String packageName;
    public final Kind kind;
    public final String accentHex;
    public final long lastUsedMs;
    final int style;

    private HomeCard(String id, String title, String subtitle, String packageName, Kind kind,
            String accentHex, long lastUsedMs, int style) {
        this.id = id;
        this.title = title;
        this.subtitle = subtitle;
        this.packageName = packageName;
        this.kind = kind;
        this.accentHex = accentHex;
        this.lastUsedMs = lastUsedMs;
        this.style = style;
    }

    static String nameOf(GameItem item) {
        return item.label == null || item.label.trim().isEmpty() ? item.packageName : item.label.trim();
    }

    static HomeCard game(String row, GameItem item, int style) {
        return new HomeCard(row + ":" + item.packageName, nameOf(item), null, item.packageName, Kind.GAME,
                item.accentHex, item.lastUsedMs, style);
    }

    static HomeCard settings() {
        return new HomeCard("tools:settings", "设置", "系统设置", null, Kind.ACTION, null, 0, 0);
    }
}
