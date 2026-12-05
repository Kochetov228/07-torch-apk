package com.kochetov228.torch;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

/** Главный экран: большой переключатель, режимы, стробоскоп, SOS и экран-лампа. */
public class MainActivity extends AppCompatActivity {

    public static final int MODE_CONSTANT = 0;
    public static final int MODE_STROBE = 1;
    public static final int MODE_SOS = 2;

    private static final int REQ_CAMERA = 41;

    /** Пауза между вспышками SOS: чередование вкл/выкл, точки и тире. */
    private static final int[] SOS_PATTERN = {
            200, 200, 200, 200, 200, 600,
            600, 200, 600, 200, 600, 600,
            200, 200, 200, 200, 200, 1400
    };

    private final Handler handler = new Handler(Looper.getMainLooper());

    private TorchController torch;
    private boolean enabled;
    private boolean patternRunning;
    private boolean pendingToggle;
    private int mode;
    private int strobeHz;
    private int sosIndex;

    private View powerCircle;
    private ImageView powerIcon;
    private TextView statusText;
    private TextView modeName;
    private TextView frequencyLabel;
    private TextView flashInfo;
    private LinearLayout frequencyBox;
    private SeekBar frequencyBar;
    private TextView[] chips;

    private final Runnable strobeTick = new Runnable() {
        @Override
        public void run() {
            if (!enabled || mode != MODE_STROBE) {
                return;
            }
            torch.setTorch(!torch.isTorchOn());
            int halfPeriod = Math.max(30, 500 / Math.max(1, strobeHz));
            handler.postDelayed(this, halfPeriod);
        }
    };

    private final Runnable sosStep = new Runnable() {
        @Override
        public void run() {
            if (!enabled || mode != MODE_SOS) {
                return;
            }
            boolean on = (sosIndex % 2) == 0;
            torch.setTorch(on);
            int delay = SOS_PATTERN[sosIndex % SOS_PATTERN.length];
            sosIndex++;
            handler.postDelayed(this, delay);
        }
    };

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        torch = TorchController.get(this);
        mode = AppPrefs.getMode(this);
        strobeHz = AppPrefs.getStrobeHz(this);

        bindViews();
        setupModes();
        updateUi();

