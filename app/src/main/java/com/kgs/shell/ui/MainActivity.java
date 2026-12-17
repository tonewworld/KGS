package com.kgs.shell.ui;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.drawable.Drawable;
import android.os.BatteryManager;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Log;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.kgs.shell.KgsApp;
import com.kgs.shell.R;
import com.kgs.shell.core.focus.FocusDirection;
import com.kgs.shell.data.GameRepository;
import com.kgs.shell.ui.home.HomeCard;
import com.kgs.shell.ui.home.HomeRow;
import com.kgs.shell.ui.home.HomeRowBuilder;
import com.kgs.shell.ui.home.HomeView;
import com.kgs.shell.ui.input.InputRouter;

import java.util.List;

/** Single shell activity. The same commands drive hardware, touch and the system back gesture. */
public final class MainActivity extends AppCompatActivity implements InputRouter.Callback {
    private static final String TAG = "KGS";
    private static final String STATE_FOCUS = "home.focus";
    private boolean hasStarted;
    private int generation;
    private HomeView home;
    private InputRouter input;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        setContentView(R.layout.activity_main);
        View safe = findViewById(R.id.kgs_safe_area);
        ViewCompat.setOnApplyWindowInsetsListener(safe, (view, insets) -> {
            Insets cutout = insets.getInsets(WindowInsetsCompat.Type.displayCutout());
            view.setPadding(cutout.left, cutout.top, cutout.right, cutout.bottom);
            return insets;
        });
        WindowInsetsControllerCompat bars = WindowCompat.getInsetsController(getWindow(), safe);
        bars.setSystemBarsBehavior(WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
        bars.hide(WindowInsetsCompat.Type.systemBars());

        home = findViewById(R.id.kgs_home);
        input = new InputRouter(this);
        TextView current = findViewById(R.id.kgs_current);
        home.setFocusListener(id -> {
            current.setText(home.getFocusedTitle());
            Log.d(TAG, "focus: " + id);
        });
        home.setActivationListener(this::activate);
        if (savedInstanceState != null) {
            home.focus(savedInstanceState.getString(STATE_FOCUS));
        }
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                onBack();
            }
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        int request = ++generation;
        GameRepository repository = ((KgsApp) getApplication()).getGameRepository();
        repository.readAsync(hasStarted, (items, success) -> {
            List<HomeRow> rows = HomeRowBuilder.build(items, System.currentTimeMillis());
            runOnUiThread(() -> {
                if (generation != request || isFinishing() || isDestroyed()) {
                    return;
                }
                home.setRows(rows);
                if (!success) {
                    home.showScanError();
                }
                Log.i(TAG, "rows: recent=" + count(rows, "recent") + ", games=" + count(rows, "games")
                        + ", tools=" + count(rows, "tools"));
            });
        });
        hasStarted = true;
    }

    private static int count(List<HomeRow> rows, String id) {
        for (HomeRow row : rows) {
            if (id.equals(row.id)) {
                return row.cards.size();
            }
        }
        return 0;
    }

    @Override
    protected void onStop() {
        generation++;
        super.onStop();
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        state.putString(STATE_FOCUS, home.getFocusedId());
        super.onSaveInstanceState(state);
    }

    private void activate(HomeCard card) {
        if (card.kind == HomeCard.Kind.ACTION) {
            Log.i(TAG, "activate: " + card.id);
            try {
                startActivity(new Intent(Settings.ACTION_SETTINGS));
            } catch (ActivityNotFoundException | SecurityException e) {
                Toast.makeText(this, R.string.kgs_settings_unavailable, Toast.LENGTH_SHORT).show();
            }
            return;
        }
        // TODO(M5): replace the package confirmation with game details and explicit launch.
        Log.i(TAG, "activate: " + card.packageName);
        Toast.makeText(this, card.packageName, Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        BatteryManager battery = getSystemService(BatteryManager.class);
        int charge = battery == null ? -1 : battery.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
        TextView level = findViewById(R.id.kgs_battery);
        boolean available = charge >= 0 && charge <= 100;
        level.setVisibility(available ? View.VISIBLE : View.GONE);
        if (available) {
            level.setText(getString(R.string.kgs_charge, charge));
            Drawable meter = level.getCompoundDrawablesRelative()[2];
            if (meter != null) {
                meter.setLevel(charge * 100);
            }
        }
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        return (input != null && input.handleKeyEvent(event)) || super.dispatchKeyEvent(event);
    }

    @Override
    public boolean dispatchGenericMotionEvent(MotionEvent event) {
        return (input != null && input.handleGenericMotion(event)) || super.dispatchGenericMotionEvent(event);
    }

    @Override
    public void onMove(FocusDirection direction) {
        home.move(direction);
    }

    @Override
    public void onConfirm() {
        home.confirm();
    }

    @Override
    public void onBack() {
        if (!home.returnToStart()) {
            moveTaskToBack(true);
        }
    }
}
