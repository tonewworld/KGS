package com.kgs.shell.core.focus;

/**
 * Four-way focus direction. Analog stick input must be quantised to one of these
 * before it reaches {@link FocusEngine}; repetition/acceleration belongs to the input layer.
 */
public enum FocusDirection {
    UP,
    DOWN,
    LEFT,
    RIGHT;

    public FocusDirection opposite() {
        switch (this) {
            case UP:
                return DOWN;
            case DOWN:
                return UP;
            case LEFT:
                return RIGHT;
            default:
                return LEFT;
        }
    }

    public boolean isHorizontal() {
        return this == LEFT || this == RIGHT;
    }
}
