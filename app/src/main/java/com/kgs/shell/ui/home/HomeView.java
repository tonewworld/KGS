package com.kgs.shell.ui.home;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.TextView;

import com.kgs.shell.R;
import com.kgs.shell.core.focus.FocusDirection;
import com.kgs.shell.core.focus.FocusNode;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static com.kgs.shell.ui.home.CardSpec.dp;

/** Scrolls the presentation independently of the logical grid used for controller navigation. */
public final class HomeView extends ViewGroup {
    private final RowFocus focus = new RowFocus();
    private final List<Row> rows = new ArrayList<>();
    private final Map<String, Slot> slots = new HashMap<>();
    private final int side = getResources().getDimensionPixelSize(R.dimen.kgs_side);
    private final int rowGap = dp(this, 28);
    private final int headingSpace = dp(this, 44);
    private final int margin = dp(this, 8);
    private final int slop = ViewConfiguration.get(getContext()).getScaledTouchSlop();
    private final TextView message;
    private final TextView hint;
    private FocusListener focusListener;
    private ActivationListener activationListener;
    private ExecutorService icons;
    private Slot selected;
    private String pendingId;
    private boolean geometryDirty = true;
    private int contentHeight;
    private float verticalOffset;
    private ValueAnimator scroll;
    private float downX;
    private float downY;

    private static final class Row {
        final List<Slot> cards = new ArrayList<>();
        TextView heading;
        TextView position;
        int top;
        int height;
        float offset;
    }

    private static final class Slot {
        final HomeCard model;
        final CardView view;
        final Row row;
        FocusNode bounds;
        boolean requestedIcon;

        Slot(HomeCard model, CardView view, Row row) {
            this.model = model;
            this.view = view;
            this.row = row;
        }
    }

    /** Lets the footer follow programmatic, touch and controller selection. */
    public interface FocusListener {
        void onFocusChanged(String cardId);
    }

    /** Keep platform actions in the host activity. */
    public interface ActivationListener {
        void onActivate(HomeCard card);
    }

    public HomeView(Context context, AttributeSet attrs) {
        super(context, attrs);
        setDescendantFocusability(FOCUS_BLOCK_DESCENDANTS);
        message = label(22, true);
        hint = label(14, false);
        message.setText(R.string.kgs_loading);
        addView(message);
        addView(hint);
    }

    private TextView label(int sp, boolean bold) {
        TextView text = new TextView(getContext());
        text.setFocusable(false);
        text.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        text.setSingleLine(true);
        text.setEllipsize(TextUtils.TruncateAt.END);
        text.setTextColor(bold ? 0xFFF6F9FF : 0xFFBBCBDD);
        text.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        if (bold) {
            text.setTypeface(Typeface.DEFAULT_BOLD);
        }
        return text;
    }

    /** A new snapshot is independent of old icon requests and animation callbacks. */
    public void setRows(List<HomeRow> data) {
        stopScroll();
        removeAllViews();
        selected = null;
        rows.clear();
        slots.clear();
        verticalOffset = 0;
        geometryDirty = true;
        boolean hasGames = false;
        for (HomeRow model : data) {
            Row row = new Row();
            for (HomeCard card : model.cards) {
                if (slots.containsKey(card.id)) {
                    continue;
                }
                boolean action = card.kind == HomeCard.Kind.ACTION;
                hasGames |= !action;
                String label = action && card.subtitle != null ? card.subtitle : card.title;
                CardView view = new CardView(getContext(), label, card.style, action);
                Slot slot = new Slot(card, view, row);
                row.cards.add(slot);
                slots.put(card.id, slot);
                view.setOnClickListener(v -> {
                    focus(card.id);
                    confirm();
                });
                addView(view);
            }
            if (row.cards.isEmpty()) {
                continue;
            }
            if (model.title != null) {
                row.heading = label(21, true);
                row.heading.setText(model.title);
                int symbol = "recent".equals(model.id) ? R.drawable.kgs_recent : R.drawable.kgs_library;
                row.heading.setCompoundDrawablesRelativeWithIntrinsicBounds(symbol, 0, 0, 0);
                row.heading.setCompoundDrawablePadding(dp(this, 9));
                row.position = label(14, false);
                row.position.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
                row.position.setText(getResources().getString(R.string.kgs_position, 1, row.cards.size()));
                addView(row.heading);
                addView(row.position);
            }
            rows.add(row);
        }
        if (!hasGames) {
            message.setText(R.string.kgs_empty);
            hint.setText(R.string.kgs_empty_hint);
            addView(message);
            addView(hint);
        }
        requestLayout();
    }

