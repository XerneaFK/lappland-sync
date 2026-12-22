package com.xerneafk.lappland;

import android.app.Activity;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.RemoteViews;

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

        sp.edit()
                .putString("partnerName", "Друг")
                .putString("partnerAvatar", "lap3")
                .remove("partnerAvatarData")
                .putString("partnerAction", "cs2")
                .putString("partnerLabel", "играю в контер страйк 2")
                .putString("partnerEmoji", "🎯")
                .putLong("partnerTs", System.currentTimeMillis() - 120000L)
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
        ed.commit();

        try {
            View widget = rv.apply(this, frame);
            frame.addView(widget, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        } catch (Exception e) {
            android.widget.Toast.makeText(this, "Виджет пока не отрисовался: " + e, android.widget.Toast.LENGTH_LONG).show();
        }
        findViewById(R.id.previewClose).setOnClickListener(v -> finish());
    }
}
