package com.manoj.steptracker.updater;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;

import androidx.core.content.FileProvider;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Downloads a release APK into app cache and launches Android's package installer.
 */
public final class ApkDownloader {

    private static final int MAX_REDIRECTS = 5;
    private static final String APK_MIME = "application/vnd.android.package-archive";

    public enum InstallStatus {
        INSTALLER_LAUNCHED,
        NEEDS_INSTALL_PERMISSION
    }

    public interface ProgressListener {
        void onProgress(int percent, long downloadedBytes, long totalBytes);
    }

    private ApkDownloader() {}

    /**
     * Streams the APK from an HTTPS GitHub URL into cache/updates/StepTracker-update.apk.
     */
    public static File downloadApk(Context context, String apkUrl, ProgressListener listener) throws IOException {
        if (apkUrl == null || !apkUrl.startsWith("https://")) {
            throw new IOException("Invalid APK download URL");
        }

        File updatesDir = new File(context.getCacheDir(), "updates");
        if (!updatesDir.exists() && !updatesDir.mkdirs()) {
            throw new IOException("Could not create updates cache directory");
        }
        File partFile = new File(updatesDir, "StepTracker-update.apk.part");
        File targetFile = new File(updatesDir, "StepTracker-update.apk");

        HttpURLConnection conn = openWithRedirects(apkUrl, MAX_REDIRECTS);
        try {
            long total = conn.getContentLengthLong();
            long downloaded = 0;
            int lastPercent = -1;

            try (InputStream in = new BufferedInputStream(conn.getInputStream());
                 FileOutputStream out = new FileOutputStream(partFile)) {
                byte[] buffer = new byte[16 * 1024];
                int read;
                while ((read = in.read(buffer)) != -1) {
                    out.write(buffer, 0, read);
                    downloaded += read;
                    if (listener != null) {
                        int pct = total > 0 ? (int) Math.min(100, (downloaded * 100L) / total) : -1;
                        if (pct != lastPercent || pct == 100) {
                            lastPercent = pct;
                            listener.onProgress(pct, downloaded, total);
                        }
                    }
                }
                out.flush();
            }
        } finally {
            conn.disconnect();
        }

        if (targetFile.exists() && !targetFile.delete()) {
            throw new IOException("Could not replace previous downloaded APK");
        }
        if (!partFile.renameTo(targetFile)) {
            throw new IOException("Could not finalize downloaded APK");
        }
        return targetFile;
    }

    /**
     * Opens Android's package installer for {@code apkFile}, or opens unknown-sources settings if not permitted.
     */
    public static InstallStatus launchInstaller(Context context, File apkFile) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
            && !context.getPackageManager().canRequestPackageInstalls()) {
            Intent settingsIntent = new Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:" + context.getPackageName())
            );
            settingsIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(settingsIntent);
            return InstallStatus.NEEDS_INSTALL_PERMISSION;
        }

        Uri contentUri = FileProvider.getUriForFile(
            context,
            context.getPackageName() + ".fileprovider",
            apkFile
        );
        Intent installIntent = new Intent(Intent.ACTION_VIEW);
        installIntent.setDataAndType(contentUri, APK_MIME);
        installIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
        context.startActivity(installIntent);
        return InstallStatus.INSTALLER_LAUNCHED;
    }

    private static HttpURLConnection openWithRedirects(String initialUrl, int remaining) throws IOException {
        String currentUrl = initialUrl;
        for (int i = 0; i <= remaining; i++) {
            if (!currentUrl.startsWith("https://")) {
                throw new IOException("Refusing non-HTTPS redirect");
            }
            HttpURLConnection conn = (HttpURLConnection) new URL(currentUrl).openConnection();
            conn.setInstanceFollowRedirects(false);
            conn.setConnectTimeout(15_000);
            conn.setReadTimeout(60_000);
            conn.setRequestProperty("User-Agent", "StepTracker-Android");

            int code = conn.getResponseCode();
            if (code == HttpURLConnection.HTTP_MOVED_PERM
                || code == HttpURLConnection.HTTP_MOVED_TEMP
                || code == HttpURLConnection.HTTP_SEE_OTHER
                || code == 307
                || code == 308) {
                String location = conn.getHeaderField("Location");
                conn.disconnect();
                if (location == null || location.isEmpty()) {
                    throw new IOException("Redirect missing Location header");
                }
                currentUrl = new URL(new URL(currentUrl), location).toString();
                continue;
            }
            if (code < 200 || code >= 300) {
                conn.disconnect();
                throw new IOException("APK download failed with HTTP " + code);
            }
            return conn;
        }
        throw new IOException("Too many redirects while downloading APK");
    }
}
