package com.xerneafk.lappland;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Shader;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Build;
import android.util.Base64;
import android.widget.ImageView;
import android.widget.RemoteViews;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;

/** Загрузка, обрезка и передача пользовательских аватарок. */
public final class AvatarUtil {
    private AvatarUtil() {}

    private static final String FILE_NAME = "avatar_custom.jpg";
    private static final int MAX_B64 = 3500;

    public static File avatarFile(Context ctx) {
        return new File(ctx.getFilesDir(), FILE_NAME);
    }

    public static boolean hasCustom(Context ctx) {
        return avatarFile(ctx).exists() || !AppState.getMyAvatarData(ctx).isEmpty();
    }

    /** Копирует выбранное фото: сохраняет квадрат 512px и готовит маленькую base64-копию. */
    public static boolean importAvatar(Context ctx, Uri uri) {
        try {
            Bitmap src = decodeScaled(ctx, uri, 1024);
            if (src == null) return false;
            int rotation = readRotation(ctx, uri);
            if (rotation != 0) {
                Matrix m = new Matrix();
                m.postRotate(rotation);
                Bitmap rotated = Bitmap.createBitmap(src, 0, 0, src.getWidth(), src.getHeight(), m, true);
                if (rotated != src) {
                    src.recycle();
                    src = rotated;
                }
            }
            Bitmap square = centerCropSquare(src);
            Bitmap big = Bitmap.createScaledBitmap(square, 512, 512, true);
            File out = avatarFile(ctx);
            try (FileOutputStream fos = new FileOutputStream(out)) {
                big.compress(Bitmap.CompressFormat.JPEG, 85, fos);
            }
            AppState.setMyAvatarData(ctx, makeThumbBase64(big));
            AppState.setAvatar(ctx, "custom");
            if (big != src) big.recycle();
            if (square != src) square.recycle();
            src.recycle();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private static int readRotation(Context ctx, Uri uri) {
        if (Build.VERSION.SDK_INT < 24) return 0;
        try (InputStream in = ctx.getContentResolver().openInputStream(uri)) {
            if (in == null) return 0;
            ExifInterface exif = new ExifInterface(in);
            int o = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            if (o == ExifInterface.ORIENTATION_ROTATE_90) return 90;
            if (o == ExifInterface.ORIENTATION_ROTATE_180) return 180;
            if (o == ExifInterface.ORIENTATION_ROTATE_270) return 270;
            return 0;
        } catch (Exception e) {
            return 0;
        }
    }

    private static Bitmap decodeScaled(Context ctx, Uri uri, int maxSide) throws Exception {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream in = ctx.getContentResolver().openInputStream(uri)) {
            if (in == null) return null;
            BitmapFactory.decodeStream(in, null, bounds);
        }
        int sample = 1;
        while (bounds.outWidth / (sample * 2) >= maxSide || bounds.outHeight / (sample * 2) >= maxSide) {
            sample *= 2;
        }
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = sample;
        opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
        try (InputStream in = ctx.getContentResolver().openInputStream(uri)) {
            if (in == null) return null;
            return BitmapFactory.decodeStream(in, null, opts);
        }
    }

    private static Bitmap centerCropSquare(Bitmap src) {
        int w = src.getWidth();
        int h = src.getHeight();
        int side = Math.min(w, h);
        int x = (w - side) / 2;
        int y = (h - side) / 2;
        return Bitmap.createBitmap(src, x, y, side, side);
    }

    private static String makeThumbBase64(Bitmap square) {
        int[] sizes = {160, 144, 128, 112, 96, 80, 64};
        int[] qualities = {60, 55, 52, 48, 42, 36, 30};
        for (int i = 0; i < sizes.length; i++) {
            Bitmap t = Bitmap.createScaledBitmap(square, sizes[i], sizes[i], true);
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            t.compress(Bitmap.CompressFormat.JPEG, qualities[i], bos);
            t.recycle();
            String b64 = Base64.encodeToString(bos.toByteArray(), Base64.NO_WRAP);
            if (b64.length() <= MAX_B64) return b64;
        }
        return "";
    }

    public static Bitmap decodeBase64(String b64) {
        if (b64 == null || b64.isEmpty()) return null;
        try {
            byte[] data = Base64.decode(b64, Base64.DEFAULT);
            return BitmapFactory.decodeByteArray(data, 0, data.length);
        } catch (Exception e) {
            return null;
        }
    }

    private static Bitmap selfSquare(Context ctx) {
        File f = avatarFile(ctx);
        if (f.exists()) {
            try (FileInputStream fis = new FileInputStream(f)) {
                Bitmap b = BitmapFactory.decodeStream(fis);
                if (b != null) return centerCropSquare(b);
            } catch (Exception ignored) {}
        }
        Bitmap b = decodeBase64(AppState.getMyAvatarData(ctx));
        return b == null ? null : centerCropSquare(b);
    }

    private static Bitmap partnerSquare(Context ctx) {
        Bitmap b = decodeBase64(AppState.getPartnerAvatarData(ctx));
        return b == null ? null : centerCropSquare(b);
    }

    public static Bitmap makeCircle(Bitmap src, int px) {
        if (src == null || px <= 0) return null;
        try {
            Bitmap out = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(out);
            float half = px / 2f;
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setStyle(Paint.Style.FILL);
            p.setColor(Color.parseColor("#151218"));
            c.drawCircle(half, half, half, p);

            BitmapShader shader = new BitmapShader(src, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
            Matrix m = new Matrix();
            float scale = px / (float) Math.max(src.getWidth(), src.getHeight());
            m.setScale(scale, scale);
            shader.setLocalMatrix(m);
            p.setShader(shader);
            c.drawCircle(half, half, half - px * 0.035f, p);

            p.setShader(null);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(px * 0.055f);
            p.setColor(Color.parseColor("#D1102E"));
            c.drawCircle(half, half, half - px * 0.030f, p);
            p.setStrokeWidth(px * 0.022f);
            p.setColor(Color.parseColor("#F3F1EC"));
            p.setAlpha(70);
            c.drawCircle(half, half, half - px * 0.085f, p);

            return out;
        } catch (Exception e) {
            return null;
        }
    }

    public static Bitmap selfCircle(Context ctx, int px) {
        Bitmap s = selfSquare(ctx);
        if (s == null) return null;
        Bitmap out = makeCircle(s, px);
        return out;
    }

    public static Bitmap partnerCircle(Context ctx, int px) {
        Bitmap s = partnerSquare(ctx);
        if (s == null) return null;
        return makeCircle(s, px);
    }

    /** Аватар на ImageView в приложении. */
    public static void bindApp(Context ctx, ImageView iv, String avatarId, boolean self) {
        if (iv == null) return;
        String id = Art.normalizeAvatar(avatarId);
        if ("custom".equals(id)) {
            Bitmap b = self ? selfCircle(ctx, 256) : partnerCircle(ctx, 256);
            if (b != null) {
                iv.setImageBitmap(b);
                return;
            }
            iv.setImageResource(R.drawable.ava_empty);
            return;
        }
        if ("empty".equals(avatarId)) {
            iv.setImageResource(R.drawable.ava_empty);
            return;
        }
        iv.setImageResource(Art.avatarRes(id));
    }

    /** Аватар в RemoteViews виджета. */
    public static void bindRemote(Context ctx, RemoteViews rv, int viewId, String avatarId, boolean self) {
        if ("custom".equals(avatarId)) {
            Bitmap b = self ? selfCircle(ctx, 96) : partnerCircle(ctx, 96);
            if (b != null) {
                rv.setImageViewBitmap(viewId, b);
                return;
            }
            rv.setImageViewResource(viewId, R.drawable.ava_empty);
            return;
        }
        if ("empty".equals(avatarId) || avatarId == null || avatarId.isEmpty()) {
            rv.setImageViewResource(viewId, R.drawable.ava_empty);
            return;
        }
        rv.setImageViewResource(viewId, Art.avatarRes(avatarId));
    }

    /** Слот «своя ава» в профиле. */
    public static void bindCustomSlot(Context ctx, ImageView iv) {
        if (iv == null) return;
        if (hasCustom(ctx)) {
            Bitmap b = selfCircle(ctx, 160);
            if (b != null) {
                iv.setImageBitmap(b);
                return;
            }
        }
        iv.setImageResource(R.drawable.ava_custom);
    }
}
