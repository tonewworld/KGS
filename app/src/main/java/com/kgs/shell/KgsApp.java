package com.kgs.shell;

import android.app.Application;

/**
 * Application entry point. Keep this class thin: no business logic, no static singletons
 * with Context unless they are explicitly scoped.
 */
public class KgsApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        // TODO(M2): initialise the repository / database here once the data layer exists.
    }
}
