package com.xerneafk.lappland;

import android.content.ContentValues;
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
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Base64;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Фото «прямо сейчас»: локальный снимок и сжатая копия для передачи другу. */
public final class PhotoUtil {
    private PhotoUtil() {}

    private static final String FILE_NAME = "status_photo.jpg";
    // Оригинал для просмотра/скачивания на своём телефоне.
    private static final int FULL_SIZE = 1024;
    // Сжатая копия, которая уходит другу частями через ntfy.
    private static final int THUMB_SIZE = 384;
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

    /**
     * Сохраняет доступную копию фото в Pictures/LapplandSync.
     * Возвращает имя файла или null при ошибке.
     */
    public static String saveToGallery(Context c, boolean self) {
        byte[] bytes = self ? selfBytes(c) : partnerBytes(c);
        if (bytes == null || bytes.length == 0) return null;
        String stamp = new SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(new Date());
        String name = "lappland_" + (self ? "self_" : "friend_") + stamp + ".jpg";
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                ContentValues values = new ContentValues();
                values.put(MediaStore.Images.Media.DISPLAY_NAME, name);
                values.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
                values.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/LapplandSync");
                Uri uri = c.getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
                if (uri == null) return null;
                try (OutputStream os = c.getContentResolver().openOutputStream(uri)) {
                    if (os == null) {
                        c.getContentResolver().delete(uri, null, null);
                        return null;
                    }
                    os.write(bytes);
                    os.flush();
                } catch (Exception e) {
                    try { c.getContentResolver().delete(uri, null, null); } catch (Exception ignored) {}
                    return null;
                }
                return name;
            } else {
                File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "LapplandSync");
                if (!dir.exists() && !dir.mkdirs()) return null;
                File out = new File(dir, name);
                try (FileOutputStream fos = new FileOutputStream(out)) {
                    fos.write(bytes);
                    fos.flush();
                }
                MediaScannerConnection.scanFile(c, new String[]{out.getAbsolutePath()}, new String[]{"image/jpeg"}, null);
                return name;
            }
        } catch (Exception e) {
            return null;
        }
    }

    private static byte[] selfBytes(Context c) {
        File f = photoFile(c);
        if (f.exists()) {
            try (FileInputStream fis = new FileInputStream(f)) {
                return readFully(fis);
            } catch (Exception ignored) {}
        }
        String b64 = AppState.getMyPhotoData(c);
        if (b64.isEmpty()) return null;
        try {
            return Base64.decode(b64, Base64.DEFAULT);
        } catch (Exception e) {
            return null;
        }
    }

    private static byte[] partnerBytes(Context c) {
        String b64 = AppState.getPartnerPhotoData(c);
        if (b64.isEmpty()) return null;
        try {
            return Base64.decode(b64, Base64.DEFAULT);
        } catch (Exception e) {
            return null;
        }
    }

    private static byte[] readFully(InputStream in) throws Exception {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
        return bos.toByteArray();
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
