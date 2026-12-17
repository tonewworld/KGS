package com.kgs.shell.ui.home;

import android.view.View;

/** Shared design dimensions. Compact windows may scale the card down while keeping its aspect ratio. */
final class CardSpec {
    static final int WIDTH_DP = 160;
    static final int HEIGHT_DP = 200;
    static final int GAP_DP = 12;
    static final float FOCUS_SCALE = 1.05f;

    static int dp(View view, float value) {
        return Math.round(view.getResources().getDisplayMetrics().density * value);
    }

    private CardSpec() {}
}
