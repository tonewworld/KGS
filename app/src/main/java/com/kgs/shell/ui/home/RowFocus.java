package com.kgs.shell.ui.home;

import com.kgs.shell.core.focus.FocusDirection;
import com.kgs.shell.core.focus.FocusEngine;
import com.kgs.shell.core.focus.FocusNode;

import java.util.ArrayList;
import java.util.List;

/** Restrict the spatial engine to a row at horizontal edges. Preserve column intent over short rows. */
final class RowFocus {
    private final FocusEngine engine = new FocusEngine();
    private final List<List<FocusNode>> rows = new ArrayList<>();
    private int column;

    void replace(List<FocusNode> nodes) {
        String previous = id();
        rows.clear();
        for (FocusNode node : nodes) {
            if (node.groupId == rows.size()) {
                rows.add(new ArrayList<>());
            }
            rows.get(node.groupId).add(node);
        }
        engine.setNodes(nodes);
        FocusNode current = engine.getCurrent();
        if (current == null || !current.id.equals(previous)) {
            column = 0;
        } else if (rows.get(current.groupId).size() > column) {
            column = rows.get(current.groupId).indexOf(current);
        }
    }

    String id() {
        return engine.getCurrentId();
    }

    boolean select(String id) {
        if (!engine.focus(id)) {
            return false;
        }
        FocusNode target = engine.getCurrent();
        column = rows.get(target.groupId).indexOf(target);
        return true;
    }

    boolean move(FocusDirection direction) {
        FocusNode current = engine.getCurrent();
        if (current == null) {
            return false;
        }
        if (direction.isHorizontal()) {
            List<FocusNode> row = rows.get(current.groupId);
            int next = row.indexOf(current) + (direction == FocusDirection.RIGHT ? 1 : -1);
            if (next < 0 || next >= row.size() || !engine.move(direction)) {
                return false;
            }
            column = next;
            return true;
        }

        int group = current.groupId + (direction == FocusDirection.DOWN ? 1 : -1);
        if (group < 0 || group >= rows.size()) {
            return false;
        }
        // Only the neighbouring row is eligible, even when another row has a better geometric score.
        List<FocusNode> adjacent = rows.get(group);
        return engine.focus(adjacent.get(Math.min(column, adjacent.size() - 1)).id);
    }
}
