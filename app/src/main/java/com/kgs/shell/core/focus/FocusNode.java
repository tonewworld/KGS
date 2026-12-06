package com.kgs.shell.core.focus;

/**
 * A focusable rectangle in window coordinates.
 *
 * <p>Deliberately free of {@code android.*} imports so the focus model can be unit tested
 * on the JVM. The UI layer converts view bounds into these nodes.
 *
 * <p>{@code groupId} identifies the row/container the node belongs to. Moving across groups
 * costs extra (see {@link FocusEngine#GROUP_PENALTY}) so the focus does not "jump" to a
 * neighbouring row when a node in the current row exists.
 */
public final class FocusNode {

    public final String id;
    public final int groupId;
    public final float left;
    public final float top;
    public final float right;
    public final float bottom;

    public FocusNode(String id, int groupId, float left, float top, float right, float bottom) {
        if (id == null || id.isEmpty()) {
            throw new IllegalArgumentException("FocusNode id must not be empty");
        }
        if (right < left || bottom < top) {
            throw new IllegalArgumentException("FocusNode has inverted bounds: " + id);
        }
        this.id = id;
        this.groupId = groupId;
        this.left = left;
        this.top = top;
        this.right = right;
        this.bottom = bottom;
    }

    public float centerX() {
        return (left + right) * 0.5f;
    }

    public float centerY() {
        return (top + bottom) * 0.5f;
    }

    public float width() {
        return right - left;
    }

    public float height() {
        return bottom - top;
    }

    @Override
    public String toString() {
        return "FocusNode{"
                + id
                + ", group="
                + groupId
                + ", bounds=["
                + left
                + ","
                + top
                + ","
                + right
                + ","
                + bottom
                + "]}";
    }
}
