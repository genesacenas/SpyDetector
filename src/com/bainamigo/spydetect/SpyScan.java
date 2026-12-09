package com.bainamigo.spydetect;

import android.app.ActivityManager;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.net.TrafficStats;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Spy Detector v2.0 — permission audit + data-usage scan.
 *
 * Risk model (simple and explainable):
 *   no INTERNET            -> LOW    (cannot exfiltrate)
 *   INTERNET + 0 sensitive -> LOW
 *   INTERNET + 1-2         -> MEDIUM
 *   INTERNET + 3+          -> HIGH
 *
 * v2.1: the count is of CAPABILITIES, not permission strings.
 * ACCESS_FINE_LOCATION + ACCESS_COARSE_LOCATION are one
 * capability (location) at two precisions, so the pair
 * counts once. (Field catch, 2026-11-04: Travel Guide was
 * graded HIGH on INTERNET + fine + coarse + RECORD_AUDIO;
 * as capabilities that is internet + location + mic = 2,
 * which is MEDIUM.)
 */
public class SpyScan {

    public static final int RISK_LOW = 0;
    public static final int RISK_MEDIUM = 1;
    public static final int RISK_HIGH = 2;

    private static final String INTERNET =
            "android.permission.INTERNET";

    private static final String[] SENSITIVE = {
            "android.permission.ACCESS_FINE_LOCATION",
            "android.permission.ACCESS_COARSE_LOCATION",
            "android.permission.RECORD_AUDIO",
            "android.permission.CAMERA",
            "android.permission.READ_SMS",
            "android.permission.RECEIVE_SMS",
            "android.permission.READ_CONTACTS",
            "android.permission.READ_CALL_LOG",
            "android.permission.READ_PHONE_STATE",
            "android.permission.ACTIVITY_RECOGNITION",
    };

    /** One scanned app with its risk verdict. */
    public static class AppRisk {
        public String packageName;
        public String appName;
        public Drawable icon;
        public int risk;
        public boolean hasInternet;
        public List<String> sensitivePerms = new ArrayList<String>();
        public List<String> allPerms = new ArrayList<String>();
        public long txBytes = -1;
        public long rxBytes = -1;
    }

    public static boolean isSensitive(String perm) {
        for (String s : SENSITIVE) {
            if (s.equals(perm)) return true;
        }
        return false;
    }

    private static final String FINE_LOCATION =
            "android.permission.ACCESS_FINE_LOCATION";
    private static final String COARSE_LOCATION =
            "android.permission.ACCESS_COARSE_LOCATION";

    /**
     * Distinct sensitive capabilities in a permission list.
     * Fine + coarse location together count once: one
     * capability (location) at two precisions.
     */
    public static int capabilityCount(List<String> perms) {
        int n = 0;
        boolean fine = false, coarse = false;
        for (String p : perms) {
            if (FINE_LOCATION.equals(p)) fine = true;
            else if (COARSE_LOCATION.equals(p)) coarse = true;
            else n++;
        }
        if (fine || coarse) n++;
        return n;
    }

    public static String shortPerm(String perm) {
        int i = perm.lastIndexOf('.');
        return i >= 0 ? perm.substring(i + 1) : perm;
    }

    /** Scan all non-system apps. Runs on the calling thread. */
    public static List<AppRisk> scan(Context ctx) {
        List<AppRisk> out = new ArrayList<AppRisk>();
        PackageManager pm = ctx.getPackageManager();
        String own = ctx.getPackageName();
        List<PackageInfo> pkgs;
        try {
            pkgs = pm.getInstalledPackages(
                    PackageManager.GET_PERMISSIONS);
        } catch (Exception e) {
            SpyLog.d("scan failed: " + e.getMessage());
            return out;
        }
        int high = 0, med = 0;
        for (PackageInfo pi : pkgs) {
            if (pi.packageName.equals(own)) continue;
            ApplicationInfo ai = pi.applicationInfo;
            if (ai == null) continue;
            // Third-party apps only (skip system, keep
            // updated-system apps out too).
            if ((ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0) {
                continue;
            }
            AppRisk r = new AppRisk();
            r.packageName = pi.packageName;
            try {
                r.appName = String.valueOf(
                        pm.getApplicationLabel(ai));
                r.icon = pm.getApplicationIcon(ai);
            } catch (Exception e) {
                r.appName = pi.packageName;
                r.icon = null;
            }
            if (pi.requestedPermissions != null) {
                for (String p : pi.requestedPermissions) {
                    r.allPerms.add(p);
                    if (p.equals(INTERNET)) {
                        r.hasInternet = true;
                    } else if (isSensitive(p)) {
                        r.sensitivePerms.add(p);
                    }
                }
            }
            int n = capabilityCount(r.sensitivePerms);
            if (!r.hasInternet) {
                r.risk = RISK_LOW;
            } else if (n == 0) {
                r.risk = RISK_LOW;
            } else if (n <= 2) {
                r.risk = RISK_MEDIUM;
            } else {
                r.risk = RISK_HIGH;
            }
            r.txBytes = TrafficStats.getUidTxBytes(ai.uid);
            r.rxBytes = TrafficStats.getUidRxBytes(ai.uid);
            if (r.risk == RISK_HIGH) high++;
            if (r.risk == RISK_MEDIUM) med++;
            out.add(r);
        }
        // HIGH first, then MEDIUM, then LOW; within a band
        // sort by bytes sent descending.
        Collections.sort(out, new Comparator<AppRisk>() {
            @Override
            public int compare(AppRisk a, AppRisk b) {
                if (a.risk != b.risk) return b.risk - a.risk;
                return Long.compare(b.txBytes, a.txBytes);
            }
        });
        SpyLog.d("scan done: " + out.size() + " apps, " +
                high + " HIGH, " + med + " MEDIUM");
        return out;
    }

    public static boolean isRunning(Context ctx, String pkg) {
        try {
            ActivityManager am = (ActivityManager)
                    ctx.getSystemService(
                            Context.ACTIVITY_SERVICE);
            List<ActivityManager.RunningAppProcessInfo> procs =
                    am.getRunningAppProcesses();
            if (procs == null) return false;
            for (ActivityManager.RunningAppProcessInfo p :
                    procs) {
                if (p.processName.equals(pkg) ||
                        p.processName.startsWith(pkg + ":")) {
                    return true;
                }
            }
        } catch (Exception e) {
            SpyLog.d("isRunning failed: " + e.getMessage());
        }
        return false;
    }

    public static void kill(Context ctx, String pkg) {
        try {
            ActivityManager am = (ActivityManager)
                    ctx.getSystemService(
                            Context.ACTIVITY_SERVICE);
            am.killBackgroundProcesses(pkg);
            SpyLog.d("killed " + pkg);
        } catch (Exception e) {
            SpyLog.d("kill failed " + pkg + ": " +
                    e.getMessage());
        }
    }

    public static String riskName(int risk) {
        switch (risk) {
            case RISK_HIGH: return "HIGH";
            case RISK_MEDIUM: return "MEDIUM";
            default: return "LOW";
        }
    }

    public static String fmtBytes(long b) {
        if (b < 0) return "?";
        if (b < 1024) return b + " B";
        if (b < 1024 * 1024) {
            return String.format("%.1f KB", b / 1024.0);
        }
        if (b < 1024L * 1024 * 1024) {
            return String.format("%.1f MB",
                    b / (1024.0 * 1024));
        }
        return String.format("%.2f GB",
                b / (1024.0 * 1024 * 1024));
    }
}
