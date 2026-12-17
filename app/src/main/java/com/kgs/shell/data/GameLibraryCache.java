package com.kgs.shell.data;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/** Keeps the scanner's order even when a package is unhidden without another scan. */
final class GameLibraryCache {
    private List<GameItem> installed = Collections.emptyList();
    private volatile List<GameItem> visible = Collections.emptyList();
    private final Set<String> hidden = new TreeSet<>();

    // An explicit "show" before the first disk read must win over a persisted "hide".
    private Set<String> shownBeforeLoad = new HashSet<>();

    List<GameItem> snapshot() {
        return visible;
    }

    synchronized List<String> hiddenPackages() {
        return Collections.unmodifiableList(new ArrayList<>(hidden));
    }

    synchronized void restoreHidden(Set<String> saved) {
        if (shownBeforeLoad == null) {
            throw new IllegalStateException("Hidden packages already loaded");
        }
        hidden.addAll(saved);
        hidden.removeAll(shownBeforeLoad);
        shownBeforeLoad = null;
        publish();
    }

    synchronized boolean setHidden(String packageName, boolean hide) {
        if (shownBeforeLoad != null) {
            if (hide) {
                shownBeforeLoad.remove(packageName);
            } else {
                shownBeforeLoad.add(packageName);
            }
        }
        boolean changed = hide ? hidden.add(packageName) : hidden.remove(packageName);
        if (changed) {
            publish();
        }
        return changed || shownBeforeLoad != null;
    }

    synchronized List<GameItem> replace(List<GameItem> scanned) {
        installed = Collections.unmodifiableList(new ArrayList<>(scanned));
        return publish();
    }

    private List<GameItem> publish() {
        if (hidden.isEmpty()) {
            visible = installed;
        } else {
            List<GameItem> filtered = new ArrayList<>(installed.size());
            for (GameItem item : installed) {
                if (!hidden.contains(item.packageName)) {
                    filtered.add(item);
                }
            }
            visible = Collections.unmodifiableList(filtered);
        }
        return visible;
    }
}