        if (!hasCameraPermission()) {
            requestCameraPermission(false);
        }
    }

    private void bindViews() {
        powerCircle = findViewById(R.id.powerCircle);
        powerIcon = findViewById(R.id.powerIcon);
        statusText = findViewById(R.id.statusText);
        modeName = findViewById(R.id.modeName);
        frequencyLabel = findViewById(R.id.frequencyLabel);
        frequencyBox = findViewById(R.id.frequencyBox);
        frequencyBar = findViewById(R.id.frequencyBar);
        flashInfo = findViewById(R.id.flashInfo);

        chips = new TextView[]{
                findViewById(R.id.chipConstant),
                findViewById(R.id.chipStrobe),
                findViewById(R.id.chipSos)
        };

        powerCircle.setOnClickListener(v -> onPowerPressed());
        findViewById(R.id.lampButton).setOnClickListener(v -> openLamp());

        frequencyBar.setMax(19);
        frequencyBar.setProgress(Math.max(0, Math.min(19, strobeHz - 1)));
        frequencyLabel.setText(getString(R.string.frequency, strobeHz));
        frequencyBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                strobeHz = progress + 1;
                frequencyLabel.setText(getString(R.string.frequency, strobeHz));
                if (fromUser) {
                    AppPrefs.setStrobeHz(MainActivity.this, strobeHz);
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });

        flashInfo.setText(torch.isAvailable()
                ? R.string.flash_available
                : R.string.flash_missing);
    }

    private void setupModes() {
        chips[0].setOnClickListener(v -> setMode(MODE_CONSTANT));
        chips[1].setOnClickListener(v -> setMode(MODE_STROBE));
        chips[2].setOnClickListener(v -> setMode(MODE_SOS));
    }

    private boolean hasCameraPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void requestCameraPermission(boolean toggleAfterGrant) {
        pendingToggle = toggleAfterGrant;
        requestPermissions(new String[]{Manifest.permission.CAMERA}, REQ_CAMERA);
    }

    private void onPowerPressed() {
        if (!hasCameraPermission()) {
            requestCameraPermission(true);
            return;
        }
        if (!torch.isAvailable()) {
            Toast.makeText(this, R.string.flash_missing, Toast.LENGTH_LONG).show();
            return;
        }
        if (enabled) {
            stopEverything();
        } else {
            enabled = true;
            startCurrentEffect();
        }
        updateUi();
    }

    private void startCurrentEffect() {
        handler.removeCallbacks(strobeTick);
        handler.removeCallbacks(sosStep);
        patternRunning = false;

        if (mode == MODE_CONSTANT) {
            if (!torch.setTorch(true)) {
                enabled = false;
                Toast.makeText(this, R.string.flash_error, Toast.LENGTH_SHORT).show();
            }
        } else if (mode == MODE_STROBE) {
            patternRunning = true;
            handler.post(strobeTick);
        } else {
            patternRunning = true;
            sosIndex = 0;
            handler.post(sosStep);
        }
    }

    private void stopEverything() {
        handler.removeCallbacks(strobeTick);
        handler.removeCallbacks(sosStep);
        patternRunning = false;
        enabled = false;
        torch.setTorch(false);
    }

    private void setMode(int newMode) {
        if (mode == newMode) {
            return;
        }
        mode = newMode;
        AppPrefs.setMode(this, mode);

        if (enabled) {
            handler.removeCallbacks(strobeTick);
            handler.removeCallbacks(sosStep);
            patternRunning = false;
            torch.setTorch(false);
            startCurrentEffect();
        }
        updateUi();
    }

    private void updateUi() {
        powerCircle.setBackgroundResource(enabled ? R.drawable.bg_power_on : R.drawable.bg_power_off);
        powerIcon.setColorFilter(enabled ? 0xFF201700 : 0xFFE9EDF5);
        statusText.setText(enabled ? R.string.status_on : R.string.status_off);
        statusText.setTextColor(enabled ? 0xFFFFC107 : 0xFF8A91A0);

        modeName.setText(mode == MODE_CONSTANT
                ? R.string.mode_constant_hint
                : mode == MODE_STROBE ? R.string.mode_strobe_hint : R.string.mode_sos_hint);

        int selectedBg = R.drawable.bg_chip_on;
        int normalBg = R.drawable.bg_chip_off;
        for (int i = 0; i < chips.length; i++) {
            boolean selected = i == mode;
            chips[i].setBackgroundResource(selected ? selectedBg : normalBg);
            chips[i].setTextColor(selected ? 0xFF201700 : 0xFFB7BECB);
        }

        frequencyBox.setVisibility(mode == MODE_STROBE ? View.VISIBLE : View.GONE);
        if (mode == MODE_STROBE) {
            frequencyLabel.setText(getString(R.string.frequency, strobeHz));
            frequencyBar.setProgress(Math.max(0, Math.min(19, strobeHz - 1)));
        }
    }

    private void openLamp() {
        startActivity(new Intent(this, LampActivity.class));
    }

    @Override
    protected void onResume() {
        super.onResume();
        torch = TorchController.get(this);
        enabled = torch.isTorchOn();
        if (enabled && (mode == MODE_STROBE || mode == MODE_SOS)) {
            // После возврата в приложение заново запускаем мигание.
            if (hasCameraPermission()) {
                torch.setTorch(false);
                startCurrentEffect();
            }
        }
        updateUi();
    }

    @Override
    protected void onStop() {
        super.onStop();
        // Мигающие режимы не должны работать в фоне.
        if (patternRunning) {
            stopEverything();
            updateUi();
        }
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(strobeTick);
        handler.removeCallbacks(sosStep);
        super.onDestroy();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != REQ_CAMERA) {
            return;
        }
        boolean granted = grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED;
        if (granted) {
            boolean shouldToggle = pendingToggle;
            pendingToggle = false;
            if (shouldToggle) {
                onPowerPressed();
            }
        } else {
            pendingToggle = false;
            Toast.makeText(this, R.string.permission_needed, Toast.LENGTH_LONG).show();
        }    }
}
