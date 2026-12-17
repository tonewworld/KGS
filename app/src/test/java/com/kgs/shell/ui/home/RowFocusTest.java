package com.kgs.shell.ui.home;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.kgs.shell.core.focus.FocusDirection;
import com.kgs.shell.core.focus.FocusNode;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Verify movement using logical coordinates, independently of the current animated offsets. */
public class RowFocusTest {
    private final RowFocus focus = new RowFocus();

    private static List<FocusNode> grid(int... lengths) {
        List<FocusNode> nodes = new ArrayList<>();
        for (int group = 0; group < lengths.length; group++) {
            for (int i = 0; i < lengths[group]; i++) {
                int x = i * 172;
                int y = group * 272;
                nodes.add(new FocusNode(group + ":" + i, group, x, y, x + 160, y + 200));
            }
        }
        return nodes;
    }

    @Test
    public void horizontalEdgesDoNotFallIntoLongerRows() {
        focus.replace(grid(2, 20, 1));
        assertTrue(focus.move(FocusDirection.RIGHT));
        assertFalse(focus.move(FocusDirection.RIGHT));
        assertEquals("0:1", focus.id());
        assertTrue(focus.move(FocusDirection.DOWN));
        assertEquals("1:1", focus.id());
        assertTrue(focus.move(FocusDirection.DOWN));
        assertFalse(focus.move(FocusDirection.RIGHT));
        assertFalse(focus.move(FocusDirection.DOWN));
        assertEquals("2:0", focus.id());
    }

    @Test
    public void returningFromSettingsOrShortRecentRowRestoresPreferredColumn() {
        focus.replace(grid(2, 20, 1));
        focus.select("1:15");
        assertTrue(focus.move(FocusDirection.DOWN));
        assertEquals("2:0", focus.id());
        focus.replace(grid(2, 20, 1));
        assertTrue(focus.move(FocusDirection.UP));
        assertEquals("1:15", focus.id());
        assertTrue(focus.move(FocusDirection.UP));
        assertEquals("0:1", focus.id());
        assertTrue(focus.move(FocusDirection.DOWN));
        assertEquals("1:15", focus.id());
    }

    @Test
    public void horizontalInputUpdatesPreferenceAndRemovedItemsFallBackToFirstCard() {
        focus.replace(grid(4, 12, 1));
        focus.select("1:11");
        focus.move(FocusDirection.UP);
        focus.move(FocusDirection.LEFT);
        focus.move(FocusDirection.DOWN);
        assertEquals("1:2", focus.id());
        focus.replace(grid(1));
        assertEquals("0:0", focus.id());
        focus.replace(Collections.emptyList());
        assertFalse(focus.move(FocusDirection.LEFT));
    }
}
