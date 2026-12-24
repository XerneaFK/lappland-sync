package com.xerneafk.lappland;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.widget.Toast;

/** Открывает камеру и сразу превращает снимок в фото-статус. */
public class PhotoCaptureActivity extends Activity {
    private static final int REQ_PERMISSION = 101;
    private static final int REQ_CAMERA = 102;
    private static final int REQ_GALLERY = 103;

    private Uri outputUri;
    private int pendingMode = 0; // 1 — камера, 2 — галерея

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) {
            String u = savedInstanceState.getString("pendingUri", null);
            outputUri = u == null ? null : Uri.parse(u);
            pendingMode = savedInstanceState.getInt("pendingMode", 0);
            if (pendingMode != 0) return;
        }
        begin();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt("pendingMode", pendingMode);
        if (outputUri != null) outState.putString("pendingUri", outputUri.toString());
    }

    private void begin() {
        if (Build.VERSION.SDK_INT <= 28
                && checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, REQ_PERMISSION);
            return;
        }
        choice();
    }

    /**
     * Камера на некоторых прошивках (в т.ч. Infinix) возвращает результат, но не пишет файл.
     * Поэтому всегда даём явный выбор: снять или взять готовое фото из галереи.
     */
    private void choice() {
        new AlertDialog.Builder(this)
                .setTitle("Фото «прямо сейчас»")
                .setItems(new String[]{"Сфотографировать", "Выбрать из галереи"}, (dialog, which) -> {
                    if (which == 0) launchCamera();
                    else launchGallery();
                })
                .setOnCancelListener(dialog -> finish())
                .show();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_PERMISSION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                choice();
            } else {
                launchGallery();
            }
        }
    }

    private void launchCamera() {
        try {
            ContentValues values = new ContentValues();
            values.put(MediaStore.Images.Media.DISPLAY_NAME, "lappland_photo_" + System.currentTimeMillis() + ".jpg");
            values.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
            if (Build.VERSION.SDK_INT >= 29) {
                values.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/LapplandSync");
            }
            outputUri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
            if (outputUri == null) {
                launchGallery();
                return;
            }
            Intent capture = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            capture.putExtra(MediaStore.EXTRA_OUTPUT, outputUri);
            capture.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
            capture.setClipData(ClipData.newRawUri("", outputUri));
            pendingMode = 1;
            startActivityForResult(capture, REQ_CAMERA);
        } catch (Exception e) {
            cleanTemp();
            launchGallery();
        }
    }
    private void launchGallery() {
        try {
            Intent pick = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            pick.addCategory(Intent.CATEGORY_OPENABLE);
            pick.setType("image/*");
            pendingMode = 2;
            startActivityForResult(pick, REQ_GALLERY);
        } catch (Exception e) {
            Toast.makeText(this, "Не удалось открыть камеру или галерею", Toast.LENGTH_LONG).show();
            finish();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        final boolean gallery = requestCode == REQ_GALLERY;
        if (requestCode != REQ_CAMERA && !gallery) return;
        pendingMode = 0;
        final Uri temp = outputUri;
        outputUri = null;
        final Context app = getApplicationContext();
        final int code = resultCode;
        new Thread(() -> {
            boolean ok = false;
            try {
                if (code == RESULT_OK) {
                    if (!gallery && temp != null) {
                        ok = PhotoUtil.importFromUri(app, temp);
                    }
                    if (!ok && data != null) {
                        Uri picked = data.getData();
                        if (picked != null) {
                            ok = PhotoUtil.importFromUri(app, picked);
                        } else if (data.getExtras() != null) {
                            Object b = data.getExtras().get("data");
                            if (b instanceof Bitmap) {
                                ok = PhotoUtil.importFromBitmap(app, (Bitmap) b);
                            }
                        }
                    }
                }
            } catch (Exception ignored) {}
            if (temp != null) {
                try { app.getContentResolver().delete(temp, null, null); } catch (Exception ignored) {}
            }
            final boolean success = ok;
            if (success) {
                LapplandWidgets.updateAll(app);
                runOnUiThread(() -> {
                    if (AppState.isPaired(app)) {
                        Ntfy.publishAsync(app);
                        SyncService.ensure(app);
                    }
                    Intent bi = new Intent(SyncService.BROADCAST_STATE);
                    bi.setPackage(getPackageName());
                    app.sendBroadcast(bi);
                    Toast.makeText(app, AppState.isPaired(app)
                            ? "Фото готово — друг увидит его в статусе"
                            : "Фото сохранено в твоём статусе", Toast.LENGTH_LONG).show();
                    finish();
                });
            } else {
                runOnUiThread(() -> {
                    if (code == RESULT_OK) {
                        Toast.makeText(app, "Не получилось сохранить фото", Toast.LENGTH_LONG).show();
                    }
                    finish();
                });
            }
        }, "lappland-photo").start();
    }

    private void cleanTemp() {
        if (outputUri != null) {
            try { getContentResolver().delete(outputUri, null, null); } catch (Exception ignored) {}
            outputUri = null;
        }
    }
}
