package com.kgs.shell.ui.home;

import android.content.Context;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.TextView;

import com.kgs.shell.R;
import com.kgs.shell.core.focus.FocusDirection;
import com.kgs.shell.core.focus.FocusEngine;
import com.kgs.shell.core.focus.FocusNode;
import com.kgs.shell.data.GameItem;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.kgs.shell.ui.home.CardSpec.dp;

/** M2 grid. Children never compete with the engine for platform keyboard focus. */
public final class HomeView extends ViewGroup {
    private static final int COLUMNS = 8;
    private final FocusEngine engine = new FocusEngine();
    private final Map<String, GameItem> items = new LinkedHashMap<>();
    private final Map<String, CardView> cards = new LinkedHashMap<>();
    private FocusListener focusListener;
    private ActivationListener activationListener;
    private CardView selected;
    private int offset;

    /** Lets the activity keep its footer synchronized even after a data refresh. */
    public interface FocusListener {
        void onFocusChanged(String cardId);
    }

    /** Confirmation is separate from movement so holding a direction cannot open a game. */
    public interface ActivationListener {
        void onActivate(GameItem item);
    }

    public HomeView(Context context, AttributeSet attrs) {
        super(context, attrs);
        setDescendantFocusability(FOCUS_BLOCK_DESCENDANTS);
        engine.setListener((from, to, direction) -> highlight());
    }

    /** Bind unique package identities in display order, including the empty state. */
    public void setItems(List<GameItem> data) {
        removeAllViews();
        selected = null;
        offset = 0;
        cards.clear();
        items.clear();
        for (GameItem item : data) {
            String id = item.packageName;
            if (id == null || id.isEmpty() || items.putIfAbsent(id, item) != null) {
                continue;
            }
            CardView card = new CardView(getContext(), item.label, cards.size(), false);
            cards.put(id, card);
            card.setOnClickListener(v -> {
                focus(id);
                confirm();
            });
            addView(card);
        }
        if (cards.isEmpty()) {
            engine.clear();
            TextView empty = new TextView(getContext());
            empty.setText(R.string.kgs_empty);
            empty.setGravity(Gravity.CENTER);
            empty.setTextColor(0xFFFFFFFF);
            addView(empty);
        }
    }

    /** Expose stable keys without sharing the engine's mutable state. */
    public String getFocusedId() {
        return engine.getCurrentId();
    }

    /** Read the display title for the footer. */
    public String getFocusedTitle() {
        GameItem item = items.get(getFocusedId());
        return item == null ? getResources().getString(R.string.kgs_empty) : item.label;
    }

    /** Select a specific card for touch or back navigation. */
    public void focus(String cardId) {
        engine.focus(cardId);
    }

    /** Route all directions through a single engine. */
    public void move(FocusDirection direction) {
        engine.move(direction);
    }

    /** Resolve the selected item at confirmation time. */
    public void confirm() {
        GameItem item = items.get(getFocusedId());
        if (item != null && activationListener != null) {
            activationListener.onActivate(item);
        }
    }

    /** Return false at the first card so the host can handle system back. */
    public boolean returnToStart() {
        return !cards.isEmpty() && engine.focus(cards.keySet().iterator().next());
    }

    /** Register the footer observer. */
    public void setFocusListener(FocusListener listener) {
        focusListener = listener;
    }

    /** Register the confirmation handler. */
    public void setActivationListener(ActivationListener listener) {
        activationListener = listener;
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        super.onMeasure(widthSpec, heightSpec);
        int rows = Math.max(1, (cards.size() + COLUMNS - 1) / COLUMNS);
        int available = getMeasuredHeight() - dp(this, 24) * (rows - 1) - dp(this, 14);
        int height = Math.max(1, Math.min(dp(this, CardSpec.HEIGHT_DP), available / rows));
        int width = Math.round(height * (float) CardSpec.WIDTH_DP / CardSpec.HEIGHT_DP);
        for (int i = 0; i < getChildCount(); i++) {
            int w = cards.isEmpty() ? getMeasuredWidth() : width;
            int h = cards.isEmpty() ? getMeasuredHeight() : height;
            getChildAt(i).measure(MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY));
        }
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        if (cards.isEmpty()) {
            if (getChildCount() > 0) {
                getChildAt(0).layout(0, 0, getWidth(), getHeight());
            }
            return;
        }
        int rows = (cards.size() + COLUMNS - 1) / COLUMNS;
        int gap = dp(this, 24);
        int h = getChildAt(0).getMeasuredHeight();
        int w = getChildAt(0).getMeasuredWidth();
        int top = (getHeight() - rows * h - (rows - 1) * gap) / 2;
        int side = getResources().getDimensionPixelSize(R.dimen.kgs_side);
        List<FocusNode> nodes = new ArrayList<>();
        int i = 0;
        for (Map.Entry<String, CardView> entry : cards.entrySet()) {
            int row = i / COLUMNS;
            int x = side + (i % COLUMNS) * (w + dp(this, CardSpec.GAP_DP));
            int y = top + row * (h + gap);
            entry.getValue().layout(x - offset, y, x + w - offset, y + h);
            nodes.add(new FocusNode(entry.getKey(), row, x, y, x + w, y + h));
            i++;
        }
        engine.setNodes(nodes);
        highlight();
    }

    private void highlight() {
        CardView card = cards.get(getFocusedId());
        if (card == null) {
            return;
        }
        int side = getResources().getDimensionPixelSize(R.dimen.kgs_side);
        int delta = Math.min(0, card.getLeft() - side) + Math.max(0, card.getRight() - getWidth() + side);
        if (delta != 0) {
            offset += delta;
            for (CardView child : cards.values()) {
                child.offsetLeftAndRight(-delta);
            }
        }
        if (selected != card) {
            if (selected != null) {
                selected.highlight(false);
            }
            selected = card;
            selected.highlight(true);
            invalidate();
            if (focusListener != null) {
                focusListener.onFocusChanged(getFocusedId());
            }
        }
    }
}
