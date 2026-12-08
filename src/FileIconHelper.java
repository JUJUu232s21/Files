import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.media.MediaMetadataRetriever;
import android.media.ThumbnailUtils;
import android.os.Build;
import android.provider.MediaStore;
import android.util.Size;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.util.Locale;

public class FileIconHelper {

    public static int getItemIcon(String filePath) {
        if (filePath == null) {
            return R.drawable.baseline_description_24;
        }
        String lower = filePath.toLowerCase(Locale.US);
        if (lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".webp") || lower.endsWith(".gif") || lower.endsWith(".bmp") || lower.endsWith(".heic") || lower.endsWith(".avif")) {
            return R.drawable.baseline_image_search_24;
        } else if (lower.endsWith(".mp4") || lower.endsWith(".mkv") || lower.endsWith(".avi") || lower.endsWith(".mov") || lower.endsWith(".webm") || lower.endsWith(".3gp")) {
            return R.drawable.baseline_video_library_24;
        } else if (lower.endsWith(".ts")) {
            return isVideoTs(new File(filePath)) ? R.drawable.baseline_video_library_24 : R.drawable.baseline_description_24;
        } else if (lower.endsWith(".mp3") || lower.endsWith(".wav") ||
                lower.endsWith(".ogg") || lower.endsWith(".flac") ||
                lower.endsWith(".m4a") || lower.endsWith(".aac") ||
                lower.endsWith(".opus") || lower.endsWith(".oga") ||
                lower.endsWith(".amr") || lower.endsWith(".awb") ||
                lower.endsWith(".wma") || lower.endsWith(".aiff") ||
                lower.endsWith(".aif") || lower.endsWith(".aifc") ||
                lower.endsWith(".au") || lower.endsWith(".snd") ||
                lower.endsWith(".weba") || lower.endsWith(".3ga") ||
                lower.endsWith(".mp2") || lower.endsWith(".mpa") ||
                lower.endsWith(".ac3") || lower.endsWith(".eac3") ||
                lower.endsWith(".ec3") || lower.endsWith(".dts") ||
                lower.endsWith(".mka") || lower.endsWith(".ape") ||
                lower.endsWith(".alac") || lower.endsWith(".wv") ||
                lower.endsWith(".tta") || lower.endsWith(".tak") ||
                lower.endsWith(".mpc") || lower.endsWith(".mp+") ||
                lower.endsWith(".mpp") || lower.endsWith(".dsf") ||
                lower.endsWith(".dff") || lower.endsWith(".shn")) {
            return R.drawable.baseline_audiotrack_24;
        } else if (lower.endsWith(".apk")
                || lower.endsWith(".aab")
                || lower.endsWith(".apks")
                || lower.endsWith(".xapk")
                || lower.endsWith(".apkm")
                || lower.endsWith(".ipa")
                || lower.endsWith(".exe")
                || lower.endsWith(".deb")
                || lower.endsWith(".rpm")
                || lower.endsWith(".msi")
                || lower.endsWith(".appimage")
                || lower.endsWith(".jar")
                || lower.endsWith(".dex")
                || lower.endsWith(".odex")
                || lower.endsWith(".vdex")
                || lower.endsWith(".oat")
                || lower.endsWith(".elf")
                || lower.endsWith(".run")
                || lower.endsWith(".flatpak")
                || lower.endsWith(".snap")
                || lower.endsWith(".pkg")
                || lower.endsWith(".dmg")
                || lower.endsWith(".appx")
                || lower.endsWith(".msix")
                || lower.endsWith(".msixbundle")
                || lower.endsWith(".appxbundle")
                || lower.endsWith(".com")
                || lower.endsWith(".wasm")
                || lower.endsWith(".war")
                || lower.endsWith(".ear")) {
            return R.drawable.outline_apk_install_24;
        } else {
            return R.drawable.baseline_description_24;
        }
    }

    public static boolean isVideoTs(File file) {
        if (file == null || !file.isFile()) return false;
        try (RandomAccessFile raf = new RandomAccessFile(file, "r")) {
            long len = raf.length();
            return hasSyncBytes(raf, len, 0, 188) || hasSyncBytes(raf, len, 4, 192);
        } catch (Exception e) {
            return false;
        }
    }

    private static boolean hasSyncBytes(RandomAccessFile raf, long len, int offset, int packetSize) throws IOException {
        final int packets = 5;
        if (len < offset + (long) packetSize * (packets - 1) + 1) return false;
        for (int i = 0; i < packets; i++) {
            raf.seek(offset + (long) packetSize * i);
            if (raf.read() != 0x47) return false;
        }
        return true;
    }

    public static Bitmap loadThumbnail(Context context, String filePath) {
        try {
            int targetSize = (int) (context.getResources().getDisplayMetrics().density * 120);
            if (targetSize < 256) targetSize = 256;

            PackageManager pm = context.getPackageManager();

            try {
                Drawable icon = pm.getApplicationIcon(filePath);
                if (icon instanceof BitmapDrawable) {
                    return ((BitmapDrawable) icon).getBitmap();
                } else if (icon != null) {
                    Bitmap bitmap = Bitmap.createBitmap(targetSize, targetSize, Bitmap.Config.ARGB_8888);
                    android.graphics.Canvas canvas = new android.graphics.Canvas(bitmap);
                    icon.setBounds(0, 0, canvas.getWidth(), canvas.getHeight());
                    icon.draw(canvas);
                    return bitmap;
                }
            } catch (PackageManager.NameNotFoundException ignored) {
            }

            File file = new File(filePath);
            if (!file.exists()) return null;

            String lower = filePath.toLowerCase(Locale.US);

            if (lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg") ||
                    lower.endsWith(".webp") || lower.endsWith(".gif") || lower.endsWith(".bmp") || lower.endsWith(".heic") || lower.endsWith(".avif")) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    try {
                        return ThumbnailUtils.createImageThumbnail(file, new Size(targetSize, targetSize), null);
                    } catch (Exception ignored) {
                    }
                }
                return decodeSampledBitmapFromFile(filePath, targetSize, targetSize);
            }

            if (lower.endsWith(".mp4") || lower.endsWith(".mkv") || lower.endsWith(".avi") || lower.endsWith(".mov") || lower.endsWith(".webm") || lower.endsWith(".3gp") || (lower.endsWith(".ts") && isVideoTs(file))) {
                return loadVideoThumbnail(file, filePath, targetSize);
            }

            if (lower.endsWith(".apk")) {
                PackageInfo info = pm.getPackageArchiveInfo(filePath, 0);
                if (info != null) {
                    ApplicationInfo appInfo = info.applicationInfo;
                    appInfo.sourceDir = filePath;
                    appInfo.publicSourceDir = filePath;
                    Drawable icon = appInfo.loadIcon(pm);
                    if (icon instanceof BitmapDrawable) {
                        return ((BitmapDrawable) icon).getBitmap();
                    } else if (icon != null) {
                        Bitmap bitmap = Bitmap.createBitmap(targetSize, targetSize, Bitmap.Config.ARGB_8888);
                        android.graphics.Canvas canvas = new android.graphics.Canvas(bitmap);
                        icon.setBounds(0, 0, canvas.getWidth(), canvas.getHeight());
                        icon.draw(canvas);
                        return bitmap;
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    private static Bitmap loadVideoThumbnail(File file, String filePath, int targetSize) {
        if (file == null || !file.exists()) return null;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                Bitmap bmp = ThumbnailUtils.createVideoThumbnail(file, new Size(targetSize, targetSize), null);
                if (bmp != null) return bmp;
            } catch (Exception ignored) {
            }
        }

        MediaMetadataRetriever retriever = new MediaMetadataRetriever();
        try {
            retriever.setDataSource(filePath);
            Bitmap bmp = null;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                try {
                    bmp = retriever.getScaledFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, targetSize, targetSize);
                } catch (Exception ignored) {
                }
            }
            if (bmp == null) {
                bmp = retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC);
            }
            if (bmp == null) {
                bmp = retriever.getFrameAtTime(1000000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC);
            }
            if (bmp == null) {
                try {
                    bmp = retriever.getFrameAtTime();
                } catch (Exception ignored) {
                }
            }
            return bmp;
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            try {
                retriever.release();
            } catch (Exception ignored) {
            }
        }

        try {
            return ThumbnailUtils.createVideoThumbnail(filePath, MediaStore.Images.Thumbnails.MINI_KIND);
        } catch (Exception ignored) {
        }

        return null;
    }

    private static Bitmap decodeSampledBitmapFromFile(String filePath, int reqWidth, int reqHeight) {
        try {
            final BitmapFactory.Options options = new BitmapFactory.Options();
            options.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(filePath, options);

            options.inSampleSize = calculateInSampleSize(options, reqWidth, reqHeight);

            options.inJustDecodeBounds = false;
            return BitmapFactory.decodeFile(filePath, options);
        } catch (Exception e) {
            return null;
        }
    }

    private static int calculateInSampleSize(BitmapFactory.Options options, int reqWidth, int reqHeight) {
        final int height = options.outHeight;
        final int width = options.outWidth;
        int inSampleSize = 1;

        if (height > reqHeight || width > reqWidth) {
            final int halfHeight = height / 2;
            final int halfWidth = width / 2;

            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2;
            }
        }
        return inSampleSize;
    }
}
