package com.kgs.shell.ui.home;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Immutable row snapshot, safe to pass from the scan worker to the view. */
public final class HomeRow {
    public final String id;
    public final String title;
    public final List<HomeCard> cards;

    public HomeRow(String id, String title, List<HomeCard> cards) {
        this.id = id;
        this.title = title;
        this.cards = Collections.unmodifiableList(new ArrayList<>(cards));
    }
}
