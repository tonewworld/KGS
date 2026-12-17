package com.kgs.shell.ui;

import android.os.BatteryManager;
import android.os.Bundle;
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

import com.kgs.shell.R;
import com.kgs.shell.core.focus.FocusDirection;
import com.kgs.shell.data.GameItem;
import com.kgs.shell.ui.home.HomeView;
import com.kgs.shell.ui.input.InputRouter;

import java.util.ArrayList;
import java.util.List;

/** Single shell activity. The same commands drive hardware, touch and the system back gesture. */
public final class MainActivity extends AppCompatActivity implements InputRouter.Callback {
    private static final String TAG = "KGS";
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
        home.setActivationListener(item -> {
            Log.i(TAG, "activate: " + item.packageName);
            Toast.makeText(this, item.packageName, Toast.LENGTH_SHORT).show();
        });
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                onBack();
            }
        });
        home.setItems(previewGrid());
    }

    // M2 only: exercise the complete input path even on an emulator without games.
    private List<GameItem> previewGrid() {
        String[] names = {"休闲游戏", "极速赛车", "星际旅行", "方块世界", "街机合集", "节奏音律"};
        List<GameItem> data = new ArrayList<>();
        for (int i = 0; i < 16; i++) {
            String title = names[i % names.length] + (i < names.length ? "" : " " + (1 + i / names.length));
            data.add(new GameItem("preview.game" + i, title, true, 0, 0, 0, null));
        }
        return data;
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
