package com.kgs.shell.core.theme;

import android.content.Context;
import android.content.res.AssetManager;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

/**
 * Loads theme files from {@code assets/themes/*.json}.
 *
 * <p>Contract (see docs/ARCHITECTURE.md):
 * <ul>
 *   <li>A theme is a flat JSON object of string values.</li>
 *   <li>Missing keys fall back to {@link ThemeTokens#darkDefault()}.</li>
 *   <li>Malformed values never crash: they resolve to the fallback.</li>
 *   <li>Unknown keys are kept so newer themes still load on older builds.</li>
 * </ul>
 */
public final class ThemeLoader {

    public static final String ASSET_DIR = "themes";
    public static final String DEFAULT_THEME = "dark.json";

    private final Context context;

    public ThemeLoader(Context context) {
        this.context = context.getApplicationContext();
    }

    public ThemeTokens loadDefault() {
        return load(DEFAULT_THEME, ThemeTokens.darkDefault());
    }

    public ThemeTokens load(String assetName, ThemeTokens defaults) {
        try {
            JSONObject json = readJson(ASSET_DIR + "/" + assetName);
            return ThemeTokens.over(defaults, toMap(json));
        } catch (IOException | JSONException e) {
            // A broken theme must degrade, not crash: fall back to defaults.
            return defaults;
        }
    }

    /** Theme file names available in assets, sorted, excluding hidden files. */
    public List<String> listThemes() {
        AssetManager assets = context.getAssets();
        try {
            String[] names = assets.list(ASSET_DIR);
            List<String> result = new ArrayList<>();
            if (names != null) {
                for (String name : names) {
                    if (name.endsWith(".json")) {
                        result.add(name);
                    }
                }
            }
            Collections.sort(result);
            return result;
        } catch (IOException e) {
            return Collections.emptyList();
        }
    }

    private JSONObject readJson(String path) throws IOException, JSONException {
        try (InputStream in = context.getAssets().open(path);
                BufferedReader reader =
                        new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append('\n');
            }
            return new JSONObject(sb.toString());
        }
    }

    private static java.util.Map<String, String> toMap(JSONObject json) {
        java.util.Map<String, String> map = new java.util.HashMap<>();
        Iterator<String> keys = json.keys();
        while (keys.hasNext()) {
            String key = keys.next();
            Object value = json.opt(key);
            if (value != null && !JSONObject.NULL.equals(value)) {
                map.put(key, String.valueOf(value));
            }
        }
        return map;
    }
}
