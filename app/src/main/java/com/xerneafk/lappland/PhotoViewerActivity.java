package com.xerneafk.lappland;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

/** Увеличенный просмотр фото с сохранением в галерею. */
public class PhotoViewerActivity extends Activity {
    public static final String EXTRA_SELF = "self";
    private static final int REQ_SAVE = 301;

    private ImageView image;
    private TextView info;
    private boolean self;
    private boolean pendingSave = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_photo_viewer);
        self = getIntent().getBooleanExtra(EXTRA_SELF, true);
        image = findViewById(R.id.photoViewerImage);
        info = findViewById(R.id.photoViewerInfo);

        TextView title = findViewById(R.id.photoViewerTitle);
        title.setText(self ? "ТВОЁ ФОТО" : "ФОТО ДРУГА");
        TextView replace = findViewById(R.id.photoReplaceBtn);
        replace.setVisibility(self ? View.VISIBLE : View.GONE);
        replace.setOnClickListener(v -> startActivity(new Intent(this, PhotoCaptureActivity.class)));

        findViewById(R.id.photoCloseBtn).setOnClickListener(v -> finish());
        findViewById(R.id.photoDownloadBtn).setOnClickListener(v -> requestSave());
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadPhoto();
    }

    private void loadPhoto() {
        Bitmap bmp = self ? PhotoUtil.selfBitmap(this, 1024) : PhotoUtil.partnerBitmap(this, 768);
        if (bmp == null) {
            Toast.makeText(this, self ? "Фото уже убрано" : "Фото друга пока нет", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        image.setImageBitmap(bmp);
        info.setText(self
                ? "Нажми «Скачать», чтобы сохранить фото в галерею. Кнопка «Заменить фото» откроет камеру."
                : "Друг присылает сжатую копию. Нажми «Скачать», чтобы сохранить её в галерею.");
    }

    private void requestSave() {
        if (Build.VERSION.SDK_INT <= 28
                && checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            pendingSave = true;
            requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, REQ_SAVE);
            return;
        }
        savePhoto();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != REQ_SAVE) return;
        if (pendingSave && grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            savePhoto();
        } else {
            Toast.makeText(this, "Нужно разрешение на доступ к хранилищу", Toast.LENGTH_LONG).show();
        }
        pendingSave = false;
    }

    private void savePhoto() {
        String name = PhotoUtil.saveToGallery(this, self);
        if (name == null) {
            Toast.makeText(this, "Не удалось сохранить фото", Toast.LENGTH_LONG).show();
            return;
        }
        info.setText("Сохранено в галерею: Pictures/LapplandSync/" + name);
        Toast.makeText(this, "Фото сохранено в галерею", Toast.LENGTH_SHORT).show();
    }
}
