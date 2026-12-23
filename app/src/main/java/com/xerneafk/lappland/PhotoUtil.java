package com.xerneafk.lappland;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Build;
import android.util.Base64;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;

/** Фото «прямо сейчас»: локальный снимок и сжатая копия для передачи другу. */
public final class PhotoUtil {
    private PhotoUtil() {}

    private static final String FILE_NAME = "status_photo.jpg";
    private static final int FULL_SIZE = 512;
    private static final int THUMB_SIZE = 256;
    private static final int THUMB_QUALITY = 48;

    public static File photoFile(Context c) {
        return new File(c.getFilesDir(), FILE_NAME);
    }

    public static boolean hasSelfPhoto(Context c) {
        return !AppState.getMyPhotoData(c).isEmpty();
    }

    public static boolean hasPartnerPhoto(Context c) {
        return !AppState.getPartnerPhotoData(c).isEmpty();
    }

    public static boolean importFromUri(Context c, Uri uri) {
        try {
            Bitmap src = decodeScaled(c, uri, 1600);
            if (src == null) return false;
            int rotation = readRotation(c, uri);
            if (rotation != 0) {
                Matrix m = new Matrix();
                m.postRotate(rotation);
                Bitmap rotated = Bitmap.createBitmap(src, 0, 0, src.getWidth(), src.getHeight(), m, true);
                if (rotated != src) {
                    src.recycle();
                    src = rotated;
                }
            }
            boolean ok = saveFromBitmap(c, src);
            src.recycle();
            return ok;
        } catch (Exception e) {
            return false;
        }
    }

    public static boolean importFromBitmap(Context c, Bitmap bmp) {
        if (bmp == null) return false;
        try {
            return saveFromBitmap(c, bmp);
        } catch (Exception e) {
            return false;
        }
    }

    private static boolean saveFromBitmap(Context c, Bitmap src) throws Exception {
        Bitmap square = centerCropSquare(src);
        Bitmap full = Bitmap.createScaledBitmap(square, FULL_SIZE, FULL_SIZE, true);
        File out = photoFile(c);
        try (FileOutputStream fos = new FileOutputStream(out)) {
            full.compress(Bitmap.CompressFormat.JPEG, 86, fos);
        }
        Bitmap thumb = Bitmap.createScaledBitmap(square, THUMB_SIZE, THUMB_SIZE, true);
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        thumb.compress(Bitmap.CompressFormat.JPEG, THUMB_QUALITY, bos);
        String b64 = Base64.encodeToString(bos.toByteArray(), Base64.NO_WRAP);
        AppState.setMyPhotoData(c, b64);
        AppState.setMyPhotoId(c, "p" + System.currentTimeMillis());
        AppState.setMyPhotoNeedsUpload(c, true);
        if (full != square) full.recycle();
        if (square != src) square.recycle();
        thumb.recycle();
        return true;
    }

    public static void clearLocal(Context c) {
        File f = photoFile(c);
        if (f.exists()) {
            //noinspection ResultOfMethodCallIgnored
            f.delete();
        }
        AppState.prefs(c).edit()
                .remove("myPhotoData")
                .remove("myPhotoId")
                .remove("myPhotoNeedsUpload")
                .apply();
    }

    private static Bitmap selfSquare(Context c) {
        File f = photoFile(c);
        if (f.exists()) {
            try (FileInputStream fis = new FileInputStream(f)) {
                Bitmap b = BitmapFactory.decodeStream(fis);
                if (b != null) return centerCropSquare(b);
            } catch (Exception ignored) {}
        }
        Bitmap b = AvatarUtil.decodeBase64(AppState.getMyPhotoData(c));
        return b == null ? null : centerCropSquare(b);
    }

    private static Bitmap partnerSquare(Context c) {
        Bitmap b = AvatarUtil.decodeBase64(AppState.getPartnerPhotoData(c));
        return b == null ? null : centerCropSquare(b);
    }

    /** Квадратное фото со скруглёнными углами для карточек и виджета. */
    public static Bitmap rounded(Bitmap src, int px) {
        if (src == null || px <= 0) return null;
        try {
            Bitmap out = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(out);
            float r = px * 0.14f;
            Path clip = new Path();
            clip.addRoundRect(new RectF(0, 0, px, px), r, r, Path.Direction.CW);
            c.save();
            c.clipPath(clip);
            Bitmap scaled = Bitmap.createScaledBitmap(src, px, px, true);
            c.drawBitmap(scaled, 0, 0, new Paint(Paint.FILTER_BITMAP_FLAG));
            if (scaled != src) scaled.recycle();
            c.restore();

            Paint border = new Paint(Paint.ANTI_ALIAS_FLAG);
            border.setStyle(Paint.Style.STROKE);
            border.setStrokeWidth(Math.max(2f, px * 0.025f));
            border.setColor(Color.parseColor("#F3F1EC"));
            border.setAlpha(210);
            c.drawRoundRect(new RectF(px * 0.018f, px * 0.018f, px - px * 0.018f, px - px * 0.018f),
                    r * 0.92f, r * 0.92f, border);
            return out;
        } catch (Exception e) {
            return null;
        }
    }

    public static Bitmap selfBitmap(Context c, int px) {
        Bitmap s = selfSquare(c);
        return s == null ? null : rounded(s, px);
    }

    public static Bitmap partnerBitmap(Context c, int px) {
        Bitmap s = partnerSquare(c);
        return s == null ? null : rounded(s, px);
    }

    private static int readRotation(Context c, Uri uri) {
        if (Build.VERSION.SDK_INT < 24) return 0;
        try (InputStream in = c.getContentResolver().openInputStream(uri)) {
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

    private static Bitmap decodeScaled(Context c, Uri uri, int maxSide) throws Exception {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream in = c.getContentResolver().openInputStream(uri)) {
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
        try (InputStream in = c.getContentResolver().openInputStream(uri)) {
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
}
