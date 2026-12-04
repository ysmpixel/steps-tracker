package com.manoj.steptracker.updater;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Build;
import android.util.Log;

import com.manoj.steptracker.R;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * Checks the GitHub Releases API for a newer version of Step Tracker using ETag caching.
 */
public final class ReleaseChecker {

    private static final String TAG = "ReleaseChecker";
    private static final String PREFS = "step_tracker_updater";
    private static final String KEY_ETAG = "etag";
    private static final String KEY_CACHED_JSON = "cached_json";
    private static final String KEY_LAST_CHECKED = "last_checked_at";
    private static final String KEY_LAST_NOTIFIED = "last_notified_version";
    private static final long MIN_CACHE_MS = 15 * 60 * 1000L;

    private ReleaseChecker() {}

    /**
     * Metadata describing the latest GitHub release compared against the installed app version.
     */
    public static final class ReleaseInfo {
        public final boolean updateAvailable;
        public final String currentVersion;
        public final long currentVersionCode;
        public final String latestVersion;
        public final String tagName;
        public final String releaseName;
        public final String notes;
        public final String apkUrl;
        public final String htmlUrl;
        public final String publishedAt;

        ReleaseInfo(
            boolean updateAvailable,
            String currentVersion,
            long currentVersionCode,
            String latestVersion,
            String tagName,
            String releaseName,
            String notes,
            String apkUrl,
            String htmlUrl,
            String publishedAt
        ) {
            this.updateAvailable = updateAvailable;
            this.currentVersion = currentVersion;
            this.currentVersionCode = currentVersionCode;
            this.latestVersion = latestVersion;
            this.tagName = tagName;
            this.releaseName = releaseName;
            this.notes = notes;
            this.apkUrl = apkUrl;
            this.htmlUrl = htmlUrl;
            this.publishedAt = publishedAt;
        }
    }

    /**
     * Returns installed version name and version code.
     */
    public static PackageInfo getPackageInfo(Context context) throws PackageManager.NameNotFoundException {
        PackageManager pm = context.getPackageManager();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return pm.getPackageInfo(context.getPackageName(), PackageManager.PackageInfoFlags.of(0));
        }
        return pm.getPackageInfo(context.getPackageName(), 0);
    }

    public static String getInstalledVersionName(Context context) {
        try {
            PackageInfo info = getPackageInfo(context);
            return info.versionName != null ? info.versionName : "0.0.0";
        } catch (PackageManager.NameNotFoundException e) {
            return "0.0.0";
        }
    }

    @SuppressWarnings("deprecation")
    public static long getInstalledVersionCode(Context context) {
        try {
            PackageInfo info = getPackageInfo(context);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                return info.getLongVersionCode();
            }
            return info.versionCode;
        } catch (PackageManager.NameNotFoundException e) {
            return 0L;
        }
    }

    static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static String getLastNotifiedVersion(Context context) {
        return prefs(context).getString(KEY_LAST_NOTIFIED, "");
    }

    public static void setLastNotifiedVersion(Context context, String version) {
        prefs(context).edit().putString(KEY_LAST_NOTIFIED, version != null ? version : "").apply();
    }

    /**
     * Checks GitHub for the latest release. When {@code force} is false, recent results are reused.
     */
    public static ReleaseInfo check(Context context, boolean force) throws IOException, JSONException {
        SharedPreferences sp = prefs(context);
        long now = System.currentTimeMillis();
        long lastChecked = sp.getLong(KEY_LAST_CHECKED, 0L);
        String cachedJson = sp.getString(KEY_CACHED_JSON, null);

        if (!force && cachedJson != null && (now - lastChecked) < MIN_CACHE_MS) {
            return parseRelease(context, new JSONObject(cachedJson));
        }

        String repo = context.getString(R.string.github_repo);
        URL url = new URL("https://api.github.com/repos/" + repo + "/releases/latest");
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(10_000);
        conn.setReadTimeout(15_000);
        conn.setRequestProperty("Accept", "application/vnd.github+json");
        conn.setRequestProperty("User-Agent", "StepTracker-Android/" + getInstalledVersionName(context));

        String etag = sp.getString(KEY_ETAG, null);
        if (etag != null && !etag.isEmpty() && cachedJson != null) {
            conn.setRequestProperty("If-None-Match", etag);
        }

        try {
            int status = conn.getResponseCode();
            if (status == HttpURLConnection.HTTP_NOT_MODIFIED && cachedJson != null) {
                sp.edit().putLong(KEY_LAST_CHECKED, now).apply();
                return parseRelease(context, new JSONObject(cachedJson));
            }
            if (status == HttpURLConnection.HTTP_NOT_FOUND) {
                throw new IOException("No published GitHub releases found for " + repo);
            }
            if (status < 200 || status >= 300) {
                throw new IOException("GitHub API returned HTTP " + status);
            }

            String body = readStream(conn.getInputStream());
            String newEtag = conn.getHeaderField("ETag");
            SharedPreferences.Editor editor = sp.edit()
                .putString(KEY_CACHED_JSON, body)
                .putLong(KEY_LAST_CHECKED, now);
            if (newEtag != null && !newEtag.isEmpty()) {
                editor.putString(KEY_ETAG, newEtag);
            }
            editor.apply();

            return parseRelease(context, new JSONObject(body));
        } finally {
            conn.disconnect();
        }
    }

    private static ReleaseInfo parseRelease(Context context, JSONObject json) {
        String currentVersion = getInstalledVersionName(context);
        long currentCode = getInstalledVersionCode(context);

        boolean draft = json.optBoolean("draft", false);
        boolean prerelease = json.optBoolean("prerelease", false);
        String tagName = json.optString("tag_name", "");
        String latestVersion = VersionComparator.normalize(tagName);
        String releaseName = json.optString("name", tagName);
        String notes = json.optString("body", "");
        String htmlUrl = json.optString("html_url", "");
        String publishedAt = json.optString("published_at", "");
        String apkUrl = pickApkAssetUrl(json.optJSONArray("assets"));

        boolean newer = !draft && !prerelease && VersionComparator.isNewer(tagName, currentVersion);
        if (newer && apkUrl.isEmpty()) {
            Log.w(TAG, "New release " + tagName + " has no .apk asset attached yet");
        }

        return new ReleaseInfo(
            newer,
            VersionComparator.normalize(currentVersion),
            currentCode,
            latestVersion,
            tagName,
            releaseName,
            notes,
            apkUrl,
            htmlUrl,
            publishedAt
        );
    }

    private static String pickApkAssetUrl(JSONArray assets) {
        if (assets == null) return "";
        String fallbackApk = "";
        for (int i = 0; i < assets.length(); i++) {
            JSONObject asset = assets.optJSONObject(i);
            if (asset == null) continue;
            String name = asset.optString("name", "");
            String downloadUrl = asset.optString("browser_download_url", "");
            if (!downloadUrl.startsWith("https://")) continue;
            if (name.equalsIgnoreCase("StepTracker.apk")) {
                return downloadUrl;
            }
            if (fallbackApk.isEmpty() && name.toLowerCase().endsWith(".apk")) {
                fallbackApk = downloadUrl;
            }
        }
        return fallbackApk;
    }

    private static String readStream(InputStream in) throws IOException {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append('\n');
            }
        }
        return sb.toString();
    }
}
