package com.kgs.shell.ui.input;

import android.view.KeyEvent;
import android.view.MotionEvent;

import com.kgs.shell.core.focus.FocusDirection;

/** Converts hardware buttons to a single command stream before Android's view focus search. */
public final class InputRouter {
    private static final long REPEAT_MS = 90;

    public interface Callback {
        void onMove(FocusDirection direction);
        void onConfirm();
        void onBack();
    }

    private final Callback callback;
    private long lastDown = -REPEAT_MS;
    private int lastKey = KeyEvent.KEYCODE_UNKNOWN;

    public InputRouter(Callback callback) {
        this.callback = callback;
    }

    /** Consume key-up too, so a single physical press cannot also activate a child view. */
    public boolean handleKeyEvent(KeyEvent event) {
        int code = event.getKeyCode();
        FocusDirection direction = null;
        boolean back = false;
        switch (code) {
            case KeyEvent.KEYCODE_DPAD_UP:    direction = FocusDirection.UP; break;
            case KeyEvent.KEYCODE_DPAD_DOWN:  direction = FocusDirection.DOWN; break;
            case KeyEvent.KEYCODE_DPAD_LEFT:  direction = FocusDirection.LEFT; break;
            case KeyEvent.KEYCODE_DPAD_RIGHT: direction = FocusDirection.RIGHT; break;
            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_NUMPAD_ENTER:
            case KeyEvent.KEYCODE_BUTTON_A:
            case KeyEvent.KEYCODE_DPAD_CENTER: break;
            case KeyEvent.KEYCODE_BUTTON_B:
            case KeyEvent.KEYCODE_ESCAPE:
            case KeyEvent.KEYCODE_BACK: back = true; break;
            default: return false;
        }
        if (event.getAction() != KeyEvent.ACTION_DOWN) {
            return true;
        }
        long time = event.getEventTime();
        if (event.getRepeatCount() > 0 && (direction == null || (code == lastKey && time - lastDown < REPEAT_MS))) {
            return true;
        }
        lastKey = code;
        lastDown = time;
        if (direction != null) {
            callback.onMove(direction);
        } else if (back) {
            callback.onBack();
        } else {
            callback.onConfirm();
        }
        return true;
    }

    /** Analog dead zones and repetition are handled separately in M8. */
    public boolean handleGenericMotion(MotionEvent event) {
        return false;
    }
}
