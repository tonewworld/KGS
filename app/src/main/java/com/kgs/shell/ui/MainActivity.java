package com.kgs.shell.ui;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.kgs.shell.R;

/**
 * Single activity that hosts the whole shell.
 *
 * <p>Skeleton only. M3 replaces the placeholder with the home screen (rows of game cards)
 * wired to {@link com.kgs.shell.core.focus.FocusEngine}.
 */
public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        // TODO(M3): inflate HomeView, attach FocusEngine, forward key events.
        // TODO(M10): immersive mode + edge-to-edge.
    }
}
