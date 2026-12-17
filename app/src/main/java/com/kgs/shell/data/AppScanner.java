package com.kgs.shell.data;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Scans launchable apps and tags the ones that look like games.
 *
 * <p>Package visibility note: we deliberately do <b>not</b> request
 * {@code QUERY_ALL_PACKAGES}. The manifest declares a {@code <queries>} entry for
 * MAIN/LAUNCHER, which is enough to see every app with a launcher icon.
 */
public final class AppScanner {

    /**
     * Publishers whose packages are almost always games. Extend deliberately — a broad
     * keyword match ("play", "game") pulls in the Play Store and game-streaming apps.
     */
    private static final String[] GAME_PACKAGE_PREFIXES = {
        "com.miHoYo",
        "com.tencent.tmgp",
        "com.netease",
        "com.supercell",
        "com.roblox",
        "com.mojang",
        "com.epicgames",
        "com.ea.",
        "com.gameloft",
        "com.king.",
        "com.playrix",
        "com.outfit7",
        "jp.co",
        "com.sega",
        "com.capcom",
        "com.squareup",
        "com.ubisoft",
        "com.activision",
    };

    private final Context context;

    public AppScanner(Context context) {
        this.context = context.getApplicationContext();
    }

    /**
     * Returns every launchable app, games first, then alphabetically using a Chinese-aware
     * collator. The {@link GameItem#game} flag marks the heuristic classification.
     */
    public List<GameItem> scanInstalled() {
        PackageManager pm = context.getPackageManager();
        Intent intent = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> resolved = pm.queryIntentActivities(intent, 0);

        String self = context.getPackageName();
        Set<String> seen = new HashSet<>();
        List<GameItem> items = new ArrayList<>();

        for (ResolveInfo info : resolved) {
            if (info == null || info.activityInfo == null) {
                continue;
            }
            ApplicationInfo appInfo = info.activityInfo.applicationInfo;
            if (appInfo == null || appInfo.packageName == null || self.equals(appInfo.packageName)) {
                continue;
            }
            if (!seen.add(appInfo.packageName)) {
                continue;
            }

            CharSequence rawLabel = info.loadLabel(pm);
            String label = rawLabel == null ? appInfo.packageName : rawLabel.toString();
            boolean isGame = isGame(appInfo, label);

            long installedAt = 0L;
            try {
                installedAt = pm.getPackageInfo(appInfo.packageName, 0).firstInstallTime;
            } catch (PackageManager.NameNotFoundException ignored) {
                // Package vanished between query and read; keep 0 so sorting stays stable.
            }

            items.add(
                    new GameItem(
                            appInfo.packageName,
                            label,
                            isGame,
                            0L,
                            installedAt,
                            0,
                            null));
        }

        final Collator collator = Collator.getInstance(Locale.CHINA);
        items.sort((a, b) -> {
            if (a.game != b.game) {
                return a.game ? -1 : 1;
            }
            int byLabel = collator.compare(a.label, b.label);
            return byLabel != 0 ? byLabel : a.packageName.compareTo(b.packageName);
        });

        return Collections.unmodifiableList(items);
    }

    /** Launch intent for a package, or null when it has none. */
    public Intent launchIntent(String packageName) {
        return context.getPackageManager().getLaunchIntentForPackage(packageName);
    }

    static boolean isGame(ApplicationInfo info, String label) {
        if (info.category == ApplicationInfo.CATEGORY_GAME) {
            return true;
        }
        for (String prefix : GAME_PACKAGE_PREFIXES) {
            if (info.packageName.startsWith(prefix)) {
                return true;
            }
        }
        return label != null && label.contains("游戏");
    }
}
