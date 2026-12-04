package com.manoj.steptracker.updater;

import android.Manifest;
import android.os.Build;

import com.getcapacitor.JSObject;
import com.getcapacitor.PermissionState;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.getcapacitor.annotation.Permission;
import com.getcapacitor.annotation.PermissionCallback;

import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Capacitor bridge exposing GitHub Release update checking, notifications, and APK self-installation.
 */
@CapacitorPlugin(
    name = "AppUpdater",
    permissions = {
        @Permission(
            strings = { Manifest.permission.POST_NOTIFICATIONS },
            alias = AppUpdaterPlugin.NOTIF_ALIAS
        )
    }
)
public class AppUpdaterPlugin extends Plugin {

    static final String NOTIF_ALIAS = "notifications";
    private static final AtomicBoolean pendingNotificationTap = new AtomicBoolean(false);
    private static AppUpdaterPlugin activeInstance;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private File lastDownloadedApk;
    private String lastDownloadedUrl;

    public static void markNotificationTapped() {
        AppUpdaterPlugin instance = activeInstance;
        if (instance != null) {
            instance.notifyListeners("updateNotificationTapped", new JSObject());
        } else {
            pendingNotificationTap.set(true);
        }
    }

    @Override
    public void load() {
        activeInstance = this;
    }

    @Override
    protected void handleOnDestroy() {
        if (activeInstance == this) {
            activeInstance = null;
        }
        executor.shutdownNow();
        super.handleOnDestroy();
    }

    @PluginMethod
    public void getAppInfo(PluginCall call) {
        JSObject res = new JSObject();
        res.put("versionName", VersionComparator.normalize(ReleaseChecker.getInstalledVersionName(getContext())));
        res.put("versionCode", ReleaseChecker.getInstalledVersionCode(getContext()));
        res.put("notificationsEnabled", UpdateNotifier.areNotificationsEnabled(getContext()));
        boolean canInstall = Build.VERSION.SDK_INT < Build.VERSION_CODES.O
            || getContext().getPackageManager().canRequestPackageInstalls();
        res.put("canInstallPackages", canInstall);
        call.resolve(res);
    }

    @PluginMethod
    public void consumePendingUpdateTap(PluginCall call) {
        JSObject res = new JSObject();
        res.put("tapped", pendingNotificationTap.getAndSet(false));
        call.resolve(res);
    }

    @PluginMethod
    public void requestNotificationPermission(PluginCall call) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
            || getPermissionState(NOTIF_ALIAS) == PermissionState.GRANTED) {
            JSObject res = new JSObject();
            res.put("granted", UpdateNotifier.areNotificationsEnabled(getContext()));
            call.resolve(res);
            return;
        }
        requestPermissionForAlias(NOTIF_ALIAS, call, "notificationPermissionCallback");
    }

    @PermissionCallback
    private void notificationPermissionCallback(PluginCall call) {
        JSObject res = new JSObject();
        res.put("granted", UpdateNotifier.areNotificationsEnabled(getContext()));
        call.resolve(res);
    }

    @PluginMethod
    public void checkForUpdate(PluginCall call) {
        boolean force = call.getBoolean("force", false);
        executor.execute(() -> {
            try {
                ReleaseChecker.ReleaseInfo info = ReleaseChecker.check(getContext(), force);
                JSObject res = new JSObject();
                res.put("updateAvailable", info.updateAvailable);
                res.put("currentVersion", info.currentVersion);
                res.put("currentVersionCode", info.currentVersionCode);
                res.put("latestVersion", info.latestVersion);
                res.put("tagName", info.tagName);
                res.put("releaseName", info.releaseName);
                res.put("notes", info.notes);
                res.put("apkUrl", info.apkUrl);
                res.put("htmlUrl", info.htmlUrl);
                res.put("publishedAt", info.publishedAt);
                call.resolve(res);
            } catch (Exception e) {
                call.reject("Failed to check for updates: " + e.getMessage(), e);
            }
        });
    }

    @PluginMethod
    public void downloadAndInstall(PluginCall call) {
        String apkUrl = call.getString("apkUrl", "");
        if (apkUrl == null || apkUrl.isEmpty()) {
            call.reject("Missing apkUrl");
            return;
        }

        executor.execute(() -> {
            try {
                // Reuse already-downloaded APK for the same URL if returning from unknown-sources settings.
                if (lastDownloadedApk == null || !lastDownloadedApk.exists() || !apkUrl.equals(lastDownloadedUrl)) {
                    lastDownloadedApk = ApkDownloader.downloadApk(
                        getContext(),
                        apkUrl,
                        (percent, downloaded, total) -> {
                            JSObject progress = new JSObject();
                            progress.put("percent", percent);
                            progress.put("downloaded", downloaded);
                            progress.put("total", total);
                            notifyListeners("updateDownloadProgress", progress);
                        }
                    );
                    lastDownloadedUrl = apkUrl;
                }

                ApkDownloader.InstallStatus status = ApkDownloader.launchInstaller(
                    getContext(),
                    lastDownloadedApk
                );

                JSObject res = new JSObject();
                res.put(
                    "status",
                    status == ApkDownloader.InstallStatus.NEEDS_INSTALL_PERMISSION
                        ? "needs_install_permission"
                        : "installer_launched"
                );
                call.resolve(res);
            } catch (Exception e) {
                lastDownloadedApk = null;
                call.reject("Failed to download or install update: " + e.getMessage(), e);
            }
        });
    }
}