    /** Distinguish first-scan errors from a successful scan with zero installed games. */
    public void showScanError() {
        if (message.getParent() == this) {
            message.setText(R.string.kgs_scan_failed);
            hint.setText(R.string.kgs_retry_hint);
        }
    }

    /** The id remains stable even if another row contains the same package. */
    public String getFocusedId() {
        return pendingId != null ? pendingId : focus.id();
    }

    /** The footer can display the unabridged title even when a narrow card truncates it. */
    public String getFocusedTitle() {
        return selected == null ? "" : selected.view.getContentDescription().toString();
    }

    /** Accept a restored selection before the asynchronous library is available. */
    public void focus(String id) {
        if (geometryDirty || rows.isEmpty()) {
            pendingId = id;
        } else if (focus.select(id)) {
            highlight(true);
        }
    }

    /** Only successful focus changes can initiate scrolling. */
    public void move(FocusDirection direction) {
        if (!geometryDirty && focus.move(direction)) {
            highlight(true);
        }
    }

    /** Resolve the card at confirmation time, including after a library refresh. */
    public void confirm() {
        if (selected != null && activationListener != null) {
            activationListener.onActivate(selected.model);
        }
    }

    /** System back is delegated to the host only at the first card. */
    public boolean returnToStart() {
        if (geometryDirty || rows.isEmpty() || !focus.select(rows.get(0).cards.get(0).model.id)) {
            return false;
        }
        highlight(true);
        return true;
    }

    /** Register the footer observer. */
    public void setFocusListener(FocusListener listener) {
        focusListener = listener;
    }

    /** Register the action handler. */
    public void setActivationListener(ActivationListener listener) {
        activationListener = listener;
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        super.onMeasure(widthSpec, heightSpec);
        int inner = Math.max(1, getMeasuredWidth() - 2 * side);
        int available = Math.max(1, getMeasuredHeight() - headingSpace - 2 * margin);
        int height = Math.min(dp(this, CardSpec.HEIGHT_DP), available);
        int width = Math.min(inner, Math.min(dp(this, CardSpec.WIDTH_DP), Math.max(dp(this, 108), height * 4 / 5)));
        contentHeight = 0;
        if (message.getParent() == this) {
            exact(message, inner, dp(this, 36));
            exact(hint, inner, dp(this, 26));
            contentHeight = dp(this, 62);
        }
        for (Row row : rows) {
            if (contentHeight > 0) {
                contentHeight += rowGap;
            }
            if (row.heading != null) {
                int counter = Math.min(inner / 3, dp(this, 100));
                exact(row.heading, inner - counter, dp(this, 32));
                exact(row.position, counter, dp(this, 32));
                contentHeight += headingSpace;
            }
            boolean tool = row.cards.get(0).model.kind == HomeCard.Kind.ACTION;
            row.height = tool ? dp(this, 52) : height;
            for (Slot slot : row.cards) {
                exact(slot.view, tool ? Math.min(dp(this, CardSpec.WIDTH_DP), inner) : width, row.height);
            }
            contentHeight += row.height;
        }
    }

