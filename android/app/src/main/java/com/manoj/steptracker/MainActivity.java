package com.manoj.steptracker;

import android.content.Intent;
import android.os.Bundle;

import com.getcapacitor.BridgeActivity;
import com.manoj.steptracker.updater.AppUpdaterPlugin;
import com.manoj.steptracker.updater.UpdateCheckWorker;
import com.manoj.steptracker.updater.UpdateNotifier;

public class MainActivity extends BridgeActivity {

    @Override
    public void onCreate(Bundle savedInstanceState) {
        registerPlugin(AppUpdaterPlugin.class);
        super.onCreate(savedInstanceState);
        UpdateCheckWorker.schedulePeriodic(this);
        handleUpdateIntent(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleUpdateIntent(intent);
    }

    private void handleUpdateIntent(Intent intent) {
        if (intent != null && intent.getBooleanExtra(UpdateNotifier.EXTRA_OPEN_UPDATE, false)) {
            intent.removeExtra(UpdateNotifier.EXTRA_OPEN_UPDATE);
            AppUpdaterPlugin.markNotificationTapped();
        }
    }
}
