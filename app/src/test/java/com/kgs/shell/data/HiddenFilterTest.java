package com.kgs.shell.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Exercise cache publication without Android, a package manager or a filesystem. */
public class HiddenFilterTest {
    private final GameLibraryCache cache = new GameLibraryCache();
    private final GameItem game = item("demo.game", true);
    private final GameItem app = item("demo.app", false);

    private static GameItem item(String name, boolean game) {
        return new GameItem(name, name, game, 0, 0, 0, null);
    }

    @Test
    public void emptyScanClearsTheLastSuccessfulLibrary() {
        assertTrue(cache.snapshot().isEmpty());
        cache.restoreHidden(Collections.emptySet());
        cache.replace(Collections.singletonList(game));
        assertTrue(cache.replace(Collections.emptyList()).isEmpty());
        assertTrue(cache.snapshot().isEmpty());
    }

    @Test
    public void unhideRestoresOriginalOrderWithoutRescanning() {
        cache.restoreHidden(Collections.emptySet());
        cache.replace(Arrays.asList(game, app));
        assertTrue(cache.setHidden(game.packageName, true));
        assertFalse(cache.setHidden(game.packageName, true));
        assertEquals(Collections.singletonList(app), cache.snapshot());
        assertTrue(cache.setHidden(game.packageName, false));
        assertFalse(cache.setHidden(game.packageName, false));
        assertEquals(Arrays.asList(game, app), cache.snapshot());
    }

    @Test
    public void inFlightScanUsesLatestOverridesAndCannotResurrectRemovedApps() {
        cache.restoreHidden(Collections.emptySet());
        cache.replace(Arrays.asList(game, app));
        List<GameItem> nextScan = Collections.singletonList(app);
        cache.setHidden(app.packageName, true);
        cache.replace(nextScan);
        assertTrue(cache.snapshot().isEmpty());
        cache.setHidden(app.packageName, false);
        assertEquals(nextScan, cache.snapshot());
    }

    @Test
    public void savedChoicesSurviveRestartAndUninstalledPackagesAreHarmless() {
        Set<String> saved = new HashSet<>(Arrays.asList(game.packageName, "demo.removed"));
        cache.restoreHidden(saved);
        saved.clear();
        assertEquals(Collections.singletonList(app), cache.replace(Arrays.asList(game, app)));
        assertEquals(Arrays.asList("demo.game", "demo.removed"), cache.hiddenPackages());
        GameLibraryCache restarted = new GameLibraryCache();
        restarted.restoreHidden(new HashSet<>(cache.hiddenPackages()));
        assertEquals(Collections.singletonList(app), restarted.replace(Arrays.asList(game, app)));
    }

    @Test
    public void earlyChangesWinOverLatePreferenceRead() {
        cache.setHidden(game.packageName, false);
        cache.setHidden(app.packageName, false);
        cache.setHidden(app.packageName, true);
        cache.restoreHidden(new HashSet<>(Arrays.asList(game.packageName, "demo.other")));
        assertEquals(Collections.singletonList(game), cache.replace(Arrays.asList(game, app)));
        assertEquals(Arrays.asList("demo.app", "demo.other"), cache.hiddenPackages());
    }

    @Test
    public void snapshotsAreReadOnlyAndIndependentOfLaterUpdates() {
        cache.restoreHidden(Collections.emptySet());
        List<GameItem> source = new ArrayList<>(Arrays.asList(game, app));
        List<GameItem> before = cache.replace(source);
        source.clear();
        cache.setHidden(game.packageName, true);
        List<GameItem> filtered = cache.snapshot();
        List<String> hidden = cache.hiddenPackages();
        cache.setHidden(game.packageName, false);

        assertEquals(Arrays.asList(game, app), before);
        assertEquals(Collections.singletonList(app), filtered);
        assertEquals(Collections.singletonList(game.packageName), hidden);
        assertThrows(UnsupportedOperationException.class, before::clear);
        assertThrows(UnsupportedOperationException.class, filtered::clear);
        assertThrows(UnsupportedOperationException.class, hidden::clear);
    }
}
