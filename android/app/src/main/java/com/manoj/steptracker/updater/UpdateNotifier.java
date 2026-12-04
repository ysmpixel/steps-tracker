package com.manoj.steptracker.updater;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.manoj.steptracker.MainActivity;
import com.manoj.steptracker.R;

/**
 * Posts a deduplicated Android notification when a newer GitHub release is available.
 */
public final class UpdateNotifier {

    public static final String EXTRA_OPEN_UPDATE = "com.manoj.steptracker.OPEN_UPDATE";
    private static final int NOTIFICATION_ID = 2001;

    private UpdateNotifier() {}

    public static boolean areNotificationsEnabled(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
                return false;
            }
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled();
    }

    public static void ensureChannel(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
        String channelId = context.getString(R.string.update_channel_id);
        String channelName = context.getString(R.string.update_channel_name);
        NotificationChannel channel = new NotificationChannel(
            channelId,
            channelName,
            NotificationManager.IMPORTANCE_DEFAULT
        );
        channel.setDescription("Notifies when a new Step Tracker version is released on GitHub.");
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (manager != null) {
            manager.createNotificationChannel(channel);
        }
    }

    /**
     * Shows a notification if {@code info.updateAvailable} is true and this version wasn't notified already.
     */
    public static boolean notifyIfNewer(Context context, ReleaseChecker.ReleaseInfo info) {
        if (info == null || !info.updateAvailable || info.latestVersion.isEmpty()) {
            return false;
        }
        String lastNotified = ReleaseChecker.getLastNotifiedVersion(context);
        if (info.latestVersion.equals(lastNotified)) {
            return false;
        }
        if (!areNotificationsEnabled(context)) {
            return false;
        }

        ensureChannel(context);

        Intent intent = new Intent(context, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        intent.putExtra(EXTRA_OPEN_UPDATE, true);

        PendingIntent pendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        String title = "Step Tracker v" + info.latestVersion + " available";
        String body = info.apkUrl.isEmpty()
            ? "Tap to view the new release on GitHub."
            : "Tap to download and install the new version.";

        NotificationCompat.Builder builder = new NotificationCompat.Builder(
            context,
            context.getString(R.string.update_channel_id)
        )
            .setSmallIcon(R.drawable.ic_update_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true);

        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, builder.build());
        ReleaseChecker.setLastNotifiedVersion(context, info.latestVersion);
        return true;
    }
}
