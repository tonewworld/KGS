package com.kgs.shell.ui.home;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.kgs.shell.data.GameItem;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Fixtures carry only explicit usage. Scanning or displaying an item must never make it recent. */
public class HomeRowBuilderTest {
    private static GameItem game(String id, String title, long last) {
        return new GameItem(id, title, true, last, 0, 0, null);
    }

    @Test
    public void emptyLibraryStillHasSettings() {
        List<HomeRow> rows = HomeRowBuilder.build(Collections.emptyList(), 100);
        assertEquals(1, rows.size());
        assertEquals("tools", rows.get(0).id);
        HomeCard settings = rows.get(0).cards.get(0);
        assertEquals(HomeCard.Kind.ACTION, settings.kind);
        assertNull(settings.packageName);
        assertEquals("设置", settings.title);
    }

    @Test
    public void unusedGamesAreSortedByTitleThenPackageAndNonGamesAreExcluded() {
        List<HomeRow> rows = HomeRowBuilder.build(Arrays.asList(
                game("c", "Beta", 0), game("b", "Alpha", 0), game("a", "Alpha", 0),
                new GameItem("other", "Other", false, 40, 0, 1, null)), 100);
        assertEquals(2, rows.size());
        assertEquals("games", rows.get(0).id);
        assertEquals(3, rows.get(0).cards.size());
        assertEquals("a", rows.get(0).cards.get(0).packageName);
        assertEquals("b", rows.get(0).cards.get(1).packageName);
        assertEquals("c", rows.get(0).cards.get(2).packageName);
    }

    @Test
    public void recentIsNewestFirstCappedAndIdsAreUniqueAcrossRows() {
        List<GameItem> games = new ArrayList<>();
        for (int i = 0; i <= 10; i++) {
            games.add(game("p" + i, "Name" + i, i));
        }
        List<HomeRow> rows = HomeRowBuilder.build(games, 100);
        assertEquals("recent", rows.get(0).id);
        assertEquals(8, rows.get(0).cards.size());
        assertEquals(11, rows.get(1).cards.size());
        for (int i = 0; i < 8; i++) {
            assertEquals(10 - i, rows.get(0).cards.get(i).lastUsedMs);
        }
        Set<String> ids = new HashSet<>();
        for (HomeRow row : rows) {
            for (HomeCard card : row.cards) {
                assertTrue(ids.add(card.id));
            }
        }
    }

    @Test
    public void duplicateKeepsMoreRecentRecordAndBlankLabelFallsBackToPackage() {
        List<HomeRow> rows = HomeRowBuilder.build(Arrays.asList(
                game("a.b", " ", 8), game("a.b", "Old", 1), game("a.c", "Z", 0)), 100);
        assertEquals(1, rows.get(0).cards.size());
        assertEquals("a.b", rows.get(0).cards.get(0).title);
        assertEquals(2, rows.get(1).cards.size());
        assertEquals("recent:a.b", rows.get(0).cards.get(0).id);
    }

    @Test(expected = UnsupportedOperationException.class)
    public void rowSnapshotCannotBeMutated() {
        HomeRowBuilder.build(Collections.emptyList(), 100).get(0).cards.clear();
    }
}
