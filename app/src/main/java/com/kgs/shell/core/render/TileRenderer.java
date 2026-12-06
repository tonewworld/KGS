package com.kgs.shell.core.render;

import android.graphics.Bitmap;

/**
 * Draws a {@link TileRecipe} into a bitmap of the requested pixel size.
 *
 * <p>Implementations must be pure functions of (recipe, width, height): no view references,
 * no layout state. That is what makes disk caching safe and visual regressions testable.
 */
public interface TileRenderer {

    /**
     * @param recipe   what to draw
     * @param widthPx  target width in pixels, &gt; 0
     * @param heightPx target height in pixels, &gt; 0
     * @return a new bitmap owned by the caller (may be cached)
     */
    Bitmap render(TileRecipe recipe, int widthPx, int heightPx);
}
