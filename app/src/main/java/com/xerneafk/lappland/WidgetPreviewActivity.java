package com.xerneafk.lappland;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Base64;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.RemoteViews;

import java.io.ByteArrayOutputStream;

public class WidgetPreviewActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_widget_preview);
        FrameLayout frame = findViewById(R.id.previewFrame);

        // Временно подставляем «демо-друга», чтобы показать виджет как на рабочем столе.
        // Сборка и применение идут через настоящий RemoteViews — заодно проверяется виджет.
        SharedPreferences sp = AppState.prefs(this);
        final String oldName = sp.getString("partnerName", null);
        final String oldAvatar = sp.getString("partnerAvatar", null);
        final String oldAction = sp.getString("partnerAction", null);
        final String oldLabel = sp.getString("partnerLabel", null);
        final String oldEmoji = sp.getString("partnerEmoji", null);
        final boolean hadTs = sp.contains("partnerTs");
        final long oldTs = sp.getLong("partnerTs", 0L);
        final boolean hadSeen = sp.contains("partnerSeen");
        final long oldSeen = sp.getLong("partnerSeen", 0L);
        final String oldData = sp.getString("partnerAvatarData", null);
        final String oldPhotoId = sp.getString("partnerPhotoId", null);
        final String oldPhotoData = sp.getString("partnerPhotoData", null);

        sp.edit()
                .putString("partnerName", "Друг")
                .putString("partnerAvatar", "lap3")
                .remove("partnerAvatarData")
                .putString("partnerPhotoId", "preview_photo")
                .putString("partnerPhotoData", previewPhotoBase64())
                .putString("partnerAction", "c_preview_photo")
                .putString("partnerLabel", "показываю фото")
                .putString("partnerEmoji", "✨")
                .putLong("partnerTs", System.currentTimeMillis() - 60000L)
                .putLong("partnerSeen", System.currentTimeMillis())
                .commit();
        RemoteViews rv = LapplandWidgets.build(this);
        SharedPreferences.Editor ed = sp.edit();
        if (oldName != null) ed.putString("partnerName", oldName); else ed.remove("partnerName");
        if (oldAvatar != null) ed.putString("partnerAvatar", oldAvatar); else ed.remove("partnerAvatar");
        if (oldAction != null) ed.putString("partnerAction", oldAction); else ed.remove("partnerAction");
        if (oldLabel != null) ed.putString("partnerLabel", oldLabel); else ed.remove("partnerLabel");
        if (oldEmoji != null) ed.putString("partnerEmoji", oldEmoji); else ed.remove("partnerEmoji");
        if (hadTs) ed.putLong("partnerTs", oldTs); else ed.remove("partnerTs");
        if (hadSeen) ed.putLong("partnerSeen", oldSeen); else ed.remove("partnerSeen");
        if (oldData != null) ed.putString("partnerAvatarData", oldData); else ed.remove("partnerAvatarData");
        if (oldPhotoId != null) ed.putString("partnerPhotoId", oldPhotoId); else ed.remove("partnerPhotoId");
        if (oldPhotoData != null) ed.putString("partnerPhotoData", oldPhotoData); else ed.remove("partnerPhotoData");
        ed.commit();

        try {
            View widget = rv.apply(this, frame);
            // В предпросмотре фото — демонстрационные; не открываем по ним реальный просмотрщик.
            View sampleSelf = widget.findViewById(R.id.wSelfSticker);
            if (sampleSelf != null) sampleSelf.setOnClickListener(v -> {});
            View samplePartner = widget.findViewById(R.id.wPartnerSticker);
            if (samplePartner != null) samplePartner.setOnClickListener(v -> {});
            frame.addView(widget, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        } catch (Exception e) {
            android.widget.Toast.makeText(this, "Виджет пока не отрисовался: " + e, android.widget.Toast.LENGTH_LONG).show();
        }
        findViewById(R.id.previewClose).setOnClickListener(v -> finish());
    }

    private String previewPhotoBase64() {
        try {
            Bitmap src = BitmapFactory.decodeResource(getResources(), R.drawable.lapp_hero);
            if (src == null) return "";
            Bitmap small = Bitmap.createScaledBitmap(src, 256, 256, true);
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            small.compress(Bitmap.CompressFormat.JPEG, 58, bos);
            return Base64.encodeToString(bos.toByteArray(), Base64.NO_WRAP);
        } catch (Exception e) {
            return "";
        }
    }
}
