package com.bainamigo.spydetect;

import android.app.Activity;
import android.app.AppOpsManager;
import android.content.Context;
import android.content.Intent;
import android.os.Process;
import android.provider.Settings;

/**
 * Spy Detector v2.0 — shared gate for PACKAGE_USAGE_STATS.
 * Both APP ACTIVITY and DATA HISTORY need the user to grant
 * "Usage access" in Settings; this keeps the check in one place.
 */
public class UsageGate {

    /** True when the user granted Usage access to this app. */
    public static boolean hasAccess(Context ctx) {
        try {
            AppOpsManager appOps = (AppOpsManager)
                    ctx.getSystemService(
                            Context.APP_OPS_SERVICE);
            if (appOps == null) return false;
            int mode = appOps.checkOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(), ctx.getPackageName());
            return mode == AppOpsManager.MODE_ALLOWED;
        } catch (Exception e) {
            SpyLog.d("usage-access check failed: " +
                    e.getMessage());
            return false;
        }
    }

    /** Open the system Usage access settings page. */
    public static void openSettings(Activity a) {
        try {
            a.startActivity(new Intent(
                    Settings.ACTION_USAGE_ACCESS_SETTINGS));
            SpyLog.d("opened usage-access settings");
        } catch (Exception e) {
            SpyLog.d("cannot open usage settings: " +
                    e.getMessage());
        }
    }
}
