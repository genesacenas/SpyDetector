package com.bainamigo.spydetect;

import android.app.Notification;
import android.content.Context;
import android.os.Bundle;
import android.provider.Settings;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;

/**
 * Spy Detector v2.0 — notification listener.
 *
 * Records which apps post notifications: package, post
 * time, and the notification TITLE only. Full content
 * (message bodies, big text, etc.) is deliberately never
 * read or stored — counting the noise is the job, not
 * reading the mail.
 */
public class SpyNotificationService
        extends NotificationListenerService {

    private static final int CAP = 200;

    public static class NotifEntry {
        public String pkg;
        public long time;
        public String title;
    }

    private static final LinkedList<NotifEntry> entries =
            new LinkedList<NotifEntry>();

    @Override
    public void onNotificationPosted(
            StatusBarNotification sbn) {
        try {
            if (sbn == null) return;
            String pkg = sbn.getPackageName();
            if (pkg == null) return;
            // Ignore our own service chatter.
            if (pkg.equals(getPackageName())) return;

            // Title only — never the message body.
            String title = null;
            try {
                Notification n = sbn.getNotification();
                if (n != null) {
                    Bundle ex = n.extras;
                    if (ex != null) {
                        title = ex.getString(
                                Notification.EXTRA_TITLE);
                    }
                }
            } catch (Exception e) {
                // title stays null
            }

            NotifEntry ne = new NotifEntry();
            ne.pkg = pkg;
            ne.time = sbn.getPostTime();
            ne.title = title;
            synchronized (entries) {
                entries.addFirst(ne);
                while (entries.size() > CAP) {
                    entries.removeLast();
                }
            }
            SpyLog.d("notif posted: " + pkg);
        } catch (Exception e) {
            SpyLog.d("notif record failed: " +
                    e.getMessage());
        }
    }

    @Override
    public void onNotificationRemoved(
            StatusBarNotification sbn) {
        // Not needed for counting.
    }

    /** Newest-first snapshot of recorded notifications. */
    public static List<NotifEntry> snapshot() {
        synchronized (entries) {
            return new ArrayList<NotifEntry>(entries);
        }
    }

    /** True when the user enabled this listener. */
    public static boolean isEnabled(Context ctx) {
        try {
            String flat = Settings.Secure.getString(
                    ctx.getContentResolver(),
                    "enabled_notification_listeners");
            return flat != null &&
                    flat.contains(ctx.getPackageName());
        } catch (Exception e) {
            return false;
        }
    }
}
