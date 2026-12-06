package com.kgs.shell.core.render;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Immutable description of how one card should look.
 *
 * <p>The pipeline is deliberately split in three: <b>recipe</b> (what, data only) →
 * <b>renderer</b> (how, draws a bitmap) → <b>cache</b> (where, memory + disk). Keeping the
 * recipe free of {@code android.graphics} lets it be constructed by the theme/config layer
 * and asserted in tests.
 */
public final class TileRecipe {

    public enum Kind {
        /** A launchable game. */
        GAME,
        /** A non-game action (settings, search, power). */
        ACTION,
        /** Shown while the icon/cover is unavailable. */
        PLACEHOLDER
    }

    public final String id;
    public final Kind kind;
    public final String title;
    public final String subtitle;
    /** ARGB accent colour used for the glow / progress ring. */
    public final int accentColor;
    public final float cornerRadiusDp;
    public final float elevationDp;
    /** Optional short badge, e.g. "NEW" or "3h". Null when unused. */
    public final String badge;
    /** 0..1 progress ring value, or a negative value for "no ring". */
    public final float progress;
    /** Extra renderer-specific attributes (texture, blur, gradient stops...). */
    public final Map<String, String> extras;

    private TileRecipe(Builder builder) {
        this.id = builder.id;
        this.kind = builder.kind;
        this.title = builder.title;
        this.subtitle = builder.subtitle;
        this.accentColor = builder.accentColor;
        this.cornerRadiusDp = builder.cornerRadiusDp;
        this.elevationDp = builder.elevationDp;
        this.badge = builder.badge;
        this.progress = builder.progress;
        this.extras = Collections.unmodifiableMap(new HashMap<>(builder.extras));
    }

    public static Builder builder(String id) {
        return new Builder(id);
    }

    public static final class Builder {
        private final String id;
        private Kind kind = Kind.GAME;
        private String title = "";
        private String subtitle = "";
        private int accentColor = 0xFF5AC8FA;
        private float cornerRadiusDp = 18f;
        private float elevationDp = 6f;
        private String badge;
        private float progress = -1f;
        private final Map<String, String> extras = new HashMap<>();

        private Builder(String id) {
            this.id = id;
        }

        public Builder kind(Kind kind) {
            this.kind = kind;
            return this;
        }

        public Builder title(String title) {
            this.title = title;
            return this;
        }

        public Builder subtitle(String subtitle) {
            this.subtitle = subtitle;
            return this;
        }

        public Builder accentColor(int accentColor) {
            this.accentColor = accentColor;
            return this;
        }

        public Builder cornerRadiusDp(float cornerRadiusDp) {
            this.cornerRadiusDp = cornerRadiusDp;
            return this;
        }

        public Builder elevationDp(float elevationDp) {
            this.elevationDp = elevationDp;
            return this;
        }

        public Builder badge(String badge) {
            this.badge = badge;
            return this;
        }

        public Builder progress(float progress) {
            this.progress = progress;
            return this;
        }

        public Builder extra(String key, String value) {
            this.extras.put(key, value);
            return this;
        }

        public TileRecipe build() {
            return new TileRecipe(this);
        }
    }
}
