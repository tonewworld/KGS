package com.kgs.shell.ui.home;

import com.kgs.shell.data.GameItem;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Pure projection of the visible library. Usage belongs to the repository, never to the view. */
public final class HomeRowBuilder {
    private static final int MAX_RECENT = 8;

    private HomeRowBuilder() {}

    /** Keep real timestamps only. The clock is reserved for future relative-time subtitles. */
    public static List<HomeRow> build(List<GameItem> items, long nowMs) {
        Map<String, GameItem> unique = new HashMap<>();
        for (GameItem item : items) {
            if (!item.game || item.packageName == null || item.packageName.trim().isEmpty()) {
                continue;
            }
            GameItem old = unique.get(item.packageName);
            if (old == null || item.lastUsedMs > old.lastUsedMs) {
                unique.put(item.packageName, item);
            }
        }
        List<GameItem> sorted = new ArrayList<>(unique.values());
        Collator collator = Collator.getInstance(Locale.CHINA);
        sorted.sort((a, b) -> {
            int byName = collator.compare(HomeCard.nameOf(a), HomeCard.nameOf(b));
            return byName != 0 ? byName : a.packageName.compareTo(b.packageName);
        });

        List<HomeCard> games = new ArrayList<>();
        List<HomeCard> recent = new ArrayList<>();
        for (GameItem game : sorted) {
            int style = games.size();
            games.add(HomeCard.game("games", game, style));
            if (game.lastUsedMs > 0) {
                recent.add(HomeCard.game("recent", game, style));
            }
        }
        recent.sort(Comparator.comparingLong((HomeCard card) -> card.lastUsedMs).reversed());
        List<HomeRow> result = new ArrayList<>(3);
        if (!recent.isEmpty()) {
            result.add(new HomeRow("recent", "最近游玩", recent.subList(0, Math.min(recent.size(), MAX_RECENT))));
        }
        if (!games.isEmpty()) {
            result.add(new HomeRow("games", "游戏库", games));
        }
        result.add(new HomeRow("tools", null, Collections.singletonList(HomeCard.settings())));
        return Collections.unmodifiableList(result);
    }
}
