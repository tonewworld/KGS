package com.kgs.shell.core.focus;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;

/**
 * Directional focus engine for a 2D card grid.
 *
 * <h3>Algorithm</h3>
 * <ol>
 *   <li><b>Candidate filter</b>: keep nodes whose centre lies in the half-plane of the requested
 *       direction (e.g. RIGHT keeps {@code candidate.centerX > current.centerX + EPSILON}).</li>
 *   <li><b>Score</b>: {@code primary + ORTHOGONAL_WEIGHT * orthogonal + GROUP_PENALTY * crossGroup}.
 *       Primary is the distance along the movement axis, orthogonal is the offset on the other
 *       axis. The weight makes "straight ahead" beat "diagonal".</li>
 *   <li><b>Pick</b>: lowest score; ties break by node id so behaviour is deterministic and
 *       unit-testable.</li>
 * </ol>
 *
 * <p>No {@code android.*} dependency on purpose: this is the one piece of the project that must
 * be verifiable with plain JUnit.
 */
public final class FocusEngine {

    /** Minimum centre distance before a node counts as "in that direction". */
    public static final float EPSILON = 1.0f;

    /** Cost multiplier for drifting off-axis; >1 favours straight movement. */
    public static final float ORTHOGONAL_WEIGHT = 2.0f;

    /** Extra cost for leaving the current group (row/container). */
    public static final float GROUP_PENALTY = 12.0f;

    private static final int HISTORY_LIMIT = 32;

    /** Notified after the focus actually changes. {@code direction} is null for programmatic focus. */
    public interface Listener {
        void onFocusChanged(String fromId, String toId, FocusDirection direction);
    }

    private final List<FocusNode> nodes = new ArrayList<>();
    private final Deque<String> history = new ArrayDeque<>();

    private String currentId;
    private Listener listener;

    // ---------------------------------------------------------------- graph

    /** Replaces the node set. Keeps the current focus if that id still exists. */
    public void setNodes(List<FocusNode> newNodes) {
        nodes.clear();
        if (newNodes != null) {
            nodes.addAll(newNodes);
        }
        if (currentId != null && findById(currentId) == null) {
            currentId = null;
        }
        if (currentId == null && !nodes.isEmpty()) {
            currentId = nodes.get(0).id;
        }
    }

    public void addNode(FocusNode node) {
        nodes.add(node);
        if (currentId == null) {
            currentId = node.id;
        }
    }

    public void clear() {
        nodes.clear();
        history.clear();
        currentId = null;
    }

    public List<FocusNode> getNodes() {
        return Collections.unmodifiableList(nodes);
    }

    public String getCurrentId() {
        return currentId;
    }

    public FocusNode getCurrent() {
        return findById(currentId);
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    // -------------------------------------------------------------- actions

    /** Programmatic focus change; does not record history. */
    public boolean focus(String id) {
        FocusNode target = findById(id);
        if (target == null || id.equals(currentId)) {
            return false;
        }
        currentId = target.id;
        if (listener != null) {
            listener.onFocusChanged(null, target.id, null);
        }
        return true;
    }

    /** Moves focus one step. Returns false when no candidate exists in that direction. */
    public boolean move(FocusDirection direction) {
        if (direction == null) {
            return false;
        }
        FocusNode from = getCurrent();
        if (from == null && !nodes.isEmpty()) {
            currentId = nodes.get(0).id;
            return true;
        }
        if (from == null) {
            return false;
        }

        FocusNode best = null;
        float bestScore = Float.MAX_VALUE;

        for (FocusNode candidate : nodes) {
            if (candidate == from || !isInDirection(from, candidate, direction)) {
                continue;
            }
            float score = score(from, candidate, direction);
            if (score < bestScore || (score == bestScore && best != null && candidate.id.compareTo(best.id) < 0)) {
                bestScore = score;
                best = candidate;
            }
        }

        if (best == null) {
            return false;
        }
        changeTo(best, direction);
        return true;
    }

    /** Returns focus to the previously focused node. Used when coming back from a detail page. */
    public boolean restore() {
        while (!history.isEmpty()) {
            FocusNode node = findById(history.pop());
            if (node != null) {
                currentId = node.id;
                if (listener != null) {
                    listener.onFocusChanged(null, node.id, null);
                }
                return true;
            }
        }
        return false;
    }

    // --------------------------------------------------------------- helpers

    static boolean isInDirection(FocusNode from, FocusNode to, FocusDirection direction) {
        switch (direction) {
            case LEFT:
                return to.centerX() < from.centerX() - EPSILON;
            case RIGHT:
                return to.centerX() > from.centerX() + EPSILON;
            case UP:
                return to.centerY() < from.centerY() - EPSILON;
            case DOWN:
                return to.centerY() > from.centerY() + EPSILON;
            default:
                return false;
        }
    }

    /** Package-private so unit tests can assert the cost model directly. */
    static float score(FocusNode from, FocusNode to, FocusDirection direction) {
        float dx = to.centerX() - from.centerX();
        float dy = to.centerY() - from.centerY();

        float primary;
        float orthogonal;
        if (direction.isHorizontal()) {
            primary = Math.abs(dx);
            orthogonal = Math.abs(dy);
        } else {
            primary = Math.abs(dy);
            orthogonal = Math.abs(dx);
        }

        float score = primary + ORTHOGONAL_WEIGHT * orthogonal;
        if (to.groupId != from.groupId) {
            score += GROUP_PENALTY;
        }
        return score;
    }

    private void changeTo(FocusNode node, FocusDirection direction) {
        String fromId = currentId;
        if (fromId != null) {
            history.push(fromId);
            while (history.size() > HISTORY_LIMIT) {
                history.removeLast();
            }
        }
        currentId = node.id;
        if (listener != null) {
            listener.onFocusChanged(fromId, node.id, direction);
        }
    }

    private FocusNode findById(String id) {
        if (id == null) {
            return null;
        }
        for (FocusNode node : nodes) {
            if (id.equals(node.id)) {
                return node;
            }
        }
        return null;
    }
}