    private static void exact(View view, int w, int h) {
        view.measure(MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY));
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        if (!changed && !geometryDirty) {
            placeChildren();
            return;
        }
        stopScroll();
        geometryDirty = false;
        int y = initialTop();
        if (message.getParent() == this) {
            y += dp(this, 62) + rowGap;
        }
        List<FocusNode> nodes = new ArrayList<>(slots.size());
        for (int i = 0; i < rows.size(); i++) {
            Row row = rows.get(i);
            row.top = y;
            if (row.heading != null) {
                y += headingSpace;
            }
            int x = side;
            for (Slot slot : row.cards) {
                int right = x + slot.view.getMeasuredWidth();
                slot.bounds = new FocusNode(slot.model.id, i, x, y, right, y + row.height);
                nodes.add(slot.bounds);
                x = right + dp(this, CardSpec.GAP_DP);
            }
            row.offset = Math.min(row.offset, Math.max(0, x - dp(this, CardSpec.GAP_DP) + side - getWidth()));
            y += row.height + rowGap;
        }
        focus.replace(nodes);
        if (!rows.isEmpty() && pendingId != null) {
            focus.select(pendingId);
            pendingId = null;
        }
        highlight(false);
    }

    private int initialTop() {
        return Math.max(margin, (getHeight() - contentHeight) / 2);
    }

    private void highlight(boolean animate) {
        Slot next = slots.get(focus.id());
        if (next == null) {
            placeChildren();
            return;
        }
        if (next != selected) {
            if (selected != null) {
                selected.view.highlight(false);
            }
            selected = next;
            selected.view.highlight(true);
            Row row = next.row;
            if (row.position != null) {
                row.position.setText(getResources().getString(R.string.kgs_position,
                        row.cards.indexOf(next) + 1, row.cards.size()));
            }
            if (focusListener != null) {
                focusListener.onFocusChanged(next.model.id);
            }
        }
        ensureVisible(next, animate);
    }

    private void ensureVisible(Slot slot, boolean animate) {
        boolean interrupted = scroll != null && scroll.isRunning();
        if (interrupted) {
            scroll.end();
        }
        Row row = slot.row;
        FocusNode node = slot.bounds;
        float x = Math.max(node.right - getWidth() + side, Math.min(row.offset, node.left - side));
        float y = Math.max(node.bottom + margin - getHeight(), Math.min(verticalOffset, row.top - margin));
        y = Math.max(0, Math.min(y, contentHeight + 2 * margin - getHeight()));
        if (!animate || interrupted || (x == row.offset && y == verticalOffset)) {
            row.offset = x;
            verticalOffset = y;
            placeChildren();
            return;
        }
        float fromX = row.offset;
        float fromY = verticalOffset;
        float targetY = y;
        scroll = ValueAnimator.ofFloat(0f, 1f);
        scroll.setDuration(180);
        scroll.setInterpolator(new DecelerateInterpolator());
        scroll.addUpdateListener(value -> {
            float fraction = value.getAnimatedFraction();
            row.offset = fromX + (x - fromX) * fraction;
            verticalOffset = fromY + (targetY - fromY) * fraction;
            placeChildren();
        });
        scroll.start();
    }

    private void placeChildren() {
        int dy = Math.round(verticalOffset);
        if (message.getParent() == this) {
            int top = initialTop() - dy;
            place(message, side, top);
            place(hint, side, top + message.getMeasuredHeight());
        }
        for (Row row : rows) {
            if (row.heading != null) {
                place(row.heading, side, row.top - dy);
                place(row.position, getWidth() - side - row.position.getMeasuredWidth(), row.top - dy);
            }
            int dx = Math.round(row.offset);
            for (Slot slot : row.cards) {
                int left = Math.round(slot.bounds.left) - dx;
                int top = Math.round(slot.bounds.top) - dy;
                place(slot.view, left, top);
                if (slot.view.getRight() > 0 && left < getWidth() && slot.view.getBottom() > 0 && top < getHeight()) {
                    requestIcon(slot);
                }
            }
        }
        invalidate();
    }

    private static void place(View child, int x, int y) {
        if (child.isLayoutRequested() || !child.isLaidOut() || child.getWidth() != child.getMeasuredWidth()
                || child.getHeight() != child.getMeasuredHeight()) {
            child.layout(x, y, x + child.getMeasuredWidth(), y + child.getMeasuredHeight());
        } else {
            // Reposition existing children without laying out every icon and label on every frame.
            child.offsetLeftAndRight(x - child.getLeft());
            child.offsetTopAndBottom(y - child.getTop());
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        icons = Executors.newSingleThreadExecutor(r -> new Thread(r, "kgs-icons"));
        requestLayout();
    }

    private void requestIcon(Slot slot) {
        if (icons == null || slot.requestedIcon || slot.model.packageName == null) {
            return;
        }
        slot.requestedIcon = true;
        ExecutorService owner = icons;
        PackageManager pm = getContext().getApplicationContext().getPackageManager();
        owner.execute(() -> {
            try {
                Drawable icon = pm.getApplicationIcon(slot.model.packageName);
                post(() -> {
                    if (icons == owner && slots.get(slot.model.id) == slot) {
                        slot.view.setIcon(icon);
                    }
                });
            } catch (PackageManager.NameNotFoundException | RuntimeException ignored) {
                // Keep the vector fallback if the app disappears between the scan and icon lookup.
            }
        });
    }

    private void stopScroll() {
        if (scroll != null) {
            scroll.cancel();
            scroll = null;
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        stopScroll();
        geometryDirty = true;
        if (icons != null) {
            icons.shutdownNow();
            icons = null;
            for (Slot slot : slots.values()) {
                slot.requestedIcon = false;
            }
        }
        super.onDetachedFromWindow();
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
            downX = event.getX();
            downY = event.getY();
        }
        return event.getActionMasked() == MotionEvent.ACTION_MOVE
                && (Math.abs(event.getX() - downX) > slop || Math.abs(event.getY() - downY) > slop);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_UP) {
            float dx = event.getX() - downX;
            float dy = event.getY() - downY;
            if (Math.max(Math.abs(dx), Math.abs(dy)) > slop) {
                if (Math.abs(dx) > Math.abs(dy)) {
                    move(dx < 0 ? FocusDirection.RIGHT : FocusDirection.LEFT);
                } else {
                    move(dy < 0 ? FocusDirection.DOWN : FocusDirection.UP);
                }
            }
        }
        return true;
    }
}
