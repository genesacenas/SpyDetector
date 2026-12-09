package com.bainamigo.spydetect;

import android.accessibilityservice.AccessibilityService;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.provider.Settings;
import android.view.accessibility.AccessibilityEvent;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;

/**
 * Spy Detector v2.0 — overlay catcher.
 *
 * Watches window-state changes and records which package
 * drew each window. An event is flagged SUSPICIOUS when the
 * package drawing the window is not the foreground app —
 * the classic adware / tapjacking move. Foreground lookup
 * is best-effort via UsageStatsManager (needs Usage access);
 * without it, events are recorded as observed, never
 * guessed.
 */
public class SpyOverlayService
        extends AccessibilityService {

    private static final int CAP = 200;
    private static final long FG_CACHE_MS = 2000;

    public static class OverlayEvent {
        public String pkg;
        public long time;
        /** 1 = suspicious, 0 = normal, -1 = unknown. */
        public int verdict;
    }

    private static final LinkedList<OverlayEvent> events =
            new LinkedList<OverlayEvent>();

    private String cachedFg = null;
    private long cachedFgAt = 0;

    @Override
    public void onAccessibilityEvent(
            AccessibilityEvent event) {
        try {
            if (event == null) return;
            if (event.getEventType() !=
                    AccessibilityEvent
                            .TYPE_WINDOW_STATE_CHANGED) {
                return;
            }
            CharSequence pn = event.getPackageName();
            if (pn == null) return;
            String pkg = pn.toString();
            // Ignore our own windows.
            if (pkg.equals(getPackageName())) return;
            // Ignore the system UI shell itself.
            if (pkg.equals("android")) return;

            int verdict = -1;
            String fg = currentForeground();
            if (fg != null) {
                verdict = fg.equals(pkg) ? 0 : 1;
            }

            OverlayEvent oe = new OverlayEvent();
            oe.pkg = pkg;
            oe.time = System.currentTimeMillis();
            oe.verdict = verdict;
            synchronized (events) {
                events.addFirst(oe);
                while (events.size() > CAP) {
                    events.removeLast();
                }
            }
            if (verdict == 1) {
                SpyLog.d("overlay SUSPICIOUS: " + pkg +
                        " drew over " + fg);
            }
        } catch (Exception e) {
            SpyLog.d("overlay record failed: " +
                    e.getMessage());
        }
    }

    /**
     * Best-effort foreground app via recent usage events.
     * Returns null when Usage access is off or the lookup
     * fails — the caller then records "unknown", never a
     * guess.
     */
    private String currentForeground() {
        long now = System.currentTimeMillis();
        if (cachedFg != null &&
                now - cachedFgAt < FG_CACHE_MS) {
            return cachedFg;
        }
        String fg = null;
        try {
            if (!UsageGate.hasAccess(this)) return null;
            UsageStatsManager usm =
                    (UsageStatsManager) getSystemService(
                            Context.USAGE_STATS_SERVICE);
            if (usm == null) return null;
            long end = now;
            long start = end - 60L * 1000;
            UsageEvents evts =
                    usm.queryEvents(start, end);
            UsageEvents.Event e =
                    new UsageEvents.Event();
            while (evts.hasNextEvent()) {
                evts.getNextEvent(e);
                if (e.getEventType() ==
                        UsageEvents.Event
                                .MOVE_TO_FOREGROUND) {
                    fg = e.getPackageName();
                }
            }
        } catch (SecurityException se) {
            SpyLog.d("overlay fg lookup refused: " +
                    se.getMessage());
            return null;
        } catch (Exception e) {
            return null;
        }
        cachedFg = fg;
        cachedFgAt = now;
        return fg;
    }

    @Override
    public void onInterrupt() {
        SpyLog.d("overlay service interrupted");
    }

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        SpyLog.d("overlay service connected");
    }

    /** Newest-first snapshot of overlay events. */
    public static List<OverlayEvent> snapshot() {
        synchronized (events) {
            return new ArrayList<OverlayEvent>(events);
        }
    }

    /** True when the user enabled this accessibility service. */
    public static boolean isEnabled(Context ctx) {
        try {
            int on = Settings.Secure.getInt(
                    ctx.getContentResolver(),
                    Settings.Secure.ACCESSIBILITY_ENABLED,
                    0);
            if (on != 1) return false;
            String flat = Settings.Secure.getString(
                    ctx.getContentResolver(),
                    Settings.Secure
                            .ENABLED_ACCESSIBILITY_SERVICES);
            return flat != null && flat.contains(
                    ctx.getPackageName() +
                            "/.SpyOverlayService");
        } catch (Exception e) {
            return false;
        }
    }
}
