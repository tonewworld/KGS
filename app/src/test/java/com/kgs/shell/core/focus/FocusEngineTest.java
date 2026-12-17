package com.kgs.shell.core.focus;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;

import java.util.Arrays;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * JVM-level tests for the focus model. These must pass without an emulator:
 * {@code ./gradlew :app:testDebugUnitTest}.
 */
public class FocusEngineTest {

    private FocusEngine engine;

    private static FocusNode node(String id, int group, float l, float t, float r, float b) {
        return new FocusNode(id, group, l, t, r, b);
    }

    @Before
    public void setUp() {
        engine = new FocusEngine();
    }

    @Test
    public void emptyEngineDoesNotMove() {
        assertFalse(engine.move(FocusDirection.RIGHT));
        assertFalse(engine.restore());
    }

    @Test
    public void movesRightAlongRow() {
        engine.setNodes(Arrays.asList(
                node("a", 1, 0, 0, 100, 100),
                node("b", 1, 120, 0, 220, 100),
                node("c", 1, 240, 0, 340, 100)));

        assertEquals("a", engine.getCurrentId());
        assertTrue(engine.move(FocusDirection.RIGHT));
        assertEquals("b", engine.getCurrentId());
        assertTrue(engine.move(FocusDirection.RIGHT));
        assertEquals("c", engine.getCurrentId());
        assertFalse(engine.move(FocusDirection.RIGHT));
        assertEquals("c", engine.getCurrentId());
    }

    @Test
    public void movesBackLeft() {
        engine.setNodes(Arrays.asList(
                node("a", 1, 0, 0, 100, 100),
                node("b", 1, 120, 0, 220, 100)));

        engine.focus("b");
        assertTrue(engine.move(FocusDirection.LEFT));
        assertEquals("a", engine.getCurrentId());
    }

    @Test
    public void prefersSameColumnOverDiagonal() {
        engine.setNodes(Arrays.asList(
                node("a", 1, 0, 0, 100, 100),
                node("b", 1, 120, 0, 220, 100),
                node("c", 2, 0, 120, 100, 220),
                node("d", 2, 120, 120, 220, 220)));

        engine.focus("b");
        assertTrue(engine.move(FocusDirection.DOWN));
        assertEquals("d", engine.getCurrentId());
    }

    @Test
    public void groupPenaltyIsAppliedToTheCostModel() {
        FocusNode from = node("a", 1, 0, 0, 100, 100);
        FocusNode sameGroup = node("x", 1, 120, 0, 220, 100);
        FocusNode otherGroup = node("y", 2, 120, 0, 220, 100);

        assertEquals(120f, FocusEngine.score(from, sameGroup, FocusDirection.RIGHT), 0.01f);
        assertEquals(
                120f + FocusEngine.GROUP_PENALTY,
                FocusEngine.score(from, otherGroup, FocusDirection.RIGHT),
                0.01f);
    }

    @Test
    public void restoreWalksBackThroughHistory() {
        engine.setNodes(Arrays.asList(
                node("a", 1, 0, 0, 100, 100),
                node("b", 1, 120, 0, 220, 100),
                node("c", 1, 240, 0, 340, 100)));

        engine.move(FocusDirection.RIGHT);
        engine.move(FocusDirection.RIGHT);
        assertEquals("c", engine.getCurrentId());

        assertTrue(engine.restore());
        assertEquals("b", engine.getCurrentId());
        assertTrue(engine.restore());
        assertEquals("a", engine.getCurrentId());
    }

    @Test
    public void listenerFiresOncePerChange() {
        AtomicInteger changes = new AtomicInteger();
        engine.setListener((fromId, toId, direction) -> changes.incrementAndGet());
        engine.setNodes(Arrays.asList(
                node("a", 1, 0, 0, 100, 100),
                node("b", 1, 120, 0, 220, 100)));

        engine.move(FocusDirection.RIGHT);
        assertEquals(1, changes.get());
        engine.move(FocusDirection.RIGHT); // no candidate
        assertEquals(1, changes.get());
    }

    @Test
    public void setNodesKeepsFocusWhenIdStillExists() {
        engine.setNodes(Arrays.asList(
                node("a", 1, 0, 0, 100, 100),
                node("b", 1, 120, 0, 220, 100)));
        engine.focus("b");

        engine.setNodes(Arrays.asList(
                node("b", 1, 0, 0, 100, 100),
                node("c", 1, 120, 0, 220, 100)));

        assertEquals("b", engine.getCurrentId());
    }

    @Test
    public void twoRowGridKeepsColumnAfterThreeStepsAndStopsAtTheEdges() {
        for (int i = 0; i < 16; i++) {
            int x = (i % 8) * 172;
            int y = (i / 8) * 224;
            engine.addNode(node("game" + i, i / 8, x, y, x + 160, y + 200));
        }
        for (int i = 1; i <= 3; i++) {
            assertTrue(engine.move(FocusDirection.RIGHT));
            assertEquals("game" + i, engine.getCurrentId());
        }
        assertTrue(engine.move(FocusDirection.DOWN));
        assertEquals("game11", engine.getCurrentId());
        assertFalse(engine.move(FocusDirection.DOWN));
        for (int i = 0; i < 9; i++) {
            engine.move(FocusDirection.LEFT);
        }
        assertEquals("game8", engine.getCurrentId());
        assertTrue(engine.move(FocusDirection.UP));
        assertEquals("game0", engine.getCurrentId());
        assertFalse(engine.move(FocusDirection.LEFT));
    }
}
