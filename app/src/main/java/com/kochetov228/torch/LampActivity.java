package com.kochetov228.torch;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.WindowManager;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

/** Яркий белый экран вместо фонаря + регулировка яркости. */
public class LampActivity extends AppCompatActivity {

    private static final long HIDE_CONTROLS_DELAY_MS = 3500L;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private View controls;
    private SeekBar brightnessBar;
    private TextView brightnessLabel;

    private final Runnable hideControls = () -> setControlsVisible(false);

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_lamp);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        controls = findViewById(R.id.lampControls);
        brightnessBar = findViewById(R.id.lampBrightness);
        brightnessLabel = findViewById(R.id.lampBrightnessLabel);
        View close = findViewById(R.id.lampClose);

        int percent = Math.max(20, Math.min(100, AppPrefs.getLampBrightness(this)));
        brightnessBar.setProgress(percent - 20);
        applyBrightness(percent);

        brightnessBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int value = progress + 20;
                brightnessLabel.setText(getString(R.string.lamp_brightness, value));
                applyBrightness(value);
                AppPrefs.setLampBrightness(LampActivity.this, value);
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
                handler.removeCallbacks(hideControls);
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                scheduleHide();
            }
        });

        findViewById(R.id.lampRoot).setOnClickListener(v -> {
            if (controls.getVisibility() == View.VISIBLE) {
                setControlsVisible(false);
            } else {
                setControlsVisible(true);
                scheduleHide();
            }
        });
        close.setOnClickListener(v -> finish());

        setControlsVisible(true);
        scheduleHide();
        hideSystemBars();
    }

    private void applyBrightness(int percent) {
        WindowManager.LayoutParams params = getWindow().getAttributes();
        params.screenBrightness = Math.max(0.2f, percent / 100f);
        getWindow().setAttributes(params);
        brightnessLabel.setText(getString(R.string.lamp_brightness, percent));
    }

    private void hideSystemBars() {
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        controller.hide(WindowInsetsCompat.Type.systemBars());
        controller.setSystemBarsBehavior(
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
    }

    private void setControlsVisible(boolean visible) {
        controls.setVisibility(visible ? View.VISIBLE : View.GONE);
        if (visible) {
            brightnessBar.setProgress(AppPrefs.getLampBrightness(this) - 20);
        }
    }

    private void scheduleHide() {
        handler.removeCallbacks(hideControls);
        handler.postDelayed(hideControls, HIDE_CONTROLS_DELAY_MS);
    }

    @Override
    protected void onStop() {
        handler.removeCallbacks(hideControls);
        super.onStop();
    }
}
