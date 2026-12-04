package com.manoj.steptracker.updater;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import java.util.concurrent.TimeUnit;

/**
 * Background WorkManager task that periodically checks GitHub Releases for app updates.
 */
public class UpdateCheckWorker extends Worker {

    private static final String TAG = "UpdateCheckWorker";
    private static final String WORK_NAME = "github_release_check";

    public UpdateCheckWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    /**
     * Schedules a 12-hour periodic check when network is available.
     */
    public static void schedulePeriodic(Context context) {
        Constraints constraints = new Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build();

        PeriodicWorkRequest request = new PeriodicWorkRequest.Builder(
            UpdateCheckWorker.class,
            12,
            TimeUnit.HOURS
        )
            .setConstraints(constraints)
            .build();

        WorkManager.getInstance(context.getApplicationContext()).enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        );
    }

    @NonNull
    @Override
    public Result doWork() {
        try {
            ReleaseChecker.ReleaseInfo info = ReleaseChecker.check(getApplicationContext(), false);
            if (info.updateAvailable) {
                UpdateNotifier.notifyIfNewer(getApplicationContext(), info);
            }
            return Result.success();
        } catch (Exception e) {
            Log.w(TAG, "Background update check failed", e);
            return getRunAttemptCount() < 3 ? Result.retry() : Result.failure();
        }
    }
}
