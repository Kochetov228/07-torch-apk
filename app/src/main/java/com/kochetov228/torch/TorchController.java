package com.kochetov228.torch;

import android.content.Context;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.os.Handler;
import android.os.Looper;

/**
 * Единая точка управления вспышкой.
 * Состояние кэшируется, виджет обновляется при каждом изменении.
 */
public final class TorchController {

    private static TorchController instance;

    private final Context context;
    private final CameraManager cameraManager;
    private final String cameraId;
    private final boolean available;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private volatile boolean torchOn;

    public static synchronized TorchController get(Context context) {
        if (instance == null) {
            instance = new TorchController(context.getApplicationContext());
        }
        return instance;
    }

    private TorchController(Context context) {
        this.context = context;
        this.cameraManager = (CameraManager) context.getSystemService(Context.CAMERA_SERVICE);
        String foundId = null;
        boolean hasFlash = false;

        if (cameraManager != null) {
            try {
                String backId = null;
                String anyId = null;
                for (String id : cameraManager.getCameraIdList()) {
                    CameraCharacteristics ch = cameraManager.getCameraCharacteristics(id);
                    Boolean flash = ch.get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
                    if (flash == null || !flash) {
                        continue;
                    }
                    anyId = id;
                    Integer facing = ch.get(CameraCharacteristics.LENS_FACING);
                    if (facing != null && facing == CameraCharacteristics.LENS_FACING_BACK) {
                        backId = id;
                        break;
                    }
                }
                foundId = backId != null ? backId : anyId;
                hasFlash = foundId != null;
            } catch (CameraAccessException | RuntimeException ignored) {
                // Камера недоступна — останется экран-лампа.
            }
        }

        this.cameraId = foundId;
        this.available = hasFlash;
        this.torchOn = AppPrefs.isTorchOn(context);

        if (cameraManager != null && available) {
            try {
                cameraManager.registerTorchCallback(new CameraManager.TorchCallback() {
                    @Override
                    public void onTorchModeChanged(String id, boolean enabled) {
                        if (cameraId.equals(id)) {
                            applyState(enabled);
                        }
                    }

                    @Override
                    public void onTorchModeUnavailable(String id) {
                        if (cameraId.equals(id)) {
                            applyState(false);
                        }
                    }
                }, handler);
            } catch (RuntimeException ignored) {
                // Не критично: управление всё равно работает через setTorchMode.
            }
        }
    }

    private void applyState(boolean on) {
        torchOn = on;
        AppPrefs.setTorchOn(context, on);
        TorchWidgetProvider.refreshAll(context);
    }

    public boolean isAvailable() {
        return available;
    }

    public boolean isTorchOn() {
        return torchOn;
    }

    /** Включает/выключает вспышку. Возвращает false, если вспышки нет или нет доступа. */
    public boolean setTorch(boolean on) {
        if (!available || cameraManager == null || cameraId == null) {
            return false;
        }
        if (torchOn == on) {
            return true;
        }
        try {
            cameraManager.setTorchMode(cameraId, on);
            applyState(on);
            return true;
        } catch (CameraAccessException | SecurityException | RuntimeException e) {
            return false;
        }
    }
}
