package com.kgs.shell.ui.home;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import com.kgs.shell.R;

import static com.kgs.shell.ui.home.CardSpec.dp;

/** A solid surface with one icon and one label. Selection always belongs to the focus engine. */
public final class CardView extends FrameLayout {
    private static final int[] COLORS = {0xFF376A79, 0xFF415D83, 0xFF575B84, 0xFF3A6468, 0xFF495B75, 0xFF446481};
    private static final int[] SYMBOLS = {
            R.drawable.kgs_pad, R.drawable.kgs_race, R.drawable.kgs_orbit,
            R.drawable.kgs_cube, R.drawable.kgs_stick, R.drawable.kgs_equalizer
    };
    private final GradientDrawable surface = new GradientDrawable();
    private final ImageView icon;
    private final TextView title;
    private final boolean action;

    CardView(Context context, String label, int style, boolean action) {
        super(context);
        this.action = action;
        setContentDescription(label);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
        setFocusable(false);
        surface.setCornerRadius(dp(this, action ? 26 : 18));
        surface.setColor(action ? 0xFF30435B : COLORS[Math.floorMod(style, COLORS.length)]);
        setBackground(surface);
        setClipToOutline(true);

        icon = new ImageView(context);
        icon.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        icon.setImageResource(action ? R.drawable.kgs_gear : SYMBOLS[Math.floorMod(style, SYMBOLS.length)]);
        int size = dp(this, action ? 24 : 76);
        LayoutParams image = new LayoutParams(size, size, action ? Gravity.START | Gravity.CENTER_VERTICAL
                : Gravity.CENTER);
        if (action) {
            image.setMarginStart(dp(this, 20));
        }
        addView(icon, image);

        title = new TextView(context);
        title.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        title.setText(label);
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        title.setTextColor(Color.WHITE);
        title.setGravity(action ? Gravity.START | Gravity.CENTER_VERTICAL : Gravity.CENTER);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        LayoutParams text = new LayoutParams(-1, dp(this, 52), action ? Gravity.CENTER_VERTICAL : Gravity.BOTTOM);
        text.setMarginStart(dp(this, action ? 56 : 10));
        text.setMarginEnd(dp(this, 10));
        addView(title, text);
        highlight(false);
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        if (!action) {
            int height = MeasureSpec.getSize(heightSpec);
            LayoutParams image = (LayoutParams) icon.getLayoutParams();
            image.width = image.height = Math.min(dp(this, 76), Math.round(height * 0.40f));
            image.bottomMargin = Math.round(height * 0.10f);
            LayoutParams text = (LayoutParams) title.getLayoutParams();
            text.height = Math.round(height * 0.32f);
        }
        super.onMeasure(widthSpec, heightSpec);
    }

    void setIcon(Drawable drawable) {
        if (!action && drawable != null) {
            icon.setImageDrawable(drawable);
        }
    }

    void highlight(boolean active) {
        setSelected(active);
        float scale = active ? CardSpec.FOCUS_SCALE : 1f;
        setScaleX(scale);
        setScaleY(scale);
        setAlpha(active ? 1f : 0.90f);
        setElevation(dp(this, active ? 6 : 0));
        surface.setStroke(dp(this, active ? 2 : 1), active ? 0xFF85E7D3 : 0x21FFFFFF);
    }
}
