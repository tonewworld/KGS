package com.kgs.shell.core.theme;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Design tokens for one theme, loaded from JSON.
 *
 * <p>Keys follow a flat dotted convention so that theme files stay readable:
 * {@code color.bg}, {@code color.surface}, {@code color.text}, {@code dim.cardRadius},
 * {@code text.title}, {@code motion.focusMs} ...
 *
 * <p>Unknown keys fall back to defaults instead of throwing: a theme written for an older
 * KGS version must still load (see docs/ARCHITECTURE.md, "theme compatibility").
 */
public final class ThemeTokens {

    public static final String KEY_BG = "color.bg";
    public static final String KEY_SURFACE = "color.surface";
    public static final String KEY_TEXT = "color.text";
    public static final String KEY_TEXT_MUTED = "color.textMuted";
    public static final String KEY_ACCENT = "color.accent";
    public static final String KEY_CARD_RADIUS = "dim.cardRadius";
    public static final String KEY_CARD_GAP = "dim.cardGap";
    public static final String KEY_FOCUS_SCALE = "dim.focusScale";
    public static final String KEY_FOCUS_MS = "motion.focusMs";

    private final Map<String, String> values;
    private final ThemeTokens defaults;

    private ThemeTokens(Map<String, String> values, ThemeTokens defaults) {
        this.values = Collections.unmodifiableMap(new HashMap<>(values));
        this.defaults = defaults;
    }

    /** Built-in fallback theme. Never null, always complete. */
    public static ThemeTokens darkDefault() {
        Map<String, String> v = new HashMap<>();
        v.put(KEY_BG, "#0B0D10");
        v.put(KEY_SURFACE, "#151A21");
        v.put(KEY_TEXT, "#F2F5F8");
        v.put(KEY_TEXT_MUTED, "#93A1B0");
        v.put(KEY_ACCENT, "#5AC8FA");
        v.put(KEY_CARD_RADIUS, "18");
        v.put(KEY_CARD_GAP, "12");
        v.put(KEY_FOCUS_SCALE, "1.06");
        v.put(KEY_FOCUS_MS, "140");
        return new ThemeTokens(v, null);
    }

    /** Creates a theme layered on top of {@code defaults}; missing keys resolve downward. */
    public static ThemeTokens over(ThemeTokens defaults, Map<String, String> values) {
        return new ThemeTokens(values, defaults);
    }

    public String raw(String key, String fallback) {
        String v = values.get(key);
        if (v != null) {
            return v;
        }
        if (defaults != null) {
            return defaults.raw(key, fallback);
        }
        return fallback;
    }

    public int color(String key, int fallback) {
        return parseColor(raw(key, null), fallback);
    }

    public float dp(String key, float fallback) {
        return parseFloat(raw(key, null), fallback);
    }

    public long durationMs(String key, long fallback) {
        return (long) parseFloat(raw(key, null), fallback);
    }

    public Map<String, String> asMap() {
        return values;
    }

    // ------------------------------------------------------------ parsing

    /**
     * Parses {@code #RGB}, {@code #RRGGBB} or {@code #AARRGGBB}. Returns {@code fallback} for
     * anything malformed — theme files are user-editable, so bad input must never crash.
     */
    public static int parseColor(String hex, int fallback) {
        if (hex == null) {
            return fallback;
        }
        String s = hex.trim();
        if (s.startsWith("#")) {
            s = s.substring(1);
        }
        try {
            long v = Long.parseLong(s, 16);
            switch (s.length()) {
                case 3:
                    int r = (int) ((v >> 8) & 0xF);
                    int g = (int) ((v >> 4) & 0xF);
                    int b = (int) (v & 0xF);
                    return 0xFF000000 | (r * 17 << 16) | (g * 17 << 8) | (b * 17);
                case 6:
                    return (int) (0xFF000000L | v);
                case 8:
                    return (int) v;
                default:
                    return fallback;
            }
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    static float parseFloat(String value, float fallback) {
        if (value == null) {
            return fallback;
        }
        try {
            return Float.parseFloat(value.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
