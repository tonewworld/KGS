package com.kgs.shell.data;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Looper;
import android.util.Log;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.BiConsumer;

/** Process-wide game library. Only the worker touches PackageManager and SharedPreferences. */
public final class DefaultGameRepository implements GameRepository {
    private static final String TAG = "KGS";
    private static final String PREFS = "kgs_prefs";
    private static final String HIDDEN_PACKAGES = "hidden_packages";
    private static DefaultGameRepository instance;

    private final Context app;
    private final AppScanner scanner;
    private final GameLibraryCache cache = new GameLibraryCache();
    private final ExecutorService worker = Executors.newSingleThreadExecutor(r -> new Thread(r, "kgs-library"));
    private boolean lastScanSucceeded;
    private SharedPreferences preferences; // Worker-confined.

    /** Retain the application context only, even when the caller is an activity. */
    public static synchronized DefaultGameRepository get(Context context) {
        if (instance == null) {
            Context app = context.getApplicationContext();
            instance = new DefaultGameRepository(app, new AppScanner(app));
        }
        return instance;
    }

    private DefaultGameRepository(Context app, AppScanner scanner) {
        this.app = app;
        this.scanner = scanner;
    }

    @Override
    public List<GameItem> getCached() {
        return cache.snapshot();
    }

    /** Queue a scan without blocking startup. Never wait on the returned future on the UI thread. */
    public Future<List<GameItem>> refreshAsync() {
        return worker.submit(this::scan);
    }

    @Override
    public List<GameItem> refresh() {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            throw new IllegalStateException("Use refreshAsync() on the main thread");
        }
        try {
            return refreshAsync().get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return getCached();
        } catch (ExecutionException e) {
            throw new IllegalStateException("Library worker failed", e.getCause());
        }
    }

    @Override
    public void readAsync(boolean rescan, BiConsumer<List<GameItem>, Boolean> callback) {
        worker.execute(() -> {
            if (rescan) {
                scan();
            }
            callback.accept(getCached(), lastScanSucceeded);
        });
    }

    private List<GameItem> scan() {
        try {
            loadPreferences();
            List<GameItem> installed = scanner.scanInstalled();
            int games = 0;
            for (GameItem item : installed) {
                if (item.game) {
                    games++;
                }
            }
            List<GameItem> visible = cache.replace(installed);
            Log.i(TAG, "scan: launchable=" + installed.size() + ", games=" + games + ", visible=" + visible.size());
            lastScanSucceeded = true;
            return visible;
        } catch (RuntimeException e) {
            lastScanSucceeded = false;
            Log.w(TAG, "scan failed", e);
            return getCached();
        }
    }

    @Override
    public void setHidden(String packageName, boolean hidden) {
        Objects.requireNonNull(packageName, "packageName");
        if (cache.setHidden(packageName, hidden)) {
            worker.execute(this::saveHidden);
        }
    }

    @Override
    public List<String> hiddenPackages() {
        return cache.hiddenPackages();
    }

    private void loadPreferences() {
        if (preferences == null) {
            SharedPreferences prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            cache.restoreHidden(prefs.getStringSet(HIDDEN_PACKAGES, Collections.emptySet()));
            preferences = prefs;
        }
    }

    private void saveHidden() {
        try {
            loadPreferences();
            // Read the latest state on the worker so racing updates cannot write an older snapshot last.
            boolean saved = preferences.edit()
                    .putStringSet(HIDDEN_PACKAGES, new HashSet<>(cache.hiddenPackages()))
                    .commit();
            if (!saved) {
                Log.w(TAG, "hidden packages not saved");
            }
        } catch (RuntimeException e) {
            Log.w(TAG, "hidden packages not saved", e);
        }
    }
}
