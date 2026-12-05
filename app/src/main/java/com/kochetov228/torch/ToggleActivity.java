package com.kochetov228.torch;

import android.Manifest;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

/**
 * Прозрачная активность для виджета: переключает фонарь и сразу закрывается.
 * Так переключатель работает надёжно на всех версиях Android.
 */
public class ToggleActivity extends AppCompatActivity {

    public static final String ACTION_TOGGLE = "com.kochetov228.torch.action.TOGGLE";

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            Intent open = new Intent(this, MainActivity.class);
            open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(open);
            finish();
            return;
        }

        TorchController torch = TorchController.get(this);
        boolean target = !torch.isTorchOn();
        boolean ok = torch.setTorch(target);

        if (!ok) {
            Toast.makeText(this, torch.isAvailable()
                    ? "Нет доступа к вспышке"
                    : "Вспышка не найдена. Откройте экран-лампу", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, target ? "Фонарь включён" : "Фонарь выключен",
                    Toast.LENGTH_SHORT).show();
        }

        TorchWidgetProvider.refreshAll(this);
        finish();
    }
}
