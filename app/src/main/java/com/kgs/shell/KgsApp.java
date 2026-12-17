package com.kgs.shell;

import android.app.Application;

import com.kgs.shell.data.DefaultGameRepository;
import com.kgs.shell.data.GameRepository;

/** Starts the shared library before the first activity without waiting for package queries. */
public class KgsApp extends Application {
    private DefaultGameRepository repository;

    @Override
    public void onCreate() {
        super.onCreate();
        repository = DefaultGameRepository.get(this);
        repository.refreshAsync();
    }

    /** Expose the same snapshots to the home screen and settings across activity recreation. */
    public GameRepository getGameRepository() {
        return repository;
    }
}
